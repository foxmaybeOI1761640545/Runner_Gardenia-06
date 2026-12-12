"""Verify actual fixed-key Release APK and archive only public release evidence."""
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import urllib.request
import zipfile
from p081_version import APK, BASE, CERT, REPO, TAG, VERSION, check, git
from p081_release import digest, load, require

OLD_SHA='ba9ff8a514f694b884e65490c9312eb3b9fc97e1fb4317a6599f94ccacbc0c6e'
OLD_BYTES=3350432
OLD_TAG='test-p0-v0.1.0-p0.8.0'

def run(*args):
    return subprocess.check_output(list(map(str,args)),text=True).strip()

def inspect_apk(apk, name, code):
    sdk=Path(os.environ['ANDROID_HOME']);tools=sdk/'build-tools/36.0.0'
    analyzer=shutil.which('apkanalyzer');require(analyzer,'APK analyzer missing')
    signature=run(tools/'apksigner','verify','--verbose','--print-certs',apk)
    certs=re.findall(r'^Signer #\d+ certificate SHA-256 digest:\s*([0-9a-fA-F]+)\s*$',signature,re.M)
    require(len(certs)==1 and certs[0].upper()==CERT and 'CN=Android Debug' not in signature,'Fixed signing certificate mismatch')
    for field, expected in [('application-id','com.fox.runner'),('version-name',name),('version-code',str(code)),('debuggable','false')]:
        require(run(analyzer,'manifest',field,apk)==expected,'Actual APK identity differs: '+field)
    alignment=run(tools/'zipalign','-c','-v','4',apk)
    require('Verification successful' in alignment,'APK alignment not verified')
    badging=run(tools/'aapt','dump','badging',apk)
    require(f"package: name='com.fox.runner' versionCode='{code}' versionName='{name}'" in badging,'aapt badging differs')
    xml=run(analyzer,'manifest','print',apk)
    from p08_apk_check import inspect_release
    offline=inspect_release(xml)
    with zipfile.ZipFile(apk) as z:
        require(z.testzip() is None and 'AndroidManifest.xml' in z.namelist() and not any(n.lower().endswith('.map') for n in z.namelist()),'APK ZIP corrupt or map packaged')
    return {'applicationId':'com.fox.runner','versionName':name,'versionCode':code,'certificateSha256':CERT,
            'apkSha256':digest(apk.read_bytes()),'apkBytes':apk.stat().st_size,'signatureVerified':True,
            'alignmentVerified':True,'zipCrcVerified':True,'noMapBundled':True,'debuggable':False,
            'signatureOutput':signature,'alignmentOutput':alignment,'aaptBadging':badging,'manifest':xml,'offline':offline}

def baseline():
    out=Path('work/p080-public');out.mkdir(parents=True,exist_ok=True)
    url=f'https://github.com/{REPO}/releases/download/{OLD_TAG}/{APK}'
    # Deliberately no Authorization header and no GH client for the public baseline.
    with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'Runner-Gardenia-P081-baseline'}),timeout=120) as response:
        require(response.status==200,'Public P080 HTTP download failed');raw=response.read()
    require(len(raw)==OLD_BYTES and digest(raw)==OLD_SHA,'Public P080 size/SHA256 differs')
    apk=out/APK;apk.write_bytes(raw)
    proof=inspect_apk(apk,'v0.1.0-p0.8.0',6782)
    proof.update(publicUrl=url,anonymousDownload=True,httpStatus=200,source=BASE)
    (out/'identity.json').write_text(json.dumps(proof,indent=2)+'\n')
    print('Verified anonymous original P080 APK, fixed certificate and alignment')

def verify():
    c,_=load();a=c['approval']
    require(os.environ.get('ANDROID_SIGNING_CERT_SHA256','').strip().replace(':','').upper()==CERT,'Independent certificate variable missing/different')
    folder=Path('build/outputs/apk/reproducible/release');m=json.loads((folder/'output-metadata.json').read_text())
    require(m['applicationId']=='com.fox.runner' and m['variantName']=='reproducibleRelease' and len(m['elements'])==1,'Wrong Release output variant')
    e=m['elements'][0];apk=(folder/e['outputFile']).resolve()
    require(apk.parent==folder.resolve() and len(list(folder.glob('*.apk')))==1 and e['versionName']==VERSION and e['versionCode']==check(),'Wrong/ambiguous Release APK')
    info=inspect_apk(apk,VERSION,check())
    old=json.loads(Path('work/p080-public/identity.json').read_text())
    require(info['offline']==old['offline'],'Permissions/components changed since published P080')
    log=(Path(os.environ['RUNNER_TEMP'])/'p081-release-gradle.log').read_text()
    for task in ('minifyReproducibleReleaseWithR8','optimizeReproducibleReleaseResources','assembleReproducibleRelease'):
        require(task in log and not re.search(re.escape(task)+r' (?:NO-SOURCE|SKIPPED|FROM-CACHE)',log),'Actual optimized Release task missing: '+task)
    require(not Path('dist').exists(),'Release output must be fresh');Path('dist').mkdir()
    shutil.copy2(apk,Path('dist')/APK)
    info.update(commit=a['source'],productSourceCommit=a['source'],apkBuildCommit=git('rev-parse','HEAD'),
                workflowCommit=c['workflowCommit'],mainTree=a['mainTree'],variant='reproducibleRelease',
                buildRunId=os.environ['GITHUB_RUN_ID'],buildRunAttempt=os.environ['GITHUB_RUN_ATTEMPT'],testRunId=a['testRunId'],
                run=f'https://github.com/{REPO}/actions/runs/'+os.environ['GITHUB_RUN_ID'],jdk='Temurin 21',javaSource=17,
                gradle='9.8.2',agp='9.5.0',buildTools='36.0.0',ciTimezone='Asia/Singapore',r8TaskExecuted=True,resourceOptimizationTaskExecuted=True)
    for field, filename in [('signatureOutput','signature-verification.txt'),('alignmentOutput','zipalign-verification.txt'),('aaptBadging','aapt-badging.txt'),('manifest','manifest.xml')]:
        (Path('dist')/filename).write_text(info.pop(field)+'\n')
    Path('dist/build-info.json').write_text(json.dumps(info,indent=2)+'\n')
    shutil.copy2('work/p080-public/identity.json','dist/p080-public-baseline.json')
    Path('dist/SHA256SUMS').write_text(info['apkSha256']+'  '+APK+'\n')
    print(json.dumps({k:info[k] for k in ('commit','applicationId','versionName','versionCode','apkSha256','apkBytes','certificateSha256')},indent=2))

