"""Transport verified P093 files to one existing draft. No signing, tagging or publication."""
from pathlib import Path
import json
from publish_release import GitHub, digest
from p091_release import require
from p093_release import SOURCE, VERSION, APK, REPO

TAG = 'test-p0-' + VERSION
OBJECT = 'da3b3b70be2424c1e70096032e9e4f8311538e25'
DRAFT = 488932108
CHECKSUMS = 'bdb37c99be8fa7c5cd511560588cd88ac3820ddb51a89218e1e6bdab49360812'


def transfer():
    folder = Path('dist')
    sums = (folder / 'SHA256SUMS').read_bytes()
    require(digest(sums) == CHECKSUMS, 'Unexpected file list')
    files = {line[66:]:line[:64] for line in sums.decode().splitlines()}
    files['SHA256SUMS'] = CHECKSUMS
    require(len(files)==11 and set(files)=={p.name for p in folder.iterdir()}, 'Unexpected inventory')
    for name, sha in files.items():
        require(digest((folder/name).read_bytes()) == sha, 'Local digest mismatch: '+name)
    receipt = json.loads((folder/'upgrade-retention.json').read_text())
    require(receipt['passed'] and receipt['apkSha256']==files[APK] and receipt['source']==SOURCE, 'Upgrade evidence mismatch')
    api = GitHub()
    require(api.repo == REPO, 'Unexpected repository')
    for run, head in [(50467555496, 'f48814021c0e208d54c107e57dc984c84b7023bc'),
                      (50467713951, '0cca13fa12e40bc0b9526bc0548de6183e4e9553')]:
        job = api.request(f'{api.base}/actions/runs/{run}')
        require(job['conclusion']=='success' and job['head_sha']==head, 'CI provenance mismatch')
    ref = api.request(f'{api.base}/git/ref/tags/{TAG}')
    tag = api.request(f'{api.base}/git/tags/{OBJECT}')
    require(ref['object']['sha']==OBJECT and tag['object']['sha']==SOURCE and files[APK] in tag['message'], 'Tag mismatch')
    draft = api.request(f'{api.base}/releases/{DRAFT}')
    require(draft['id']==DRAFT and draft['draft'] and draft['prerelease'] and draft['tag_name']==TAG
            and draft['target_commitish']==SOURCE and draft['name']=='[TEST][P0.9.3] '+VERSION
            and draft['body'].replace('\\r','').strip()==(folder/'RELEASE_NOTES.md').read_text().strip(), 'Unexpected draft')
    assets = {a['name']:a for a in api.assets(draft)}
    require(set(assets)<=set(files), 'Unexpected draft assets')
    upload = f'https://uploads.github.com/repos/{REPO}/releases/{DRAFT}/assets'
    require(draft['upload_url'].split('{')[0]==upload, 'Wrong upload target')
    for name, sha in files.items():
        data = (folder/name).read_bytes()
        asset = assets.get(name) or api.request(upload+'?name='+name,'POST',data)
        require(asset['state']=='uploaded' and asset['digest']=='sha256:'+sha and asset['size']==len(data),
                'Uploaded asset differs: '+name)
        require(api.request(asset['url'],binary=True)==data, 'Downloaded draft bytes differ: '+name)
        print('Draft readback OK',name,sha,flush=True)
    require(len(api.assets(draft))==len(files), 'Incomplete draft')


if __name__=='__main__':
    transfer()
