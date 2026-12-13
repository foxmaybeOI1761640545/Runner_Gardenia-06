"""Read actual optimized Android resource IDs/configurations; no SDK and no UI claims."""
import struct,zipfile,hashlib,json,sys,xml.etree.ElementTree as E
from pathlib import Path
from p091_verify_release_text import KEYS

def inspect(apk):
 with zipfile.ZipFile(apk) as z:b=z.read('resources.arsc')
 def u16(p):return struct.unpack_from('<H',b,p)[0]
 def u32(p):return struct.unpack_from('<I',b,p)[0]
 def pool(a):
  assert u16(a)==1;h=u16(a+2);count=u32(a+8);utf8=bool(u32(a+16)&0x100);base=a+u32(a+20);result=[]
  def length(p,unit):
   first=b[p] if unit==1 else u16(p);p+=unit;mask=0x80 if unit==1 else 0x8000
   if first&mask:
    second=b[p] if unit==1 else u16(p);p+=unit;return ((first&(mask-1))<<(8 if unit==1 else 16))|second,p
   return first,p
  for i in range(count):
   p=base+u32(a+h+4*i);n,p=length(p,1 if utf8 else 2)
   if utf8:n,p=length(p,1)
   result.append(b[p:p+n*(1 if utf8 else 2)].decode('utf-8' if utf8 else 'utf-16-le'))
  return result
 assert u16(0)==2 and u32(4)==len(b);global_strings=None;rows={'values':{},'values-zh':{}};a=u16(2)
 while a<len(b):
  kind=u16(a);size=u32(a+4);assert size>=u16(a+2) and a+size<=len(b)
  if kind==1:global_strings=pool(a)
  if kind==0x200:
   assert global_strings is not None
   package=u32(a+8);types=pool(a+u32(a+268));keys=pool(a+u32(a+276));q=a+u16(a+2)
   while q<a+size:
    typ=u16(q);width=u32(q+4);assert width>=u16(q+2) and q+width<=a+size
    if typ==0x201 and types[b[q+8]-1]=='string' and b[q+28:q+32] in (b'\0\0\0\0',b'zh\0\0'):
     catalog='values-zh' if b[q+28:q+30]==b'zh' else 'values';flags=b[q+9];assert flags==0,'Unsupported optimized offset encoding'
     for i in range(u32(q+12)):
      offset=u32(q+u16(q+2)+4*i)
      if offset==0xffffffff:continue
      entry=q+u32(q+16)+offset;entry_flags=u16(entry+2);assert not entry_flags&8,'Unsupported compact entry encoding'
      name=keys[u32(entry+4)]
      if not name.startswith('p09_'):continue
      assert not entry_flags&1 and name not in rows[catalog]
      value=entry+u16(entry);assert u16(value)==8 and b[value+3]==3,(catalog,name)
      rows[catalog][name]={'resourceId':hex(package<<24|b[q+8]<<16|i),'value':global_strings[u32(value+4)],'language':'zh' if catalog=='values-zh' else '', 'region':''}
    q+=width
  a+=size
 assert rows['values'].keys()==rows['values-zh'].keys() and len(rows['values'])>=70
 assert set(KEYS)<=rows['values'].keys()
 unused={}
 for directory in rows:
  catalog={n.get('name'):''.join(n.itertext()) for n in E.parse(Path('src/main/res')/directory/'p09_strings.xml').getroot()}
  for name,row in rows[directory].items():assert row['value']==catalog[name],(directory,name,row)
  unused[directory]=sorted(catalog.keys()-rows[directory].keys())
 for name in rows['values']:assert rows['values'][name]['resourceId']==rows['values-zh'][name]['resourceId']
 return {'apkSha256':hashlib.sha256(Path(apk).read_bytes()).hexdigest(),'actualResourceIdLocaleMappingsVerified':{k:len(v) for k,v in rows.items()},'allCoreKeysRetained':True,'sameResourceIdsResolveToEnglishAndGenericChinese':True,'optimizedUnusedSourceKeys':unused,'verifiedMappings':rows,'scope':'Actual signed resources.arsc IDs, value strings and generic zh configurations; complements source/test Locale evidence. Does not claim an additional signed Chinese emulator UI session.'}
if __name__=='__main__':print(json.dumps(inspect(sys.argv[1]),indent=2,ensure_ascii=False))
