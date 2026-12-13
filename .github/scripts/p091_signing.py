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
from p091_version import APK, BASE, CERT, REPO, TAG, VERSION, check, git
from p091_release import digest, load, require

OLD_SHA='308135d3aa297ba88c13e8c4ff55ae73d3debdad3908ba4372a12e5ce889796b'
OLD_BYTES=3399948
OLD_TAG='test-p0-v0.1.0-p0.9.0'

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
    offline=inspect_offline(xml,True)
    with zipfile.ZipFile(apk) as z:
        require(z.testzip() is None and 'AndroidManifest.xml' in z.namelist() and not any(n.lower().endswith('.map') for n in z.namelist()),'APK ZIP corrupt or map packaged')
    return {'applicationId':'com.fox.runner','versionName':name,'versionCode':code,'certificateSha256':CERT,
            'apkSha256':digest(apk.read_bytes()),'apkBytes':apk.stat().st_size,'signatureVerified':True,
            'alignmentVerified':True,'zipCrcVerified':True,'noMapBundled':True,'debuggable':False,
            'signatureOutput':signature,'alignmentOutput':alignment,'aaptBadging':badging,'manifest':xml,'offline':offline}

def inspect_offline(xml,planner):
    import xml.etree.ElementTree as ET
    from p08_apk_check import route_components
    import verify_p0_offline as original
    with route_components():
        if planner:
            original.COMPONENTS={**original.COMPONENTS,'activity':original.COMPONENTS['activity']|{'de.dennisguse.opentracks.p0.routes.planner.RoutePlannerActivity'}}
        return original.inspect(ET.fromstring(xml),True)

def baseline():
    out=Path('work/p090-public');out.mkdir(parents=True,exist_ok=True)
    url=f'https://github.com/{REPO}/releases/download/{OLD_TAG}/{APK}'
    # Deliberately no Authorization header and no GH client for the public baseline.
    with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'Runner-Gardenia-P09-baseline'}),timeout=120) as response:
        require(response.status==200,'Public P090 HTTP download failed');raw=response.read()
    require(len(raw)==OLD_BYTES and digest(raw)==OLD_SHA,'Public P090 size/SHA256 differs')
    apk=out/APK;apk.write_bytes(raw)
    proof=inspect_apk(apk,'v0.1.0-p0.9.0',6784)
    proof.update(publicUrl=url,anonymousDownload=True,httpStatus=200,source='57bcab439ae46e302ab4b3dd2798b4b500055529')
    (out/'identity.json').write_text(json.dumps(proof,indent=2)+'\n')
    print('Verified anonymous original P090 APK, fixed certificate and alignment')

def verify():
    c,_=load();a=c['approval']
    require(os.environ.get('ANDROID_SIGNING_CERT_SHA256','').strip().replace(':','').upper()==CERT,'Independent certificate variable missing/different')
    folder=Path('build/outputs/apk/reproducible/release');m=json.loads((folder/'output-metadata.json').read_text())
    require(m['applicationId']=='com.fox.runner' and m['variantName']=='reproducibleRelease' and len(m['elements'])==1,'Wrong Release output variant')
    e=m['elements'][0];apk=(folder/e['outputFile']).resolve()
    require(apk.parent==folder.resolve() and len(list(folder.glob('*.apk')))==1 and e['versionName']==VERSION and e['versionCode']==check(),'Wrong/ambiguous Release APK')
    info=inspect_apk(apk,VERSION,check())
    old=json.loads(Path('work/p090-public/identity.json').read_text())
    current=json.loads(json.dumps(info['offline']));require(current==old['offline'],'P090 permissions/components changed')
    require(current==old['offline'],'Unexpected permissions/components changed since published P090')
    log=(Path(os.environ['RUNNER_TEMP'])/'p091-release-gradle.log').read_text()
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
    shutil.copy2('work/p090-public/identity.json','dist/p090-public-baseline.json')
    Path('dist/SHA256SUMS').write_text(info['apkSha256']+'  '+APK+'\n')
    print(json.dumps({k:info[k] for k in ('commit','applicationId','versionName','versionCode','apkSha256','apkBytes','certificateSha256')},indent=2))

