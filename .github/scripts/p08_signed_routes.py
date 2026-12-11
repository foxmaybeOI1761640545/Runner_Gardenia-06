"""Actual optimized signed APK: SAF GPX, shared GNSS, independent following and retained data."""
import hashlib
import io
import json
import os
from pathlib import Path
import re
import sqlite3
import tempfile
import threading
import time
import zipfile
import xml.etree.ElementTree as ET
from p061_real_map import SHA, BYTES
from p06_release_map_ui import png_pixels
from p08_native_palette import validate as palette

PACKAGE = 'com.fox.runner'
TITLE = 'P08 Guangzhou signed route'
FAMILIES = [('precision', 'Precision Pro'), ('quiet', 'Quiet Minimal'),
            ('explorer', 'Outdoor Explorer'), ('neon', 'Neon Pulse')]
SCENARIOS = {'import-preview', 'library-imported', 'detail-selected', 'following', 'paused', 'resumed',
             'ended', 'new-process-paused', 'explicit-resume', 'static-position', 'static-pan',
             'static-no-auto-recenter', 'static-recenter', 'static-recreated', 'workout-following',
             'follow-ended-workout-recording', 'workout-ended-route-retained'} | {
                 'home-' + family + '-' + mode for family, _ in FAMILIES for mode in ('light', 'dark')}


def digest(raw):
    return hashlib.sha256(raw).hexdigest()


def wait(predicate, message, seconds=30):
    until = time.monotonic() + seconds
    while time.monotonic() < until:
        value = predicate()
        # Existing leaf nodes have false ElementTree truthiness; absence is None.
        if isinstance(value, ET.Element) or value:
            return value
        time.sleep(.25)
    raise ValueError('Signed P08 native acceptance timed out: ' + message)


def rgb565_color(rgb):
    # Mapsforge 0.25 AndroidGraphicFactory uses RGB_565 unless
    # Parameters.ANDROID_32BIT_COLOR is enabled; production keeps its false default.
    # Normalize through the actual 5/6/5 channel precision, without a color tolerance.
    return tuple(round(round(channel * levels / 255) * 255 / levels)
                 for channel, levels in zip(rgb, (31, 63, 31)))


def position_marker_pixels(raw, canvas_bounds):
    left, top, right, bottom = canvas_bounds
    coords = [(x, y) for y in range(top + 3, bottom - 3, 3)
              for x in range(left + 3, right - 3, 3)]
    # OfflineMapView paint remains 0xff9b3dc8. Its native RGB565 output is exact.
    expected = rgb565_color((155, 61, 200))
    hits = [point for point, color in zip(coords, png_pixels(raw, coords)) if color == expected]
    if len(hits) < 10:
        raise ValueError('Actual signed shared-GPS marker is missing')
    return {'x': sum(x for x, _ in hits) / len(hits), 'y': sum(y for _, y in hits) / len(hits),
            'centerX': (left + right) / 2, 'centerY': (top + bottom) / 2, 'pixels': len(hits)}


def centered(proof):
    if abs(proof['x'] - proof['centerX']) > 8 or abs(proof['y'] - proof['centerY']) > 8:
        raise ValueError('Explicit recenter did not center the actual shared position')


