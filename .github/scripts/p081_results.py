"""Record counts, never turn a missing report or a failing native suite into a pass."""
from pathlib import Path
import json,os,xml.etree.ElementTree as ET
result={'source':os.environ.get('GITHUB_SHA'),'runId':os.environ.get('GITHUB_RUN_ID'),'attempt':os.environ.get('GITHUB_RUN_ATTEMPT'),'visualReview':'PENDING_ACTUAL_PIXEL_REVIEW'}
for name,folder in [('unit','build/test-results/testReproducibleDebugUnitTest'),('android','build/outputs/androidTest-results')]:
    cases=[]
    for path in Path(folder).rglob('TEST-*.xml'):cases.extend(ET.parse(path).getroot().iter('testcase'))
    counts={'tests':len(cases),'failures':sum(c.find('failure') is not None for c in cases),'errors':sum(c.find('error') is not None for c in cases),'skipped':sum(c.find('skipped') is not None for c in cases)}
    counts['passed']=counts['tests']-counts['failures']-counts['errors']-counts['skipped'];result[name]=counts
out=Path('build/reports/p081');out.mkdir(parents=True,exist_ok=True);(out/'results.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps(result,indent=2))
if any(result[n]['tests']==0 or result[n]['failures'] or result[n]['errors'] for n in ('unit','android')):raise SystemExit('Missing/failed JUnit reports')
