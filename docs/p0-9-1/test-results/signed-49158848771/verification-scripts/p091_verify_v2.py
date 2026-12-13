"""Read-only independent APK v2 signature/content verification; no Android SDK."""
import hashlib,json,struct,sys,zipfile
from pathlib import Path
from cryptography import x509
from cryptography.hazmat.primitives import hashes,serialization
from cryptography.hazmat.primitives.asymmetric import padding,ec,dsa
CERT='E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22'
def u32(raw,at=0):return struct.unpack_from('<I',raw,at)[0]
def lp(raw,at=0):
    size=u32(raw,at);end=at+4+size
    assert end<=len(raw),'Truncated length-prefixed record'
    return raw[at+4:end],end
def sequence(raw):
    at=0
    while at<len(raw):
        item,at=lp(raw,at);yield item
    assert at==len(raw)
def verify(path):
    raw=Path(path).read_bytes();eocd=raw.rfind(b'PK\x05\x06',max(0,len(raw)-65557))
    assert eocd>=0 and eocd+22+struct.unpack_from('<H',raw,eocd+20)[0]==len(raw)
    cd=u32(raw,eocd+16);assert raw[cd:cd+4]==b'PK\x01\x02'
    assert raw[cd-16:cd]==b'APK Sig Block 42'
    block_size=struct.unpack_from('<Q',raw,cd-24)[0];start=cd-block_size-8
    assert start>=0 and struct.unpack_from('<Q',raw,start)[0]==block_size
    pairs={};at=start+8
    while at<cd-24:
        size=struct.unpack_from('<Q',raw,at)[0];at+=8
        assert size>=4 and at+size<=cd-24
        key=u32(raw,at);assert key not in pairs;pairs[key]=raw[at+4:at+size];at+=size
    assert at==cd-24 and 0x7109871a in pairs
    signers,end=lp(pairs[0x7109871a]);assert end==len(pairs[0x7109871a]);signers=list(sequence(signers));assert len(signers)==1
    signer=signers[0];signed,at=lp(signer);signatures,at=lp(signer,at);public,end=lp(signer,at);assert end==len(signer)
    digests,at=lp(signed);certificates,at=lp(signed,at);attributes,end=lp(signed,at);assert not any(signed[end:]),"Nonzero unknown signed-data extension"
    certs=[x509.load_der_x509_certificate(c) for c in sequence(certificates)];assert certs
    certificate=certs[0];assert certificate.fingerprint(hashes.SHA256()).hex().upper()==CERT
    key=certificate.public_key();assert key.public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo)==public
    def records(raw):
        out={}
        for row in sequence(raw):
            algorithm=u32(row);data,end=lp(row,4);assert end==len(row) and algorithm not in out;out[algorithm]=data
        return out
    signatures=records(signatures);digests=records(digests);assert list(signatures)==list(digests)
    adjusted=bytearray(raw[eocd:]);struct.pack_into('<I',adjusted,16,start)
    sections=(raw[:start],raw[cd:eocd],adjusted);checked=[]
    for algorithm,signature in signatures.items():
        if algorithm not in (0x101,0x102,0x103,0x104,0x201,0x202,0x301):continue
        use512=algorithm in (0x102,0x104,0x202);h=hashes.SHA512() if use512 else hashes.SHA256();name='sha512' if use512 else 'sha256'
        if algorithm in (0x101,0x102):key.verify(signature,signed,padding.PSS(mgf=padding.MGF1(h),salt_length=h.digest_size),h)
        elif algorithm in (0x103,0x104):key.verify(signature,signed,padding.PKCS1v15(),h)
        elif algorithm in (0x201,0x202):key.verify(signature,signed,ec.ECDSA(h))
        else:key.verify(signature,signed,h)
        chunk_hashes=[]
        for section in sections:
            for offset in range(0,len(section),1024*1024):
                chunk=section[offset:offset+1024*1024];chunk_hashes.append(hashlib.new(name,b'\xa5'+struct.pack('<I',len(chunk))+chunk).digest())
        content=hashlib.new(name,b'\x5a'+struct.pack('<I',len(chunk_hashes))+b''.join(chunk_hashes)).digest()
        assert content==digests[algorithm],'APK signed content digest differs'
        checked.append(hex(algorithm))
    assert checked,'No supported verified signature'
    with zipfile.ZipFile(path) as z:assert z.testzip() is None
    return dict(apkSha256=hashlib.sha256(raw).hexdigest(),apkBytes=len(raw),certificateSha256=CERT,apkV2SignatureVerified=True,apkSignedContentDigestVerified=True,zipCrcVerified=True,algorithms=checked,androidSdkUsed=False)
if __name__=='__main__':print(json.dumps(verify(sys.argv[1]),indent=2))
