"""Fresh anonymous download verification of the actual published immutable APK."""
from pathlib import Path
import sys,urllib.request,json,hashlib,datetime,subprocess
info=json.loads(Path(sys.argv[1]).read_text());out=Path(sys.argv[2]);out.mkdir(parents=True,exist_ok=True)
repo='foxmaybeOI1761640545/Runner_Gardenia-06';tag='test-p0-v0.1.0-p0.9.1';url=f'https://github.com/{repo}/releases/download/{tag}/RunnerGardenia-P0-Release.apk'
def read(url):
 request=urllib.request.Request(url,headers={'User-Agent':'RunnerGardenia-fresh-anonymous-byte-verifier'})
 assert request.get_header('Authorization') is None
 with urllib.request.urlopen(request,timeout=60) as response:
  assert response.status==200
  return response.read()
def api(path):return json.loads(read('https://api.github.com/repos/'+repo+'/'+path))
release=api('releases/tags/'+tag);assert release['draft'] is False and release['prerelease'] is True
assert release['name']=='[TEST][P0.9.1] v0.1.0-p0.9.1'
latest=api('releases/latest');assert latest['id']==479485326 and latest['tag_name']=='test-p0-v0.1.0-p0.8.1'
raw=read(url);sha=hashlib.sha256(raw).hexdigest();assert sha==info['apkSha256'] and len(raw)==info['apkBytes']
a=next(a for a in release['assets'] if a['name']=='RunnerGardenia-P0-Release.apk');assert a['size']==len(raw) and a['digest']=='sha256:'+sha and a['browser_download_url']==url
apk=out/'RunnerGardenia-P0-Release.apk';apk.write_bytes(raw)
v2=json.loads(subprocess.check_output([sys.executable,'work/p091_verify_v2.py',str(apk)],text=True));manifest=json.loads(subprocess.check_output([sys.executable,'work/p091_manifest_identity.py',str(apk)],text=True))
assert manifest['applicationId']=='com.fox.runner' and manifest['versionName']=='v0.1.0-p0.9.1' and manifest['versionCode']==6785 and manifest['debuggable'] is False
ref=api('git/ref/tags/'+tag);assert ref['object']['type']=='tag';annotation=api('git/tags/'+ref['object']['sha']);assert annotation['object']['sha']==info['commit']
old=json.loads(Path('docs/p0-9-1/evidence/version-audit.json').read_text());old_checks=[]
for r in old['releases']:
 current=api('releases/'+str(r['id']));fields=('id','name','size','digest','browser_download_url','updated_at')
 assert current['tag_name']==r['tag'] and current['updated_at']==r['updatedAt'] and current['draft']==r['draft'] and current['prerelease']==r['prerelease']
 assert sorted([{k:a.get(k) for k in fields} for a in current['assets']],key=lambda a:a['id'])==sorted(r['assets'],key=lambda a:a['id'])
 old_checks.append(current['id'])
result={'passed':True,'verifiedAt':datetime.datetime.now(datetime.timezone.utc).isoformat(),'environment':'Cloud verifier separate from signing/publication runners','authenticatedDownload':False,'authorizationHeaderUsed':False,'signingKeyUsed':False,'release':release['html_url'],'releaseId':release['id'],'publicDownloadUrl':url,'httpStatus':200,'source':info['commit'],'tagObject':ref['object']['sha'],'tagCommit':annotation['object']['sha'],'apkSha256':sha,'apkBytes':len(raw),'independentV2':v2,'actualBinaryManifest':manifest,'draft':False,'prerelease':True,'p081StillLatestStable':True,'historicalReleasesAndAssetsUnchanged':old_checks,'physicalDevices':'NEEDS_DEVICE_VALIDATION'}
(out/'independent-anonymous-receipt.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps({k:v for k,v in result.items() if k not in ('independentV2','actualBinaryManifest')},indent=2))
