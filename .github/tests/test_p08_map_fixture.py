import copy
import hashlib
import io
import sys
import tempfile
import unittest
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'scripts'))
import p08_map_fixture as fixture


class Response(io.BytesIO):
    status = 200


class Opener:
    def __init__(self, data, status=200):
        self.data, self.status = data, status
    def open(self, request, timeout):
        result = Response(self.data)
        result.status = self.status
        return result


class P08MapFixtureTests(unittest.TestCase):
    def release(self):
        spec = fixture.lock()
        release = {'id': spec['releaseId'], 'tag_name': spec['tag'], 'target_commitish': spec['targetCommit'], 'prerelease': True, 'draft': False}
        assets = [{'name': r['name'], 'size': r['bytes'], 'digest': 'sha256:' + r['sha256'], 'browser_download_url': r['url']} for r in spec['files']]
        return release, assets
    def test_fixed_original_identity_and_original_metadata_digests(self):
        rows = {r['name']: r for r in fixture.lock()['files']}
        self.assertEqual(105834033, rows[fixture.MAP]['bytes'])
        self.assertEqual('5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e', rows[fixture.MAP]['sha256'])
        for name in ('build-manifest.json', 'ATTRIBUTION.txt'):
            self.assertEqual(rows[name]['sha256'], fixture.sha(Path('docs/p0-8-0/evidence/recovery-2026-12-11') / name))
    def test_release_requires_exact_target_type_id_tag_and_all_assets(self):
        release, assets = self.release()
        fixture.validate_release(release, assets)
        for key, wrong in [('id', 1), ('tag_name', 'other'), ('target_commitish', '0'*40), ('prerelease', False)]:
            with self.assertRaises(ValueError): fixture.validate_release({**release, key: wrong}, assets)
        with self.assertRaises(ValueError): fixture.validate_release(release, assets[:-1])
    def test_draft_is_never_a_download_success_even_when_version_inventory_allows_it(self):
        release, assets = self.release(); release['draft'] = True
        fixture.validate_release(release, [], allow_draft=True)
        with self.assertRaises(ValueError): fixture.validate_release(release, assets)
    def test_tampered_duplicate_and_extra_asset_rejected(self):
        release, assets = self.release()
        for key, value in [('size', 1), ('digest', 'sha256:'+'0'*64), ('browser_download_url', 'https://example.com/unpinned')]:
            wrong = copy.deepcopy(assets); wrong[0][key] = value
            with self.assertRaises(ValueError): fixture.validate_release(release, wrong)
        with self.assertRaises(ValueError): fixture.validate_release(release, assets + assets[:1])
        with self.assertRaises(ValueError): fixture.validate_release(release, assets + [{'name': 'app.apk'}])
    def test_untagged_urls_only_allowed_on_exact_unpublished_draft(self):
        release,assets=self.release();release['draft']=True
        assets[0]['browser_download_url']='https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/untagged-da009bd3158d6543f6ac/'+assets[0]['name']
        fixture.validate_release(release,assets,allow_draft=True)
        with self.assertRaises(ValueError):fixture.validate_release({**release,'draft':False},assets,allow_draft=True)
        with self.assertRaises(ValueError):fixture.validate_release({**release,'id':1},assets,allow_draft=True)
        assets[0]['browser_download_url']=assets[0]['browser_download_url'].replace('Runner_Gardenia-06','other-repo')
        with self.assertRaises(ValueError):fixture.validate_release(release,assets,allow_draft=True)
    def test_transport_publishes_only_exact_verified_bytes(self):
        # Tiny transport unit input; deliberately not represented as a map-reader test.
        data = b'transport checksum contract'
        expected = {'bytes': len(data), 'sha256': hashlib.sha256(data).hexdigest()}
        with tempfile.TemporaryDirectory() as temp:
            target = Path(temp)/'data'
            result = fixture.fetch_file('https://example.com/data', target, expected, Opener(data))
            self.assertEqual(data, target.read_bytes()); self.assertEqual(200, result['httpStatus'])
            self.assertEqual(['data'], sorted(p.name for p in Path(temp).iterdir()))
    def test_http_partial_corrupt_and_oversized_downloads_leave_no_files(self):
        expected = {'bytes': 4, 'sha256': hashlib.sha256(b'good').hexdigest()}
        for data, status in [(b'good', 403), (b'goo', 200), (b'evil', 200), (b'good-extra', 200)]:
            with tempfile.TemporaryDirectory() as temp, self.assertRaises(ValueError):
                root = Path(temp)
                try: fixture.fetch_file('https://example.com/data', root/'data', expected, Opener(data, status))
                finally: self.assertEqual([], list(root.iterdir()))
    def test_existing_file_never_overwritten(self):
        with tempfile.TemporaryDirectory() as temp:
            target = Path(temp)/'data'; target.write_bytes(b'user data')
            with self.assertRaises(ValueError): fixture.fetch_file('https://example.com/data', target, {}, Opener(b'bad'))
            self.assertEqual(b'user data', target.read_bytes())
