"""Exact-source P081 release admission. Never changes P080 approvals or assets."""
import hashlib
import base64
import io
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import unittest
import zipfile
import xml.etree.ElementTree as ET
from collections import Counter
from publish_release import GitHub
from p081_version import APK, BASE, BRANCH, CERT, REPO, TAG, VERSION, check, git

APPROVAL = '.github/p081/release-approval.json'
PUBLICATION = '.github/p081/publication-approval.json'
CONTEXT = lambda: Path(os.environ['RUNNER_TEMP']) / 'p081-release-context.json'

def require(value, message):
    if not value:
        raise ValueError(message)

def digest(raw):
    return hashlib.sha256(raw).hexdigest()

def trusted():
    require(os.environ.get('GITHUB_REPOSITORY') == REPO and os.environ.get('GITHUB_EVENT_NAME') == 'push'
            and os.environ.get('GITHUB_REF') == 'refs/heads/' + BRANCH, 'Only the dedicated P081 branch push may release')

def accepted_run(api, run_id, source, workflow, job):
    r = api.request(api.base + '/actions/runs/' + str(run_id))
    require(r['head_sha'] == source and r['head_branch'] == BRANCH and r['event'] == 'push'
            and r['path'] == workflow and r['conclusion'] == 'success', 'Missing successful exact-source workflow')
    jobs = api.request(api.base + '/actions/runs/' + str(run_id) + '/jobs?per_page=100')['jobs']
    require(any(j['name'] == job and j['conclusion'] == 'success' for j in jobs), 'Required successful job missing')

def artifact(api, a, source, run):
    r = api.request(api.base + '/actions/artifacts/' + str(a['id']))
    require(not r['expired'] and r['name'] == a['name'] and r['digest'] == 'sha256:' + a['sha256']
            and r['workflow_run']['head_sha'] == source and r['workflow_run']['id'] == int(run), 'Immutable evidence artifact differs')
    return r

def unpack(api, a, source, run, target):
    r = artifact(api, a, source, run); raw = api.request(r['archive_download_url'], binary=True)
    require(digest(raw) == a['sha256'], 'Downloaded evidence checksum differs')
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        require(z.testzip() is None and all(not Path(n).is_absolute() and '..' not in Path(n).parts for n in z.namelist()), 'Unsafe/corrupt evidence ZIP')
        z.extractall(target)

def allowed(source, event, approval):
    paths = git('diff', '--name-only', source, event).splitlines()
    require(paths and all(p == approval or p.startswith('docs/') for p in paths), 'Release activation changed tested source/configuration')
    subprocess.run(['git', 'merge-base', '--is-ancestor', source, event], check=True)

def context():
    trusted(); require(git('rev-parse', 'HEAD') == os.environ['GITHUB_SHA'], 'Workflow event checkout differs')
    event = json.loads(Path(os.environ['GITHUB_EVENT_PATH']).read_text())
    message = (event.get('head_commit') or {}).get('message', '')
    sign = '[p081-sign-reviewed-source]' in message; publish = '[p081-publish-reviewed-apk]' in message
    require(not (sign and publish), 'Ambiguous activation')
    c = {'mode': 'sign' if sign else 'publish' if publish else 'inactive', 'workflowCommit': os.environ['GITHUB_SHA']}
    if c['mode'] != 'inactive':
        a = json.loads(Path(APPROVAL).read_text()); c['approval'] = a
        require(re.fullmatch('[0-9a-f]{40}', a['source']) and a['versionName'] == VERSION and a['versionCode'] == check()
                and a['rawJUnitVerified'] is True and a['visualReviewPassed'] is True, 'Unapproved/invalid exact version/source')
        require(git('rev-parse', a['source'] + ':src/main') == a['mainTree'] == git('rev-parse', 'HEAD:src/main'), 'Reviewed product tree changed')
        api = GitHub(); accepted_run(api, a['testRunId'], a['source'], '.github/workflows/p081-history.yml', 'debug-and-api35')
        artifact(api, a['reportsArtifact'], a['source'], a['testRunId'])
        if c['mode'] == 'sign':
            allowed(a['source'], c['workflowCommit'], APPROVAL)
        else:
            p = json.loads(Path(PUBLICATION).read_text()); c['publication'] = p
            require(p['source'] == a['source'] and p['signedVisualReviewPassed'] is True, 'Signed review missing')
            accepted_run(api, p['buildRunId'], p['buildWorkflowCommit'], '.github/workflows/p081-release.yml', 'signed')
            allowed(p['buildWorkflowCommit'], c['workflowCommit'], PUBLICATION)
            artifact(api, p['formalArtifact'], p['buildWorkflowCommit'], p['buildRunId'])
    CONTEXT().write_text(json.dumps(c) + '\n')
    with open(os.environ['GITHUB_OUTPUT'], 'a') as f:
        for key, value in {'mode': c['mode'], 'source': c.get('approval', {}).get('source', '')}.items():
            f.write(key + '=' + value + '\n')
    print(json.dumps({'mode': c['mode'], 'source': c.get('approval', {}).get('source')}))

