"""Pinned, non-expiring original-map acquisition. Missing data fails the native gate."""
import hashlib
import json
import os
import re
from pathlib import Path
import tempfile
import urllib.request

from publish_release import GitHub, SafeRedirect

LOCK = Path('.github/p08/map-fixture.json')
MAP = 'RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map'


def lock():
    value = json.loads(LOCK.read_text())
    if value['schema'] != 1 or value['repository'] != 'foxmaybeOI1761640545/Runner_Gardenia-06':
        raise ValueError('Unexpected fixture repository/schema')
    for row in value['files']:
        if Path(row['name']).name != row['name'] or row['url'] != 'https://github.com/' + value['repository'] + '/releases/download/' + value['tag'] + '/' + row['name']:
            raise ValueError('Unexpected fixture path/URL')
    return value


def validate_release(release, assets, allow_draft=False):
    expected = lock()
    if (release.get('id'), release.get('tag_name'), release.get('target_commitish'), release.get('prerelease')) != (expected['releaseId'], expected['tag'], expected['targetCommit'], True):
        raise ValueError('Test-data release identity/type differs')
    if type(release.get('draft')) is not bool:
        raise ValueError('Missing fixture publication state')
    if release.get('draft') and not allow_draft:
        raise ValueError('Original-map fixture is still a Draft; no verified persistent download is available')
    wanted = {row['name']: row for row in expected['files']}
    observed = {row['name']: row for row in assets}
    if len(observed) != len(assets) or not set(observed) <= set(wanted):
        raise ValueError('Duplicate/unexpected fixture asset')
    if not release.get('draft') and set(observed) != set(wanted):
        raise ValueError('Published fixture is incomplete')
    for name, asset in observed.items():
        row = wanted[name]
        url=asset.get('browser_download_url','')
        # GitHub assigns an untagged URL while this exact release remains a Draft.
        # It is never accepted by download(), and published assets still need the pinned URL.
        draft_url=allow_draft and release['draft'] and re.fullmatch('https://github\\.com/'+re.escape(expected['repository'])+'/releases/download/untagged-[0-9a-f]+/'+re.escape(name),url)
        if (asset.get('size'), asset.get('digest')) != (row['bytes'], 'sha256:' + row['sha256']) or not (url==row['url'] or draft_url):
            raise ValueError('Fixture asset metadata differs: ' + name)
    return expected


def sha(path):
    with path.open('rb') as source:
        return hashlib.file_digest(source, 'sha256').hexdigest()


def fetch_file(url, target, expected, opener, headers=None):
    """Stream to an owned temporary file; publish only fully verified bytes."""
    if target.exists():
        raise ValueError('Refusing to overwrite an existing fixture: ' + str(target))
    temporary = None
    try:
        with tempfile.NamedTemporaryFile(dir=target.parent, prefix='.fixture-', delete=False) as output:
            temporary = Path(output.name)
            request = urllib.request.Request(url, headers=headers or {})
            with opener.open(request, timeout=120) as response:
                if response.status != 200:
                    raise ValueError('Fixture download HTTP ' + str(response.status))
                count = 0
                digest = hashlib.sha256()
                while block := response.read(1024 * 1024):
                    count += len(block)
                    if count > expected['bytes']:
                        raise ValueError('Fixture download exceeds pinned byte count')
                    output.write(block)
                    digest.update(block)
            if count != expected['bytes'] or digest.hexdigest() != expected['sha256']:
                raise ValueError('Fixture downloaded bytes/SHA-256 differ')
        # Hard-link publication is exclusive; an existing target is never replaced.
        os.link(temporary, target)
        return {'name': target.name, 'bytes': count, 'sha256': digest.hexdigest(), 'httpStatus': 200}
    finally:
        if temporary is not None:
            temporary.unlink(missing_ok=True)


def verify_local(directory):
    expected = lock()
    for row in expected['files']:
        path = directory / row['name']
        if path.stat().st_size != row['bytes'] or sha(path) != row['sha256']:
            raise ValueError('Local fixture size/SHA-256 differs: ' + row['name'])
    manifest = json.loads((directory / 'build-manifest.json').read_text())
    data = next(row for row in expected['files'] if row['name'] == MAP)
    if manifest['map'] != {'filename': MAP, 'bytes': data['bytes'], 'sha256': data['sha256']}:
        raise ValueError('Original build manifest identity differs')
    if manifest['mapsforge_reader_version'] != '0.25.0' or manifest['mapsforge_writer_version'] != '0.25.0':
        raise ValueError('Original Reader/Writer version differs')
    attribution = (directory / 'ATTRIBUTION.txt').read_text()
    if 'OpenStreetMap contributors' not in attribution or 'ODbL' not in attribution:
        raise ValueError('Original attribution missing')
    return {'mapBytes': data['bytes'], 'mapSha256': data['sha256'], 'allPinnedFilesVerified': True}


def download(directory):
    api = GitHub()
    expected = lock()
    release = api.request(api.base + '/releases/' + str(expected['releaseId']))
    assets = api.assets(release)
    validate_release(release, assets)
    directory.mkdir(parents=True, exist_ok=True)
    if any((directory / row['name']).exists() for row in expected['files']):
        raise ValueError('Use a fresh destination directory for independent fixture download')
    opened = urllib.request.build_opener(SafeRedirect())
    headers = {'Authorization': 'Bearer ' + api.token, 'User-Agent': 'Runner-Gardenia-fixture', 'Accept': 'application/octet-stream'}
    rows = []
    try:
        for row in expected['files']:
            asset = next(asset for asset in assets if asset['name'] == row['name'])
            if asset['url'] != api.base + '/releases/assets/' + str(asset['id']):
                raise ValueError('Unexpected asset API destination')
            rows.append({**fetch_file(asset['url'], directory / row['name'], row, opened, headers), 'assetId': asset['id'], 'pinnedUrl': row['url']})
        result = {'source': os.environ.get('GITHUB_SHA'), 'releaseId': release['id'], 'tag': expected['tag'], 'files': rows, **verify_local(directory)}
        destination = Path('build/reports/p08-fixture')
        destination.mkdir(parents=True, exist_ok=True)
        (destination / 'download.json').write_text(json.dumps(result, indent=2) + '\n')
        print(json.dumps(result, indent=2))
        return result
    except BaseException:
        for row in rows:
            (directory / row['name']).unlink(missing_ok=True)
        raise


if __name__ == '__main__':
    import argparse
    parser = argparse.ArgumentParser()
    parser.add_argument('command', choices=['download', 'verify'])
    parser.add_argument('directory', type=Path)
    args = parser.parse_args()
    if args.command == 'download':
        download(args.directory)
    else:
        print(json.dumps(verify_local(args.directory)))
