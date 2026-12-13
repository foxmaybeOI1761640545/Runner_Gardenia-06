"""Append final documents only after immutable source/APK/public verification; never replace assets."""
import json,os,urllib.parse,urllib.request
from pathlib import Path
from publish_release import GitHub
from p09_version import VERSION,TAG,APK,REPO,BRANCH,CERT,check,git
from p09_release import require,digest,accepted_run,unpack,allowed

def main():
    require(os.environ.get('GITHUB_REPOSITORY')==REPO and os.environ.get('GITHUB_REF')=='refs/heads/'+BRANCH and os.environ.get('GITHUB_EVENT_NAME')=='push','Only P09 delivery branch pushes are allowed')
    require(git('rev-parse','HEAD')==os.environ['GITHUB_SHA'],'Delivery event checkout differs')
    a=json.loads(Path('.github/p09/delivery-approval.json').read_text());require(a.get('approved') is True and a['versionName']==VERSION and a['versionCode']==check(),'Final delivery not approved')
    allowed(a['publicationWorkflowCommit'],os.environ['GITHUB_SHA'],'.github/p09/delivery-approval.json')
    for path in ('src','version.properties','release-ledger.json','build.gradle','proguard-p0.pro'):
        require(git('rev-parse',a['source']+':'+path)==git('rev-parse','HEAD:'+path),'Delivery changed tested product or identity')
    api=GitHub();accepted_run(api,a['publicRunId'],a['publicationWorkflowCommit'],'.github/workflows/p09-release.yml','independent-public-verification')
    unpack(api,a['publicArtifact'],a['publicationWorkflowCommit'],a['publicRunId'],Path('verified-public'))
    proof=json.loads(Path('verified-public/receipt.json').read_text())
    require(proof['passed'] is True and proof['source']==a['source'] and proof['apkSha256']==a['apkSha256'] and proof['certificateSha256']==CERT and proof['authenticatedDownload'] is False and proof['p081Unchanged'] is True and proof['automaticTagSourceAvailable'] is True,'Independent public verification differs')
    release=api.release(TAG);require(release['id']==a['releaseId'] and release['draft'] is False and release['prerelease'] is True,'Final Pre-release identity/type differs')
    latest=api.request(api.base+'/releases/latest');require(latest['id']==479485326 and latest['tag_name']=='test-p0-v0.1.0-p0.8.1','P081 must remain Latest Stable')
    tag=api.request(api.base+'/git/ref/tags/'+TAG);annotation=api.request(tag['object']['url']);require(annotation['object']['sha']==a['source'],'Tag no longer identifies actual APK source')
    pr=api.request(api.base+'/pulls/'+str(a['prNumber']));require(pr['merged'] is True and pr['merge_commit_sha']==a['mergeCommit'] and pr['base']['ref']=='feature/p0-8-0-gpx-route-follow','Normal reviewed PR merge missing')
    report=Path('docs/p0-9/30-final-delivery.md');doc_commit=git('log','-1','--format=%H','--',str(report))
    require(doc_commit==a['documentCommit'] and git('rev-parse',doc_commit+':'+str(report))==a['reportBlob'],'Committed final document identity differs')
    out=Path('delivery');out.mkdir()
    (out/'30-final-delivery.md').write_bytes(report.read_bytes());(out/'public-verification.json').write_text(json.dumps(proof,indent=2)+'\n')
    identity={'sourceCommit':a['source'],'testCommit':a['source'],'apkBuildCommit':a['source'],'tagCommit':a['source'],'mergeCommit':a['mergeCommit'],'finalDocumentCommit':doc_commit,'finalReportBlob':a['reportBlob'],'deliveryWorkflowCommit':os.environ['GITHUB_SHA'],'apkSha256':a['apkSha256'],'certificateSha256':CERT,'pr':pr['html_url'],'release':release['html_url'],'publicVerificationRunId':a['publicRunId'],'physicalDevices':'NEEDS_DEVICE_VALIDATION'}
    (out/'final-delivery-identity.json').write_text(json.dumps(identity,indent=2)+'\n')
    assets={r['name']:r for r in api.assets(release)};pending={p.name:digest(p.read_bytes()) for p in out.iterdir()}
    fields=('id','name','size','digest','browser_download_url','updated_at')
    old={r['name']:r for r in a['frozenAssets']}
    require(set(old)<=set(assets) and all({k:assets[n].get(k) for k in fields}==r for n,r in old.items()),'An original P09 asset changed after public verification')
    require(set(assets)<=set(old)|set(pending)|{'DELIVERY-MANIFEST.json'},'Unexpected extra Release asset; re-audit before appending')
    require(assets[APK]['digest']=='sha256:'+a['apkSha256'],'Formal APK asset identity changed')
    def upload(file):
        raw=file.read_bytes();expected='sha256:'+digest(raw)
        if file.name in assets:
            require(assets[file.name]['size']==len(raw) and assets[file.name]['digest']==expected,'Existing final document differs; never overwrite')
            return assets[file.name]
        url=release['upload_url'].split('{')[0]+'?name='+urllib.parse.quote(file.name)
        row=api.request(url,'POST',raw);require(row['size']==len(raw) and row['digest']==expected,'New delivery document upload differs');assets[file.name]=row
        with urllib.request.urlopen(urllib.request.Request(row['browser_download_url'],headers={'User-Agent':'Runner-Gardenia-public-delivery'}),timeout=120) as response:observed=response.read();require(response.status==200,'Public final document unavailable')
        require(digest(observed)==digest(raw),'Anonymous final document differs');return row
    for file in sorted(out.iterdir()):upload(file)
    manifest={'identity':identity,'assets':{name:{'bytes':row['size'],'sha256':row['digest'].removeprefix('sha256:'),'url':row['browser_download_url']} for name,row in assets.items() if name!='DELIVERY-MANIFEST.json'}}
    (out/'DELIVERY-MANIFEST.json').write_text(json.dumps(manifest,indent=2)+'\n');upload(out/'DELIVERY-MANIFEST.json')
    baseline=json.loads(Path('docs/p0-9/evidence/p081-release-api.json').read_text());current=api.request(api.base+'/releases/479485326')
    require(all(baseline[k]==current[k] for k in ('id','name','tag_name','target_commitish','updated_at','draft','prerelease')),'P081 Release changed during delivery')
    require(sorted([{k:r.get(k) for k in fields} for r in api.assets(current)],key=lambda r:r['id'])==sorted([{k:r.get(k) for k in fields} for r in baseline['assets']],key=lambda r:r['id']),'P081 assets changed during delivery')
    (out/'receipt.json').write_text(json.dumps({'passed':True,**identity,'releaseId':release['id'],'assets':manifest['assets'],'p081Unchanged':True},indent=2)+'\n')
    print(json.dumps({'passed':True,'finalDocumentCommit':doc_commit,'release':release['html_url'],'assets':len(assets)},indent=2))
if __name__=='__main__':main()
