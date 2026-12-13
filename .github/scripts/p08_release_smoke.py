"""P071 -> P08 install-r with exact pre/post retained data, then original and new R8 UI."""
import hashlib
import json
import os
from pathlib import Path
import re
import sqlite3
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import p071_runtime
import p061_signed_real_map
from p071_release_smoke import navigation_adapter
from p071_theme_ui import capture as themes
from p071_signed_back import save
from p08_version import VERSION
from p061_real_map import SHA, BYTES
from p08_signed_routes import capture as routes

PACKAGE = 'com.fox.runner'
OLD_SOURCE = '857c744321825a2656d77f45d57c6e43b4334962'
OLD_SHA = '1c68922da5052c8b9dc224194e719116ccfafd616905f00d6909b837ebd82759'
EXPECTED = {'statsUnits': 'METRIC', 'statsRate': 'SPEED', 'gardenia_theme_family': 'precision',
            'bluetoothSensor': 'AA:BB:CC:DD:EE:FF', 'p0_hr_connection_enabled': 'true',
            'p0_hr_auto_reconnect': 'false', 'bluetoothGPSSensor': 'NONE', 'minRecordingIntervalV2': '7'}


def validate(before, after, code):
    if before['versionCode'] != 6781 or after['versionCode'] != code or code <= 6781:
        raise ValueError('Actual install-r did not upgrade the published P071')
    for key in ('database', 'preferences', 'preferencesSha256', 'map', 'mapIndex', 'mapIndexSha256'):
        if before[key] != after[key]:
            raise ValueError('Actual install-r changed retained data: ' + key)
    if before['preferences'] != EXPECTED or before['database']['schema'] != 43 or before['map']['sha256'] != SHA or before['map']['bytes'] != BYTES:
        raise ValueError('Baseline retained fixture identity differs')
    if before['database']['counts'] != {'tracks': 1, 'trackpoints': 1, 'heart_rate_samples': 2}:
        raise ValueError('Actual baseline GPS/HR fixture did not exist before upgrade')
    identifier = '06106106-1061-4061-8061-061061061061'
    if before['mapIndex']['selected'] != identifier or [v['id'] for v in before['mapIndex']['maps']] != [identifier]:
        raise ValueError('Baseline map index/selection is not unambiguous')


