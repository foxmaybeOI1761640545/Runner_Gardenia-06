"""Independent P08 phase gates. Never signs or publishes before complete phase F acceptance."""
import hashlib,json,os,re,shutil,subprocess,sys,tempfile,unittest
from pathlib import Path
from check_test_results import inspect
from p08_version import BASELINE,BRANCH,VERSION,allocation,check
from p08_predecessor import verify as verify_predecessor
from p08_transactions import CASES,validate_case
OUT=Path('build/reports/p08-stage')
PARSER='de.dennisguse.opentracks.p0.routes.P08GpxParserPlatformTest'
CORE='src/main/java/de/dennisguse/opentracks/p0/routes/'
def git(*args):return subprocess.check_output(['git',*args],text=True).strip()
def save(name,value):OUT.mkdir(parents=True,exist_ok=True);(OUT/name).write_text(json.dumps(value,indent=2)+'\n')
def trusted():
 if os.environ.get('GITHUB_REPOSITORY')!='foxmaybeOI1761640545/Runner_Gardenia-06' or os.environ.get('GITHUB_EVENT_NAME')!='push' or os.environ.get('GITHUB_REF')!='refs/heads/'+BRANCH:raise ValueError('Exact P08 branch push required')
def preserve():
 remote=dict(row.split('\t')[::-1] for row in git('ls-remote','--heads','--tags','origin').splitlines())
 for line in Path('docs/p0-8-0/protected-refs.txt').read_text().splitlines():
  sha,ref=line.split('\t')
  if remote.get(ref)!=sha:raise ValueError('Protected historical ref changed: '+ref)
 paths=git('ls-tree','-r','--name-only',BASELINE,'--','src/test','src/androidTest','.github/tests','.github/p07','.github/p071').splitlines()
 for path in paths:
  if Path(path).read_bytes()!=subprocess.check_output(['git','show',BASELINE+':'+path]):raise ValueError('Original test/phase/receipt modified: '+path)
 locked=['src/main/java/de/dennisguse/opentracks/'+p for p in ('services/','sensors/','data/','io/file/','p0/gps/','p0/ble/','p0/recording/','p0/data/','p0/export/')]
 for path in git('diff','--name-only',BASELINE,'HEAD','--','src/main').splitlines():
  if any(path.startswith(prefix) for prefix in locked) or path.endswith('/P0Navigation.java'):raise ValueError('Protected business/GPS/BLE/navigation code changed: '+path)
 phase=json.loads(Path('.github/p08/phase.json').read_text())
 if phase['phase'] in ('A','B'):
  for path in git('diff','--name-only',BASELINE,'HEAD','--','src/main').splitlines():
   if not path.startswith(CORE):raise ValueError('Data phase changed existing production/UI: '+path)
  for path in Path(CORE).rglob('*.java'):
   if re.search(r'^import (android\.|androidx\.|de\.dennisguse\.opentracks\.(data|services|sensors|p0\.(gps|ble|recording|data))\.)',path.read_text(),re.M):raise ValueError('Route data depends on Android/history/GPS business: '+str(path))
def prepare():
 trusted();source=git('rev-parse','HEAD')
 if source!=os.environ['GITHUB_SHA']:raise ValueError('Wrong source checkout')
 subprocess.run(['git','merge-base','--is-ancestor',BASELINE,'HEAD'],check=True);preserve()
 phase=json.loads(Path('.github/p08/phase.json').read_text())
 if phase['stage']!=4 or phase['phase'] not in 'ABCDEF' or len(phase['phase'])!=1 or phase['baselineDeliveryHead']!=BASELINE:raise ValueError('Wrong independent phase4 configuration')
 predecessor=verify_predecessor(phase['phase'])
 plan={'predecessor':predecessor,'commit':source,**phase,'branch':BRANCH,'runId':os.environ['GITHUB_RUN_ID'],'versionName':VERSION,'versionCode':check(source)}
 Path('release-plan.json').write_text(json.dumps(plan,indent=2)+'\n')
 with open(os.environ['GITHUB_OUTPUT'],'a') as f:f.write('phase='+phase['phase']+'\n')
