"""One-time licensed data transfer into the pinned GitHub fixture Release.

Temporary transport is never a test source. Tests use p08_map_fixture.download.
No signing secrets, APKs, historical asset replacement, or Android version allocation.
"""
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import urllib.parse
import zipfile
from p08_map_fixture import lock, validate_release, verify_local, fetch_file
from publish_release import GitHub, SafeRedirect
import urllib.request
from html.parser import HTMLParser


def transport_link(html):
    class Links(HTMLParser):
        def __init__(self):super().__init__();self.urls=[]
        def handle_starttag(self,tag,attrs):
            attrs=dict(attrs)
            if tag=='a' and 'download' in attrs.get('class','').split():self.urls.append(attrs.get('href',''))
    links=Links();links.feed(html)
    if len(links.urls)!=1:raise ValueError('Missing unambiguous temporary download link')
    url=urllib.parse.urlsplit(links.urls[0])
    if url.scheme!='https' or url.netloc!='tmpfiles.org' or not url.path.startswith('/dl/') or url.query or url.fragment:raise ValueError('Unexpected temporary download destination')
    return links.urls[0]


def extract_verified(package, directory):
    wanted = {row['name']:row for row in lock()['files']}
    with zipfile.ZipFile(package) as archive:
        entries = archive.infolist()
        if len(entries) != len(wanted) or {e.filename for e in entries} != set(wanted):
            raise ValueError('Unexpected/duplicate transport package entries')
        for entry in entries:
            if entry.file_size != wanted[entry.filename]['bytes'] or (entry.external_attr >> 16) & 0o170000 == 0o120000:
                raise ValueError('Transport entry size/type differs')
        for entry in entries:
            with archive.open(entry) as source, (directory/entry.filename).open('xb') as target:
                shutil.copyfileobj(source,target,1024*1024)
    return verify_local(directory)


def run():
    if (os.environ.get('GITHUB_REPOSITORY'),os.environ.get('GITHUB_REF'),os.environ.get('GITHUB_EVENT_NAME')) != ('foxmaybeOI1761640545/Runner_Gardenia-06','refs/heads/feature/p0-8-0-gpx-route-follow','push'):
        raise ValueError('Exact authorized branch push required')
    api=GitHub(); spec=lock(); release=api.request(api.base+'/releases/'+str(spec['releaseId'])); assets=api.assets(release)
    validate_release(release,assets,allow_draft=True)
    out=Path('build/reports/p08-fixture-bootstrap');out.mkdir(parents=True,exist_ok=True)
    if not release['draft']:
        (out/'result.json').write_text(json.dumps({'publishedFixtureAlreadyPresent':True,'releaseId':release['id'],'tag':spec['tag']},indent=2)+'\n');return
    transport=json.loads(Path('.github/p08/map-bootstrap.json').read_text())
    url=urllib.parse.urlsplit(transport['pageUrl'])
    if transport.get('transportOnly') is not True or url.scheme!='https' or url.netloc!='tmpfiles.org' or url.path.startswith('/dl/') or url.query or url.fragment:
        raise ValueError('Unexpected temporary transport destination')
    with tempfile.TemporaryDirectory(prefix='p08-data-',dir=os.environ.get('RUNNER_TEMP')) as temp:
        root=Path(temp);package=root/'transport.zip'
        # Normal curl client, inherited proxy/TLS trust. No credentials are sent here.
        page=root/'transport-page.html'
        subprocess.run(['curl','--fail','--silent','--show-error','--location','--proto','=https','--proto-redir','=https','--max-time','30',transport['pageUrl'],'-o',str(page)],check=True)
        if page.stat().st_size>100000:raise ValueError('Unexpected transport page size')
        direct=transport_link(page.read_text())
        subprocess.run(['curl','--fail','--silent','--show-error','--location','--proto','=https','--proto-redir','=https','--max-time','180',direct,'-o',str(package)],check=True)
        with package.open('rb') as source:actual=hashlib.file_digest(source,'sha256').hexdigest()
        if package.stat().st_size!=transport['bytes'] or actual!=transport['sha256']:raise ValueError('Temporary package size/SHA-256 differs: bytes='+str(package.stat().st_size)+' sha256='+actual)
        data=root/'data';data.mkdir();proof=extract_verified(package,data)
        uploaded=[]
        for row in spec['files']:
            existing=next((a for a in assets if a['name']==row['name']),None)
            if existing is None:
                endpoint=release['upload_url'].split('{',1)[0]+'?name='+urllib.parse.quote(row['name'],safe='')
                existing=api.request(endpoint,method='POST',data=(data/row['name']).read_bytes())
                assets.append(existing)
            validate_release(release,assets,allow_draft=True)
            uploaded.append({'name':row['name'],'assetId':existing['id'],'bytes':row['bytes'],'sha256':row['sha256']})
        # Before publication, independently download every uploaded Draft asset.
        validate_release(release,assets,allow_draft=True)
        if len(assets)!=len(spec['files']) or {a['name'] for a in assets}!={r['name'] for r in spec['files']}:raise ValueError('Complete data assets required before publication')
        downloaded=root/'redownload';downloaded.mkdir();opener=urllib.request.build_opener(SafeRedirect())
        headers={'Authorization':'Bearer '+api.token,'User-Agent':'Runner-Gardenia-data-verification','Accept':'application/octet-stream'}
        for row in spec['files']:
            asset=next(a for a in assets if a['name']==row['name'])
            fetch_file(asset['url'],downloaded/row['name'],row,opener,headers)
        verify_local(downloaded)
        result={**proof,'source':os.environ['GITHUB_SHA'],'releaseId':release['id'],'tag':spec['tag'],'assets':uploaded,'independentDraftAssetDownloadVerified':True,'temporaryTransportIsNotTestSource':True,'published':False}
        (out/'result.json').write_text(json.dumps(result,indent=2)+'\n')
        # Data only: exact existing Draft, never Latest, never a product release.
        published=api.request(api.base+'/releases/'+str(release['id']),method='PATCH',data={'draft':False,'prerelease':True,'make_latest':'false'})
        validate_release(published,api.assets(published))
        result.update(published=True,htmlUrl=published['html_url'])
        (out/'result.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps(result,indent=2))


if __name__=='__main__':
    try:run()
    except BaseException as error:
        out=Path('build/reports/p08-fixture-bootstrap');out.mkdir(parents=True,exist_ok=True)
        (out/'failure.json').write_text(json.dumps({'source':os.environ.get('GITHUB_SHA'),'passed':False,'error':str(error)},indent=2)+'\n')
        raise
