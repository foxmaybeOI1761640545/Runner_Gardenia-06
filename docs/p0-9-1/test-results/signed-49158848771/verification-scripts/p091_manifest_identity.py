"""Read compiled manifest identity directly from actual APK ZIP bytes, without SDK."""
import struct,sys,json,zipfile

def manifest(path):
    with zipfile.ZipFile(path) as z:raw=z.read('AndroidManifest.xml')
    def u16(at):return struct.unpack_from('<H',raw,at)[0]
    def u32(at):return struct.unpack_from('<I',raw,at)[0]
    assert u16(0)==3 and u32(4)==len(raw);strings=[];nodes=[];at=u16(2)
    while at<len(raw):
        kind=u16(at);header=u16(at+2);size=u32(at+4);assert size>=header and at+size<=len(raw)
        if kind==1:
            count=u32(at+8);utf8=bool(u32(at+16)&0x100);base=at+u32(at+20);strings=[]
            def length(pos,unit):
                first=raw[pos] if unit==1 else u16(pos);pos+=unit;mask=0x80 if unit==1 else 0x8000
                if first&mask:
                    second=raw[pos] if unit==1 else u16(pos);pos+=unit;return ((first&(mask-1))<<(8 if unit==1 else 16))|second,pos
                return first,pos
            for i in range(count):
                pos=base+u32(at+header+i*4);n,pos=length(pos,1 if utf8 else 2)
                if utf8:n,pos=length(pos,1)
                data=raw[pos:pos+n*(1 if utf8 else 2)];strings.append(data.decode('utf-8' if utf8 else 'utf-16-le'))
        elif kind==0x102:
            ext=at+header;name=strings[u32(ext+4)];start=u16(ext+8);width=u16(ext+10);count=u16(ext+12);attrs={}
            assert width>=20
            for i in range(count):
                p=ext+start+i*width;ns=u32(p);key=strings[u32(p+4)];literal=u32(p+8);typ=raw[p+15];data=u32(p+16)
                if literal!=0xffffffff:value=strings[literal]
                elif typ==3:value=strings[data]
                elif typ==0x12:value=bool(data)
                else:value=data
                attrs[key]=value
            nodes.append((name,attrs))
        at+=size
    root=next(a for n,a in nodes if n=='manifest');app=next(a for n,a in nodes if n=='application');sdk=next(a for n,a in nodes if n=='uses-sdk')
    return {'applicationId':root['package'],'versionName':root['versionName'],'versionCode':root['versionCode'],'debuggable':app.get('debuggable',False),'minSdk':sdk['minSdkVersion'],'targetSdk':sdk['targetSdkVersion'],'permissions':sorted(a['name'] for n,a in nodes if n.startswith('uses-permission'))}
if __name__=='__main__':print(json.dumps(manifest(sys.argv[1]),indent=2))
