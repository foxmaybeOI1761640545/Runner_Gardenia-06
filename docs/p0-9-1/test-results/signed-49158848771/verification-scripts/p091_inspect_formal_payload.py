"""Independently verify accepted Actions ZIP and actual signed upgrade data (no approvals)."""
import sys,json,hashlib,zipfile,subprocess,re,datetime,struct,xml.etree.ElementTree as ET
from decimal import Decimal, ROUND_HALF_UP
from pathlib import Path
sys.path.insert(0,str(Path('work').resolve()))
from p091_verify_v2 import verify as verify_v2
from p091_manifest_identity import manifest
from p091_verify_resource_mapping import inspect as inspect_resources
from p091_verify_source_zip import verify as source_zip
archive,metadata,out=map(Path,sys.argv[1:4]);out.mkdir(parents=True,exist_ok=True)
source,workflow=sys.argv[4:6];run=int(sys.argv[6]);test_run=int(sys.argv[7])
meta=json.loads(metadata.read_text());sha=hashlib.sha256(archive.read_bytes()).hexdigest()
assert not meta['expired'] and meta['digest']=='sha256:'+sha and meta['size_in_bytes']==archive.stat().st_size
assert meta['workflow_run']['head_sha']==workflow and meta['workflow_run']['id']==run
assert meta['name']==f'RunnerGardenia-P091-Release-{run}-1'
with zipfile.ZipFile(archive) as z:
 assert z.testzip() is None and len(z.namelist())==len(set(z.namelist()))
 assert all(not Path(n).is_absolute() and '..' not in Path(n).parts for n in z.namelist())
 files={n for n in z.namelist() if not n.endswith('/')};assert all(Path(n).name==n for n in files)
 index=json.loads(z.read('ARTIFACT-MANIFEST.json'));assert set(index)==files-{'ARTIFACT-MANIFEST.json'}
 for name,h in index.items():
  with z.open(name) as stream:
   actual=hashlib.file_digest(stream,'sha256').hexdigest();assert actual==h,name
 z.extractall(out)
info=json.loads((out/'build-info.json').read_text());identity=json.loads((out/'SOURCE_IDENTITY.json').read_text());runtime=json.loads((out/'p091-upgrade-retention.json').read_text())
assert info['commit']==info['productSourceCommit']==info['apkBuildCommit']==source
assert info['workflowCommit']==workflow and int(info['buildRunId'])==run and info['testRunId']==test_run
assert info['applicationId']=='com.fox.runner' and info['versionName']=='v0.1.0-p0.9.1' and info['versionCode']==6785
cert='E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22';assert info['certificateSha256']==cert
for k in ('signatureVerified','alignmentVerified','zipCrcVerified','noMapBundled','r8TaskExecuted','resourceOptimizationTaskExecuted','actualP090UpgradeVerified','runtimeSmokeVerified'):assert info[k] is True,k
assert info['debuggable'] is False
apk=out/'RunnerGardenia-P0-Release.apk';assert hashlib.sha256(apk.read_bytes()).hexdigest()==info['apkSha256'] and apk.stat().st_size==info['apkBytes']
# Run separately verified no-SDK readers on the actual new bytes, independently of build-info.
v2=json.loads(subprocess.check_output([sys.executable,'work/p091_verify_v2.py',str(apk)],text=True));axml=manifest(apk)
old=manifest('/workspace/work/p091-baseline/P090.apk')
resource_mapping=inspect_resources(apk);(out/'independent-resource-mapping.json').write_text(json.dumps(resource_mapping,indent=2,ensure_ascii=False)+'\n')
assert axml['applicationId']=='com.fox.runner' and axml['versionCode']==6785 and axml['versionName']=='v0.1.0-p0.9.1' and axml['debuggable'] is False
assert all(axml[k]==old[k] for k in ('permissions','minSdk','targetSdk','applicationId'))
aligned=0;apkraw=apk.read_bytes()
with zipfile.ZipFile(apk) as z:
 assert z.testzip() is None and not any(n.lower().endswith(('.map','.jks','.keystore')) for n in z.namelist())
 for entry in z.infolist():
  if entry.compress_type==zipfile.ZIP_STORED and not entry.is_dir():
   nl,el=struct.unpack_from('<HH',apkraw,entry.header_offset+26)
   assert (entry.header_offset+30+nl+el)%4==0,entry.filename
   aligned+=1