def finalize():
    c,_=load();a=c['approval'];info=json.loads(Path('dist/build-info.json').read_text())
    runtime=json.loads(Path('dist/p081-upgrade-retention.json').read_text())
    require(runtime['passed'] is True and runtime['source']==a['source'] and runtime['apkSha256']==info['apkSha256'] and runtime['uninstalled'] is False and runtime['dataCleared'] is False,'Signed upgrade missing/failed')
    require(runtime['before']['database']==runtime['after']['database'] and runtime['before']['privateFiles']==runtime['after']['privateFiles'],'Upgrade data differs')
    from p08_map_fixture import verify_local
    verify_local(Path('work/real-map'))
    shutil.copy2('work/p081-approved-tests.json','dist/test-summary.json')
    g=json.loads(Path('dist/test-summary.json').read_text());info['runtimeSmokeVerified']=True
    Path('dist/build-info.json').write_text(json.dumps(info,indent=2)+'\n')
    Path('dist/RELEASE_NOTES.md').write_text(f'''# [TEST][P0.8.1] {VERSION}

历史运动记录新增离线地图轨迹、无适用地图时的独立 Canvas 轨迹，以及按累计运动时间显示的速度曲线。保留起终点、轨迹断点、原心率曲线、统计和 GPX 操作。GPS 估算速度在页面明确标注；仅保存 BLE 速度的室内运动也可显示速度。

- Application ID: `com.fox.runner`
- Version Name / Code: `{VERSION}` / `{info['versionCode']}`
- Product source / APK build / Tag target: `{info['commit']}`
- APK SHA-256: `{info['apkSha256']}`
- Certificate SHA-256: `{CERT}`
- Fixed-key build and API35 upgrade: {info['run']}
- Final exact-source complete tests: https://github.com/{REPO}/actions/runs/{a['testRunId']}
- JVM: 343/343; API35: 599 passed, 1 original Skip (600 total); Python: {g['python']['passed']}/{g['python']['tests']}.
- Original Skip: `TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`, not counted as passed.
- Lint: 0 Error, 1125 Warning, 191 Hint. Original inspection configuration retained.
- Four themes × Light/Dark, 32 native history screenshots reviewed; signed upgraded Release screenshots archived separately.
- Actual public P0.8.0 (6782) → fixed-key P0.8.1 install-r: database schema43, history/GPS/raw HR, preferences, themes, offline maps, selected route/library and GPX retained. Never uninstall or clear app data to upgrade.

`NEEDS_DEVICE_VALIDATION`: real-phone GNSS, BLE heart-rate strap radio connection, OEM background behavior, physical-device Back gestures, long-duration stability and real recipient share apps. API35 emulator evidence is not hardware acceptance.

This independent test Pre-release is not stable or Latest. No automatic route planning, new recording/data logic, permissions or online maps. P0.8.0 assets remain unchanged. Development is frozen after delivery.
''')
    shutil.copy2('dist/RELEASE_NOTES.md','dist/FINAL_DELIVERY.md')
    with zipfile.ZipFile('dist/raw-test-evidence.zip','w',zipfile.ZIP_DEFLATED) as z:
        for root in (Path('gate/build/test-results'),Path('gate/build/outputs/androidTest-results'),Path('gate/build/reports/p081-focused/results'),Path('build/reports/p081-upgrade')):
            for p in sorted(root.rglob('*')):
                if p.is_file() and p.suffix in ('.xml','.json','.png','.txt','.log','.gpx'):z.write(p,str(p))
        for p in sorted(Path('gate/work/p081-logs').glob('*.log')):z.write(p,str(p))
    with zipfile.ZipFile('dist/history-theme-screenshots.zip','w',zipfile.ZIP_DEFLATED) as z:
        for row in a['reviewedScreenshots']:
            z.write(Path('gate')/row['file'],Path(row['file']).name)
        for p in sorted(Path('build/reports/p081-upgrade').rglob('*.png')):z.write(p,'signed-upgrade/'+p.name)
    manifest={p.name:digest(p.read_bytes()) for p in sorted(Path('dist').iterdir()) if p.is_file() and p.name!='ARTIFACT-MANIFEST.json'}
    Path('dist/ARTIFACT-MANIFEST.json').write_text(json.dumps(manifest,indent=2)+'\n')

if __name__=='__main__':
    {'baseline':baseline,'verify':verify,'finalize':finalize}[sys.argv[1]]()