def load():
    trusted(); c = json.loads(CONTEXT().read_text()); a = c['approval']
    require(c['workflowCommit'] == os.environ['GITHUB_SHA'] and git('rev-parse', 'HEAD') == a['source'], 'Signing checkout is not approved source')
    require(check() == a['versionCode'] and git('rev-parse', 'HEAD:src/main') == a['mainTree'], 'Approved identity changed')
    return c, GitHub()

def counts(folder):
    paths = list(folder.rglob('TEST-*.xml')); require(paths, 'No JUnit XML: ' + str(folder))
    cases = [c for p in paths for c in ET.parse(p).getroot().iter('testcase')]
    keys = [(c.get('classname'), c.get('name')) for c in cases]
    require(len(set(keys)) == len(keys), 'Duplicate tests in full execution')
    result = {'tests': len(cases), 'failures': sum(c.find('failure') is not None for c in cases),
              'errors': sum(c.find('error') is not None for c in cases), 'skipped': sum(c.find('skipped') is not None for c in cases)}
    result['executed'] = result['tests'] - result['skipped']; result['passed'] = result['executed'] - result['failures'] - result['errors']
    return result, [k for k, c in zip(keys, cases) if c.find('skipped') is not None]

def validate_counts(unit, native, skipped):
    require(unit == {'tests':343,'executed':343,'passed':343,'failures':0,'errors':0,'skipped':0}, 'JVM regression count/results changed')
    require(native == {'tests':600,'executed':599,'passed':599,'failures':0,'errors':0,'skipped':1}, 'API35 full regression count/results changed')
    require(skipped == [('de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest', 'recording_stopGPS_noop')], 'Additional/changed Skip')

def evidence(folder, a):
    from check_test_results import inspect
    for path, src, native in [('build/test-results/testReproducibleDebugUnitTest','src/test/java',False),
                              ('build/outputs/androidTest-results','src/androidTest/java',True)]:
        require(inspect(folder/path, Path(src), native)['passed'], 'Missing original class/required execution')
    unit, _ = counts(folder/'build/test-results/testReproducibleDebugUnitTest')
    native, skipped = counts(folder/'build/outputs/androidTest-results'); validate_counts(unit,native,skipped)
    result = json.loads((folder/'build/reports/p081/results.json').read_text())
    require(result['source'] == a['source'] and str(result['runId']) == str(a['testRunId']), 'Stale test results')
    lint = Counter(i.get('severity') for i in ET.parse(folder/'build/reports/lint-results-reproducibleDebug.xml').getroot().findall('issue'))
    require(not lint['Error'] and not lint['Fatal'] and lint['Warning'] == 1125 and lint['Hint'] == 191, 'Lint results/configuration changed')
    helper = (folder/'work/p081-logs/helpers.log').read_text(); match = re.search(r'^Ran (\d+) tests? in [\d.]+s\s+OK(?:\s|$)', helper,re.M)
    expected = unittest.defaultTestLoader.discover('.github/tests').countTestCases()
    require(match is not None and int(match[1]) == expected and expected >= 231, 'Python regressions missing/failed')
    h=json.loads((folder/'build/reports/p081/helpers.json').read_text())
    require(h=={'source':a['source'],'tests':expected,'executed':expected,'passed':expected,'failures':0,'errors':0,'skipped':0},'Raw Python execution receipt differs')
    rows = a['reviewedScreenshots']; require(len(rows) == 32 and all(r['reviewed'] is True for r in rows), 'Eight-theme review incomplete')
    for row in rows:
        path=Path(row['file']); require(not path.is_absolute() and '..' not in path.parts and digest((folder/path).read_bytes()) == row['sha256'], 'Reviewed screenshot differs')
    combinations = {(r['theme'], r['mode'], r['area']) for r in rows}
    require(combinations == {(f,m,v) for f in ('precision','quiet','explorer','neon') for m in ('light','dark') for v in ('map','standalone','speed','heart')}, 'Theme/area missing')
    return {'source': a['source'], 'jvm':unit, 'api35':native, 'historicalSkip':skipped, 'python':{'tests':expected,'executed':expected,'passed':expected,'failures':0,'errors':0,'skipped':0}, 'lint':dict(lint), 'nativeScreenshotsReviewed':32, 'physicalDevices':'NEEDS_DEVICE_VALIDATION'}