assert aligned>0
assert 'Verification successful' in (out/'zipalign-verification.txt').read_text()
assert re.findall(r'Signer #\d+ certificate SHA-256 digest:\s*([0-9a-fA-F]+)',(out/'signature-verification.txt').read_text())==[cert.lower()]
assert runtime['passed'] and runtime['source']==source and runtime['apkSha256']==info['apkSha256']
assert runtime['baselineVersionCode']==6784 and runtime['versionCode']==6785 and runtime['api']==35
assert runtime['baselineApkSha256']=='308135d3aa297ba88c13e8c4ff55ae73d3debdad3908ba4372a12e5ce889796b'
assert runtime['installMode']=='adb install -r' and 'Success' in runtime['installOutput']
assert runtime['uninstalled'] is False and runtime['dataCleared'] is False
assert runtime['actualNativeCoordinateReadback'] is True and set(runtime['coordinateFixture'])=={'start','end','via'}
native_test=json.loads(Path(f'docs/p0-9-1/test-results/accepted-{test_run}/results-p091.json').read_text())['entryE2E']
assert native_test['source']==source and native_test['coordinateEntryVerified'] is True and native_test['coordinateRoadLegs']==2
assert runtime['coordinateFixture']==native_test['coordinateFixture']
assert native_test['roadPoints']>20 and native_test['roadMeters']>1000
before,after=runtime['before'],runtime['after'];assert before['versionCode']==6784 and after['versionCode']==6785
keys=('database','privateFiles','preferences','preferencesSha256','map','routeSelection','publicGpx')
comparison={k:before[k]==after[k] for k in keys};assert all(comparison.values())
assert before['database']['schema']==43 and before['database']['counts']=={'tracks':2,'trackpoints':88,'heart_rate_samples':80}
assert before['map']=={'bytes':105834033,'sha256':'5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e'}
for key in ('actualSignedHistoryMap','actualSignedStandaloneCanvas','actualSignedSpeedAndOriginalHeart','actualGpxShareChooserAndExport','actualRetainedRouteFollowing','actualSignedRoadPlanner','actualWaypointSaveReopenAndFollow'):assert runtime[key] is True
for stage in ('afterNativeHistory','afterSignedPlanner'):
 assert runtime[stage]['database']['rowsSha256']==before['database']['rowsSha256']
 assert runtime[stage]['database']['counts']==before['database']['counts'] and runtime[stage]['map']==before['map']
for name,row in before['privateFiles'].items():
 if name not in ('files/route-follow/state.json','files/route-library/index.bin','files/route-library/index.mirror'):assert runtime['afterSignedPlanner']['privateFiles'][name]==row
assert len([n for n in runtime['afterSignedPlanner']['privateFiles'] if n.startswith('files/route-library/routes/') and n.endswith('.route')])==2
screens=out/'signed-native';screens.mkdir(exist_ok=True)
with zipfile.ZipFile(out/'SIGNED_UPGRADE_EVIDENCE.zip') as z:
 assert z.testzip() is None and all(not Path(n).is_absolute() and '..' not in Path(n).parts for n in z.namelist())
 for row in runtime['screenshots']+runtime['plannerScreenshots']:
  for k,hk in [('file','sha256'),('nativeWindowFile','nativeWindowSha256')]:
   raw=z.read(row[k]);assert hashlib.sha256(raw).hexdigest()==row[hk];(screens/row[k]).write_bytes(raw)
 # Actual XML/PNG export data is verified, not inferred from screenshots being present.
 export=ET.fromstring(z.read('upgraded-export.gpx'));assert len(export.findall('.//{http://www.topografix.com/GPX/1/1}trkpt'))==40
 assert b'Success' in z.read('install.txt')
 stops=ET.fromstring(z.read('signed-coordinate-stops.xml'));labels={n.get('text') for n in stops.iter('node')}
 for key,label in (('start','S'),('via','W1'),('end','E')):
  parts=[str(Decimal(v).quantize(Decimal('0.000001'),rounding=ROUND_HALF_UP)) for v in runtime['coordinateFixture'][key].split(',')]
  assert label+' · '+','.join(parts) in labels
assert len(runtime['screenshots'])==32 and len(runtime['plannerScreenshots'])==3
source_proof=source_zip(out,source)
report={'verifiedAt':datetime.datetime.now(datetime.timezone.utc).isoformat(),'source':source,'workflowCommit':workflow,'buildRunId':run,'artifact':meta,'originalArchiveSha256':sha,'allPayloadAssetHashesVerified':True,'apk':info,'independentV2':v2,'independentBinaryManifest':axml,'actualResourceIdLocaleMappingsVerified':resource_mapping['actualResourceIdLocaleMappingsVerified'],'independentlyAlignedStoredZipEntries':aligned,'sourceZipVerification':source_proof,'immediateInstallRComparison':comparison,'afterNativeAndPlannerHistoryRowsRetained':True,'originalPrivateRouteMapGpxPreserved':True,'exactlyOneNewPlannedRoute':True,'actualNativeGpxExportPoints':40,'signedPngAndXmlHashesVerified':35,'signedNativeCoordinateTripletMatchesExecutedTestProofAndActualStopsXml':True,'actualPixelReview':'PENDING_ACTUAL_VIEWING','fixtureScope':'Disposable API35 emulator controlled historical GPS/HR/GPX/route/preferences data; no claim of user-device/hardware validation.','physicalDevices':'NEEDS_DEVICE_VALIDATION'}
(out/'independent-technical-inspection.json').write_text(json.dumps(report,indent=2,ensure_ascii=False)+'\n')
print(json.dumps({'source':source,'apkSha256':info['apkSha256'],'apkBytes':info['apkBytes'],'installed6784to6785':True,'immediateRetention':comparison,'sourceGitBlobs':source_proof['verifiedFileCount'],'signedScreens':35,'actualPixelReview':'PENDING_ACTUAL_VIEWING'},indent=2))
