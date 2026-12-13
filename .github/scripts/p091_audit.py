"""Read-only all-ref/version/history/build/release audit before the P091 reservation."""
import datetime,hashlib,json,re,subprocess
from pathlib import Path
from publish_release import GitHub
from p09_version import git
VERSION="v0.1.0-p0.9.1"
TAG="test-p0-"+VERSION
def main():
    api=GitHub();subprocess.run(['git','fetch','--filter=blob:none','origin','+refs/heads/*:refs/remotes/origin/*','--tags'],check=True)
    remote={ref:sha for sha,ref in (line.split('\t') for line in git('ls-remote','--heads','--tags','origin').splitlines())}
    if 'refs/tags/'+TAG in remote:raise ValueError('P091 Tag already exists; stop and re-audit')
    evidence=[];seen=set()
    def read(ref,path):
        r=subprocess.run(['git','show',ref+':'+path],text=True,capture_output=True)
        if r.returncode:return
        oid=git('rev-parse',ref+':'+path)
        if (oid,path) in seen:return
        seen.add((oid,path));text=r.stdout
        codes=[int(x) for x in re.findall(r'(?:VERSION_CODE\s*=\s*|"(?:versionCode|codeHighWater)"\s*:\s*)(\d+)',text)]
        if not codes:raise ValueError('Version evidence cannot be interpreted: '+ref+':'+path)
        evidence.append({'ref':ref,'path':path,'blob':oid,'codes':codes,'content':text})
    source_trees=set()
    def scan_source(sha):
        available=subprocess.run(['git','cat-file','-e',sha],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL).returncode==0
        if not available:subprocess.run(['git','fetch','--filter=blob:none','--no-tags','--depth=1','origin',sha],check=True)
        commit=git('rev-parse',sha+'^{commit}')
        if commit in source_trees:return
        for path in git('ls-tree','-r','--name-only',commit).splitlines():
            if path.endswith(('version.properties','release-ledger.json')):read(commit,path)
        source_trees.add(commit)
    for ref,sha in remote.items():
        if not ref.endswith('^{}'):scan_source(sha)
    history=git('log','--all','--format=%H','--','version.properties','release-ledger.json').splitlines()
    for commit in history:
        read(commit,'version.properties');read(commit,'release-ledger.json')
    releases=[];build_info=[]
    for page in range(1,100):
        batch=api.request(api.base+f'/releases?per_page=100&page={page}')
        for r in batch:
            assets=api.assets(r);releases.append({'id':r['id'],'tag':r['tag_name'],'draft':r['draft'],'prerelease':r['prerelease'],'updatedAt':r['updated_at'],'assets':[{k:a.get(k) for k in ('id','name','size','digest','browser_download_url','updated_at')} for a in assets]})
            if r['tag_name']=='test-data-mapsforge-5412067262da':
                from p08_map_fixture import validate_release
                validate_release(r,assets);continue
            files=[a for a in assets if a['name']=='build-info.json']
            if len(files)!=1:raise ValueError('Release lacks unique actual build identity: '+r['tag_name'])
            raw=api.request(files[0]['url'],binary=True)
            if 'sha256:'+hashlib.sha256(raw).hexdigest()!=files[0]['digest']:raise ValueError('Release build-info digest differs')
            value=json.loads(raw);build_info.append({'releaseId':r['id'],'tag':r['tag_name'],'buildInfo':value})
        if len(batch)<100:break
    runs=[]
    for page in range(1,100):
        batch=api.request(api.base+f'/actions/runs?per_page=100&page={page}')['workflow_runs']
        runs.extend({k:r.get(k) for k in ('id','name','head_sha','head_branch','event','path','status','conclusion','created_at','updated_at','display_title')} for r in batch)
        if len(batch)<100:break
    artifacts=[]
    for page in range(1,100):
        batch=api.request(api.base+f'/actions/artifacts?per_page=100&page={page}')['artifacts']
        artifacts.extend({k:a.get(k) for k in ('id','name','size_in_bytes','digest','expired','created_at','workflow_run')} for a in batch)
        if len(batch)<100:break
    build_sources={r['head_sha'] for r in runs if r.get('head_sha')}|{(a.get('workflow_run') or {}).get('head_sha') for a in artifacts if (a.get('workflow_run') or {}).get('head_sha')}
    for sha in sorted(build_sources):scan_source(sha)
    maximum=max([c for row in evidence for c in row['codes']]+[r['buildInfo']['versionCode'] for r in build_info]);candidate=maximum+1
    if any(r['buildInfo']['versionName']==VERSION for r in build_info):raise ValueError('P091 already published')
    if any(VERSION in row['content'] for row in evidence):raise ValueError('P091 already reserved; do not allocate it twice')
    result={'observedAt':datetime.datetime.now(datetime.timezone.utc).isoformat(),'maximumObservedCode':maximum,'candidate':candidate,'candidateInUse':False,'tagExists':False,'remoteRefs':remote,'versionFilesAndHistoricalAllocations':evidence,'historicalVersionCommits':history,'releases':releases,'releaseBuildIdentities':build_info,'workflowRuns':runs,'actionsArtifacts':artifacts,'retainedBuildSourceCommitsAudited':sorted(build_sources),'allAuditedSourceTrees':sorted(source_trees),'historicalPlanBasis':'Persisted allocation ledgers, all historical version-file revisions, annotated/published version identities and all currently retained build metadata; expired artifacts are not claimed as downloaded evidence.'}
    destination=Path('docs/p0-9-1/evidence/version-audit.json');destination.parent.mkdir(parents=True,exist_ok=True);destination.write_text(json.dumps(result,indent=2)+'\n')
    print(json.dumps({'maximumObservedCode':maximum,'candidate':candidate,'refs':len(remote),'releaseBuildIdentities':len(build_info),'workflowRuns':len(runs),'artifactMetadata':len(artifacts)},indent=2))
if __name__=='__main__':main()
