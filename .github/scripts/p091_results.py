"""Require actual new entry/Locale/E2E executions; retain original XML counts and pixels."""
import hashlib,json,os,xml.etree.ElementTree as E
from pathlib import Path
from p09_results import junit
NAMES={'routeLibraryShowsCreateAndImportActions','createRouteButtonLaunchesPlanner','importGpxButtonStillLaunchesImporter','createRouteButtonPreventsDuplicateLaunch','createPlanSaveReturnAndReopenFromLibrary','chineseAndEnglishPlannerResourcesAndDialogs','eightThemeLibraryActionsAndLargeChineseSmallScreens'}
def check():
    cases={c.get('name'):c for p in Path('build/outputs/androidTest-results').rglob('TEST-*.xml') for c in E.parse(p).getroot().iter('testcase') if c.get('classname')=='de.dennisguse.opentracks.p0.routes.planner.P09PlannerUiTest'}
    assert NAMES<=cases.keys(),'New P091 tests missing'
    for name in NAMES:assert not any(cases[name].find(tag) is not None for tag in ('failure','error','skipped')),name
    roots=Path('build/outputs/managed_device_android_test_additional_output');photos={p.name:{'file':str(p),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in roots.rglob('p091-*.png')}
    expected={f'p091-{theme}-{mode}-library-{state}.png' for theme in ('precision','quiet','explorer','neon') for mode in ('light','dark') for state in ('empty','saved')}
    assert expected<=photos.keys(),'New library theme pixels missing'
    assert {f'p091-zh-large-{size}-{screen}.png' for size in ('960x1920','1080x1920','1920x960') for screen in ('library','stops','preview','library-saved','saved-detail','detail-actions')}<=photos.keys(),'Small-screen selection/preview/save/detail evidence missing'
    assert {'p091-zh-CN-save-dialog.png','p091-en-save-dialog.png'}<=photos.keys(),'Locale native dialogs missing'
    receipts=list(roots.rglob('p091-entry-e2e.json'));assert len(receipts)==1
    receipt=json.loads(receipts[0].read_text());assert receipt['source']==os.environ['GITHUB_SHA'] and receipt['mapSha256']=='5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e'
    assert receipt['roadPoints']>20 and receipt['roadMeters']>1000 and receipt['savedAndReopened'] and receipt['staticMapOpened'] and receipt['selectedForExistingFollow']
    from p091_upgrade import coordinate_fixture
    coordinate_fixture(receipt,os.environ['GITHUB_SHA'])
    result={'source':os.environ['GITHUB_SHA'],'runId':os.environ.get('GITHUB_RUN_ID'),'counts':junit('build/outputs/androidTest-results')[0],'newTests':sorted(NAMES),'entryE2E':receipt,'screenshots':photos,'visualReview':'PENDING_ACTUAL_PIXEL_REVIEW','signing':'BLOCKED_PENDING_INDEPENDENT_APPROVAL','upgrade':'NOT_RUN_REQUIRES_APPROVED_FIXED_KEY_APK','device':'NEEDS_DEVICE_VALIDATION'}
    out=Path('build/reports/p091');out.mkdir(parents=True,exist_ok=True);(out/'results.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps({k:v for k,v in result.items() if k!='screenshots'},indent=2))
if __name__=='__main__':check()
