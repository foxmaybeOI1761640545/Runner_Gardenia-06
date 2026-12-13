"""Exact-source, nonzero JUnit and original-skip admission. Do not count focused results twice."""
import json,os,hashlib,xml.etree.ElementTree as E
from pathlib import Path
SKIP=('de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest','recording_stopGPS_noop')
def validate_frame_integrity(row):
    samples=row.get('sampledMapBackgroundPixels');empty=row.get('emptyMapBackgroundPixels');stable=row.get('consecutiveReadyFrames')
    if type(samples) is not int or samples<=0 or type(empty) is not int or not 0<=empty<=samples or empty*100>samples or row.get('maxEmptyMapBackgroundRatio')!=.01 or type(stable) is not int or stable<2:
        raise ValueError('Partial or unstable native map framebuffer')
def junit(root):
    paths=list(Path(root).rglob('TEST-*.xml'));cases={};skips=[]
    for p in paths:
        for c in E.parse(p).getroot().iter('testcase'):
            key=(c.get('classname'),c.get('name'))
            if key in cases:raise ValueError('Duplicate test case '+str(key))
            cases[key]=c
            if c.find('skipped') is not None:skips.append(key)
    n=len(cases);f=sum(c.find('failure') is not None for c in cases.values());e=sum(c.find('error') is not None for c in cases.values());s=len(skips)
    return {'tests':n,'executed':n-s,'passed':n-f-e-s,'failures':f,'errors':e,'skipped':s},skips
def collect():
    unit,us=junit('build/test-results/testReproducibleDebugUnitTest');native,ns=junit('build/outputs/androidTest-results')
    helpers=json.loads(Path('build/reports/p081/helpers.json').read_text())
    lint=E.parse('build/reports/lint-results-reproducibleDebug.xml').getroot();severities={}
    for issue in lint.findall('issue'):severities[issue.get('severity')]=severities.get(issue.get('severity'),0)+1
    screenshots={}
    for p in Path('build/outputs/managed_device_android_test_additional_output').rglob('p09-*.png'):
        if p.name in screenshots:raise ValueError('Duplicate P09 screenshot '+p.name)
        if not p.read_bytes().startswith(b'\x89PNG\r\n\x1a\n'):raise ValueError('Invalid native PNG')
        screenshots[p.name]={'file':str(p),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()}
    expected={f'p09-{family}-{mode}-{screen}.png' for family in ('precision','quiet','explorer','neon') for mode in ('light','dark') for screen in ('selection','waypoints','preview','saved-detail')}
    frames={}
    for p in Path('build/outputs/managed_device_android_test_additional_output').rglob('p09-*-rendered.json'):
        row=json.loads(p.read_text());name=row['screenshot']
        if name in frames:raise ValueError('Duplicate rendered-frame proof')
        frames[name]=row
    real=json.loads(Path('build/reports/p09/real-map-jvm.json').read_text())
    native_receipts=list(Path('build/outputs/managed_device_android_test_additional_output').rglob('p09-real-road-native.json'))
    if len(native_receipts)!=1:raise ValueError('Missing/ambiguous actual Android road receipt')
    real_native=json.loads(native_receipts[0].read_text())
    poi_receipts=list(Path('build/outputs/managed_device_android_test_additional_output').rglob('p09-poi-native.json'))
    if len(poi_receipts)!=1:raise ValueError('Missing/ambiguous actual complete POI index receipt')
    poi_native=json.loads(poi_receipts[0].read_text())
    source=os.environ['GITHUB_SHA'];result={'source':source,'runId':os.environ.get('GITHUB_RUN_ID'),'unit':unit,'api35':native,'python':helpers,'lint':severities,'historicalSkip':ns,'realMap':real,'realMapAndroid':real_native,'realPoiAndroid':poi_native,'screenshots':screenshots,'renderedMapFrames':frames,'visualReview':'PENDING_ACTUAL_PIXEL_REVIEW','physicalDevices':'NEEDS_DEVICE_VALIDATION'}
    Path('build/reports/p09').mkdir(parents=True,exist_ok=True);Path('build/reports/p09/results.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps({k:v for k,v in result.items() if k!='screenshots'},indent=2))
    if unit['tests']<382 or native['tests']<611:raise ValueError('Original or new tests missing')
    for counts in (unit,native,helpers):
        if not counts['tests'] or counts['failures'] or counts['errors'] or counts['passed']!=counts['executed']:raise ValueError('Failed or absent execution')
    if us or ns!=[SKIP] or helpers['skipped']:raise ValueError('New or changed Skip')
    if severities.get('Error',0) or severities.get('Fatal',0):raise ValueError('Lint errors')
    if set(screenshots)!=expected:raise ValueError('Missing/extra native P09 theme screenshots')
    expected_frames={name for name in expected if name.endswith(('-selection.png','-preview.png'))}
    if set(frames)!=expected_frames:raise ValueError('Actual rendered map framebuffer evidence missing')
    for name,row in frames.items():
        if row['source']!=source or row['ready'] is not True or row['tileCacheComplete'] is not True or row['screenshotSha256']!=screenshots[name]['sha256']:raise ValueError('Unrendered, stale or changed native map pixels')
        validate_frame_integrity(row)
    if real['source']!=source or real['pathPoints']<20 or real['roadMeters']<1000 or real['mapSha256Before']!=real['mapSha256After'] or real['mapSha256Before']!='5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e' or not real['namedPoiVerified']:raise ValueError('Real map route proof missing')
    if poi_native['source']!=source or poi_native['mapSha256Before']!=real['mapSha256Before'] or poi_native['mapSha256After']!=real['mapSha256After'] or not poi_native['completeNoMatchVerified'] or not poi_native['cachedQueryVerified'] or poi_native['indexedPlaces']<100000 or poi_native['scannedBlocks']!=67808 or poi_native['cachedQueryMillis']>=5000:raise ValueError('Actual complete indexed offline POI search proof missing')
    if real_native['source']!=source or real_native['pathPoints']<20 or real_native['roadMeters']<1000 or real_native['mapSha256Before']!=real['mapSha256Before'] or real_native['mapSha256After']!=real['mapSha256After'] or real_native['recordingStarted'] or real_native['legs']!=2:raise ValueError('Android real map road/retention proof failed')
if __name__=='__main__':
    try:
        collect()
        p=Path('build/reports/p09/results.json');result=json.loads(p.read_text());result['passed']=True;p.write_text(json.dumps(result,indent=2)+'\n')
    except Exception as error:
        p=Path('build/reports/p09/results.json');p.parent.mkdir(parents=True,exist_ok=True)
        result=json.loads(p.read_text()) if p.exists() else {'source':os.environ.get('GITHUB_SHA'),'unit':junit('build/test-results/testReproducibleDebugUnitTest')[0],'api35':junit('build/outputs/androidTest-results')[0]}
        result.update(passed=False,error=type(error).__name__+': '+str(error));p.write_text(json.dumps(result,indent=2)+'\n');raise
