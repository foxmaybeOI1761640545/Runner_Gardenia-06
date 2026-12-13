"""Recover original failed-run reports through the authorized repository evidence ref."""
import json,os,subprocess,zipfile,io,hashlib,base64
from pathlib import Path
from publish_release import GitHub
from p091_export_evidence import REF
from p091_version import BRANCH,REPO
ROWS=[(49091493218,'5486a2e4e61323c8bf52411c0e81193e248752aa',16667290044,'9dfe1749ac8584a8394e92353027ad4806cd182921a4c14ce1665be2ab09583c'),(49091819693,'5594d6e8a59d8f5597ac0c18cd498d7869bf744c',16667107448,'fbcf2cccd1c2591d55754cc8c9a7f0fa66d83bbe336d8a73a831e044eb2b6204')]
def main():
    assert os.environ['GITHUB_REPOSITORY']==REPO and os.environ['GITHUB_REF']=='refs/heads/'+BRANCH
    api=GitHub()
    for run,source,identity,digest in ROWS:
        r=api.request(api.base+'/actions/runs/'+str(run));assert r['head_sha']==source and r['head_branch']==BRANCH and r['conclusion']=='failure'
        artifact=api.request(api.base+'/actions/artifacts/'+str(identity));assert artifact['digest']=='sha256:'+digest and artifact['workflow_run']['head_sha']==source and artifact['workflow_run']['id']==run
        old=api.request(api.base+'/contents/runs/'+str(run)+'-1/receipt.json?ref='+REF,optional=True)
        if old:
            proof=json.loads(base64.b64decode(old['content']));assert proof['source']==source and proof['originalArtifact']['id']==identity;print('Previously preserved immutable failure',run);continue
        raw=api.request(artifact['archive_download_url'],binary=True);assert hashlib.sha256(raw).hexdigest()==digest
        folder=Path('work/p091-recovery')/str(run);folder.mkdir(parents=True)
        with zipfile.ZipFile(io.BytesIO(raw)) as z:
            assert z.testzip() is None and all(not Path(n).is_absolute() and '..' not in Path(n).parts for n in z.namelist());z.extractall(folder/'gate')
        env={**os.environ,'GITHUB_SHA':source,'GITHUB_RUN_ID':str(run),'GITHUB_RUN_ATTEMPT':'1','P091_EXPORT_WORKFLOW_SOURCE':os.environ['GITHUB_SHA'],'P091_ORIGINAL_ARTIFACT':json.dumps({'id':identity,'sha256':digest})}
        subprocess.run(['python3',str(Path('.github/scripts/p091_export_evidence.py').resolve())],cwd=folder,env=env,check=True)
if __name__=='__main__':main()