def helpers():
 suite=unittest.defaultTestLoader.discover('.github/tests');result=unittest.TextTestRunner(verbosity=2).run(suite)
 value={'source':os.environ['GITHUB_SHA'],'runId':os.environ['GITHUB_RUN_ID'],'tests':result.testsRun,'executed':result.testsRun-len(result.skipped),'passed':result.testsRun>0 and result.wasSuccessful() and not result.skipped,'failures':len(result.failures),'errors':len(result.errors),'skipped':len(result.skipped)}
 save('helpers.json',value)
 if not value['passed']:raise SystemExit('Python helper regressions failed')
def gate():
 result={'passed':False}
 try:
  plan=json.loads(Path('release-plan.json').read_text());assert plan['commit']==os.environ['GITHUB_SHA'];result['plan']=plan
  result['helpers']=json.loads((OUT/'helpers.json').read_text());result['jvm']=inspect(Path('build/test-results/testReproducibleDebugUnitTest'),Path('src/test/java'),False)
  with tempfile.TemporaryDirectory() as temp:
   subset=Path(temp);shutil.copy2('src/androidTest/java/de/dennisguse/opentracks/p0/routes/P08GpxParserPlatformTest.java',subset/'P08GpxParserPlatformTest.java')
   if plan['phase']!='A':shutil.copy2('src/androidTest/java/de/dennisguse/opentracks/p0/routes/P08RouteRepositoryPlatformTest.java',subset/'P08RouteRepositoryPlatformTest.java')
   if plan['phase'] in 'CDEF':shutil.copy2('src/androidTest/java/de/dennisguse/opentracks/p0/routes/P08RouteImportUiTest.java',subset/'P08RouteImportUiTest.java')
   if plan['phase'] in 'DEF':
    shutil.copy2('src/androidTest/java/de/dennisguse/opentracks/p0/routes/P08RouteLibraryUiTest.java',subset/'P08RouteLibraryUiTest.java')
    shutil.copy2('src/androidTest/java/de/dennisguse/opentracks/p0/P071NavigationTest.java',subset/'P071NavigationTest.java')
   if plan['phase'] in 'EF':
    for name in ('P08RouteMapUiTest','P08RouteFollowUiTest','P08RealMapUiTest','P08CaptureEnvironmentTest'):shutil.copy2('src/androidTest/java/de/dennisguse/opentracks/p0/routes/'+name+'.java',subset/(name+'.java'))
   if plan['phase'] in 'EF':shutil.copy2('src/androidTest/java/de/dennisguse/opentracks/p0/routes/follow/P08RouteMatcherPlatformTest.java',subset/'P08RouteMatcherPlatformTest.java')
   if plan['phase']=='F':
    from p08_full import focused_from_full
    result['androidFocused']=focused_from_full(Path('build/outputs/androidTest-results'),subset)
   else:result['androidFocused']=inspect(Path('build/outputs/androidTest-results'),subset,False)
  assert result['helpers']['passed'] and result['helpers']['source']==plan['commit'] and result['helpers']['tests']>=165 and not result['helpers']['skipped']
  assert result['jvm']['passed'] and result['jvm']['tests']>=(210 if plan['phase']=='A' else 308 if plan['phase'] in 'EF' else 265) and not result['jvm']['skipped']
  assert result['androidFocused']['passed'] and result['androidFocused']['tests']==({'A':8,'B':14,'C':24,'D':56,'E':117}.get(plan['phase'],117)) and not result['androidFocused']['skipped']
  import xml.etree.ElementTree as ET
  parser=[]
  for file in Path('build/test-results/testReproducibleDebugUnitTest').glob('TEST-*.xml'):
   parser.extend(c.get('name') for c in ET.parse(file).getroot().iter('testcase') if c.get('classname')=='de.dennisguse.opentracks.p0.routes.GpxRouteImporterTest')
  expected=set(re.findall(r'@Test\s+public void (\w+)\(',Path('src/test/java/de/dennisguse/opentracks/p0/routes/GpxRouteImporterTest.java').read_text()))
  assert len(parser)==43 and set(parser)==expected;result['parserJvmMethods']=parser
  roots=list(Path('build/outputs').glob('**/p08-parser'));assert len(roots)==1
  profiles={p.stem:json.loads(p.read_text()) for p in roots[0].glob('*.json')};assert set(profiles)=={'points20000','bytes16MiB'}
  assert all(p['source']==plan['commit'] and p['api']==35 and p['elapsedMillis']>0 for p in profiles.values());result['androidBudgetMeasurements']=profiles
  if plan['phase']!='A':
   proof=json.loads(Path('build/reports/p08-transactions/result.json').read_text())
   assert proof['passed'] and proof['source']==plan['commit'] and proof['api']==35 and proof['timezone']=='Asia/Singapore' and set(proof['cases'])==set(CASES)
   for name,checkpoint in CASES.items():
    validate_case(proof['cases'][name],name,checkpoint,plan['commit']);assert proof['cases'][name]['forceStopped'] and proof['cases'][name]['producerOutcome']=='INTENTIONALLY_INTERRUPTED_NOT_A_PASSED_JUNIT_TEST'
   result['actualProcessDeath']=proof
   folders=list(Path('build/outputs').glob('**/p08-repository'));assert len(folders)==1
   isolation=json.loads((folders[0]/'isolation.json').read_text());assert isolation['passed'] and isolation['source']==plan['commit'] and isolation['api']==35 and isolation['schema']==43 and isolation['before']==isolation['after']
   for table,minimum in [('TRACKS',1),('TRACKPOINTS',2),('HEART_RATE_SAMPLES',3)]:assert isolation['before'][table]['rows']>=minimum and re.fullmatch('[0-9a-f]{64}',isolation['before'][table]['sha256'])
   assert all(re.fullmatch('[0-9a-f]{64}',isolation[k]) for k in ('preferencesSha256','offlineMapSentinelSha256'));result['isolation']=isolation
   assert plan['predecessor']['phase']==chr(ord(plan['phase'])-1) and plan['predecessor']['historicalRawGateRerun']
  if plan['phase'] in 'CDEF':
   folders=list(Path('build/outputs').glob('**/p08-import'));assert len(folders)==1
   screenshots=json.loads((folders[0]/'screenshots.json').read_text());assert screenshots['source']==plan['commit'] and screenshots['api']==35 and screenshots['visualReview']=='PENDING_ACTUAL_REVIEW'
   captures=screenshots['captures'];assert len(captures)==8 and {(row['theme'],row['mode']) for row in captures}=={(t,m) for t in ('precision','quiet','explorer','neon') for m in (1,2)}
   for row in captures:
    assert row['native'] and re.fullmatch(r'p08-import-(precision|quiet|explorer|neon)-(dark|light)\.png',row['file'])
    image=folders[0].parent/'p0-ui'/row['file'];assert image.is_file() and image.read_bytes().startswith(b'\x89PNG\r\n\x1a\n') and hashlib.sha256(image.read_bytes()).hexdigest()==row['sha256']
   result['nativeImportScreenshots']=screenshots
   result['visualAcceptance']='PENDING_ACTUAL_INDEPENDENT_PIXEL_REVIEW; CI existence/hash alone does not accept visual quality'
  if plan['phase'] in 'DEF':
   folders=list(Path('build/outputs').glob('**/p08-library'));assert len(folders)==1
   shots=json.loads((folders[0]/'screenshots.json').read_text());assert shots['source']==plan['commit'] and shots['api']==35 and shots['visualReview']=='PENDING_ACTUAL_REVIEW'
   captures=shots['captures'];assert len(captures)==16 and {(row['file'].split('-')[1],row['theme'],row['mode']) for row in captures}=={(k,t,m) for k in ('library','detail') for t in ('precision','quiet','explorer','neon') for m in (1,2)}
   for row in captures:
    assert row['native'] and re.fullmatch(r'p08-(library|detail)-(precision|quiet|explorer|neon)-(dark|light)\.png',row['file'])
    path=folders[0].parent/'p0-ui'/row['file'];assert path.is_file() and path.read_bytes().startswith(b'\x89PNG\r\n\x1a\n') and hashlib.sha256(path.read_bytes()).hexdigest()==row['sha256']
   result['nativeLibraryScreenshots']=shots
   cases=[]
   for file in Path('build/outputs/androidTest-results').rglob('TEST-*.xml'):cases.extend(c.get('name') for c in ET.parse(file).getroot().iter('testcase') if c.get('classname')=='de.dennisguse.opentracks.p0.P071NavigationTest')
   expected=set(re.findall(r'@Test\s+public void (\w+)\(',Path('src/androidTest/java/de/dennisguse/opentracks/p0/P071NavigationTest.java').read_text()))
   assert len(cases)==18 and set(cases)==expected;result['retainedP071NavigationMethods']=cases
  if plan['phase'] in 'EF':
   jvm=Path('src/test/java/de/dennisguse/opentracks/p0/routes/follow/RouteMatcherTest.java').read_text();native=Path('src/androidTest/java/de/dennisguse/opentracks/p0/routes/follow/P08RouteMatcherPlatformTest.java').read_text();assert native[native.index('    private static final long BASE'):]==jvm[jvm.index('    private static final long BASE'):];result['nativeMatcherAssertionsEqualJvm']=True
   release=json.loads(Path('build/reports/p08-unsigned-release/result.json').read_text());assert release['passed'] and release['source']==plan['commit'] and release['signed'] is False and release['publishable'] is False and release['applicationId']=='com.fox.runner' and release['versionName']==plan['versionName'] and release['versionCode']==plan['versionCode'];result['unsignedRelease']=release
   from p08_real_evidence import collect as real_evidence
   result['nativeOriginalMapScreenshots']=real_evidence(plan['commit'])
   fixture=json.loads(Path('build/reports/p08-fixture/download.json').read_text());assert fixture['source']==plan['commit'] and fixture['mapBytes']==105834033 and fixture['mapSha256']=='5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e' and fixture['allPinnedFilesVerified'];result['persistentMapFixture']=fixture
   from p08_follow_restart import validate
   follow=json.loads(Path('build/reports/p08-transactions/follow-result.json').read_text());validate(follow,plan['commit'])
   assert follow['forceStopped'] and follow['noClearOrReinstallBetweenProcesses'] and follow['producerOutcome']=='INTENTIONALLY_INTERRUPTED_NOT_A_PASSED_JUNIT_TEST';result['actualFollowProcessDeath']=follow
   for folder,kinds,count in [('p08-map',('map',),8),('p08-follow',('follow-home','follow-detail'),16)]:
    folders=list(Path('build/outputs').glob('**/'+folder));assert len(folders)==1
    shots=json.loads((folders[0]/'screenshots.json').read_text());assert shots['source']==plan['commit'] and shots['api']==35 and shots['visualReview']=='PENDING_ACTUAL_REVIEW'
    rows=shots['captures'];assert len(rows)==count
    expected={('p08-'+kind+'-'+theme+('-dark' if mode==2 else '-light')+'.png',theme,mode) for kind in kinds for theme in ('precision','quiet','explorer','neon') for mode in (1,2)}
    assert {(row['file'],row['theme'],row['mode']) for row in rows}==expected
    for row in rows:
     image=folders[0].parent/'p0-ui'/row['file'];assert row['native'] and image.is_file() and image.read_bytes().startswith(b'\x89PNG\r\n\x1a\n') and hashlib.sha256(image.read_bytes()).hexdigest()==row['sha256']
    result['native'+('Map' if folder=='p08-map' else 'Follow')+'Screenshots']=shots
  if plan['phase'] in 'EF':
   from p08_native_palette import collect as palette_evidence
   result['nativePaletteSafeguard']=palette_evidence(result)
  if plan['phase']=='F':
   from p08_full import full_gate
   result.update(full_gate(plan))
  result['scope']='Independent GPX/private route repository and phase-specific SAF/library/detail UI with P071 navigation18: complete JVM/Python and focused actual API35; complete legacy API/UI/signed upgrade/publication still required in phaseF'
  if plan['phase']=='F':result['scope']='Complete exact-source P08 full regression; focused subsets overlap the full Android run and are never summed'
  result['passed']=True
 except Exception as error:result['error']=repr(error)
 save('gate.json',result);print(json.dumps(result,indent=2))
 if not result['passed']:raise SystemExit('P08 phase acceptance blocked')
if __name__=='__main__':{'prepare':prepare,'helpers':helpers,'gate':gate}[sys.argv[1]]()
