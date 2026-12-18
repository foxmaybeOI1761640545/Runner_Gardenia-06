"""Independent read-only receipt for the delivered APKs. Use with CI's apksigner and aapt logs.
Usage: python3 verify-apks.py DIRECTORY_WITH_APKS
"""
import hashlib,json,sys,zipfile,struct
from pathlib import Path

def u16(b,p):
    return struct.unpack_from('<H', b, p)[0]
def u32(b,p):
    return struct.unpack_from('<I', b, p)[0]
def u64(b,p):
    return struct.unpack_from('<Q', b, p)[0]

def manifest(b):
    """Read the manifest tag and component names from a compiled Android XML document."""
    assert u16(b,0)==3
    strings=[]
    p=u16(b,2)
    attrs={}
    labs=set()
    while p<len(b):
        tag=u16(b,p)
        header=u16(b,p+2)
        size=u32(b,p+4)
        assert size>=header>0 and p+size<=len(b)
        if tag==1:
            start=p+u32(b,p+20)
            for i in range(u32(b,p+8)):
                at=start+u32(b,p+header+4*i)
                if u32(b,p+16)&256:
                    at+=2 if b[at]&128 else 1
                    n=b[at]
                    at+=1
                    if n&128:
                        n=(n&127)*256+b[at]
                        at+=1
                    strings.append(b[at:at+n].decode())
                else:
                    n=u16(b,at)
                    at+=2
                    if n&32768:
                        n=((n&32767)<<16)+u16(b,at)
                        at+=2
                    strings.append(b[at:at+2*n].decode('utf-16-le'))
        elif tag==0x102:
            node=p+header
            name=strings[u32(b,node+4)]
            for i in range(u16(b,node+12)):
                item=node+u16(b,node+8)+i*u16(b,node+10)
                key=strings[u32(b,item+4)]
                data=u32(b,item+16)
                value=strings[data] if b[item+15]==3 else data
                if name=='manifest' and key in ('package','versionCode','versionName'):attrs[key]=value
                if name=='activity' and key=='name' and str(value).endswith(('RoutingLabActivity','GnssActivity')):
                    labs.add(value.split('.')[-1])
                if name=='uses-permission' and key=='name':assert value!='android.permission.INTERNET'
    # Loop advance is below the tag handlers because unknown chunks can be skipped.
        p+=size
    return dict(attrs,diagnostics=sorted(labs))

def certificate(b,central):
    """Extract the first v2 signer's first DER certificate. apksigner validates signatures in CI."""
    if b[central-16:central]!=b'APK Sig Block 42':return None
    size=u64(b,central-24)
    p=central-size-8
    assert u64(b,p)==size
    p+=8
    while p<central-24:
        length=u64(b,p)
        assert length>=4
        if u32(b,p+8)==0x7109871a:
            q=p+12+4+4+4
            q+=4+u32(b,q)
            q+=4
            cert=b[q+4:q+4+u32(b,q)]
            assert cert[:1]==b'\x30'
            return hashlib.sha256(cert).hexdigest()
        p+=8+length
    raise ValueError('Missing expected v2 signing block')

def inspect(path):
    data=path.read_bytes()
    with zipfile.ZipFile(path) as apk:
        assert apk.testzip() is None
        info=manifest(apk.read('AndroidManifest.xml'))
        signer=certificate(data,apk.start_dir)
        assert signer or not any(e.endswith(('.RSA','.DSA','.EC')) for e in apk.namelist())
    return dict(file=path.name,bytes=len(data),sha256=hashlib.sha256(data).hexdigest(),
                certificateSha256=signer,**info)

if __name__=='__main__':
    print(json.dumps([inspect(f) for f in sorted(Path(sys.argv[1]).glob('*.apk'))],indent=2))
