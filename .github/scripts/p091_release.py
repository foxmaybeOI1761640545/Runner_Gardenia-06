"""Exact-source P09 release admission. Never changes P080 approvals or assets."""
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
from p091_version import APK, BASE, BRANCH, CERT, REPO, TAG, VERSION, check, git

APPROVAL = '.github/p091/release-approval.json'
PUBLICATION = '.github/p091/publication-approval.json'
CONTEXT = lambda: Path(os.environ['RUNNER_TEMP']) / 'p091-release-context.json'

def require(value, message):
    if not value:
        raise ValueError(message)

def digest(raw):
    return hashlib.sha256(raw).hexdigest()

def human_review(record,signed=False):
    """Validate a human review record; technical reviewed flags alone never authorize release.

    This validates provenance fields, not whether a person really performed a review.
    The operator must obtain the named authorized person's actual statement/evidence.
    """
    reviewer=record.get('approvedBy','')
    require(isinstance(reviewer,str) and reviewer.strip() and record.get('userAuthorization'),
            'Named independent human reviewer and explicit authorization required')
    require(not re.search(r'chatgpt|codex|\bagent\b|\bassistant\b|\bbot\b|\bautomation\b|人工智能|执行代理',reviewer,re.I),
            'Execution agent cannot act as independent human reviewer')
    review=record.get('humanReview')
    require(record.get('reviewerType')=='human' and isinstance(review,dict)
            and review.get('reviewer')==reviewer and review.get('source')==record.get('source')
            and isinstance(review.get('statement'),str) and review['statement'].strip()
            and isinstance(review.get('evidence'),str) and review['evidence'].strip(),
            'Actual named human review statement and evidence required; reviewed flags are insufficient')
    if signed:
        require(review.get('apkSha256')==record.get('apkSha256') and re.fullmatch('[0-9a-f]{64}',review.get('apkSha256','')),
                'Human review must bind the actual signed APK SHA256')
    else:
        require(review.get('reportsSha256')==record.get('reportsArtifact',{}).get('sha256')
                and re.fullmatch('[0-9a-f]{64}',review.get('reportsSha256','')),
                'Human review must bind the exact original test Artifact SHA256')

def review_admission(record,signed=False):
    if record.get('reviewerType')!='agent':
        return human_review(record,signed)
    # The user explicitly delegated this task's review to the execution agent.
    # Keep this distinct from independent human review, including in every receipt.
    delegation_path=Path('.github/p091/review-delegation.json')
    raw=delegation_path.read_bytes();delegation=json.loads(raw)
    require(record.get('reviewDelegationSha256')==digest(raw)
            and delegation.get('schema')==1 and delegation.get('mode')=='user-delegated-agent-technical-review'
            and delegation.get('instruction')=='参考之前的版本，由你完成审核。'
            and delegation.get('branch')==BRANCH and delegation.get('versionName')==VERSION
            and delegation.get('versionCode')==record.get('versionCode')
            and ('signed-artifact' if signed else 'source') in delegation.get('scope',[]),
            'Explicit task-specific user review delegation missing or changed')
    require(record.get('approvedBy')=='Codex — user-delegated technical reviewer'
            and record.get('independentHumanReview') is False and record.get('userAuthorization'),
            'Agent review must disclose its identity and must not claim independent human review')
    review=record.get('technicalReview')
    require(isinstance(review,dict) and review.get('reviewer')==record['approvedBy']
            and review.get('source')==record.get('source') and isinstance(review.get('statement'),str)
            and review['statement'].strip() and isinstance(review.get('evidence'),str) and review['evidence'].strip(),
            'Actual source-specific technical review evidence required')
    expected=record.get('apkSha256') if signed else record.get('reportsArtifact',{}).get('sha256')
    key='apkSha256' if signed else 'reportsSha256'
    require(isinstance(expected,str) and re.fullmatch('[0-9a-f]{64}',expected)
            and review.get(key)==expected,'Delegated review does not bind exact artifact bytes')