def archive_sources(source):
    roots=[p for p in git('ls-tree','--name-only',source).splitlines() if p not in ('docs','.idea')]
    paths=roots+['docs/p0-9','docs/p0-9-1','docs/p0-8-1/evidence/final/version-audit.json','docs/p0-8-1/evidence/final/historical-allocations.json','docs/p0-8-0/evidence/recovery-2026-12-11/build-manifest.json','docs/p0-8-0/evidence/recovery-2026-12-11/ATTRIBUTION.txt','docs/p0-8-0/evidence/phase-C/acceptance.json','docs/p0-8-0/evidence/phase-C/build/reports/p08-stage/gate.json','docs/p0-8-0/evidence/stage-E-attempt12/raw-artifact.zip']
    target=Path('dist/RunnerGardenia-P0.9.1-source.zip')
    with target.open('wb') as output:subprocess.run(['git','archive','--format=zip','--prefix=RunnerGardenia-P0.9.1/',source,*paths],stdout=output,check=True)
    tracked=git('ls-tree','-r','--name-only',source,'--',*paths).splitlines()
    with zipfile.ZipFile(target) as z:
        require(z.testzip() is None,'Source ZIP integrity failed')
        actual=[n.removeprefix('RunnerGardenia-P0.9.1/') for n in z.namelist() if not n.endswith('/')]
        require(set(actual)==set(tracked),'Source ZIP is not the complete selected exact-commit tree')
        for n in z.infolist():
            require(not n.filename.lower().endswith(('.jks','.keystore','.p12','.pfx','.apk')) and n.file_size!=105834033 and not n.filename.endswith('/real.map'),'Forbidden source archive material')
        require(any(n.endswith('/gradlew') for n in z.namelist()) and sum('/src/' in n for n in z.namelist())>100,'Source archive is incomplete')
    return {'sourceCommit':source,'sourceTree':git('rev-parse',source+'^{tree}'),'allSourceTree':git('rev-parse',source+':src'),'mainTree':git('rev-parse',source+':src/main'),'releaseTree':git('rev-parse',source+':src/release'),'sourceZip':target.name,'sourceZipBytes':target.stat().st_size,'sourceZipSha256':digest(target.read_bytes()),'includedFiles':tracked,'excluded':'Git internals, IDE state and legacy bulk documentation evidence; all application/build/test source and required historical test fixtures included'}

