"""Record artifact identities without signing, Tag creation, publication or acceptance fabrication."""
import hashlib,json,os,shutil
from pathlib import Path
out=Path('output/p092');out.mkdir(parents=True,exist_ok=True)
rows=[]
for pattern,kind in [('build/outputs/apk/diagnostic/diagnosticBuild/*.apk','diagnostic-debug-certificate'),('build/outputs/apk/reproducible/release/*unsigned.apk','candidate-unsigned')]:
 for p in Path('.').glob(pattern):
  target=out/('RunnerGardenia-P092-'+kind+'.apk');shutil.copyfile(p,target);rows.append({'file':target.name,'bytes':target.stat().st_size,'sha256':hashlib.sha256(target.read_bytes()).hexdigest(),'kind':kind})
manifest={'sourceCommit':os.environ.get('GITHUB_SHA'),'runId':os.environ.get('GITHUB_RUN_ID'),'version':'v0.1.0-p0.9.2','artifacts':rows,'fixedSigningApproval':False,'productionInstallUpgrade':'BLOCKED_REQUIRES_FIXED_KEY_SIGNING','overallAcceptance':'NOT_ALL_GATES_PASSED','realGnss':'NEEDS_DEVICE_VALIDATION'}
(out/'build-manifest.json').write_text(json.dumps(manifest,indent=2)+'\n');(out/'SHA256SUMS.txt').write_text(''.join(r['sha256']+'  '+r['file']+'\n' for r in rows))
