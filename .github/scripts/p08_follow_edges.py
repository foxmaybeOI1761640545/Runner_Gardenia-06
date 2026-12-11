"""Eight actual Android cold-start edges. Externally killed producers are never JUnit passes."""
import json,os,re,shutil,subprocess,sys,tempfile,time,uuid
from pathlib import Path
from p0_durability import apk
CASES={'corrupt':'NONE','unsupportedSchema':'NONE','deletedRoute':'NONE','selected':'SELECTED','paused':'PAUSED','ended':'ENDED','none':'NONE','backupRecovery':'PAUSED'}

def validate(proof,name,source):
 if name not in CASES or proof.get('passed') is not True or proof.get('source')!=source or proof.get('case')!=name or proof.get('api')!=35:raise ValueError('Wrong/missing cold-start edge evidence')
 if not all(type(proof.get(k)) is int and proof[k]>0 for k in ('producerPid','recoveryPid')) or proof['producerPid']==proof['recoveryPid']:raise ValueError('Distinct actual cold-process IDs required')
 if proof.get('route')!=str(uuid.UUID(int=(80<<64)+91)) or any(not re.fullmatch('[0-9a-f]{64}',proof.get(k,'')) for k in ('routeSha256','savedStateSha256')):raise ValueError('Original fixture state/route digest missing')
 if (proof.get('afterPhase'),proof.get('restored'),proof.get('errorReported'),proof.get('routeRetained'))!=(CASES[name],name=='backupRecovery',name in ('corrupt','unsupportedSchema','deletedRoute'),name!='deletedRoute'):raise ValueError('Unsafe/error-hidden cold recovery')
 if proof.get('staleFixRestored') is not False or proof.get('staleProgressRestored') is not False or type(proof.get('workouts')) is not int or proof['workouts']!=0:raise ValueError('Stale GPS/progress or workout restored')
 if proof.get('forceStopped') is not True or proof.get('noClearOrReinstallBetweenProcesses') is not True or proof.get('producerOutcome')!='INTENTIONALLY_INTERRUPTED_NOT_A_PASSED_JUNIT_TEST':raise ValueError('Actual external termination/retention missing')

def collect(source,root=Path('.')):
 value=json.loads((root/'build/reports/p08-follow-edges/result.json').read_text())
 focused=json.loads((root/'build/reports/p08-follow-lifecycle/focused.json').read_text())
 if focused.get('source')!=source or not focused.get('tests',{}).get('passed') or focused['tests']['tests']!=2 or focused['tests']['executed']!=2 or focused['tests']['skipped']:raise ValueError('Both actual lifecycle edge tests required')
 from check_test_results import inspect
 with tempfile.TemporaryDirectory() as directory:
  files=Path(directory);shutil.copy2('src/androidTest/java/de/dennisguse/opentracks/p0/routes/P08FollowLifecycleEdgeUiTest.java',files/'P08FollowLifecycleEdgeUiTest.java')
  actual=inspect(root/'build/reports/p08-follow-lifecycle/raw-android',files,False)
 if any(actual[k]!=focused['tests'][k] for k in ('passed','tests','executed','failures','errors','skipped')):raise ValueError('Focused lifecycle raw XML differs')
 if value.get('passed') is not True or value.get('source')!=source or value.get('api')!=35 or set(value.get('cases',{}))!=set(CASES):raise ValueError('All eight cold-process cases required')
 for name,proof in value['cases'].items():validate(proof,name,source)
 return value

def execute(device,adb,serial,component,source,report):
 proofs={};producer=None
 def private(name):return device('shell','run-as','com.fox.runner.debug','cat','files/p08-edge-'+name+'.json',check=False,timeout=10)
 try:
  for name,expected in CASES.items():
   common=['shell','am','instrument','-w','-r','-e','timezone','Asia/Singapore','-e','buildCommit',source,'-e','case',name]
   with (report/(name+'-producer.txt')).open('w') as log:
    producer=subprocess.Popen([str(adb),'-s',serial,*common,'-e','mode','producer',component],text=True,stdout=log,stderr=subprocess.STDOUT)
    ready=None;deadline=time.monotonic()+50
    while time.monotonic()<deadline:
     if producer.poll() is not None:raise ValueError('Cold edge producer exited before termination: '+name)
     raw=private('ready')
     if raw.returncode==0:
      try:candidate=json.loads(raw.stdout)
      except json.JSONDecodeError:candidate={}
      if candidate.get('source')==source and candidate.get('case')==name and candidate.get('expectedPhase')==expected:ready=candidate;break
     time.sleep(.2)
    if ready is None:raise TimeoutError('No committed cold-start fixture: '+name)
    if device('shell','pidof','com.fox.runner.debug').stdout.strip()!=str(ready['producerPid']):raise ValueError('Wrong producer PID')
    device('shell','am','force-stop','com.fox.runner.debug')
    if device('shell','pidof','com.fox.runner.debug',check=False).stdout.strip():raise ValueError('Producer survived termination')
    producer.wait(timeout=30);producer=None
   (report/(name+'-ready.json')).write_text(json.dumps(ready,indent=2)+'\n')
   result=device(*common,'-e','mode','verify',component,check=False,timeout=90);(report/(name+'-verify.txt')).write_text(result.stdout)
   if result.returncode or not re.search(r'^INSTRUMENTATION_CODE: -1\s*$',result.stdout,re.M) or not re.search(r'^INSTRUMENTATION_RESULT: p08EdgeVerified=true\s*$',result.stdout,re.M):raise ValueError('Cold recovery rejected '+name+': '+result.stdout)
   raw=private('result')
   if raw.returncode:raise ValueError('Missing cold recovery proof')
   proof=json.loads(raw.stdout);proof.update(forceStopped=True,noClearOrReinstallBetweenProcesses=True,producerOutcome='INTENTIONALLY_INTERRUPTED_NOT_A_PASSED_JUNIT_TEST');validate(proof,name,source)
   if any(proof[k]!=ready[k] for k in ('producerPid','routeSha256','savedStateSha256')):raise ValueError('Verifier differs from terminated fixture')
   proofs[name]=proof;(report/(name+'-result.json')).write_text(json.dumps(proof,indent=2)+'\n');device('shell','am','force-stop','com.fox.runner.debug');print('Cold-start edge verified: '+name,flush=True)
  value={'passed':True,'source':source,'api':35,'cases':proofs,'scope':'Eight new Android process pairs on a disposable test device; no JUnit pass counts and no cross-process historical workout retention claim.'}
  (report/'result.json').write_text(json.dumps(value,indent=2)+'\n');return value
 finally:
  if producer is not None and producer.poll() is None:producer.terminate();producer.wait(timeout=10)