def run():
    info = json.loads(Path('dist/build-info.json').read_text()); apk = Path('dist/RunnerGardenia-P0-Release.apk').resolve()
    output = Path('build/reports/p08-release-smoke'); output.mkdir(parents=True, exist_ok=True)
    original_subprocess = p071_runtime.subprocess; original_real = p061_signed_real_map.capture; retained = {}

    def snapshot(prefix, label):
        def adb(*args):
            result = original_subprocess.run(prefix + list(map(str, args)), text=True, capture_output=True, timeout=90, check=True)
            return result.stdout.strip()
        base = '/data/user/0/' + PACKAGE
        raw_pref = adb('shell', 'cat', base + '/shared_prefs/' + PACKAGE + '_preferences.xml')
        prefs = {n.get('name'): n.text if n.tag == 'string' else n.get('value') for n in ET.fromstring(raw_pref)}
        folder = base + '/files/offline-maps/'; map_file = folder + '06106106-1061-4061-8061-061061061061.map'
        raw_index = adb('shell', 'cat', folder + 'index.json')
        with tempfile.TemporaryDirectory(prefix='p08-upgrade-retained-', dir=os.environ['RUNNER_TEMP']) as directory:
            adb('pull', base + '/databases/', directory)
            matches = list(Path(directory).rglob('database.db'))
            if len(matches) != 1:
                raise ValueError('Actual pre/post install database missing')
            with sqlite3.connect(matches[0]) as db:
                data = {name: db.execute('SELECT * FROM ' + name + ' ORDER BY _id').fetchall()
                        for name in ('tracks', 'trackpoints', 'heart_rate_samples')}
                schema = db.execute('PRAGMA user_version').fetchone()[0]
        raw_db = json.dumps(data, default=lambda x: x.hex() if isinstance(x, bytes) else str(x), sort_keys=True).encode()
        version = re.findall(r'\bversionCode=(\d+)\b', adb('shell', 'dumpsys', 'package', PACKAGE))
        if len(set(version)) != 1:
            raise ValueError('Installed package version is ambiguous')
        result = {'versionCode': int(version[0]), 'database': {'schema': schema,
                  'counts': {name: len(rows) for name, rows in data.items()}, 'rowsSha256': hashlib.sha256(raw_db).hexdigest()},
                  'preferences': {key: prefs.get(key) for key in EXPECTED},
                  'preferencesSha256': hashlib.sha256(raw_pref.encode()).hexdigest(),
                  'mapIndex': json.loads(raw_index), 'mapIndexSha256': hashlib.sha256(raw_index.encode()).hexdigest(),
                  'map': {'sha256': adb('shell', 'sha256sum', map_file).split()[0],
                          'bytes': int(adb('shell', 'stat', '-c', '%s', map_file)),
                          'inode': adb('shell', 'stat', '-c', '%i', map_file),
                          'uid': adb('shell', 'stat', '-c', '%u', map_file)}}
        (output / (label + '.json')).write_text(json.dumps(result, indent=2) + '\n')
        return result

    class ObservedSubprocess:
        def __getattr__(self, name):
            return getattr(original_subprocess, name)

        def run(self, args, *positional, **kwargs):
            values = list(map(str, args)) if isinstance(args, (list, tuple)) else []
            installing = 'install' in values and '-r' in values and values[-1] == str(apk)
            if installing:
                if retained:
                    raise ValueError('New APK must be installed exactly once over the existing baseline')
                prefix = values[:values.index('install')]
                retained['before'] = snapshot(prefix, 'before-install-r')
            result = original_subprocess.run(args, *positional, **kwargs)
            if installing:
                if result.returncode != 0:
                    raise ValueError('Actual adb install-r failed')
                retained['after'] = snapshot(prefix, 'after-install-r')
                validate(retained['before'], retained['after'], info['versionCode'])
            return result

    def capture_all(device, dump, screenshot, tap, start, folder):
        original_real(device, dump, screenshot, tap, start, folder)
        routes(device, dump, screenshot, tap, start, folder)

    def native(device, dump, screenshot, tap, start, folder):
        themes(device, dump, screenshot, tap, start, folder, version=VERSION)

    try:
        # Only this module reference is proxied. Other helpers retain the original subprocess module.
        p071_runtime.subprocess = ObservedSubprocess()
        p061_signed_real_map.capture = capture_all
        p071_runtime.run(post_verify=native, baseline_spec=(OLD_SOURCE, 6781, OLD_SHA), map_validation=True,
                          capture_adapter=navigation_adapter, output_name='p08-release-smoke', preserve_gps_preferences=True)
        save()
        if set(retained) != {'before', 'after'}:
            raise ValueError('No actual observed pre/post install-r')
        proof = {'passed': True, 'source': info['commit'], 'apkSha256': info['apkSha256'], 'api': 35,
                 'baselineSource': OLD_SOURCE, 'baselineApkSha256': OLD_SHA, 'upgradeFromVersionCode': 6781,
                 'versionCode': info['versionCode'], 'installMode': 'adb install -r', 'uninstalled': False,
                 'dataCleared': False, 'before': retained['before'], 'after': retained['after'],
                 'scope': 'Synthetic retained data on a disposable AOSP API35 device; no real user data accessed'}
        Path('dist/p08-upgrade-retention.json').write_text(json.dumps(proof, indent=2) + '\n')
        (output / 'upgrade-retention.json').write_text(json.dumps(proof, indent=2) + '\n')
    finally:
        p071_runtime.subprocess = original_subprocess
        p061_signed_real_map.capture = original_real


if __name__ == '__main__':
    run()
