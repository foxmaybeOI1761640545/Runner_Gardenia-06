"""Actual unsigned Release compilation/offline check. No signing or credentials."""
import contextlib
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import xml.etree.ElementTree as ET
import zipfile
import verify_p0_offline as original
from p06_offline import audit_runtime
from p08_version import VERSION, allocation

ROUTES = {original.PREFIX + 'p0.routes.ui.' + name for name in
          ('RouteImportActivity', 'RouteLibraryActivity', 'RouteDetailActivity', 'RouteMapActivity')}


@contextlib.contextmanager
def route_components():
    previous = original.COMPONENTS
    original.COMPONENTS = {**previous, 'activity': previous['activity'] | ROUTES |
                           {original.PREFIX + 'p0.map.P06MapActivity'}}
    try:
        yield
    finally:
        original.COMPONENTS = previous


def inspect_release(xml):
    with route_components():
        return original.inspect(ET.fromstring(xml), True)


def verify():
    for name in ('ANDROID_KEYSTORE_FILE', 'ANDROID_KEYSTORE_BASE64', 'ANDROID_KEYSTORE_PASSWORD',
                 'ANDROID_KEY_ALIAS', 'ANDROID_KEY_PASSWORD'):
        if os.environ.get(name):
            raise ValueError('Unsigned validation must not receive signing credentials')
    folder = Path('build/outputs/apk/reproducible/release')
    metadata = json.loads((folder / 'output-metadata.json').read_text())
    if metadata['applicationId'] != 'com.fox.runner' or metadata['variantName'] != 'reproducibleRelease' or len(metadata['elements']) != 1:
        raise ValueError('Wrong unsigned Release identity/output count')
    entry = metadata['elements'][0]
    apk = (folder / entry['outputFile']).resolve()
    if apk.parent != folder.resolve() or len(list(folder.glob('*.apk'))) != 1 or not apk.is_file():
        raise ValueError('Ambiguous Release APK')
    analyzer = shutil.which('apkanalyzer')
    if not analyzer:
        raise ValueError('Android APK analyzer is required')
    def manifest(field):
        return subprocess.check_output([analyzer, 'manifest', field, str(apk)], text=True).strip()
    if (manifest('application-id'), manifest('version-name'), int(manifest('version-code')), manifest('debuggable')) != ('com.fox.runner', VERSION, allocation()['versionCode'], 'false'):
        raise ValueError('Actual Release APK manifest/version differs')
    if entry['versionName'] != VERSION or entry['versionCode'] != allocation()['versionCode']:
        raise ValueError('Release metadata version differs')
    with zipfile.ZipFile(apk) as archive:
        if archive.testzip() is not None or 'AndroidManifest.xml' not in archive.namelist() or any(n.endswith('.map') for n in archive.namelist()):
            raise ValueError('Invalid APK or test map packaged in production')
    xml = manifest('print')
    offline = inspect_release(xml)
    tools = Path(os.environ['ANDROID_HOME']) / 'build-tools/36.0.0'
    result = subprocess.run([str(tools / 'apksigner'), 'verify', '--verbose', str(apk)], text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    if result.returncode == 0 or not any(message in result.stdout for message in ('Missing META-INF/MANIFEST.MF', 'No signatures')):
        raise ValueError('Expected explicitly unsigned APK: ' + result.stdout)
    log = Path('work/p08-logs/build.log').read_text()
    for task in ('minifyReproducibleReleaseWithR8', 'optimizeReproducibleReleaseResources', 'assembleReproducibleRelease'):
        if task not in log:
            raise ValueError('Release task evidence missing: ' + task)
    baseline = subprocess.check_output(['git', 'show', 'ba00559af1af3d48bc3ecfde811d3e8d062e2f68:build.gradle'], text=True)
    sources = {str(p): p.read_text() for root in ('map', 'routes') for p in Path('src/main/java/de/dennisguse/opentracks/p0', root).rglob('*.java')}
    runtime = audit_runtime(Path('build.gradle').read_text(), baseline, sources)
    proof = {'passed': True, 'source': os.environ['GITHUB_SHA'], 'applicationId': 'com.fox.runner',
             'versionName': VERSION, 'versionCode': allocation()['versionCode'], 'signed': False,
             'publishable': False, 'apkBytes': apk.stat().st_size,
             'apkSha256': hashlib.sha256(apk.read_bytes()).hexdigest(), 'offline': offline,
             'offlineRuntime': runtime, 'unsignedVerification': result.stdout}
    out = Path('build/reports/p08-unsigned-release'); out.mkdir(parents=True, exist_ok=True)
    (out / 'manifest.xml').write_text(xml)
    (out / 'result.json').write_text(json.dumps(proof, indent=2) + '\n')
    print(json.dumps(proof, indent=2))


if __name__ == '__main__':
    verify()