def capture(device, dump, screenshot, tap, start, output):
    info = json.loads(Path('dist/build-info.json').read_text()); rows = []
    base = '/data/user/0/' + PACKAGE
    pref = base + '/shared_prefs/' + PACKAGE + '_preferences.xml'
    scales = ('window_animation_scale', 'transition_animation_scale', 'animator_duration_scale')
    saved_scales = {k: device('shell', 'settings', 'get', 'global', k) for k in scales}
    saved_mode = device('shell', 'cmd', 'uimode', 'night').split(':')[-1].strip()
    palettes = {r['id']: r for r in json.loads(Path('src/main/assets/gardenia-theme-tokens.json').read_text())['themes']}
    stop = threading.Event(); moving = threading.Event(); errors = []; route_file = None

    def focus():
        return next((line.strip() for line in device('shell', 'dumpsys', 'window').splitlines() if 'mCurrentFocus=' in line), '')

    def bounds(node):
        values = list(map(int, re.findall(r'\d+', node.get('bounds', ''))))
        if len(values) != 4 or values[2] <= values[0] or values[3] <= values[1]:
            raise ValueError('Signed route native control is not visible')
        return values

    def click(node):
        left, top, right, bottom = bounds(node)
        device('shell', 'input', 'tap', str((left + right) // 2), str((top + bottom) // 2)); time.sleep(.25)

    def page(activity, identity):
        def ready():
            tree = dump()
            if activity in focus() and any(n.get('resource-id') == PACKAGE + ':id/' + identity for n in tree.iter('node')):
                return tree
            if activity == 'P0Activity' and identity == 'p08_home_routes' and 'P0Activity' in focus():
                # The four original layouts deliberately scroll at larger font sizes.
                device('shell', 'input', 'swipe', '360', '1100', '360', '450', '180')
            return None
        return wait(ready, activity + '/' + identity)

    def value(identity):
        tree = dump()
        result = next((n.get('text', '') for n in tree.iter('node') if n.get('resource-id') == PACKAGE + ':id/' + identity), '')
        if not result and identity == 'p0_recording_state' and 'P0Activity' in focus():
            device('shell', 'input', 'swipe', '360', '400', '360', '1200', '180')
        return result

    def text(label):
        def locate():
            return next((n for n in dump().iter('node') if n.get('text') == label), None)
        click(wait(locate, 'native text ' + label))

    def preferences():
        return {n.get('name'): n.text if n.tag == 'string' else n.get('value') for n in ET.fromstring(device('shell', 'cat', pref))}

    def home(restart=False):
        if restart:
            device('shell', 'am', 'force-stop', PACKAGE)
            device('shell', 'am', 'start', '-W', '-f', '0x10008000', '-n', PACKAGE + '/de.dennisguse.opentracks.introduction.IntroductionActivity')
        else:
            tap('p04_nav_run')
        for _ in range(10):
            tree = dump()
            if 'P0Activity' in focus() and any(n.get('resource-id') == PACKAGE + ':id/p0_title' for n in tree.iter('node')):
                return
            device('shell', 'input', 'swipe', '360', '400', '360', '1200', '180'); time.sleep(.2)
        raise ValueError('Actual signed P08 Home unavailable')

    def detail():
        tap('p08_home_routes'); page('RouteLibraryActivity', 'p08_library_import'); text(TITLE)
        page('RouteDetailActivity', 'p08_detail_name')
        wait(lambda: value('p08_detail_name') == TITLE, 'verified imported route detail')

    def back_home():
        device('shell', 'input', 'keyevent', '4'); page('RouteLibraryActivity', 'p08_library_import')
        device('shell', 'input', 'keyevent', '4'); home()

    def state():
        raw = device('shell', 'cat', base + '/files/route-follow/state.json', check=False)
        return json.loads(raw) if raw.startswith('{') else None

    def phase(expected):
        def observed():
            current = state()
            return current if current is not None and current.get('phase') == expected else None
        result = wait(observed, expected + ' persisted')
        if set(result) != {'schema', 'phase', 'route'} or result['schema'] != 1:
            raise ValueError('Follow state contains unexpected stale position/progress fields')
        return result

    def route_sha():
        return device('shell', 'sha256sum', route_file).split()[0]

    def database():
        with tempfile.TemporaryDirectory(prefix='p08-signed-db-', dir=os.environ['RUNNER_TEMP']) as temp:
            device('pull', base + '/databases/', temp, timeout=60)
            paths = list(Path(temp).rglob('database.db'))
            if len(paths) != 1:
                raise ValueError('Signed P08 database missing')
            with sqlite3.connect(paths[0]) as db:
                if db.execute('PRAGMA user_version').fetchone()[0] != 43:
                    raise ValueError('P08 changed schema43')
                data = {name: db.execute('SELECT * FROM ' + name + ' ORDER BY _id').fetchall()
                        for name in ('tracks', 'trackpoints', 'heart_rate_samples')}
                retained = {name: db.execute('SELECT * FROM ' + name + (' WHERE _id=991001' if name == 'tracks' else ' WHERE trackid=991001') + ' ORDER BY _id').fetchall()
                            for name in ('tracks', 'trackpoints', 'heart_rate_samples')}
                latest = db.execute('SELECT _id FROM tracks ORDER BY _id DESC LIMIT 1').fetchone()[0]
                gps = db.execute('SELECT COUNT(*) FROM trackpoints WHERE trackid=? AND latitude IS NOT NULL AND type=0', (latest,)).fetchone()[0]
            encode = lambda v: json.dumps(v, default=lambda x: x.hex() if isinstance(x, bytes) else str(x), sort_keys=True).encode()
            return {'allSha256': digest(encode(data)), 'oldSha256': digest(encode(retained)),
                    'tracks': len(data['tracks']), 'latestTrack': latest, 'latestGpsPoints': gps,
                    'retainedGpsPoints': len(retained['trackpoints']), 'retainedRawHeartSamples': len(retained['heart_rate_samples'])}

    def baseline_map():
        folder = base + '/files/offline-maps/'; identifier = '06106106-1061-4061-8061-061061061061'
        index = json.loads(device('shell', 'cat', folder + 'index.json'))
        entry = next((r for r in index['maps'] if r['id'] == identifier), None)
        file = folder + identifier + '.map'
        result = {'entry': entry, 'bytes': int(device('shell', 'stat', '-c', '%s', file)),
                  'inode': device('shell', 'stat', '-c', '%i', file), 'sha256': device('shell', 'sha256sum', file).split()[0]}
        if entry is None or result['bytes'] != BYTES or result['sha256'] != SHA:
            raise ValueError('Actual P071 retained private map was lost/modified')
        return result

    def photo(name, activity, identity):
        tree = page(activity, identity); time.sleep(.4); tree = page(activity, identity)
        filename = 'p08-signed-' + name; screenshot(filename)
        raw = (output / (filename + '.png')).read_bytes(); xml = ET.tostring(tree, encoding='utf-8')
        family = preferences()['gardenia_theme_family']
        mode = device('shell', 'cmd', 'uimode', 'night').split(':')[-1].strip()
        if mode not in ('yes', 'no'):
            raise ValueError('Signed P08 screenshots require explicit test-device appearance')
        row = {'file': filename + '.png', 'scenario': name, 'sha256': digest(raw), 'native': True,
               'nativeWindowFile': filename + '.xml', 'nativeWindowSha256': digest(xml), 'focusedWindow': focus(),
               'theme': family, 'mode': 2 if mode == 'yes' else 1, 'page': activity, 'requiredNativeId': identity}
        palette(raw, row, palettes); (output / row['nativeWindowFile']).write_bytes(xml); rows.append(row)
        print('Actual signed P08 native scene ' + name, flush=True)
        return raw, tree

    def marker(raw, tree):
        node = next(n for n in tree.iter('node') if n.get('resource-id') == PACKAGE + ':id/p08_map_container')
        return position_marker_pixels(raw, bounds(node))

    def follow():
        tap('p08_follow_start_pause'); phase('FOLLOWING')
        wait(lambda: 'Following the planned route' in value('p08_follow_status'), 'fresh following result')

    def feed():
        try:
            step = 0
            while not stop.is_set():
                step = min(step + 1, 20) if moving.is_set() else 0
                device('emu', 'geo', 'fix', '113.2644', str(23.1292 + step * .000018), '12', '8', '4')
                stop.wait(1)
        except Exception as error:
            errors.append(str(error))

    thread = threading.Thread(target=feed)
    try:
        for key in scales:
            device('shell', 'settings', 'put', 'global', key, '0')
            if float(device('shell', 'settings', 'get', 'global', key)) != 0:
                raise ValueError('Signed test-device window animations remain enabled')
        device('shell', 'cmd', 'uimode', 'night', 'no'); home(True)
        tap('p03_settings'); text('Theme and appearance'); text('Precision Pro')
        wait(lambda: preferences().get('gardenia_theme_family') == 'precision', 'actual Precision preference')
        device('shell', 'input', 'keyevent', '4'); home()
        thread.start(); before = database(); map_before = baseline_map()
        gps_preferences = {key: preferences().get(key) for key in ('bluetoothGPSSensor', 'minRecordingIntervalV2')}
        filename = 'P08-Guangzhou.gpx'; gpx = output / filename
        gpx.write_text('''<?xml version="1.0" encoding="UTF-8"?>
<gpx xmlns="http://www.topografix.com/GPX/1/1" version="1.1" creator="Runner Gardenia isolated signed acceptance">
<trk><name>P08 Guangzhou signed route</name><desc>Synthetic planned geometry, not a recorded workout</desc>
<trkseg><trkpt lat="23.1291" lon="113.2644"><name>Test start</name></trkpt><trkpt lat="23.1298" lon="113.2644"/></trkseg>
<trkseg><trkpt lat="23.1310" lon="113.2660"><name>Test checkpoint</name></trkpt><trkpt lat="23.1316" lon="113.2660"/></trkseg>
</trk></gpx>''')
        device('push', gpx, '/sdcard/Download/' + filename)
        tap('p08_home_routes'); page('RouteLibraryActivity', 'p08_library_import'); tap('p08_library_import')
        page('RouteImportActivity', 'p08_import_choose'); tap('p08_import_choose')
        until = time.monotonic() + 30
        while time.monotonic() < until:
            nodes = list(dump().iter('node')); file = next((n for n in nodes if n.get('text') == filename), None)
            if file is not None:
                click(file); break
            drawer = next((n for n in nodes if n.get('content-desc') in ('Show roots', 'Open navigation drawer')), None)
            if drawer is not None:
                click(drawer); text('Downloads')
            else:
                downloads = next((n for n in nodes if n.get('text') == 'Downloads'), None)
                if downloads is not None:
                    click(downloads)
            time.sleep(.3)
        else:
            raise ValueError('Actual DocumentsUI did not offer P08 GPX')
        wait(lambda: 'Found 1 routes' in value('p08_import_status'), 'actual SAF GPX preview')
        box = wait(lambda: next((n for n in dump().iter('node') if n.get('class') == 'android.widget.CheckBox' and TITLE in n.get('text', '')), None), 'actual GPX candidate')
        if box.get('checked') != 'true':
            click(box)
        photo('import-preview', 'RouteImportActivity', 'p08_import_commit'); tap('p08_import_commit')
        wait(lambda: '1 routes saved and verified' in value('p08_import_status'), 'actual verified route commit')
        tap('p08_import_choose'); page('RouteLibraryActivity', 'p08_library_import')
        photo('library-imported', 'RouteLibraryActivity', 'p08_library_import')
        files = [p for p in device('shell', 'find', base + '/files/route-library/routes', '-name', '*.route').splitlines() if p.endswith('.route')]
        if len(files) != 1:
            raise ValueError('Signed GPX import did not create exactly one independent route')
        route_file = files[0]; imported_sha = route_sha(); device('shell', 'rm', '/sdcard/Download/' + filename)
        text(TITLE); page('RouteDetailActivity', 'p08_detail_name'); tap('p08_follow_select'); phase('SELECTED')
        photo('detail-selected', 'RouteDetailActivity', 'p08_follow_status')
        follow(); photo('following', 'RouteDetailActivity', 'p08_follow_metrics')
        tap('p08_follow_start_pause'); phase('PAUSED'); photo('paused', 'RouteDetailActivity', 'p08_follow_status')
        follow(); photo('resumed', 'RouteDetailActivity', 'p08_follow_status')
        tap('p08_follow_end'); phase('ENDED'); photo('ended', 'RouteDetailActivity', 'p08_follow_status')
        follow(); home(True); detail(); paused = phase('PAUSED')
        if 'paused' not in value('p08_follow_status').lower() or re.search(r'Progress:\s*\d', value('p08_follow_metrics')):
            raise ValueError('New signed process restored stale following/progress')
        photo('new-process-paused', 'RouteDetailActivity', 'p08_follow_status')
        follow(); photo('explicit-resume', 'RouteDetailActivity', 'p08_follow_status')
        if route_sha() != imported_sha or database()['allSha256'] != before['allSha256']:
            raise ValueError('Idle import/following changed route bytes or formal workout data')
        tap('p08_detail_map'); page('RouteMapActivity', 'p08_map_container')
        wait(lambda: 'Current GPS position available' in value('p08_map_position_status'), 'shared fresh static GPS')
        tap('p08_map_locate'); time.sleep(2)
        initial = marker(*photo('static-position', 'RouteMapActivity', 'p08_map_credit')); centered(initial)
        canvas = next(n for n in dump().iter('node') if n.get('resource-id') == PACKAGE + ':id/p08_map_container')
        left, top, right, bottom = bounds(canvas)
        device('shell', 'input', 'swipe', str((left + right) // 2), str((top + bottom) // 2), str(int(left + (right - left) * .68)), str((top + bottom) // 2), '300'); time.sleep(1)
        panned = marker(*photo('static-pan', 'RouteMapActivity', 'p08_map_credit'))
        if abs(panned['x'] - initial['x']) < 40:
            raise ValueError('Actual signed touch pan did not move the camera')
        time.sleep(2); held = marker(*photo('static-no-auto-recenter', 'RouteMapActivity', 'p08_map_credit'))
        if abs(held['x'] - panned['x']) > 8 or abs(held['y'] - panned['y']) > 8:
            raise ValueError('New shared GPS fixes stole the manually panned viewport')
        tap('p08_map_locate'); time.sleep(1); recentered = marker(*photo('static-recenter', 'RouteMapActivity', 'p08_map_credit')); centered(recentered)
        device('shell', 'cmd', 'uimode', 'night', 'yes'); time.sleep(1)
        recreated = marker(*photo('static-recreated', 'RouteMapActivity', 'p08_map_credit')); centered(recreated)
        device('shell', 'cmd', 'uimode', 'night', 'no'); time.sleep(1)
        device('shell', 'input', 'keyevent', '4'); page('RouteDetailActivity', 'p08_follow_status'); back_home()
        for family, label in FAMILIES:
            tap('p03_settings'); text('Theme and appearance'); text(label)
            wait(lambda: preferences().get('gardenia_theme_family') == family, 'actual theme preference')
            device('shell', 'input', 'keyevent', '4'); home()
            for mode in ('light', 'dark'):
                device('shell', 'cmd', 'uimode', 'night', 'no' if mode == 'light' else 'yes')
                home(True); detail(); phase('PAUSED'); follow(); back_home()
                photo('home-' + family + '-' + mode, 'P0Activity', 'p08_home_routes')
        tap('p03_settings'); text('Theme and appearance'); text('Precision Pro')
        wait(lambda: preferences().get('gardenia_theme_family') == 'precision', 'Precision before formal workout')
        device('shell', 'input', 'keyevent', '4'); home(); device('shell', 'cmd', 'uimode', 'night', 'no')
        if database()['allSha256'] != before['allSha256']:
            raise ValueError('Idle theme/restart/following produced a formal workout')
        moving.set(); tap('p0_start'); wait(lambda: 'Recording' in value('p0_recording_state'), 'formal workout start')
        time.sleep(15); active = database()
        if active['tracks'] != before['tracks'] + 1 or active['latestGpsPoints'] < 2:
            raise ValueError('Actual signed formal GPS recording failed')
        phase('FOLLOWING'); photo('workout-following', 'P0Activity', 'p08_home_routes')
        detail(); tap('p08_follow_end'); phase('ENDED'); back_home()
        if 'Recording' not in value('p0_recording_state') or database()['latestTrack'] != active['latestTrack']:
            raise ValueError('Ending following ended or replaced the formal workout')
        photo('follow-ended-workout-recording', 'P0Activity', 'p08_home_routes')
        detail(); follow(); back_home(); tap('p0_finish'); wait(lambda: 'Finished' in value('p0_recording_state'), 'formal workout finish')
        phase('FOLLOWING'); moving.clear(); time.sleep(1)
        photo('workout-ended-route-retained', 'P0Activity', 'p08_home_routes')
        after = database(); map_after = baseline_map()
        if after['oldSha256'] != before['oldSha256'] or after['retainedGpsPoints'] != 1 or after['retainedRawHeartSamples'] != 2 or route_sha() != imported_sha or map_after != map_before:
            raise ValueError('Signed P08 lost original GPS/HR/map or planned-route bytes')
        if {key: preferences().get(key) for key in gps_preferences} != gps_preferences:
            raise ValueError('Signed route following changed original GPS source/sampling preferences')
        if {r['scenario'] for r in rows} != SCENARIOS or len(rows) != len(SCENARIOS):
            raise ValueError('Signed P08 native scene set incomplete')
        archive = Path('dist/p08-route-screenshots.zip')
        with zipfile.ZipFile(archive, 'w', zipfile.ZIP_DEFLATED) as z:
            for row in rows:
                for key in ('file', 'nativeWindowFile'):
                    z.write(output / row[key], row[key])
        proof = {'passed': True, 'source': info['commit'], 'apkSha256': info['apkSha256'], 'api': 35,
                 'mapSha256': SHA, 'safSystemPicker': True, 'sourceDocumentDeletedAfterImport': True,
                 'idleCreatesNoWorkout': True, 'processDeathRestoredPaused': True, 'requiresExplicitResume': True,
                 'staleFixOrProgressRestored': False, 'routeSha256': imported_sha,
                 'followingEndsWithoutEndingWorkout': True, 'workoutEndsWithoutEndingFollowing': True,
                 'oldGpsAndHeartDataRetained': True, 'baselinePrivateMapPreserved': True,
                 'gpsPreferencesRetained': True, 'schema': 43, 'before': before, 'after': after,
                 'baselineMapBefore': map_before, 'baselineMapAfter': map_after,
                 'camera': {'initial': initial, 'panned': panned, 'heldAcrossFreshFixes': held, 'recentered': recentered, 'recreated': recreated},
                 'screenshots': rows, 'screenshotsZipSha256': digest(archive.read_bytes()),
                 'gnssInput': 'SDK_EMULATOR_NOT_PHYSICAL_DEVICE', 'physicalBleTested': False,
                 'hardware': 'NEEDS_DEVICE_VALIDATION'}
        Path('dist/p08-route-smoke.json').write_text(json.dumps(proof, indent=2) + '\n')
        (output / 'p08-route-smoke.json').write_text(json.dumps(proof, indent=2) + '\n')
    finally:
        stop.set()
        if thread.ident is not None:
            thread.join(timeout=15)
        for key, value in saved_scales.items():
            device('shell', 'settings', 'delete', 'global', key) if value == 'null' else device('shell', 'settings', 'put', 'global', key, value)
        device('shell', 'cmd', 'uimode', 'night', saved_mode if saved_mode in ('yes', 'no', 'auto', 'custom') else 'auto')
    if thread.is_alive() or errors:
        raise ValueError('Actual SDK GNSS feed failed: ' + str(errors))


def verify(folder, info):
    proof = json.loads((folder / 'p08-route-smoke.json').read_text()); raw = (folder / 'p08-route-screenshots.zip').read_bytes()
    if (proof.get('source'), proof.get('apkSha256'), proof.get('api'), proof.get('schema'), proof.get('mapSha256')) != (info['commit'], info['apkSha256'], 35, 43, SHA):
        raise ValueError('Wrong actual signed route source/APK/device/data')
    flags = ('passed', 'safSystemPicker', 'sourceDocumentDeletedAfterImport', 'idleCreatesNoWorkout', 'processDeathRestoredPaused',
             'requiresExplicitResume', 'followingEndsWithoutEndingWorkout', 'workoutEndsWithoutEndingFollowing',
             'oldGpsAndHeartDataRetained', 'baselinePrivateMapPreserved', 'gpsPreferencesRetained')
    if any(proof.get(k) is not True for k in flags) or proof.get('staleFixOrProgressRestored') is not False or digest(raw) != proof['screenshotsZipSha256']:
        raise ValueError('Incomplete actual signed P08 acceptance')
    rows = proof['screenshots']
    if len(rows) != len(SCENARIOS) or {r['scenario'] for r in rows} != SCENARIOS or proof['baselineMapBefore'] != proof['baselineMapAfter']:
        raise ValueError('Missing signed P08 scenes or original-map retention')
    palettes = {r['id']: r for r in json.loads(Path('src/main/assets/gardenia-theme-tokens.json').read_text())['themes']}
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        for row in rows:
            png, xml = z.read(row['file']), z.read(row['nativeWindowFile'])
            tree = ET.fromstring(xml)
            if digest(png) != row['sha256'] or digest(xml) != row['nativeWindowSha256'] or row['page'] not in row['focusedWindow'] or not any(n.get('resource-id') == PACKAGE + ':id/' + row['requiredNativeId'] for n in tree.iter('node')):
                raise ValueError('Signed P08 native PNG/window identity differs')
            palette(png, row, palettes)
    return proof