def inputs():
    c, api=load();a=c['approval']
    accepted_run(api,a['testRunId'],a['source'],'.github/workflows/p081-history.yml','debug-and-api35')
    unpack(api,a['reportsArtifact'],a['source'],a['testRunId'],Path('gate'))
    g=evidence(Path('gate'),a);Path('work').mkdir(exist_ok=True);Path('work/p081-approved-tests.json').write_text(json.dumps(g,indent=2)+'\n')
    subprocess.run([sys.executable,'.github/scripts/p081_preserve.py'],check=True)
    # Recheck concurrent reservations immediately before signing/publication.
    own=json.loads(Path('release-ledger.json').read_text())['allocations'][-1]
    for branch in api.request(api.base+'/branches?per_page=100'):
        sha=branch['commit']['sha']
        for path in ('version.properties','release-ledger.json'):
            value=api.request(api.base+'/contents/'+path+'?ref='+sha,optional=True)
            if value is None:continue
            raw=base64.b64decode(value['content']).decode()
            if path=='version.properties':
                from release_policy import properties
                props=properties(raw)
                require(int(props['VERSION_CODE'])<a['versionCode'] or (int(props['VERSION_CODE'])==a['versionCode'] and props['VERSION_NAME']==VERSION),'Concurrent remote version conflict')
            else:
                require(all(row['versionCode']<a['versionCode'] or row==own for row in json.loads(raw)['allocations']),'Concurrent remote reservation conflict')
    # Tags and published build-info may outlive their allocation branch.
    for page in range(1,100):
        tags=api.request(api.base+f'/tags?per_page=100&page={page}')
        for tag in tags:
            value=api.request(api.base+'/contents/version.properties?ref='+tag['commit']['sha'],optional=True)
            if value is not None:
                from release_policy import properties
                props=properties(base64.b64decode(value['content']).decode())
                require(int(props['VERSION_CODE'])<a['versionCode'],'Concurrent Tag version conflict')
        if len(tags)<100:break
    for page in range(1,100):
        releases=api.request(api.base+f'/releases?per_page=100&page={page}')
        for release in releases:
            assets=api.assets(release)
            if release['tag_name']=='test-data-mapsforge-5412067262da':
                from p08_map_fixture import validate_release
                validate_release(release,assets);continue
            hits=[r for r in assets if r['name']=='build-info.json']
            require(len(hits)==1,'Release lacks unique version evidence')
            info=json.loads(api.request(hits[0]['url'],binary=True))
            require(info['versionCode']<a['versionCode'],'Concurrent Release version conflict')
        if len(releases)<100:break
    require(not api.release(TAG), 'Tag/Release already exists; never replace it')
    require(not git('ls-remote','--tags','origin','refs/tags/'+TAG), 'Remote Tag already exists')

if __name__=='__main__':
    {'context':context,'inputs':inputs}[sys.argv[1]]()
