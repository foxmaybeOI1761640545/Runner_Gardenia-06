"""Validate XML from the exact run including all P092 cases and all additional P093 cases."""
from pathlib import Path
import importlib.util, json, os, sys
spec=importlib.util.spec_from_file_location('p092','.github/scripts/p092_results.py')
base=importlib.util.module_from_spec(spec)
spec.loader.exec_module(base)
root=Path('receipts')
old=Path('docs/p0-9-2/evidence/final/junit')
summary={'sourceCommit':os.environ['GITHUB_SHA'],'runId':os.environ['GITHUB_RUN_ID']}
issues=[]
for name,paths in [('android',[root/f'Gate-native-{x}' for x in range(9)]),
                   ('jvm',[root/'Gate-build/test-results']),('python',[root/'Gate-build/reports/p092/python']),
                   ('restart',[root/'Gate-native-restart'])]:
    cases={}
    for source in paths:
        count, more=base.counts(source)
        if not count['executed'] or set(more)&set(cases):issues.append(str(source))
        cases.update(more)
    failed=[str(key) for key,c in cases.items() if c.find('failure') is not None]
    errors=[str(key) for key,c in cases.items() if c.find('error') is not None]
    skipped=[key for key,c in cases.items() if c.find('skipped') is not None]
    allowed=[('de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest','recording_stopGPS_noop')] if name=='android' else []
    missing=set(base.counts(old/name)[1])-set(cases) if name!='restart' else set()
    if failed or errors or skipped!=allowed or missing: issues.append(name)
    if len(cases)<dict(android=647,jvm=420,python=278,restart=5)[name]:issues.append('count '+name)
    summary[name]=dict(tests=len(cases),executed=len(cases)-len(skipped),skipped=skipped,
                       failures=failed,errors=errors,missing=sorted(missing))
receipts=list((root/'Gate-native-restart').rglob('process-restart.json'))
if len(receipts)!=1:issues.append('POI restart receipt')
else:
    row=json.loads(receipts[0].read_text())
    if (row['firstPid']==row['secondPid'] or row['source']!=os.environ['GITHUB_SHA']
            or not row['cachedIndexVerified'] or not row['identicalOrderedSearchVerified']):issues.append('POI restart')
lint={}
for path in root.rglob('lint-results-*.xml'):
    counts={}
    for item in base.E.parse(path).getroot().findall('issue'):
        severity=item.get('severity')
        counts[severity]=counts.get(severity,0)+1
    lint[path.name]=counts
    if counts.get('Error') or counts.get('Fatal'):issues.append(path.name)
if len(lint)<2:issues.append('missing lint')
summary.update(lint=lint,issues=issues)
(root/'summary.json').write_text(json.dumps(summary,indent=2)+'\n')
print(json.dumps(summary,indent=2))
sys.exit(bool(issues))
