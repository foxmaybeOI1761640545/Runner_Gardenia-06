"""Compare every released source ZIP member to its exact Git blob identity."""
import hashlib,json,subprocess,sys,zipfile
from pathlib import Path

def verify(folder,source):
    folder=Path(folder);identity=json.loads((folder/'SOURCE_IDENTITY.json').read_text());assert identity['sourceCommit']==identity['testCommit']==identity['apkBuildCommit']==source
    archive=folder/identity['sourceZip'];raw=archive.read_bytes();assert len(raw)==identity['sourceZipBytes'] and hashlib.sha256(raw).hexdigest()==identity['sourceZipSha256']
    rows=subprocess.check_output(['git','ls-tree','-r','-z',source]);blobs={}
    for row in rows.split(b'\0'):
        if not row:continue
        fields,path=row.split(b'\t',1);mode,kind,sha=fields.decode().split();assert kind=='blob';blobs[path.decode()]=sha
    prefix='RunnerGardenia-P0.9.1/';files=[]
    with zipfile.ZipFile(archive) as z:
        assert z.testzip() is None
        for entry in z.infolist():
            assert entry.filename.startswith(prefix) and not Path(entry.filename).is_absolute() and '..' not in Path(entry.filename).parts
            if entry.is_dir():continue
            name=entry.filename[len(prefix):];assert name in blobs and name not in files
            data=z.read(entry);sha=hashlib.sha1(b'blob '+str(len(data)).encode()+b'\0'+data).hexdigest();assert sha==blobs[name],name
            assert not name.lower().endswith(('.jks','.keystore','.p12','.pfx','.apk')) and entry.file_size!=105834033 and not name.endswith('/real.map')
            files.append(name)
    assert set(files)==set(identity['includedFiles'])
    for path,key in (('src','allSourceTree'),('src/main','mainTree'),('src/release','releaseTree')):
        assert identity[key]==subprocess.check_output(['git','rev-parse',source+':'+path],text=True).strip()
    return {'source':source,'sourceZipSha256':identity['sourceZipSha256'],'sourceZipBytes':len(raw),'zipCrcVerified':True,'allIncludedGitBlobsVerified':True,'verifiedFileCount':len(files),'sourceTestBuildIdentityMatches':True,'forbiddenKeyApkAndFullMapMembersAbsent':True}
if __name__=='__main__':print(json.dumps(verify(sys.argv[1],sys.argv[2]),indent=2))
