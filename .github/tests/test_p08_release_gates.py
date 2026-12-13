import copy
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
sys.path.insert(0, str(Path(__file__).parents[1] / 'scripts'))
import p08_release as admission
from p08_release_smoke import EXPECTED, validate
from p061_real_map import SHA, BYTES


class P08FixedReleaseAdmissionTests(unittest.TestCase):
    def test_activation_accepts_only_its_approval_and_documentation(self):
        admission.allowed(['docs/p0-8-0/report.md', str(admission.APPROVAL)], admission.APPROVAL)
        for paths in ([], ['src/main/AndroidManifest.xml'], ['.github/workflows/p08-release.yml'],
                      [str(admission.PUBLICATION)], ['build.gradle']):
            with self.subTest(paths=paths), self.assertRaises(ValueError):
                admission.allowed(paths, admission.APPROVAL)

    def test_unsigned_or_unreviewed_phase_cannot_authorize_signing(self):
        approved = {'phase': 'F', 'stageAccepted': True, 'fullRegressionPassed': True,
                    'rawJUnitVerified': True, 'visualReviewPassed': True, 'reviewedScreenshots': [{'file': 'actual.png'}]}
        with tempfile.TemporaryDirectory() as folder, patch.object(admission, 'APPROVAL', Path(folder) / 'approval.json'):
            admission.APPROVAL.write_text(json.dumps(approved)); self.assertEqual('F', admission.approval()['phase'])
            for key, value in [('phase', 'E'), ('stageAccepted', False), ('fullRegressionPassed', False),
                               ('rawJUnitVerified', False), ('visualReviewPassed', False), ('reviewedScreenshots', [])]:
                admission.APPROVAL.write_text(json.dumps({**approved, key: value}))
                with self.subTest(key=key), self.assertRaises(ValueError):
                    admission.approval()

    def test_wrong_source_branch_trigger_or_workflow_is_rejected(self):
        good = {'head_sha': 'a' * 40, 'head_branch': admission.BRANCH, 'event': 'push', 'conclusion': 'success',
                'path': '.github/workflows/p08-stage.yml'}
        class Api:
            base = 'https://api.github.com/repos/fixture/repo'
            row = good
            def request(self, url):
                return {'jobs': [{'name': 'stage-validation', 'conclusion': 'success'}]} if '/jobs?' in url else self.row
        api = Api(); admission.accepted_run(api, 1, 'a' * 40, good['path'], 'stage-validation')
        for key, value in [('head_sha', 'b' * 40), ('head_branch', 'main'), ('event', 'pull_request'),
                           ('conclusion', 'failure'), ('path', '.github/workflows/p08-release.yml')]:
            api.row = {**good, key: value}
            with self.subTest(key=key), self.assertRaises(ValueError):
                admission.accepted_run(api, 1, 'a' * 40, good['path'], 'stage-validation')

    def test_missing_actual_validation_job_is_rejected(self):
        class Api:
            base = 'https://api.github.com/repos/fixture/repo'
            def request(self, url):
                return {'jobs': []} if '/jobs?' in url else {'head_sha': 'a' * 40, 'head_branch': admission.BRANCH,
                    'event': 'push', 'conclusion': 'success', 'path': '.github/workflows/p08-stage.yml'}
        with self.assertRaises(ValueError):
            admission.accepted_run(Api(), 1, 'a' * 40, '.github/workflows/p08-stage.yml', 'stage-validation')


class P08RetainedUpgradeGateTests(unittest.TestCase):
    def baseline(self):
        identifier = '06106106-1061-4061-8061-061061061061'
        return {'versionCode': 6781, 'preferences': dict(EXPECTED), 'preferencesSha256': 'p' * 64,
                'database': {'schema': 43, 'counts': {'tracks': 1, 'trackpoints': 1, 'heart_rate_samples': 2}, 'rowsSha256': 'd' * 64},
                'map': {'sha256': SHA, 'bytes': BYTES, 'inode': '42', 'uid': '10001'},
                'mapIndex': {'selected': identifier, 'maps': [{'id': identifier, 'name': 'original.map'}]}, 'mapIndexSha256': 'i' * 64}

    def pair(self):
        before = self.baseline(); after = copy.deepcopy(before); after['versionCode'] = 6782
        return before, after

    def test_actual_p071_identity_and_equal_retained_rows_are_accepted(self):
        validate(*self.pair(), 6782)

    def test_downgrade_wrong_baseline_or_unincremented_version_is_rejected(self):
        for old, new in [(6780, 6782), (6781, 6781), (6781, 6780)]:
            before, after = self.pair(); before['versionCode'] = old; after['versionCode'] = new
            with self.subTest(old=old, new=new), self.assertRaises(ValueError):
                validate(before, after, new)

    def test_lost_raw_gps_heart_settings_or_map_is_rejected(self):
        mutations = [('database', 'rowsSha256', 'changed'), ('database', 'schema', 44),
                     ('preferences', 'bluetoothGPSSensor', 'changed'), ('preferences', 'bluetoothSensor', 'changed'),
                     ('map', 'sha256', 'changed'), ('map', 'inode', 'replaced'), ('mapIndex', 'selected', 'changed')]
        for group, key, value in mutations:
            before, after = self.pair(); after[group][key] = value
            with self.subTest(group=group, key=key), self.assertRaises(ValueError):
                validate(before, after, 6782)

    def test_empty_fixture_cannot_claim_data_retention(self):
        before, after = self.pair()
        before['database']['counts']['trackpoints'] = after['database']['counts']['trackpoints'] = 0
        with self.assertRaises(ValueError):
            validate(before, after, 6782)
