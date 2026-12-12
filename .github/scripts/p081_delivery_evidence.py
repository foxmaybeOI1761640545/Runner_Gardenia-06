"""Append final reports to the accepted P081 Release; never build/sign/replace APKs."""
import datetime
import io
import json
import os
from pathlib import Path
import urllib.parse
import urllib.request
import zipfile
from p081_release import accepted_run, digest, require
from p081_publish import protected_history
from p081_version import APK, CERT, REPO, TAG, VERSION, git
from publish_release import GitHub

DELIVERY_BRANCH = 'delivery/p0-8-1-final-evidence'
SOURCE = '89d5f80b766ec53e79bd2a30212ca37ece697889'
SIGNING = '5c71fa154c829e1d26054566638dcfd4b5435102'
PUBLICATION = '254f41afc6bc65d271d3376e92609d35e2785937'
APK_SHA = 'ae0e25be34d9aa8bc70aa8f75b9082640c6d118f0d30d2eae428ce7780027ae2'
TAG_OBJECT = 'd601627673e9d8ed746f901281690d53f88f8a5d'
ROOT = Path('docs/p0-8-1/evidence/final')
NAMES = {'30-final-delivery.md', 'public-verification.json', 'FINAL_VALIDATION_EVIDENCE.zip',
         'final-delivery-identity.json', 'DELIVERY-MANIFEST.json'}


