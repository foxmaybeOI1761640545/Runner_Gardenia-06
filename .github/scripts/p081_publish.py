"""Immutable independent P081 Tag/Pre-release; fresh anonymous verification afterward."""
import datetime
import hashlib
import json
import os
from pathlib import Path
import urllib.parse
import urllib.request
import urllib.error
from p081_version import APK, BASE, BRANCH, CERT, REPO, TAG, VERSION, git
from p081_release import digest, load, require, unpack
from p081_signing import inspect_apk
from publish_release import GitHub

def protected_history(api):
    audit=json.loads(Path('docs/p0-8-1/evidence/final/version-audit.json').read_text())
    current={ref:sha for sha,ref in (line.split('\t') for line in git('ls-remote','--heads','--tags','origin').splitlines())}
    for line in audit['remoteRefs'].splitlines():
        sha,ref=line.split('\t')
        if ref in ('refs/heads/'+BRANCH,'refs/heads/feature/p0-8-0-gpx-route-follow'):continue
        require(current.get(ref)==sha,'Protected historical ref changed: '+ref)
    for old in audit['releases']:
        actual=api.request(api.base+'/releases/'+str(old['id']))
        require(actual['tag_name']==old['tag'] and actual['draft']==old['draft'] and actual['prerelease']==old['prerelease'] and actual['updated_at']==old['updatedAt'],'Historical Release changed')
        rows=[{k:a.get(k) for k in ('id','name','size','digest','browser_download_url','updated_at')} for a in api.assets(actual)]
        require(sorted(rows,key=lambda r:r['id'])==sorted(old['assets'],key=lambda r:r['id']),'Historical Release assets changed')

def validate_payload(folder, approval):
    info=json.loads((folder/'build-info.json').read_text());runtime=json.loads((folder/'p081-upgrade-retention.json').read_text())
    require(info['commit']==approval['source'] and info['apkBuildCommit']==info['commit'] and info['versionName']==VERSION and info['versionCode']==approval['versionCode'] and info['apkSha256']==approval['apkSha256'] and info['certificateSha256']==CERT,'Reviewed APK/source identity changed')
    require(info.get('runtimeSmokeVerified') is True and runtime['passed'] is True and runtime['source']==info['commit'] and runtime['apkSha256']==info['apkSha256'] and runtime['uninstalled'] is False and runtime['dataCleared'] is False,'Actual signed upgrade missing')
    from p081_upgrade import validate
    validate(runtime['before'],runtime['after'],info['versionCode'])
    require(runtime['afterNativeHistory']['database']['rowsSha256']==runtime['before']['database']['rowsSha256'],'Native history modified data')
    rows=approval['reviewedSignedScreenshots']
    require(approval['signedVisualReviewPassed'] is True and len(rows)==32 and len(runtime['screenshots'])==32 and all(r['reviewed'] is True for r in rows),'Actual signed native review incomplete')
    require({(r['file'],r['sha256']) for r in rows}=={(r['file'],r['sha256']) for r in runtime['screenshots']},'Signed screenshots differ from review')
    manifest=json.loads((folder/'ARTIFACT-MANIFEST.json').read_text())
    require(set(manifest)=={p.name for p in folder.iterdir() if p.is_file() and p.name!='ARTIFACT-MANIFEST.json'},'Payload set changed')
    for name,sha in manifest.items():
        require(Path(name).name==name and digest((folder/name).read_bytes())==sha,'Formal asset changed: '+name)
    actual=inspect_apk(folder/APK,VERSION,info['versionCode'])
    require(actual['apkSha256']==info['apkSha256'] and actual['apkBytes']==info['apkBytes'],'Formal APK differs')
    return info

