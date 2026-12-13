import copy,json,sys,unittest,xml.etree.ElementTree as E
from pathlib import Path
sys.path.insert(0,str(Path('.github/scripts').resolve()))
import p09_version as version
import p09_release as release
import p09_signing as signing
import p08_apk_check as previous_apk
import verify_p0_offline as audit

class P09VersionTests(unittest.TestCase):
    def setUp(self):
        self.previous=json.loads(version.git('show',version.BASE+':release-ledger.json'))
        self.ledger=copy.deepcopy(self.previous);self.ledger['codeHighWater']=6784;self.ledger['seriesHighWater']['v0.1.0-p0.9.']=0
        self.ledger['allocations'].append({'versionName':version.VERSION,'versionCode':6784,'commit':None,'classification':'reserved-p09-test','tag':version.TAG,'allocationBasisCommit':version.BASE})
        self.audit={'maximumObservedCode':6783,'candidate':6784,'candidateInUse':False,'tagExists':False}
        self.text='VERSION_NAME=v0.1.0-p0.9.0\nVERSION_NAME_FULL=v0.1.0-p0.9.0\nVERSION_CODE=6784\n'
    def verify(self):return version.validate(self.text,self.ledger,self.previous,self.audit)
    def test_one_exact_audited_assignment(self):self.assertEqual(6784,self.verify())
    def test_conflict_or_existing_tag_blocks_assignment(self):
        for field in ('candidateInUse','tagExists'):
            with self.subTest(field=field):
                a={**self.audit,field:True}
                with self.assertRaises(ValueError):version.validate(self.text,self.ledger,self.previous,a)
    def test_history_cannot_be_rewritten(self):
        self.ledger['allocations'][0]['versionCode']=6000
        with self.assertRaises(ValueError):self.verify()
    def test_forged_source_and_duplicate_code_are_rejected(self):
        for key,value in (('allocationBasisCommit','a'*40),('commit','b'*40),('versionCode',6783),('tag','old-tag')):
            with self.subTest(key=key):
                data=copy.deepcopy(self.ledger);data['allocations'][-1][key]=value
                with self.assertRaises(ValueError):version.validate(self.text,data,self.previous,self.audit)
    def test_unreviewed_name_or_nonmonotonic_code_is_rejected(self):
        for text in (self.text.replace('6784','6783'),self.text.replace('p0.9.0','p0.9.1')):
            with self.assertRaises(ValueError):version.validate(text,self.ledger,self.previous,self.audit)

class P09ExecutionTests(unittest.TestCase):
    def test_partial_or_unstable_map_frames_cannot_enter_release(self):
        from p09_results import validate_frame_integrity
        complete={'sampledMapBackgroundPixels':10000,'emptyMapBackgroundPixels':28,'maxEmptyMapBackgroundRatio':.01,'consecutiveReadyFrames':2}
        validate_frame_integrity(complete)
        for change in ({'emptyMapBackgroundPixels':8500},{'emptyMapBackgroundPixels':560},{'consecutiveReadyFrames':1},{'maxEmptyMapBackgroundRatio':.1},{'sampledMapBackgroundPixels':0},{'emptyMapBackgroundPixels':-1}):
            with self.subTest(change=change),self.assertRaises(ValueError):validate_frame_integrity({**complete,**change})
        with self.assertRaises(ValueError):validate_frame_integrity({'ready':True,'tileCacheComplete':True})
    def test_android_action_menu_title_uppercase_and_accessibility_label(self):
        from p09_upgrade import menu_item
        label='Offline route planner'
        for attrs in ({'text':label},{'text':label.upper()},{'content-desc':label}):
            root=E.Element('hierarchy');expected=E.SubElement(root,'node',dict(attrs,enabled='true'))
            self.assertIs(menu_item(root,label),expected)
        for attrs in ({'text':'Refresh'},{'text':'Offline route planner extra'},{'text':label,'enabled':'false'}):
            root=E.Element('hierarchy');E.SubElement(root,'node',{'enabled':'true',**attrs})
            self.assertIsNone(menu_item(root,label))
    def test_nonzero_original_plus_new_results_and_only_historical_skip(self):
        release.validate_counts({'tests':382,'executed':382,'passed':382,'failures':0,'errors':0,'skipped':0},{'tests':611,'executed':610,'passed':610,'failures':0,'errors':0,'skipped':1},[('de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest','recording_stopGPS_noop')])
    def test_absent_or_partial_execution_is_rejected(self):
        for tests in (0,343,379):
            with self.assertRaises(ValueError):release.validate_counts({'tests':tests}, {}, [])
    def test_new_skip_is_rejected(self):
        with self.assertRaises(ValueError):release.validate_counts({'tests':382,'executed':382,'passed':382,'failures':0,'errors':0,'skipped':0},{'tests':611,'executed':610,'passed':610,'failures':0,'errors':0,'skipped':1},[('NewTest','skip')])

class P09OfflineApkTests(unittest.TestCase):
    def manifest(self):
        root=E.Element('manifest',{'package':'com.fox.runner'});app=E.SubElement(root,'application',{audit.A+'allowBackup':'false'})
        with previous_apk.route_components():
            for tag,names in audit.COMPONENTS.items():
                for name in names:
                    attrs={audit.A+'name':name,audit.A+'exported':str(name==audit.LAUNCHER).lower()}
                    if tag=='provider':attrs[audit.A+'authorities']='com.fox.runner.'+('fileprovider' if name.endswith('FileProvider') else 'content')
                    E.SubElement(app,tag,attrs)
        E.SubElement(app,'activity',{audit.A+'name':'de.dennisguse.opentracks.p0.routes.planner.RoutePlannerActivity',audit.A+'exported':'false'});return root
    def test_only_private_planner_is_added_and_old_policy_restored(self):
        before=audit.COMPONENTS;result=signing.inspect_offline(E.tostring(self.manifest()),True)
        self.assertIn('de.dennisguse.opentracks.p0.routes.planner.RoutePlannerActivity',result['components']['activity']);self.assertIs(before,audit.COMPONENTS)
    def test_old_apk_audit_still_rejects_planner(self):
        with self.assertRaises(ValueError):signing.inspect_offline(E.tostring(self.manifest()),False)
    def test_network_extra_gps_and_exported_planner_remain_forbidden(self):
        for scenario in ('network','gps','exported'):
            root=self.manifest();app=root.find('application')
            if scenario=='network':E.SubElement(root,'uses-permission',{audit.A+'name':'android.permission.INTERNET'})
            if scenario=='gps':E.SubElement(app,'service',{audit.A+'name':'SecondGpsService'})
            if scenario=='exported':next(n for n in app.findall('activity') if n.get(audit.A+'name').endswith('RoutePlannerActivity')).set(audit.A+'exported','true')
            with self.subTest(scenario=scenario),self.assertRaises(ValueError):signing.inspect_offline(E.tostring(root),True)
