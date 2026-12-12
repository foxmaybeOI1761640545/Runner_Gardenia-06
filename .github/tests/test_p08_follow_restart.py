import copy,sys,unittest,uuid
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'scripts'))
from p08_follow_restart import validate
class P08FollowRestartProofTests(unittest.TestCase):
 def valid(self):return {'passed':True,'source':'a'*40,'api':35,'producerPid':123,'recoveryPid':456,'route':str(uuid.UUID(int=(80<<64)+1)),'routeSha256':'b'*64,'beforePhase':'FOLLOWING','afterPhase':'PAUSED','requiresExplicitResume':True,'staleProgressRestored':False,'workouts':0}
 def test_real_distinct_process_identity_and_safe_resume(self):validate(self.valid(),'a'*40)
 def test_wrong_source_api_or_missing_result_rejected(self):
  for key,value in [('source','c'*40),('api',34),('passed',False)]:
   proof=self.valid();proof[key]=value
   with self.subTest(key=key),self.assertRaises(ValueError):validate(proof,'a'*40)
 def test_same_process_cannot_claim_process_death(self):
  proof=self.valid();proof['recoveryPid']=proof['producerPid']
  with self.assertRaises(ValueError):validate(proof,'a'*40)
 def test_nonpositive_boolean_and_string_pids_rejected(self):
  for value in (0,-1,True,'123',None):
   proof=self.valid();proof['producerPid']=value
   with self.subTest(value=value),self.assertRaises(ValueError):validate(proof,'a'*40)
 def test_different_route_or_missing_geometry_digest_rejected(self):
  for key,value in [('route',str(uuid.uuid4())),('routeSha256','invalid')]:
   proof=self.valid();proof[key]=value
   with self.subTest(key=key),self.assertRaises(ValueError):validate(proof,'a'*40)
 def test_automatic_resume_stale_progress_or_workout_creation_rejected(self):
  for key,value in [('beforePhase','SELECTED'),('afterPhase','FOLLOWING'),('requiresExplicitResume',False),('staleProgressRestored',True),('workouts',1)]:
   proof=self.valid();proof[key]=value
   with self.subTest(key=key),self.assertRaises(ValueError):validate(proof,'a'*40)
 def test_static_map_has_no_location_or_service_dependency(self):
  text=Path('src/main/java/de/dennisguse/opentracks/p0/routes/ui/RouteMapActivity.java').read_text()
  for forbidden in ('acquireMapGps(', 'bindService(', 'startService(', 'requestPermissions(', 'P0RecordingViewModel', 'LocationManager'):
   self.assertNotIn(forbidden,text)