def publish():
    c,api=load();p=c['publication'];a=c['approval'];protected_history(api)
    pr=api.request(api.base+'/pulls/8')
    require(pr['merged'] is True and pr['base']['ref']=='feature/p0-8-0-gpx-route-follow' and pr['merge_commit_sha']==p['mergeCommit'],'Normal PR8 merge into original base is required')
    compare=api.request(api.base+'/compare/'+a['source']+'...'+p['mergeCommit'])
    require(compare['status'] in ('ahead','identical') and compare['merge_base_commit']['sha']==a['source'],'Merged base does not contain exact APK source')
    require(git('rev-parse',p['mergeCommit']+':src/main')==a['mainTree'],'Merged product tree differs from tested APK source')
    for path in ('version.properties','release-ledger.json'):
        require(git('rev-parse',p['mergeCommit']+':'+path)==git('rev-parse',a['source']+':'+path),'Merged version identity differs: '+path)
    unpack(api,p['formalArtifact'],p['buildWorkflowCommit'],p['buildRunId'],Path('dist'))
    info=validate_payload(Path('dist'),p)
    require(not api.request(api.base+'/git/ref/tags/'+TAG,optional=True) and not api.release(TAG),'Tag/Release exists; never replace or move it')
    require(info['apkSha256']==p['apkSha256'],'Publication selected different APK bytes')
    annotation={'versionName':VERSION,'versionCode':info['versionCode'],'commit':info['commit'],'apkSha256':info['apkSha256'],'certificateSha256':CERT,'buildRunId':info['buildRunId'],'mergeCommit':p['mergeCommit']}
    obj=api.request(api.base+'/git/tags','POST',{'tag':TAG,'message':'Runner Gardenia independent P081 test release\n\nRunner-Gardenia-Plan: '+json.dumps(annotation,sort_keys=True)+'\nRunner-Gardenia-APK-SHA256: '+info['apkSha256'],'object':info['commit'],'type':'commit','tagger':{'name':'Runner Gardenia release','email':'runner-gardenia-release@users.noreply.github.com','date':datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ')}})
    ref=api.request(api.base+'/git/refs','POST',{'ref':'refs/tags/'+TAG,'sha':obj['sha']})
    require(ref['object']['sha']==obj['sha'],'Tag creation identity differs')
    notes=Path('dist/RELEASE_NOTES.md').read_text()+f'\nPR: {pr["html_url"]}\nNormal merge commit: `{p["mergeCommit"]}`\n'
    release=api.request(api.base+'/releases','POST',{'tag_name':TAG,'target_commitish':info['commit'],'name':'[TEST][P0.8.1] '+VERSION,'body':notes,'draft':True,'prerelease':True,'make_latest':'false'})
    for file in sorted(Path('dist').iterdir()):
        require(file.is_file() and file.name==Path(file.name).name,'Unexpected release directory')
        url=release['upload_url'].split('{')[0]+'?name='+urllib.parse.quote(file.name)
        raw=file.read_bytes();asset=api.request(url,'POST',raw)
        require(asset['size']==len(raw) and asset['digest']=='sha256:'+digest(raw),'Uploaded asset size/hash differs')
        require(digest(api.request(asset['url'],binary=True))==digest(raw),'Downloaded Draft asset differs')
    release=api.request(api.base+'/releases/'+str(release['id']),'PATCH',{'draft':False,'prerelease':True,'make_latest':'false'})
    require(not release['draft'] and release['prerelease'],'Pre-release publication failed')
    assets=api.assets(release);asset=next(v for v in assets if v['name']==APK)
    receipt={'passed':True,'source':info['commit'],'apkSha256':info['apkSha256'],'tag':TAG,'tagObject':obj['sha'],'tagCommit':obj['object']['sha'],'mergeCommit':p['mergeCommit'],'releaseId':release['id'],'release':release['html_url'],'publicDownloadUrl':asset['browser_download_url'],'draft':False,'prerelease':True,'makeLatest':False,'assets':[{k:r[k] for k in ('name','id','size','digest')} for r in assets]}
    Path('dist/publication.json').write_text(json.dumps(receipt,indent=2)+'\n');protected_history(api)

def public():
    info=json.loads(Path('receipt/build-info.json').read_text());receipt=json.loads(Path('receipt/publication.json').read_text())
    require(info['commit']==receipt['source'] and info['apkSha256']==receipt['apkSha256'] and receipt['tag']==TAG and info['certificateSha256']==CERT,'Public expected identity differs')
    expected=f'https://github.com/{REPO}/releases/download/{TAG}/{APK}';require(receipt['publicDownloadUrl']==expected,'Unexpected public download origin')
    # No GH_TOKEN, no Authorization, fresh runner and independently downloaded bytes.
    with urllib.request.urlopen(urllib.request.Request(expected,headers={'User-Agent':'Runner-Gardenia-independent-public-verification'}),timeout=120) as response:
        require(response.status==200,'Anonymous HTTP download failed');raw=response.read()
    require(len(raw)==info['apkBytes'] and digest(raw)==info['apkSha256'],'Anonymous public APK bytes differ from signed build')
    out=Path('public-verification');out.mkdir();apk=out/APK;apk.write_bytes(raw)
    actual=inspect_apk(apk,VERSION,info['versionCode'])
    with urllib.request.urlopen(urllib.request.Request(f'https://api.github.com/repos/{REPO}/releases/tags/{TAG}',headers={'User-Agent':'Runner-Gardenia-public-status'})) as response:release=json.load(response)
    require(release['id']==receipt['releaseId'] and release['draft'] is False and release['prerelease'] is True,'Public Release is not expected Pre-release')
    # Latest may be absent when the repository contains only Pre-releases.
    try:
        with urllib.request.urlopen(urllib.request.Request(f'https://api.github.com/repos/{REPO}/releases/latest',headers={'User-Agent':'Runner-Gardenia-public-status'})) as response:latest=json.load(response)
        require(latest['tag_name']!=TAG,'Test Pre-release must not be Latest')
    except urllib.error.HTTPError as e:
        require(e.code==404,'Cannot verify Latest status')
    actual.update(passed=True,source=info['commit'],independentRunner=True,authenticatedDownload=False,httpStatus=200,
                  signingKeyUsed=False,release=receipt['release'],prerelease=True,latest=False,runId=os.environ['GITHUB_RUN_ID'])
    (out/'receipt.json').write_text(json.dumps(actual,indent=2)+'\n');apk.unlink()

if __name__=='__main__':
    import sys
    {'publish':publish,'public':public}[sys.argv[1]]()
