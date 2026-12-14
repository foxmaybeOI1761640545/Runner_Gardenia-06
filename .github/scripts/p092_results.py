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
 for name,root in [('jvm','build/test-results/testReproducibleDebugUnitTest'),('android','build/outputs/androidTest-results')]:
  if not Path(root).exists():continue
  result,cases=counts(root);groups[name]=result;failed|=result['executed']==0 or result['failures']>0 or result['errors']>0
  if name=='android':
   required={'plannerCentersOnLastKnownLocation','useMyLocationSetsStartPoint','locationPermissionRequestedOnlyOnUserAction','locationPermissionDeniedKeepsManualPlanning','approximateLocationShowsAccuracyWarning','staleLocationIsNotPresentedAsFresh','locationTimeoutCanBeCancelled','locationDoesNotStartWorkout','locationStartSurvivesConfigurationChange','newLocationDoesNotOverwriteManualStart'}
   ran={n for (c,n),v in cases.items() if c.endswith('P092LocationTest') and v.find('skipped') is None};missing=required-ran
   groups['missingLocationTests']=sorted(missing);failed|=bool(missing)
 if not groups:failed=True
 out=Path('build/reports/p092');out.mkdir(parents=True,exist_ok=True)
 (out/'test-summary.json').write_text(json.dumps({'sourceCommit':os.environ.get('GITHUB_SHA'),'runId':os.environ.get('GITHUB_RUN_ID'),'groups':groups,'physicalGnss':'NEEDS_DEVICE_VALIDATION','fixedKeySigning':'BLOCKED_NO_P092_APPROVAL','passed':not failed},indent=2)+'\n')
 print(json.dumps(groups,indent=2))
 if failed:sys.exit(1)
if __name__=='__main__':main()
