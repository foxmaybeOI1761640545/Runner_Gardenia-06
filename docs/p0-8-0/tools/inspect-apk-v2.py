"""Independent APK v2 signature/content digest and ZIP alignment inspection, no SDK."""
from pathlib import Path
import struct,hashlib,json,sys,zipfile
from cryptography import x509
from cryptography.hazmat.primitives import hashes,serialization
from cryptography.hazmat.primitives.asymmetric import padding,ec
p=Path(sys.argv[1]);raw=p.read_bytes();sha=lambda b:hashlib.sha256(b).digest()
u32=lambda b,o=0:struct.unpack_from('<I',b,o)[0]
u64=lambda b,o=0:struct.unpack_from('<Q',b,o)[0]
def take(b,o=0):
 n=u32(b,o);end=o+4+n
 if end>len(b):raise ValueError('Truncated length-prefixed field')
 return b[o+4:end],end
def sequence(b):
 o=0
 while o<len(b):v,o=take(b,o);yield v
 if o!=len(b):raise ValueError('Trailing bytes')
eocd=raw.rfind(b'PK\x05\x06');assert eocd>=0 and eocd+22+struct.unpack_from('<H',raw,eocd+20)[0]==len(raw)
cd=u32(raw,eocd+16);assert raw[cd-16:cd]==b'APK Sig Block 42'
size=u64(raw,cd-24);start=cd-size-8;assert u64(raw,start)==size
pairs={};pos=start+8
while pos<cd-24:
 n=u64(raw,pos);pos+=8;identifier=u32(raw,pos);assert identifier not in pairs and n>=4;pairs[identifier]=raw[pos+4:pos+n];pos+=n
assert pos==cd-24 and 0x7109871a in pairs
signers,end=take(pairs[0x7109871a]);assert end==len(pairs[0x7109871a]);signer_list=list(sequence(signers));assert len(signer_list)==1
signer=signer_list[0];signed,o=take(signer);sigs,o=take(signer,o);public,o=take(signer,o);assert o==len(signer)
digests,o=take(signed);certs,o=take(signed,o);attrs,o=take(signed,o);opaque_signed_trailing=signed[o:]
cert_list=list(sequence(certs));assert len(cert_list)==1;cert=x509.load_der_x509_certificate(cert_list[0]);pub=serialization.load_der_public_key(public)
assert cert.public_key().public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo)==public
expected='E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22';assert sha(cert_list[0]).hex().upper()==expected
valid=[]
for row in sequence(sigs):
 alg=u32(row);sig,e=take(row,4);assert e==len(row)
 if alg==0x0103:pub.verify(sig,signed,padding.PKCS1v15(),hashes.SHA256())
 elif alg==0x0104:pub.verify(sig,signed,padding.PKCS1v15(),hashes.SHA512())
 elif alg==0x0101:pub.verify(sig,signed,padding.PSS(mgf=padding.MGF1(hashes.SHA256()),salt_length=32),hashes.SHA256())
 elif alg==0x0201:pub.verify(sig,signed,ec.ECDSA(hashes.SHA256()))
 else:continue
 valid.append(alg)
assert valid
endrec=bytearray(raw[eocd:]);struct.pack_into('<I',endrec,16,start)
content_hash=hashlib.sha512 if valid[0] in (0x0102,0x0104,0x0202) else hashlib.sha256
chunks=[]
for part in (raw[:start],raw[cd:eocd],endrec):
 for pos in range(0,len(part),1024*1024):
  chunk=part[pos:pos+1024*1024];chunks.append(content_hash(b'\xa5'+struct.pack('<I',len(chunk))+chunk).digest())
content=content_hash(b'\x5a'+struct.pack('<I',len(chunks))+b''.join(chunks)).digest()
match=[]
for row in sequence(digests):
 alg=u32(row);value,e=take(row,4);assert e==len(row)
 if alg in valid:assert value==content;match.append(alg)
assert match
with zipfile.ZipFile(p) as z:
 assert z.testzip() is None
 assert not any(n.endswith(('.map','.jks')) for n in z.namelist())
 uncompressed=[]
 for info in z.infolist():
  if info.compress_type==zipfile.ZIP_STORED and not info.is_dir():
   header=info.header_offset;namelen,extralen=struct.unpack_from('<HH',raw,header+26);offset=header+30+namelen+extralen
   align=16384 if info.filename.endswith('.so') else 4;assert offset%align==0,(info.filename,offset,align);uncompressed.append(info.filename)
 print(json.dumps({'file':p.name,'bytes':len(raw),'sha256':sha(raw).hex(),'certificateSha256':expected,'v2SignatureCryptographicallyVerified':True,'wholeApkV2ContentDigestVerified':True,'verifiedAlgorithmIds':match,'opaqueSignedTrailingBytes':len(opaque_signed_trailing),'uncompressedZipEntryAlignmentVerified':True,'uncompressedEntries':uncompressed,'testMapAbsent':True},indent=2))
