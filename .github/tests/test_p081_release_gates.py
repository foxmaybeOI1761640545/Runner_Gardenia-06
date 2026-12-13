"""Fail-closed final version, test and signed upgrade admissions; original tests intact."""
import copy
import json
from pathlib import Path
import sys
import unittest
sys.path.insert(0,str(Path('.github/scripts').resolve()))
import p081_version as version
from p081_release import validate_counts, allowed
from p081_upgrade import validate, MAP_SHA, MAP_BYTES, ROUTE_ID
from unittest.mock import patch

class P081VersionGateTest(unittest.TestCase):
    def setUp(self):
        self.text=version.git('show','89d5f80b766ec53e79bd2a30212ca37ece697889:version.properties')+'\n';self.ledger=json.loads(version.git('show','89d5f80b766ec53e79bd2a30212ca37ece697889:release-ledger.json'))
        self.previous=json.loads(version.git('show',version.BASE+':release-ledger.json'))
        self.audit=json.loads(version.AUDIT.read_text());self.historical=json.loads(version.AUDIT.with_name('historical-allocations.json').read_text())
    def verify(self):return version.validate(self.text,self.ledger,self.previous,self.audit,self.historical)
    def test_audited_unique_monotonic_assignment(self):self.assertEqual(6783,self.verify())
    def test_old_or_conflicting_code_rejected(self):
        self.text=self.text.replace('6783','6782')
        with self.assertRaises(ValueError):self.verify()
    def test_version_name_and_full_identity_must_match(self):
        self.text=self.text.replace('VERSION_NAME_FULL=v0.1.0-p0.8.1','VERSION_NAME_FULL=v0.1.0-p0.8.1-other')
        with self.assertRaises(ValueError):self.verify()
    def test_historical_ledger_cannot_change(self):
        self.ledger['allocations'][0]['versionCode']=6700
        with self.assertRaises(ValueError):self.verify()
    def test_duplicate_code_rejected(self):
        self.ledger['allocations'][-1]['versionCode']=6782
        with self.assertRaises(ValueError):self.verify()
    def test_high_water_and_series_consistency(self):
        self.ledger['seriesHighWater']['v0.1.0-p0.8.']=2
        with self.assertRaises(ValueError):self.verify()
    def test_new_remote_allocation_blocks_reservation(self):
        self.audit['codeEvidence'].append({'code':6783})
        with self.assertRaises(ValueError):self.verify()
    def test_unpublished_historical_assignment_blocks_reservation(self):
        self.historical['maximumObservedCode']=6783
        with self.assertRaises(ValueError):self.verify()

class P081ExecutionGateTest(unittest.TestCase):
    def setUp(self):
        self.jvm={'tests':343,'executed':343,'passed':343,'failures':0,'errors':0,'skipped':0}
        self.native={'tests':600,'executed':599,'passed':599,'failures':0,'errors':0,'skipped':1}
        self.skips=[('de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest','recording_stopGPS_noop')]
    def test_actual_complete_count_and_only_original_skip(self):validate_counts(self.jvm,self.native,self.skips)
    def test_missing_or_failed_cases_rejected(self):
        for field,value in [('tests',342),('passed',342),('failures',1),('errors',1),('skipped',1)]:
            with self.subTest(field=field):
                bad={**self.jvm,field:value}
                with self.assertRaises(ValueError):validate_counts(bad,self.native,self.skips)
    def test_new_or_changed_skip_rejected(self):
        with self.assertRaises(ValueError):validate_counts(self.jvm,self.native,[('NewTest','ignored')])
    def test_activation_cannot_change_product_or_test_or_version(self):
        for path in ('src/main/App.java','src/test/OriginalTest.java','version.properties','release-ledger.json','.github/workflows/p081-release.yml'):
            with self.subTest(path=path),patch('p081_release.git',return_value=path):
                with self.assertRaises(ValueError):allowed('a'*40,'b'*40,'.github/p081/release-approval.json')

class P081UpgradeGateTest(unittest.TestCase):
    def setUp(self):
        self.before={'versionCode':6782,'database':{'schema':43,'counts':{'tracks':2,'trackpoints':88,'heart_rate_samples':80},'rowsSha256':'db'},'privateFiles':{'routes':'bytes'},'preferences':{'gardenia_theme_family':'precision'},'preferencesSha256':'prefs','map':{'sha256':MAP_SHA,'bytes':MAP_BYTES},'routeSelection':{'schema':1,'phase':'SELECTED','route':ROUTE_ID},'publicGpx':'gpx'}
        self.after=copy.deepcopy(self.before);self.after['versionCode']=6783
    def test_retained_public_p080_upgrade_accepted(self):validate(self.before,self.after,6783)
    def test_same_or_wrong_baseline_version_rejected(self):
        self.before['versionCode']=6781
        with self.assertRaises(ValueError):validate(self.before,self.after,6783)
    def test_each_retained_payload_change_blocks_release(self):
        for key in ('database','privateFiles','preferences','preferencesSha256','map','routeSelection','publicGpx'):
            with self.subTest(key=key):
                after={**self.after,key:None}
                with self.assertRaises(ValueError):validate(self.before,after,6783)
    def test_empty_baseline_cannot_fake_data_retention(self):
        self.before['database']['counts']['trackpoints']=0;self.after=copy.deepcopy(self.before);self.after['versionCode']=6783
        with self.assertRaises(ValueError):validate(self.before,self.after,6783)

if __name__=='__main__':unittest.main()
