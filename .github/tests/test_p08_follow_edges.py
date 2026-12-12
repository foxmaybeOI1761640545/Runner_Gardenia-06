import copy,sys,unittest,uuid
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'scripts'))
from p08_follow_edges import CASES,validate
class P08ColdFollowProofTests(unittest.TestCase):
 def proof(self,name):return {'passed':True,'source':'a'*40,'api':35,'case':name,'producerPid':123,'recoveryPid':456,'route':str(uuid.UUID(int=(80<<64)+91)),'routeSha256':'b'*64,'savedStateSha256':'c'*64,'afterPhase':CASES[name],'restored':name=='backupRecovery','errorReported':name in ('corrupt','unsupportedSchema','deletedRoute'),'routeRetained':name!='deletedRoute','staleFixRestored':False,'staleProgressRestored':False,'workouts':0,'forceStopped':True,'noClearOrReinstallBetweenProcesses':True,'producerOutcome':'INTENTIONALLY_INTERRUPTED_NOT_A_PASSED_JUNIT_TEST'}
 def test_eight_distinct_retained_process_cases(self):
  self.assertEqual(8,len(CASES))
  for name in CASES:validate(self.proof(name),name,'a'*40)
 def test_wrong_source_case_api_or_missing_digest_rejected(self):
  for key,value in [('source','f'*40),('case','none'),('api',34),('routeSha256',''),('savedStateSha256','')]:
   proof=self.proof('corrupt');proof[key]=value
   with self.subTest(key=key),self.assertRaises(ValueError):validate(proof,'corrupt','a'*40)
 def test_same_or_invalid_process_is_not_cold_restore(self):
  for value in (456,0,-1,True,'123'):
   proof=self.proof('corrupt');proof['producerPid']=value
   with self.subTest(value=value),self.assertRaises(ValueError):validate(proof,'corrupt','a'*40)
 def test_stale_fix_progress_workout_or_auto_resume_rejected(self):
  for key,value in [('staleFixRestored',True),('staleProgressRestored',True),('workouts',1),('workouts',False),('afterPhase','FOLLOWING')]:
   proof=self.proof('backupRecovery');proof[key]=value
   with self.subTest(key=key),self.assertRaises(ValueError):validate(proof,'backupRecovery','a'*40)
 def test_hidden_corruption_or_resurrected_deleted_route_rejected(self):
  for name,key,value in [('corrupt','errorReported',False),('deletedRoute','routeRetained',True),('backupRecovery','restored',False),('paused','restored',True)]:
   proof=self.proof(name);proof[key]=value
   with self.subTest(name=name,key=key),self.assertRaises(ValueError):validate(proof,name,'a'*40)
 def test_no_external_kill_or_data_retention_is_rejected(self):
  for key,value in [('forceStopped',False),('noClearOrReinstallBetweenProcesses',False),('producerOutcome','passed')]:
   proof=self.proof('paused');proof[key]=value
   with self.subTest(key=key),self.assertRaises(ValueError):validate(proof,'paused','a'*40)