def raw_public(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': 'RunnerGardenia-P081-report-verification'}), timeout=120) as response:
        require(response.status == 200, 'Anonymous download failed')
        return response.read()


def main():
    require(os.environ.get('GITHUB_REPOSITORY') == REPO and os.environ.get('GITHUB_EVENT_NAME') == 'push'
            and os.environ.get('GITHUB_REF') == 'refs/heads/' + DELIVERY_BRANCH, 'Only dedicated branch push may append reports')
    head = git('rev-parse', 'HEAD')
    require(head == os.environ['GITHUB_SHA'] and not git('status', '--porcelain'), 'Exact clean delivery checkout required')
    require('[p081-deliver-reviewed-reports]' in git('show', '-s', '--format=%B', head), 'Explicit report transfer marker missing')
    paths = git('diff-tree', '--no-commit-id', '--name-only', '--no-renames', '-r', SOURCE, head).splitlines()
    allowed = {'.github/p081/release-approval.json', '.github/p081/publication-approval.json',
               '.github/scripts/p081_delivery_evidence.py', '.github/workflows/p081-delivery-evidence.yml'}
    require(all(p.startswith('docs/') or p in allowed for p in paths), 'Report transfer changed tested product/configuration')
    for path in ('src', 'version.properties', 'release-ledger.json'):
        require(git('rev-parse', head + ':' + path) == git('rev-parse', SOURCE + ':' + path), 'Product/version tree changed')
    api = GitHub()
    for run, commit, workflow, job in ((48971744233, SOURCE, '.github/workflows/p081-history.yml', 'debug-and-api35'),
                                     (48976540285, SIGNING, '.github/workflows/p081-release.yml', 'signed'),
                                     (48978083581, PUBLICATION, '.github/workflows/p081-release.yml', 'independent-public-verification')):
        accepted_run(api, run, commit, workflow, job)
    protected_history(api)
    tag = api.request(api.base + '/git/ref/tags/' + TAG)
    require(tag['object']['sha'] == TAG_OBJECT, 'Immutable Tag object changed')
    require(api.request(api.base + '/git/tags/' + TAG_OBJECT)['object'] == {'sha': SOURCE, 'type': 'commit', 'url': api.base + '/git/commits/' + SOURCE}, 'Tag target changed')
    publication = json.loads((ROOT / 'publication.json').read_text())
    info = json.loads((ROOT / 'build-info.json').read_text())
    public = json.loads((ROOT / 'public-verification.json').read_text())
    require(publication['source'] == info['commit'] == public['source'] == SOURCE
            and publication['apkSha256'] == info['apkSha256'] == public['apkSha256'] == APK_SHA
            and info['versionName'] == VERSION and info['versionCode'] == 6783 and info['certificateSha256'] == CERT
            and info['runtimeSmokeVerified'] and public['signatureVerified'] and public['alignmentVerified']
            and public['passed'] and public['prerelease'] and not public['latest'], 'Accepted source/APK/public proof changed')
    release = api.release(TAG)
    require(release['id'] == 479485326 and not release['draft'] and release['prerelease'], 'Only existing accepted test Pre-release may receive reports')
    assets = {a['name']: a for a in api.assets(release)}
    original = {a['name']: a for a in publication['assets']}
    require(set(assets) <= set(original) | NAMES, 'Unexpected Release asset set')
    for name, old in original.items():
        require(name in assets and all(assets[name][k] == old[k] for k in ('id', 'size', 'digest')), 'Original asset changed: ' + name)
    require(digest(raw_public(assets[APK]['browser_download_url'])) == APK_SHA, 'Public APK differs from accepted signed bytes')
    source_zip = ROOT / 'raw-lint-helpers.zip'
    require(digest(source_zip.read_bytes()) == '2679c36c7fcf635d4fdaa3a90abd8c4351fd0e74d8a4664f10d08e90ec04dd87', 'Raw lint/helper evidence changed')
    timestamp = datetime.datetime.fromisoformat(git('show', '-s', '--format=%cI', head))
    out = Path('delivery-dist'); out.mkdir()
    report_path = Path('docs/p0-8-1/30-final-delivery.md')
    report = '\n'.join(f'|最终交付文档 HEAD|`{head}`，完整身份见 `final-delivery-identity.json`。|' if line.startswith('|最终交付文档 HEAD|') else line for line in report_path.read_text().splitlines()) + '\n'
    report = report.replace('](evidence/final)', f'](https://github.com/{REPO}/tree/{head}/docs/p0-8-1/evidence/final)')
    (out / '30-final-delivery.md').write_text(report)
    (out / 'public-verification.json').write_bytes((ROOT / 'public-verification.json').read_bytes())
    def add(z, name, raw):
        require(not Path(name).is_absolute() and '..' not in Path(name).parts, 'Unsafe evidence path')
        item = zipfile.ZipInfo(name, timestamp.timetuple()[:6]); item.compress_type = zipfile.ZIP_DEFLATED
        z.writestr(item, raw)
    with zipfile.ZipFile(out / 'FINAL_VALIDATION_EVIDENCE.zip', 'w', compression=zipfile.ZIP_DEFLATED) as archive:
        for file in sorted(ROOT.rglob('*')):
            if file.is_file():
                require(file.suffix.lower() in {'.json', '.txt', '.jpg', '.png', '.zip'}, 'Unexpected evidence type')
                add(archive, str(file), file.read_bytes())
        with zipfile.ZipFile(source_zip) as raw:
            require(raw.testzip() is None, 'Corrupt raw lint/helper evidence')
            for name in sorted(raw.namelist()): add(archive, name, raw.read(name))
    identity = {'schema': 1, 'frozen': True, 'versionName': VERSION, 'versionCode': 6783, 'applicationId': 'com.fox.runner',
                'productSourceCommit': SOURCE, 'apkBuildCommit': SOURCE, 'signingWorkflowCommit': SIGNING,
                'signingRunId': 48976540285, 'tag': TAG, 'tagObject': TAG_OBJECT, 'tagCommit': SOURCE,
                'prMergeCommit': publication['mergeCommit'], 'publicationWorkflowCommit': PUBLICATION,
                'publicationRunId': 48978083581, 'finalDeliveryDocumentationHead': head, 'finalDocumentationBranch': DELIVERY_BRANCH,
                'reportTransferRunId': os.environ['GITHUB_RUN_ID'], 'productInputTreesSameAsBuild': True,
                'apkSha256': APK_SHA, 'apkBytes': info['apkBytes'], 'certificateSha256': CERT,
                'release': release['html_url'], 'apkDownload': assets[APK]['browser_download_url'],
                'prerelease': True, 'latest': False, 'publicVerificationPassed': True,
                'gitReportSha256': digest(report_path.read_bytes()), 'releaseReportSha256': digest((out / '30-final-delivery.md').read_bytes()),
                'finalValidationEvidenceSha256': digest((out / 'FINAL_VALIDATION_EVIDENCE.zip').read_bytes()),
                'originalAssetsReplaced': False, 'originalP080AssetsUnchanged': True,
                'physicalDevices': 'NEEDS_DEVICE_VALIDATION', 'createdAt': timestamp.isoformat()}
    (out / 'final-delivery-identity.json').write_text(json.dumps(identity, indent=2) + '\n')
    def upload(file):
        raw = file.read_bytes(); current = {a['name']: a for a in api.assets(release)}
        if file.name in current:
            asset = current[file.name]
            require(asset['size'] == len(raw) and asset['digest'] == 'sha256:' + digest(raw), 'Existing report differs; never replace it')
        else:
            asset = api.request(release['upload_url'].split('{')[0] + '?name=' + urllib.parse.quote(file.name), 'POST', raw)
        require(asset['size'] == len(raw) and asset['digest'] == 'sha256:' + digest(raw)
                and digest(api.request(asset['url'], binary=True)) == digest(raw), 'Uploaded report bytes differ')
    for file in sorted(out.iterdir()): upload(file)
    current = [a for a in api.assets(release) if a['name'] != 'DELIVERY-MANIFEST.json']
    require(len(current) == 19, 'Incomplete report appendices')
    manifest = {'schema': 1, 'tag': TAG, 'source': SOURCE, 'apkSha256': APK_SHA, 'documentationHead': head,
                'scope': 'All19 initial signed assets and report appendices, except this manifest itself; original signed-stage ARTIFACT-MANIFEST unchanged.',
                'assets': [{k: a[k] for k in ('id', 'name', 'size', 'digest', 'browser_download_url')} for a in sorted(current, key=lambda a: a['name'])]}
    (out / 'DELIVERY-MANIFEST.json').write_text(json.dumps(manifest, indent=2) + '\n'); upload(out / 'DELIVERY-MANIFEST.json')
    for file in sorted(out.iterdir()):
        url = f'https://github.com/{REPO}/releases/download/{TAG}/' + urllib.parse.quote(file.name)
        require(digest(raw_public(url)) == digest(file.read_bytes()), 'Anonymous report download differs')
    marker = '\n\n<!-- P081_FINAL_DELIVERY -->\n'
    body = release['body'].split(marker)[0] + marker + f'完整最终交付报告：[30-final-delivery.md](https://github.com/{REPO}/releases/download/{TAG}/30-final-delivery.md)。最终文档HEAD：`{head}`。公开下载核验通过。完整Lint XML/辅助测试/八主题联系表/失败记录见 FINAL_VALIDATION_EVIDENCE.zip；全部资产摘要见 DELIVERY-MANIFEST.json。原APK和签名资产未替换。\n\n原P080专用阶段工作流按P080/6782身份拒绝P081，未执行JUnit；原保护不修改，真实失败记录见完整报告。独立P081完整测试、固定签名、实际升级及公开下载门禁全部通过。硬件验收仍为 NEEDS_DEVICE_VALIDATION。\n'
    api.request(api.base + '/releases/' + str(release['id']), 'PATCH', {'body': body, 'draft': False, 'prerelease': True, 'make_latest': 'false'})
    final = {a['name']: a for a in api.assets(release)}
    require(set(final) == set(original) | NAMES, 'Final Release asset set differs')
    for name, old in original.items(): require(all(final[name][k] == old[k] for k in ('id', 'size', 'digest')), 'Original signed asset changed')
    protected_history(api)
    (out / 'transfer-receipt.json').write_text(json.dumps({'passed': True, 'documentationHead': head, 'source': SOURCE,
        'apkSha256': APK_SHA, 'release': release['html_url'], 'appendedAssets': sorted(NAMES), 'anonymousDownloadsVerified': True,
        'originalAssetsUnchanged': True, 'originalP080HistoryUnchanged': True}, indent=2) + '\n')
    print('Verified five appended reports, anonymous downloads and unchanged original assets')


if __name__ == '__main__':
    main()