def finalize():
    c,_=load();a=c['approval'];info=json.loads(Path('dist/build-info.json').read_text());runtime=json.loads(Path('dist/p091-upgrade-retention.json').read_text())
    require(runtime['passed'] is True and runtime['source']==a['source'] and runtime['apkSha256']==info['apkSha256'] and runtime['uninstalled'] is False and runtime['dataCleared'] is False,'Actual P090 to P091 signed upgrade missing or failed')
    from p091_upgrade import validate
    validate(runtime['before'],runtime['after'],info['versionCode'])
    require(runtime['actualRetainedRouteFollowing'] and runtime['actualSignedRoadPlanner'] and runtime['actualWaypointSaveReopenAndFollow'] and len(runtime['plannerScreenshots'])==3 and len(runtime['screenshots'])==32,'Signed old/new route functionality or actual native evidence missing')
    require(runtime['afterNativeHistory']['database']['rowsSha256']==runtime['before']['database']['rowsSha256'] and runtime['afterSignedPlanner']['database']['rowsSha256']==runtime['before']['database']['rowsSha256'],'History or planner changed retained data')
    from p08_map_fixture import verify_local
    verify_local(Path('work/real-map'))
    summary=json.loads(Path('work/p091-approved-tests.json').read_text());require(summary['source']==a['source'],'Test summary source differs')
    Path('dist/test-summary.json').write_text(json.dumps(summary,indent=2)+'\n')
    identity=archive_sources(a['source']);identity.update(testCommit=a['source'],apkBuildCommit=info['apkBuildCommit'],tagCommit=a['source'])
    Path('dist/SOURCE_IDENTITY.json').write_text(json.dumps(identity,indent=2)+'\n')
    info.update(runtimeSmokeVerified=True,actualP090UpgradeVerified=True,sourceZipSha256=identity['sourceZipSha256'],sourceZipBytes=identity['sourceZipBytes'],sourceTree=identity['sourceTree'],allSourceTree=identity['allSourceTree'])
    Path('dist/build-info.json').write_text(json.dumps(info,indent=2)+'\n')
    raw=json.loads(Path('gate/build/reports/p09/results.json').read_text())
    mapping=Path('build/outputs/mapping/reproducibleRelease/mapping.txt');require(mapping.is_file(),'Actual R8 mapping missing');shutil.copy2(mapping,'dist/mapping-reproducibleRelease.txt')
    Path('dist/real-map-route-receipt.json').write_text(json.dumps({'source':a['source'],'jvm':raw['realMap'],'android':raw['realMapAndroid'],'poiAndroid':raw['realPoiAndroid']},indent=2)+'\n')
    Path('dist/data-retention.json').write_text(json.dumps({k:runtime[k] for k in ('source','apkSha256','before','after','afterNativeHistory','afterSignedPlanner','uninstalled','dataCleared')},indent=2)+'\n')
    with zipfile.ZipFile('dist/raw-test-evidence.zip','w',zipfile.ZIP_DEFLATED) as z:
        for root in ('gate/build/test-results','gate/build/outputs/androidTest-results','gate/build/reports','gate/work/p09-logs'):
            for p in sorted(Path(root).rglob('*')):
                if p.is_file() and p.suffix in ('.xml','.json','.log') and 'p09-focused' not in p.parts:z.write(p,p.relative_to('gate').as_posix())
    with zipfile.ZipFile('dist/p09-route-planner-screenshots.zip','w',zipfile.ZIP_DEFLATED) as z:
        for row in a['reviewedScreenshots']+a['reviewedP091Screenshots']:
            p=Path('gate')/row['file'];require(digest(p.read_bytes())==row['sha256'],'Reviewed planner PNG changed');z.write(p,p.name)
        z.writestr('review.json',json.dumps({'source':a['source'],'reviewedScreenshots':a['reviewedScreenshots']+a['reviewedP091Screenshots']},indent=2)+'\n')
    with zipfile.ZipFile('dist/API35-evidence.zip','w',zipfile.ZIP_DEFLATED) as z:
        for p in sorted(Path('gate/build/outputs/managed_device_android_test_additional_output').rglob('*.json')):z.write(p,p.relative_to('gate').as_posix())
    with zipfile.ZipFile('dist/SIGNED_UPGRADE_EVIDENCE.zip','w',zipfile.ZIP_DEFLATED) as z:
        for p in sorted(Path('build/reports/p091-upgrade').rglob('*')):
            if p.is_file():z.write(p,p.relative_to('build/reports/p091-upgrade').as_posix())
    shutil.copy2('docs/p0-9-1/40-device-test-checklist.md','dist/40-device-test-checklist.md')
    notes=f'''# [TEST][P0.9.1] {VERSION}

离线道路路线规划：地图单击/长按选点、整图/可见范围离线POI搜索和坐标输入、最多20个途经点、排序/插入/替换/删除、A*道路路径、各段距离和吸附偏移、复用原路线库保存与跟随。所有地图读取和搜索在后台，失败保留选点，不以直线替代道路结果。

- Application ID / Version Code: `com.fox.runner` / `{info['versionCode']}`
- Product/test/APK source and Tag target: `{a['source']}`
- APK SHA-256: `{info['apkSha256']}`
- Fixed certificate: `{CERT}`
- JVM: {summary['jvm']['passed']}/{summary['jvm']['tests']}; API35: {summary['api35']['passed']} passed / {summary['api35']['tests']} total, 1 verified original Skip; Python: {summary['python']['passed']}/{summary['python']['tests']}.
- 原始105MB地图道路路径和POI实测、原有规划及本轮入口/中文/尺寸的全部UI截图审查、实际固定签名P090→P091覆盖升级及新旧路线跟随已通过。所有原数据和schema43按收据比较。
- 地图缺少foot标签；存在的通行限制被遵守，无法从渲染地图恢复的现实限制需现场核实。仅相交的几何线不推断立交连接。
- `NEEDS_DEVICE_VALIDATION`: 真机GNSS、BLE心率带、OEM后台、真机手势、长时间稳定性及户外规划。
- 独立Pre-release，保持P081为Latest Stable。最终公开验证和文档身份将以独立追加收据交付，不重建或替换本APK。
'''
    Path('dist/RELEASE_NOTES.md').write_text(notes)
    files=sorted(p for p in Path('dist').iterdir() if p.is_file() and p.name not in ('SHA256SUMS','ARTIFACT-MANIFEST.json'))
    Path('dist/SHA256SUMS').write_text(''.join(digest(p.read_bytes())+'  '+p.name+'\n' for p in files))
    manifest={p.name:digest(p.read_bytes()) for p in sorted(Path('dist').iterdir()) if p.is_file() and p.name!='ARTIFACT-MANIFEST.json'}
    Path('dist/ARTIFACT-MANIFEST.json').write_text(json.dumps(manifest,indent=2)+'\n')

if __name__=='__main__':{'baseline':baseline,'verify':verify,'finalize':finalize}[sys.argv[1]]()