def trusted():
    require(os.environ.get('GITHUB_REPOSITORY') == REPO and os.environ.get('GITHUB_EVENT_NAME') == 'push'
            and os.environ.get('GITHUB_REF') == 'refs/heads/' + BRANCH, 'Only the dedicated P09 branch push may release')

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
    sign = '[p091-sign-reviewed-source]' in message; publish = '[p091-publish-reviewed-apk]' in message
    require(not (sign and publish), 'Ambiguous activation')
    c = {'mode': 'sign' if sign else 'publish' if publish else 'inactive', 'workflowCommit': os.environ['GITHUB_SHA']}
    if c['mode'] != 'inactive':
        a = json.loads(Path(APPROVAL).read_text()); c['approval'] = a
        review_admission(a)
        require(a.get('approved') is True and re.fullmatch('[0-9a-f]{40}', a['source']) and a['versionName'] == VERSION and a['versionCode'] == check()
                and a['rawJUnitVerified'] is True and a['visualReviewPassed'] is True, 'Unapproved/invalid exact version/source')
        require(git('rev-parse', a['source'] + ':src/main') == a['mainTree'] == git('rev-parse', 'HEAD:src/main'), 'Reviewed product tree changed')
        api = GitHub(); accepted_run(api, a['testRunId'], a['source'], '.github/workflows/p091-checks.yml', 'complete-regression')
        artifact(api, a['reportsArtifact'], a['source'], a['testRunId'])
        if c['mode'] == 'sign':
            allowed(a['source'], c['workflowCommit'], APPROVAL)
        else:
            p = json.loads(Path(PUBLICATION).read_text()); c['publication'] = p
            review_admission(p,signed=True)
            require(p.get('approved') is True and p['source'] == a['source'] and p['signedVisualReviewPassed'] is True, 'Signed review missing')
            accepted_run(api, p['buildRunId'], p['buildWorkflowCommit'], '.github/workflows/p091-release.yml', 'signed')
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
    require(unit == {'tests':382,'executed':382,'passed':382,'failures':0,'errors':0,'skipped':0}, 'JVM regression count/results changed')
    require(native == {'tests':618,'executed':617,'passed':617,'failures':0,'errors':0,'skipped':1}, 'API35 full regression count/results changed')
    require(skipped == [('de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest', 'recording_stopGPS_noop')], 'Additional/changed Skip')