def run():
 report=Path('build/reports/p08-follow-edges');report.mkdir(parents=True,exist_ok=True)
 sdk=Path(os.environ['ANDROID_HOME']);adb=sdk/'platform-tools/adb';emulator=sdk/'emulator/emulator';manager=shutil.which('avdmanager')
 if not manager or not adb.is_file() or not emulator.is_file():raise ValueError('Installed API35 toolchain required')
 app=apk(Path('build/outputs/apk/reproducible/debug/output-metadata.json'),'com.fox.runner.debug');tests=apk(Path('build/outputs/apk/androidTest/reproducible/debug/output-metadata.json'),'com.fox.runner.debug.test')
 temporary=Path(tempfile.mkdtemp(prefix='p08-follow-edges-',dir=os.environ['RUNNER_TEMP']));avd='p08-follow-edges';serial='emulator-5568';process=None
 def device(*args,check=True,timeout=30):return subprocess.run([str(adb),'-s',serial,*args],text=True,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,timeout=timeout,check=check)
 try:
  subprocess.run([manager,'create','avd','-n',avd,'-k','system-images;android-35;default;x86_64','-d','pixel_6','-p',str(temporary/'avd'),'-f'],input='no\n',text=True,check=True,timeout=60)
  with (report/'emulator.log').open('w') as log:
   process=subprocess.Popen([str(emulator),'-avd',avd,'-port','5568','-no-window','-no-audio','-no-snapshot','-no-boot-anim','-partition-size','2048','-gpu','swiftshader_indirect','-memory','2048','-cores','2'],stdout=log,stderr=subprocess.STDOUT)
   deadline=time.monotonic()+240
   while time.monotonic()<deadline:
    if process.poll() is not None:raise RuntimeError('Cold edge emulator exited during boot')
    try:
     if device('shell','getprop','sys.boot_completed',check=False,timeout=10).stdout.strip()=='1':break
    except subprocess.TimeoutExpired:pass
    time.sleep(2)
   else:raise TimeoutError('Cold edge emulator boot timeout')
   device('install','-r','-t','-g',str(app),timeout=120);device('install','-r','-t','-g',str(tests),timeout=120)
   component='com.fox.runner.debug.test/de.dennisguse.opentracks.p0.routes.P08FollowRecoveryEdgeRunner';registered=device('shell','pm','list','instrumentation').stdout;(report/'instrumentation.txt').write_text(registered)
   if component not in registered:raise ValueError('Cold edge runner not registered')
   execute(device,adb,serial,component,os.environ['GITHUB_SHA'],report)
 finally:
  try:(report/'logcat.txt').write_text(device('logcat','-d','-v','threadtime',check=False,timeout=15).stdout)
  except (OSError,subprocess.TimeoutExpired):pass
  if process is not None and process.poll() is None:
   process.terminate()
   try:process.wait(timeout=15)
   except subprocess.TimeoutExpired:process.kill();process.wait(timeout=5)
  subprocess.run([manager,'delete','avd','-n',avd],check=False,stdout=subprocess.DEVNULL,timeout=30);shutil.rmtree(temporary,ignore_errors=True)
def focused():
 from check_test_results import inspect
 with tempfile.TemporaryDirectory() as directory:
  source=Path(directory);shutil.copy2('src/androidTest/java/de/dennisguse/opentracks/p0/routes/P08FollowLifecycleEdgeUiTest.java',source/'P08FollowLifecycleEdgeUiTest.java')
  report=inspect(Path('build/outputs/androidTest-results'),source,False)
 if not report['passed'] or report['tests']!=2 or report['executed']!=2 or report['skipped']:raise ValueError('Required focused lifecycle pair failed or incomplete')
 target=Path('build/reports/p08-follow-lifecycle');target.mkdir(parents=True,exist_ok=True)
 shutil.copytree('build/outputs/androidTest-results',target/'raw-android',dirs_exist_ok=True)
 (target/'focused.json').write_text(json.dumps({'source':os.environ['GITHUB_SHA'],'tests':report,'scope':'Independent focused repeat; overlaps subsequent full Android execution, not additive'},indent=2)+'\n')
if __name__=='__main__':
 (focused if len(sys.argv)>1 and sys.argv[1]=='focused' else run)()

