"""Only sign the previously tested P093 APK. No Gradle invocation or version assignment."""
import json
import os
from pathlib import Path
import subprocess
import sys
import urllib.request
import zipfile

from p091_release import digest, require
from p091_signing import inspect_apk
from p091_version import APK, CERT, REPO

SOURCE = 'a566a8e82eb4922bc59c4765149eeaa7a0c3e289'
REVIEW = 'a12e105f4ff955e6d62bf3bf642049351c2e665d'
BRANCH = 'feature/p0-9-3-driving-gps-recording-integrity'
VERSION = 'v0.1.0-p0.9.3'
CODE = 6787
RUN = 50350986824
ARTIFACT = 17252320478
SHA = '130d8e3c952c666a35a863f0a30c06cd45724f3141a13ef41c03074d3cebc388'
OLD_SHA = '65c018a8ff4a5aa44283b50292f4d2c5e455b454945bee2d8062b897b3d59a0a'
OLD_URL = f'https://github.com/{REPO}/releases/download/test-p0-v0.1.0-p0.9.1/{APK}'
UNSIGNED = Path('work/p093-original.apk')
BASELINE = Path('work/p091-public', APK)
DIST = Path('dist')


def api(path):
    return subprocess.check_output(['gh', 'api', 'repos/' + REPO + '/' + path])


def verify_original():
    require(UNSIGNED.stat().st_size == 3476349 and digest(UNSIGNED.read_bytes()) == SHA, 'Unexpected approved APK')
    with zipfile.ZipFile(UNSIGNED) as z:
        require(z.testzip() is None and len(set(z.namelist())) == len(z.namelist()), 'Corrupt input')
    tools = Path(os.environ['ANDROID_HOME']) / 'build-tools/36.0.0'
    subprocess.run([tools / 'zipalign', '-c', '4', UNSIGNED], check=True)
    badging = subprocess.check_output([tools / 'aapt', 'dump', 'badging', UNSIGNED], text=True)
    require(badging.startswith(f"package: name='com.fox.runner' versionCode='{CODE}' versionName='{VERSION}'")
            and 'application-debuggable' not in badging, 'Manifest mismatch')


def baseline():
    BASELINE.parent.mkdir(parents=True, exist_ok=True)
    with urllib.request.urlopen(OLD_URL, timeout=120) as response:
        raw = response.read()
    require(len(raw) == 3437533 and digest(raw) == OLD_SHA, 'Wrong public P091 APK')
    BASELINE.write_bytes(raw)
    return inspect_apk(BASELINE, 'v0.1.0-p0.9.1', 6785)


def inputs():
    event = json.loads(Path(os.environ['GITHUB_EVENT_PATH']).read_text())
    require(event['before'] == REVIEW and event['after'] == os.environ['GITHUB_SHA']
            and os.environ['GITHUB_REF'] == 'refs/heads/' + BRANCH
            and os.environ['GITHUB_REPOSITORY'] == REPO, 'Not the single authorized push')
    require(json.loads(api('commits/' + BRANCH))['sha'] == event['after'], 'Stale branch')
    require(not json.loads(api('git/matching-refs/tags/test-p0-' + VERSION)), 'Tag already exists')
    run = json.loads(api('actions/runs/' + str(RUN)))
    require((run['head_sha'], run['head_branch'], run['conclusion'], run['run_attempt'], run['event'],
             run['path'], run['head_repository']['full_name']) ==
            (SOURCE, BRANCH, 'success', 1, 'push', '.github/workflows/p093-integrity.yml', REPO),
            'Regression provenance mismatch')
    receipt = json.loads(Path('docs/p0-9-3/test-summary.json').read_text())
    require(receipt['sourceCommit'] == SOURCE and int(receipt['runId']) == RUN and not receipt['issues'],
            'Test receipt differs')
    for kind, count in [('android', 648), ('jvm', 421), ('python', 278), ('restart', 5)]:
        row = receipt[kind]
        require(row['executed'] == count and not (row['failures'] or row['errors'] or row['missing']), kind)
    meta = json.loads(api(f'actions/artifacts/{ARTIFACT}'))
    require(meta['workflow_run']['id'] == RUN and meta['workflow_run']['head_sha'] == SOURCE
            and not meta['expired'] and meta['digest'] == 'sha256:' + SHA, 'Unsigned artifact mismatch')
    UNSIGNED.parent.mkdir(exist_ok=True)
    UNSIGNED.write_bytes(api(f'actions/artifacts/{ARTIFACT}/zip'))
    verify_original()
    baseline()


def verify():
    verify_original()
    signed = DIST / APK
    report = inspect_apk(signed, VERSION, CODE)
    old = inspect_apk(BASELINE, 'v0.1.0-p0.9.1', 6785)
    require(old['apkSha256'] == OLD_SHA and old['offline'] == report['offline'], 'Offline identity changed')
    with zipfile.ZipFile(UNSIGNED) as a, zipfile.ZipFile(signed) as b:
        require(len(set(b.namelist())) == len(b.namelist()), 'Duplicate ZIP entries')
        require(all(a.read(n) == b.read(n) for n in a.namelist()), 'Payload changed')
        require(all(n.startswith('META-INF/') and n.endswith(('.RSA','.DSA','.EC','.SF','.MF'))
                    for n in set(b.namelist()) - set(a.namelist())), 'Unexpected payload')
    for key, name in [('signatureOutput','signature-verification.txt'), ('alignmentOutput','zipalign-verification.txt'),
                      ('aaptBadging','aapt-badging.txt'), ('manifest','manifest.xml')]:
        (DIST / name).write_text(report.pop(key) + '\n')
    report.update(commit=SOURCE, version=VERSION, buildRun=RUN, unsignedArtifact=ARTIFACT,
                  unsignedSha256=SHA, signerRun=os.environ['GITHUB_RUN_ID'], signerCommit=os.environ['GITHUB_SHA'],
                  originalPayloadVerified=True, previousApkSha256=OLD_SHA, physicalDevices='NEEDS_DEVICE_VALIDATION')
    (DIST / 'build-info.json').write_text(json.dumps(report, indent=2, sort_keys=True) + '\n')
    print('Verified signed APK', report['apkSha256'], report['apkBytes'], CERT)


if __name__ == '__main__':
    {'inputs': inputs, 'verify': verify, 'baseline': baseline}[sys.argv[1]]()