def evidence(folder, a):
    from check_test_results import inspect
    from p09_results import validate_frame_integrity
    for path, src, native in [('build/test-results/testReproducibleDebugUnitTest','src/test/java',False),
                              ('build/outputs/androidTest-results','src/androidTest/java',True)]:
        require(inspect(folder/path, Path(src), native)['passed'], 'Missing original or P09 class/required execution')
    unit, _ = counts(folder/'build/test-results/testReproducibleDebugUnitTest')
    native, skipped = counts(folder/'build/outputs/androidTest-results'); validate_counts(unit,native,skipped)
    result = json.loads((folder/'build/reports/p09/results.json').read_text())
    require(result['source'] == a['source'] and str(result['runId']) == str(a['testRunId']), 'Stale test results')
    frames=result['renderedMapFrames'];expected_frames={f'p09-{family}-{mode}-{area}.png' for family in ('precision','quiet','explorer','neon') for mode in ('light','dark') for area in ('selection','preview')}
    require(set(frames)==expected_frames,'Actual visible map/marker/route framebuffer proofs missing')
    for name,row in frames.items():
        require(row['source']==a['source'] and row['ready'] is True and row['tileCacheComplete'] is True and row['screenshotSha256']==result['screenshots'][name]['sha256'],'Actual reviewed native map frame differs')
        validate_frame_integrity(row)
    real=result['realMap'];native_real=result['realMapAndroid']
    for proof in (real,native_real):
        require(proof['source']==a['source'] and proof['mapSha256Before']==proof['mapSha256After']=='5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e' and proof['pathPoints']>=20 and proof['roadMeters']>=1000,'Exact-source real-map road evidence missing')
    poi=result['realPoiAndroid'];require(poi['source']==a['source'] and poi['mapSha256Before']==poi['mapSha256After']=='5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e' and poi['completeNoMatchVerified'] and poi['cachedQueryVerified'] and poi['indexedPlaces']>100000 and poi['scannedBlocks']==67808 and poi['cachedQueryMillis']<5000,'Actual whole-map indexed POI/no-match/cache proof missing')
    require(real['namedPoiVerified'] and not native_real['recordingStarted'] and native_real['legs']==2,'Actual POI/native planner proof missing')
    lint = Counter(i.get('severity') for i in ET.parse(folder/'build/reports/lint-results-reproducibleDebug.xml').getroot().findall('issue'))
    require(not lint['Error'] and not lint['Fatal'], 'Lint results/configuration changed')
    helper = (folder/'work/p09-logs/helpers.log').read_text(); match = re.search(r'^Ran (\d+) tests? in [\d.]+s\s+OK(?:\s|$)', helper,re.M)
    expected = unittest.defaultTestLoader.discover('.github/tests').countTestCases()
    require(match is not None and int(match[1]) == expected and expected >= 250, 'Python regressions missing/failed')
    h=json.loads((folder/'build/reports/p081/helpers.json').read_text())
    require(h=={'source':a['source'],'tests':expected,'executed':expected,'passed':expected,'failures':0,'errors':0,'skipped':0},'Raw Python execution receipt differs')
    rows = a['reviewedScreenshots']; require(len(rows) == 32 and all(r['reviewed'] is True for r in rows), 'Eight-theme review incomplete')
    for row in rows:
        path=Path(row['file']); require(not path.is_absolute() and '..' not in path.parts and digest((folder/path).read_bytes()) == row['sha256'], 'Reviewed screenshot differs')
    combinations = {(r['theme'], r['mode'], r['area']) for r in rows}
    require(combinations == {(f,m,v) for f in ('precision','quiet','explorer','neon') for m in ('light','dark') for v in ('selection','waypoints','preview','saved-detail')}, 'Theme/area missing')
    additional=json.loads((folder/'build/reports/p091/results.json').read_text())
    require(additional['source']==a['source'] and str(additional['runId'])==str(a['testRunId']), 'P091 entry/Locale evidence differs')
    from p091_results import NAMES
    actual={c.get('name') for p in (folder/'build/outputs/androidTest-results').rglob('TEST-*.xml') for c in ET.parse(p).getroot().iter('testcase') if c.get('classname')=='de.dennisguse.opentracks.p0.routes.planner.P09PlannerUiTest' and not any(c.find(t) is not None for t in ('failure','error','skipped'))}
    require(NAMES<=actual,'P091 entry/Locale executions missing')
    extra=a['reviewedP091Screenshots']
    require({r['file'] for r in extra}=={r['file'] for r in additional['screenshots'].values()} and all(r['reviewed'] is True for r in extra),'P091 pixel review incomplete')
    for row in extra:
        path=Path(row['file']);require(not path.is_absolute() and '..' not in path.parts and digest((folder/path).read_bytes())==row['sha256'],'P091 screenshot differs')
    require(additional['entryE2E']['source']==a['source'] and additional['entryE2E']['savedAndReopened'],'P091 real UI round trip absent')
    from p091_upgrade import coordinate_fixture
    coordinate_fixture(additional['entryE2E'],a['source'])
    return {'source': a['source'], 'jvm':unit, 'api35':native, 'historicalSkip':skipped, 'python':{'tests':expected,'executed':expected,'passed':expected,'failures':0,'errors':0,'skipped':0}, 'lint':dict(lint), 'nativeScreenshotsReviewed':32+len(extra), 'physicalDevices':'NEEDS_DEVICE_VALIDATION'}

def inputs():
    c, api=load();a=c['approval']
    accepted_run(api,a['testRunId'],a['source'],'.github/workflows/p091-checks.yml','complete-regression')
    unpack(api,a['reportsArtifact'],a['source'],a['testRunId'],Path('gate'))
    g=evidence(Path('gate'),a);Path('work').mkdir(exist_ok=True);Path('work/p091-approved-tests.json').write_text(json.dumps(g,indent=2)+'\n')
    subprocess.run([sys.executable,'.github/scripts/p091_preserve.py'],check=True)
    # Recheck concurrent reservations immediately before signing/publication.
    own=json.loads(Path('release-ledger.json').read_text())['allocations'][-1]
    def same_product(sha):
        available=subprocess.run(['git','cat-file','-e',sha+'^{commit}'],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL).returncode==0
        if not available:subprocess.run(['git','fetch','--filter=blob:none','--no-tags','--depth=1','origin',sha],check=True)
        for path in ('src','version.properties','release-ledger.json','build.gradle','proguard-p0.pro','gradle/wrapper/gradle-wrapper.properties'):
            require(git('rev-parse',sha+':'+path)==git('rev-parse',a['source']+':'+path),'Another branch reserves this code for a different source/configuration')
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
                if int(props['VERSION_CODE'])==a['versionCode']:same_product(sha)
            else:
                rows=json.loads(raw)['allocations'];require(all(row['versionCode']<a['versionCode'] or row==own for row in rows),'Concurrent remote reservation conflict')
                if any(row['versionCode']==a['versionCode'] for row in rows):same_product(sha)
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
