"""Actual JUnit XML only, reject zero execution; distinguish unavailable gates."""
import json,os,sys,xml.etree.ElementTree as E
from pathlib import Path

def counts(root):
 cases={}
 for path in Path(root).rglob('TEST-*.xml'):
  for c in E.parse(path).getroot().iter('testcase'):
   key=(c.get('classname'),c.get('name'))
   if key in cases:raise ValueError('Duplicate testcase: '+str(key))
   cases[key]=c
 n=len(cases);f=sum(c.find('failure') is not None for c in cases.values());e=sum(c.find('error') is not None for c in cases.values());s=sum(c.find('skipped') is not None for c in cases.values())
 return {'tests':n,'executed':n-s,'passed':n-s-f-e,'failures':f,'errors':e,'skipped':s},cases

def main():
 groups={};failed=False
 for name,root in [('jvm','build/test-results/testReproducibleDebugUnitTest'),('android','build/outputs/androidTest-results'),('python','build/reports/p092/python')]:
  if not Path(root).exists():continue
  result,cases=counts(root);groups[name]=result;failed|=result['executed']==0 or result['failures']>0 or result['errors']>0
  if name=='android':
   required={'plannerCentersOnLastKnownLocation','useMyLocationSetsStartPoint','locationPermissionRequestedOnlyOnUserAction','locationPermissionDeniedKeepsManualPlanning','approximateLocationShowsAccuracyWarning','staleLocationIsNotPresentedAsFresh','locationTimeoutCanBeCancelled','locationDoesNotStartWorkout','locationStartSurvivesConfigurationChange','newLocationDoesNotOverwriteManualStart'}
   ran={n for (c,n),v in cases.items() if c.endswith('P092LocationTest') and v.find('skipped') is None};missing=required-ran
   groups['missingLocationTests']=sorted(missing);failed|=bool(missing)
 if not {'jvm','android','python'}<=set(groups):failed=True
 for name,minimum in [('jvm',402),('android',631),('python',278)]:
  if groups.get(name,{}).get('tests',0)<minimum:failed=True
 if 'android' in groups:
  _,native_cases=counts('build/outputs/androidTest-results')
  skips={key for key,case in native_cases.items() if case.find('skipped') is not None}
  if skips!={('de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest','recording_stopGPS_noop')}:failed=True
 lint={}
 for path in Path('build/reports').glob('lint-results-*.xml'):
  severities={}
  for issue in E.parse(path).getroot().findall('issue'):severities[issue.get('severity')]=severities.get(issue.get('severity'),0)+1
  lint[path.name]=severities;failed|=severities.get('Error',0)>0 or severities.get('Fatal',0)>0
 if not lint:failed=True
 groups['lint']=lint
 out=Path('build/reports/p092');out.mkdir(parents=True,exist_ok=True)
 (out/'test-summary.json').write_text(json.dumps({'sourceCommit':os.environ.get('GITHUB_SHA'),'runId':os.environ.get('GITHUB_RUN_ID'),'groups':groups,'physicalGnss':'NEEDS_DEVICE_VALIDATION','fixedKeySigning':'BLOCKED_NO_P092_APPROVAL','passed':not failed},indent=2)+'\n')
 print(json.dumps(groups,indent=2))
 if failed:sys.exit(1)
if __name__=='__main__':main()
