import copy,json,os,sys,tempfile,unittest,xml.etree.ElementTree as E,subprocess
from pathlib import Path
from unittest.mock import patch
sys.path.insert(0,str(Path('.github/scripts').resolve()))
import release_policy
from p091_release import allowed,validate_counts,human_review,review_admission,digest
from p091_upgrade import validate,library_action,PACKAGE,exact_editor,coordinate_fixture,coordinate_label

class P091Gates(unittest.TestCase):
    def test_catalog_has_chinese_for_every_planner_resource(self):
        catalogs=[{s.get('name'):''.join(s.itertext()) for s in E.parse('src/main/res/'+v+'/p09_strings.xml').getroot().findall('string')} for v in ('values','values-zh')]
        self.assertEqual(catalogs[0].keys(),catalogs[1].keys())
        self.assertGreater(len(catalogs[0]),70)
        self.assertEqual('新建路线',catalogs[1]['p09_create']);self.assertEqual('导入 GPX 路线',catalogs[1]['p09_import'])
        self.assertEqual('离线路线规划',catalogs[1]['p09_title'])
        self.assertTrue(all('p09_error_'+x in catalogs[1] for x in ['no_map','corrupt_map','outside_map','no_roads','snap','disconnected','limit','cancelled']))
    def test_new_reservation_does_not_disable_old_readers(self):
        all_rows=release_policy.ledger_history();rows=[r for r in all_rows if r['versionCode']<=6785];self.assertEqual(6785,rows[-1]['versionCode']);self.assertEqual(6784,rows[-2]['versionCode']);self.assertEqual(6786,all_rows[-2]['versionCode']);self.assertEqual(6787,all_rows[-1]['versionCode'])
        original=json.loads(Path('release-ledger.json').read_text());invalid=copy.deepcopy(original);invalid['allocations'][-1]['versionName']='v0.1.0-p0.9.9'
        with patch.object(Path,'read_text',return_value=json.dumps(invalid)),self.assertRaises(SystemExit):release_policy.ledger_history()
    def test_release_rejects_missing_or_new_skips(self):
        unit={'tests':382,'executed':382,'passed':382,'failures':0,'errors':0,'skipped':0};native={'tests':618,'executed':617,'passed':617,'failures':0,'errors':0,'skipped':1}
        skip=[('de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest','recording_stopGPS_noop')]
        validate_counts(unit,native,skip)
        for field in ['tests','executed','passed','failures','errors','skipped']:
            bad={**native,field:native[field]+1}
            with self.subTest(field=field),self.assertRaises(ValueError):validate_counts(unit,bad,skip)
    def test_p091_upgrade_cannot_accept_p081_as_baseline(self):
        for code in [6783,6782,6785]:
            with self.subTest(code=code),self.assertRaises(ValueError):validate({'versionCode':code},{'versionCode':6785},6785)
    def test_signing_approvals_start_closed_and_have_separate_paths(self):
        for name in ['release','publication']:
            historical=json.loads(Path('.github/p091/'+name+'-approval.json').read_text());self.assertEqual(name=='release',historical['approved']);approval=json.loads(Path('.github/p092/'+name+'-approval.json').read_text());self.assertFalse(approval['approved'])
        workflow=Path('.github/workflows/p091-release.yml').read_text();self.assertIn('environment: android-release',workflow);self.assertIn('p091_release.py context',workflow)
    def test_activation_cannot_sneak_product_or_workflow_changes(self):
        for path in ['src/main/a.java','.github/workflows/p091-release.yml','version.properties','release-ledger.json']:
            with patch('p091_release.git',return_value=path),self.assertRaises(ValueError):allowed('a'*40,'b'*40,'.github/p091/release-approval.json')

    def test_actual_signed_library_fixed_actions_use_real_window(self):
        tree=E.parse('.github/tests/fixtures/p091-library-window.xml').getroot()
        create=library_action(tree,'p08_library_create');importer=library_action(tree,'p08_library_import')
        self.assertIsNotNone(create);self.assertIsNotNone(importer)
        self.assertEqual('[33,1982][1047,2114]',create.get('bounds'))
        self.assertGreater(2114,2092)  # Exact old failure: visible button below historical chart cutoff.
    def test_fixed_action_still_rejects_clipping_disabled_and_unknown_page(self):
        original=E.parse('.github/tests/fixtures/p091-library-window.xml').getroot()
        for change in ('clipped','disabled','unknown'):
            tree=copy.deepcopy(original)
            for n in tree.iter('node'):
                if change=='clipped' and n.get('resource-id')=='android:id/content':n.set('bounds','[0,0][1080,2092]')
                if change=='disabled' and n.get('resource-id')==PACKAGE+':id/p08_library_create':n.set('enabled','false')
                if change=='unknown' and n.get('resource-id')==PACKAGE+':id/p08_library_toolbar':n.set('resource-id','unrelated-toolbar')
            with self.subTest(change=change):self.assertIsNone(library_action(tree,'p08_library_create'))
    def test_agent_self_approval_and_reviewed_flags_cannot_replace_human_review(self):
        forged={'approvedBy':'ChatGPT — independent exact-source review','userAuthorization':'test fixture only','reviewerType':'human','source':'a'*40,'reportsArtifact':{'sha256':'b'*64},'rawJUnitVerified':True,'visualReviewPassed':True,'reviewedScreenshots':[{'reviewed':True}]}
        with self.assertRaisesRegex(ValueError,'Execution agent'):human_review(forged)
        technical=copy.deepcopy(forged);technical['approvedBy']='Human reviewer test fixture'
        with self.assertRaisesRegex(ValueError,'statement and evidence'):human_review(technical)

    def test_explicit_user_delegation_is_bound_to_source_artifact_and_honest_agent_identity(self):
        raw=Path('.github/p091/review-delegation.json').read_bytes()
        reviewer='Codex — user-delegated technical reviewer'
        fixture={'source':'a'*40,'versionCode':6785,'reviewerType':'agent','approvedBy':reviewer,'independentHumanReview':False,'userAuthorization':'Synthetic unit fixture; no real approval','reviewDelegationSha256':digest(raw),'reportsArtifact':{'sha256':'b'*64},'technicalReview':{'reviewer':reviewer,'source':'a'*40,'statement':'Synthetic unit review fixture','evidence':'test fixture only','reportsSha256':'b'*64}}
        review_admission(fixture)
        for field,value in [('independentHumanReview',True),('reviewDelegationSha256','0'*64),('approvedBy','Independent human reviewer')]:
            bad=copy.deepcopy(fixture);bad[field]=value
            with self.subTest(field=field),self.assertRaises(ValueError):review_admission(bad)
    def test_delegated_signed_review_requires_actual_apk_digest(self):
        raw=Path('.github/p091/review-delegation.json').read_bytes();reviewer='Codex — user-delegated technical reviewer'
        fixture={'source':'a'*40,'versionCode':6785,'reviewerType':'agent','approvedBy':reviewer,'independentHumanReview':False,'userAuthorization':'Synthetic unit fixture; no real approval','reviewDelegationSha256':digest(raw),'apkSha256':'c'*64,'technicalReview':{'reviewer':reviewer,'source':'a'*40,'statement':'Synthetic signed review fixture','evidence':'test fixture only','apkSha256':'d'*64}}
        with self.assertRaisesRegex(ValueError,'exact artifact bytes'):review_admission(fixture,True)
        fixture['technicalReview']['apkSha256']='c'*64;review_admission(fixture,True)

    def test_original_navigation_assertions_survive_only_nullable_wait_guard_change(self):
        from p091_preserve import navigation_waiter_contract,git,BASE,NAVIGATION_PATH
        previous=git('show',BASE+':'+NAVIGATION_PATH)+'\n';current=Path(NAVIGATION_PATH).read_text()
        navigation_waiter_contract(previous,current)
        for bad in (current.replace('getCount()==1','getCount()>=0'),current.replace('assertNotNull(new WorkoutRepository(context).find(id));',''),current.replace('15000','30000')):
            with self.assertRaisesRegex(ValueError,'assertions/actions'):navigation_waiter_contract(previous,bad)

    def test_signed_editor_readback_rejects_actual_wrapped_suffix_and_wrong_control(self):
        tree=E.parse('.github/tests/fixtures/p091-multiline-coordinate-window.xml').getroot()
        value='23.688362502324903,117.444043'
        self.assertIsNone(exact_editor(tree,'p09_input',value))
        field=next(n for n in tree.iter('node') if n.get('resource-id')==PACKAGE+':id/p09_input')
        self.assertEqual(value+'9134375',field.get('text'))
        field.set('text',value);self.assertIsNotNone(exact_editor(tree,'p09_input',value))
        field.set('class','android.widget.TextView');self.assertIsNone(exact_editor(tree,'p09_input',value))

    def test_signed_coordinate_replay_requires_exact_source_map_and_native_road_execution(self):
        source='a'*40
        proof={'source':source,'mapSha256':'5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e','roadPoints':186,'roadMeters':5145.3,'coordinateEntryVerified':True,'coordinateRoadLegs':2,'coordinateFixture':{'start':'23.712683,117.412493','end':'23.688368,117.444007','via':'23.698637,117.423275'}}
        self.assertEqual(proof['coordinateFixture'],coordinate_fixture(proof,source))
        for key,value in [('source','b'*40),('mapSha256','0'*64),('roadPoints',20),('roadMeters',1000),('coordinateEntryVerified',False),('coordinateRoadLegs',1),('coordinateFixture',{'start':'91,1','end':'1,2','via':'1,3'})]:
            with self.subTest(key=key),self.assertRaises(ValueError):coordinate_fixture({**proof,key:value},source)

    def test_signed_stop_labels_match_actual_project_java_rounding_at_boundaries(self):
        values=['23.698590002324906,117.4233515','23.71268345920268,117.41249309991282',
                '1.0000005,2.0000005','-1.0000005,-2.0000005','-0.0000005,0.0000005']
        Path('work').mkdir(exist_ok=True)
        with tempfile.TemporaryDirectory(prefix='p091-java-coordinate-reference-',dir='work') as directory:
            subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-source','17','-target','17','-sourcepath','src/main/java','-d',directory,
                            '.github/tests/fixtures/P091CoordinateLabelReference.java'],check=True,text=True)
            native=subprocess.check_output(['java','-cp',directory,'P091CoordinateLabelReference',*values],text=True).splitlines()
        self.assertEqual(len(values),len(native))
        for value,expected in zip(values,native):
            with self.subTest(value=value):self.assertEqual('W1 · '+expected,coordinate_label('W1',value))
        self.assertEqual('W1 · 23.698590,117.423352',coordinate_label('W1',values[0]))
