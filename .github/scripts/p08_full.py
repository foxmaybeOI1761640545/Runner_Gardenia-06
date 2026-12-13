"""P08 full Android admission. Original XML and original assertions remain untouched."""
import copy
import json
import os
from pathlib import Path
import re
import shutil
import sys
import tempfile
import xml.etree.ElementTree as ET
from check_test_results import inspect


def focused_from_full(root, sources):
    classes = {re.search(r'^package ([\w.]+);', p.read_text(), re.M)[1] + '.' + p.stem
               for p in sources.glob('*.java')}
    suite = ET.Element('testsuite', {'name': 'P08 subset of unchanged full raw XML'})
    for p in root.rglob('TEST-*.xml'):
        for case in ET.parse(p).getroot().iter('testcase'):
            if case.get('classname') in classes:
                suite.append(copy.deepcopy(case))
    for key, tag in [('tests', None), ('failures', 'failure'), ('errors', 'error'), ('skipped', 'skipped')]:
        suite.set(key, str(len(suite) if tag is None else sum(c.find(tag) is not None for c in suite)))
    with tempfile.TemporaryDirectory() as directory:
        ET.ElementTree(suite).write(Path(directory) / 'TEST-derived.xml', encoding='utf-8')
        value = inspect(Path(directory), sources, False)
    value['scope'] = 'Derived subset of the same full raw XML; not another execution or additive coverage'
    return value


def gps_classes():
    from p071_stage import gps_classes as original
    original()


def gps_focused():
    from p071_stage import gps_files
    plan = json.loads(Path('release-plan.json').read_text())
    if plan['phase'] != 'F' or plan['commit'] != os.environ['GITHUB_SHA']:
        raise ValueError('Wrong F focused source')
    with tempfile.TemporaryDirectory() as directory:
        source = Path(directory)
        for file in gps_files():
            shutil.copy2(Path('src/androidTest/java/de/dennisguse/opentracks') / file, source / Path(file).name)
        report = inspect(Path('build/outputs/androidTest-results'), source, False)
    if not report['passed'] or report['tests'] != 47 or report['skipped']:
        raise ValueError('Original GPS/BLE/owner/preferences/recovery47 failed or incomplete')
    target = Path('build/reports/p08-gps-focused'); target.mkdir(parents=True, exist_ok=True)
    shutil.copytree('build/outputs/androidTest-results', target / 'raw-android', dirs_exist_ok=True)
    (target / 'focused.json').write_text(json.dumps({'source': plan['commit'], 'runId': plan['runId'], 'tests': report}, indent=2) + '\n')


def offline():
    from p08_apk_check import route_components
    from p06_offline import verify
    with route_components():
        verify()


def full_gate(plan, root=Path('.')):
    source = plan['commit']; reports = root / 'build/reports'
    if plan['phase'] != 'F' or plan['fullRegression'] is not True or plan['signed'] or plan['publishing']:
        raise ValueError('Full F remains unsigned and non-publishing')
    full = inspect(root / 'build/outputs/androidTest-results', Path('src/androidTest/java'))
    skips = [(c.get('classname'), c.get('name')) for p in (root / 'build/outputs/androidTest-results').rglob('TEST-*.xml')
             for c in ET.parse(p).getroot().iter('testcase') if c.find('skipped') is not None]
    # Preserve all 590 original cases and require the added repeated-return case.
    if not full['passed'] or full['tests'] != 591 or full['executed'] != 590 or full['skipped'] != 1 or skips != [
        ('de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest', 'recording_stopGPS_noop')]:
        raise ValueError('Complete original and new Android methods or single historical Skip differ')
    gps = json.loads((reports / 'p08-gps-focused/focused.json').read_text())
    if gps['source'] != source or not gps['tests']['passed'] or gps['tests']['executed'] != 47 or gps['tests']['skipped']:
        raise ValueError('Actual original focused GPS47 missing')
    permissions = json.loads((reports / 'p071-permissions/result.json').read_text())
    recovery = permissions['phases']['recovery-denied']
    if permissions['passed'] is not True or permissions['source'] != source or not recovery['p0RecoveryRejected'] or recovery['actualGpsPermission'] != 'denied' or recovery['actualBluetoothPermission'] != 'granted':
        raise ValueError('Actual new-process denied/granted/recovery permissions missing')
    navigation = json.loads((reports / 'p08-focused-navigation/focused.json').read_text())
    from p071_navigation import cases
    if navigation['source'] != source or navigation['navigation'] != cases(reports / 'p08-focused-navigation/focused-junit'):
        raise ValueError('Original T01 through T18 focused execution differs')
    home = json.loads((reports / 'p071-focused/focused.json').read_text())
    if home['source'] != source or not home['tests']['passed'] or home['tests']['executed'] != 2 or home['tests']['skipped']:
        raise ValueError('Original focused home2 missing')
    from p08_follow_edges import collect as cold_edges
    edges = cold_edges(source, root)
    from p08_delivery import gate
    delivery = gate(source, root)
    return {'android': full, 'coldFollowRecovery': edges, 'historicalSkip': skips, 'gpsFocused': gps, 'permissions': permissions,
            'navigationFocused': navigation, 'homeFocused': home, 'delivery': delivery}


if __name__ == '__main__':
    {'gps-classes': gps_classes, 'gps-focused': gps_focused, 'offline': offline}[sys.argv[1]]()
