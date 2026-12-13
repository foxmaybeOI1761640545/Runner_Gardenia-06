"""Append secret-free test evidence to a delivery ref; no product/tag/release writes."""
import base64,hashlib,io,json,os,zipfile
from pathlib import Path
from publish_release import GitHub
REF='delivery/p0-9-1-ci-evidence'
def main():
    if os.environ['GITHUB_REPOSITORY']!='foxmaybeOI1761640545/Runner_Gardenia-06' or os.environ['GITHUB_REF']!='refs/heads/feature/p0-9-1-route-library-entry-localization' or os.environ['GITHUB_EVENT_NAME']!='push':raise ValueError('Only P09 branch evidence export is allowed')
    if any(os.environ.get(k) for k in ('ANDROID_KEYSTORE_BASE64','ANDROID_KEYSTORE_FILE','ANDROID_KEYSTORE_PASSWORD','ANDROID_KEY_PASSWORD')):raise ValueError('Evidence export must never receive signing material')
    root=Path('gate');files=[]
    for p in root.rglob('*'):
        if not p.is_file():continue
        s=p.relative_to(root).as_posix()
        if s.startswith(('build/test-results/','build/outputs/androidTest-results/','work/p09-logs/')) and p.suffix in ('.xml','.log','.txt'):files.append(p)
        elif s.startswith(('build/reports/p09/','build/reports/p09-focused/','build/reports/p091/','build/reports/p081/','build/reports/p091-upgrade/','dist/','public-verification/')) and p.suffix in ('.json','.xml','.png','.txt','.log'):files.append(p)
        elif p.name in ('lint-results-reproducibleDebug.xml','p09-real-road-native.json','p09-poi-native.json') or (p.name.startswith('p09-') and p.name.endswith('-rendered.json')):files.append(p)
        elif p.name.startswith(('p09-','p091-')) and p.suffix in ('.png','.json'):files.append(p)
    if not files:raise ValueError('Missing all test evidence')
    buffer=io.BytesIO();manifest={}
    with zipfile.ZipFile(buffer,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
        for p in sorted(set(files)):
            rel=p.relative_to(root).as_posix();raw=p.read_bytes();z.writestr(rel,raw);manifest[rel]=hashlib.sha256(raw).hexdigest()
        z.writestr('EVIDENCE-MANIFEST.json',json.dumps(manifest,indent=2)+'\n')
    raw=buffer.getvalue()
    if len(raw)>90*1024*1024:raise ValueError('Evidence exceeds the Git blob size budget')
    kind=os.environ.get('P09_EVIDENCE_KIND','checks')
    if kind not in ('checks','signed','public'):raise ValueError('Unknown evidence kind')
    api=GitHub();key=os.environ['GITHUB_RUN_ID']+'-'+os.environ['GITHUB_RUN_ATTEMPT']+('' if kind=='checks' else '-'+kind);path='runs/'+key
    old=api.request(api.base+'/git/ref/heads/'+REF,optional=True);prior=old['object']['sha'] if old else None
    receipt={'source':os.environ['GITHUB_SHA'],'runId':os.environ['GITHUB_RUN_ID'],'attempt':os.environ['GITHUB_RUN_ATTEMPT'],'kind':kind,'zipSha256':hashlib.sha256(raw).hexdigest(),'zipBytes':len(raw),'files':len(manifest),'containsMap':False,'containsApk':False,'containsSigningMaterial':False,'exportWorkflowSource':os.environ.get('P091_EXPORT_WORKFLOW_SOURCE',os.environ['GITHUB_SHA']),'originalArtifact':json.loads(os.environ['P091_ORIGINAL_ARTIFACT']) if os.environ.get('P091_ORIGINAL_ARTIFACT') else None}
    blob=api.request(api.base+'/git/blobs','POST',{'encoding':'base64','content':base64.b64encode(raw).decode()})
    info=api.request(api.base+'/git/blobs','POST',{'encoding':'utf-8','content':json.dumps(receipt,indent=2)+'\n'})
    tree={'tree':[{'path':path+'/evidence.zip','mode':'100644','type':'blob','sha':blob['sha']},{'path':path+'/receipt.json','mode':'100644','type':'blob','sha':info['sha']}]}
    if prior:
        commit=api.request(api.base+'/git/commits/'+prior);tree['base_tree']=commit['tree']['sha']
        if api.request(api.base+'/contents/'+path+'/receipt.json?ref='+prior,optional=True) is not None:raise ValueError('Evidence attempt already exists; never overwrite')
    t=api.request(api.base+'/git/trees','POST',tree)
    c=api.request(api.base+'/git/commits','POST',{'message':'P09 exact-source test evidence '+key+' '+os.environ['GITHUB_SHA'],'tree':t['sha'],'parents':[prior] if prior else []})
    if prior:api.request(api.base+'/git/refs/heads/'+REF,'PATCH',{'sha':c['sha'],'force':False})
    else:api.request(api.base+'/git/refs','POST',{'ref':'refs/heads/'+REF,'sha':c['sha']})
    print(json.dumps({**receipt,'evidenceCommit':c['sha'],'path':path},indent=2))
if __name__=='__main__':main()
