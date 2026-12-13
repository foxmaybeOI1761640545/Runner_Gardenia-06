"""Host-controlled termination of persisted follow state, separate from JUnit totals."""
import json,re,subprocess,time,uuid

def validate(proof,source):
 if proof.get('passed') is not True or proof.get('source')!=source or proof.get('api')!=35:raise ValueError('Missing/source-mismatched follow recovery proof')
 if not all(type(proof.get(k)) is int and proof[k]>0 for k in ('producerPid','recoveryPid')) or proof['producerPid']==proof['recoveryPid']:raise ValueError('Distinct actual process IDs required')
 if proof.get('route')!=str(uuid.UUID(int=(80<<64)+1)) or not re.fullmatch('[0-9a-f]{64}',proof.get('routeSha256','')):raise ValueError('Retained route identity missing')
 if (proof.get('beforePhase'),proof.get('afterPhase'),proof.get('requiresExplicitResume'),proof.get('staleProgressRestored'),proof.get('workouts'))!=('FOLLOWING','PAUSED',True,False,0):raise ValueError('Unsafe automatic follow/workout/progress restoration')

def execute(device,adb,serial,component,source,report):
 common=['shell','am','instrument','-w','-r','-e','timezone','Asia/Singapore','-e','buildCommit',source,'-e','case','followState']
 def private(name):return device('shell','run-as','com.fox.runner.debug','cat','files/p08-follow-'+name+'.json',check=False,timeout=10)
 producer=None
 try:
  with (report/'follow-producer.txt').open('w') as log:
   producer=subprocess.Popen([str(adb),'-s',serial,*common,'-e','mode','producer',component],text=True,stdout=log,stderr=subprocess.STDOUT)
   deadline=time.monotonic()+60;ready=None
   while time.monotonic()<deadline:
    if producer.poll() is not None:raise ValueError('Follow producer exited before host termination')
    raw=private('ready')
    if raw.returncode==0:
     candidate=json.loads(raw.stdout)
     if candidate.get('source')==source and candidate.get('phase')=='FOLLOWING':ready=candidate;break
    time.sleep(.2)
   if ready is None:raise TimeoutError('Follow producer never committed FOLLOWING state')
   if device('shell','pidof','com.fox.runner.debug').stdout.strip()!=str(ready['producerPid']):raise ValueError('Wrong target PID')
   device('shell','am','force-stop','com.fox.runner.debug')
   if device('shell','pidof','com.fox.runner.debug',check=False).stdout.strip():raise ValueError('Follow producer survived force-stop')
   producer.wait(timeout=30);producer=None
  (report/'follow-ready.json').write_text(json.dumps(ready,indent=2)+'\n')
  result=device(*common,'-e','mode','verify',component,check=False,timeout=90);(report/'follow-verify.txt').write_text(result.stdout)
  if result.returncode or not re.search(r'^INSTRUMENTATION_CODE: -1\s*$',result.stdout,re.M) or not re.search(r'^INSTRUMENTATION_RESULT: p08FollowVerified=true\s*$',result.stdout,re.M):raise ValueError('Follow process recovery rejected: '+result.stdout)
  raw=private('result')
  if raw.returncode:raise ValueError('Missing follow recovery file')
  proof=json.loads(raw.stdout);validate(proof,source)
  if proof['producerPid']!=ready['producerPid'] or proof['routeSha256']!=ready['routeSha256']:raise ValueError('Killed process/geometry differs')
  proof.update(forceStopped=True,noClearOrReinstallBetweenProcesses=True,producerOutcome='INTENTIONALLY_INTERRUPTED_NOT_A_PASSED_JUNIT_TEST')
  (report/'follow-result.json').write_text(json.dumps(proof,indent=2)+'\n');device('shell','am','force-stop','com.fox.runner.debug');return proof
 finally:
  if producer is not None and producer.poll() is None:producer.terminate();producer.wait(timeout=10)
