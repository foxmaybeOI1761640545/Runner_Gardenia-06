"""Select retained immutable evidence from this exact run/source, including failed-job retries."""
import os
from publish_release import GitHub
def main():
    prefix=os.environ['P09_ARTIFACT_PREFIX'];source=os.environ['GITHUB_SHA'];run=int(os.environ['GITHUB_RUN_ID']);api=GitHub();rows=[]
    if not prefix.startswith(('P091-checks-','P091-signed-reports-','P091-publication-','P091-independent-public-verification-')):raise ValueError('Unsupported artifact family')
    for page in range(1,100):
        batch=api.request(api.base+f'/actions/runs/{run}/artifacts?per_page=100&page={page}')['artifacts']
        rows.extend(r for r in batch if r['name'].startswith(prefix) and not r['expired'] and r.get('digest','').startswith('sha256:') and r['workflow_run']['head_sha']==source)
        if len(batch)<100:break
    if not rows:raise ValueError('No exact-source retained artifact')
    row=max(rows,key=lambda r:int(r['name'].rsplit('-',1)[-1]))
    with open(os.environ['GITHUB_OUTPUT'],'a') as output:output.write('name='+row['name']+'\n')
    print('Selected immutable artifact',row['id'],row['name'],row['digest'])
if __name__=='__main__':main()
