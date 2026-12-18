"""Supplemental producer checks with explicit synthetic OSM; never a real-map acceptance."""
import os,pathlib,tempfile,subprocess,hashlib,sqlite3,json,unittest,importlib.util,xml.etree.ElementTree as E
import osmium
ROOT=pathlib.Path.cwd();BUILDER=ROOT/'tools/routing-lab/build_topology.py'
class SyntheticProducer(unittest.TestCase):
 def setUp(self):
  self.temp=tempfile.TemporaryDirectory(prefix='p092-producer-');self.folder=pathlib.Path(self.temp.name)
  self.xml=self.folder/'synthetic.osm';self.pbf=self.folder/'synthetic.osm.pbf';self.map=self.folder/'synthetic-map-identity.map';self.output=self.folder/'topology.sqlite'
  self.map.write_bytes(b'SYNTHETIC IDENTITY INPUT, NOT A VALID MAP OR REAL MAP TEST')
  self.xml.write_text('''<osm version="0.6" generator="p092-synthetic-test">
<node id="5000000001" lat="0" lon="0"/><node id="5000000002" lat="0" lon="0.001"/><node id="5000000003" lat="0" lon="0.002"/>
<node id="5000000004" lat="0" lon="0.001"/><node id="5000000005" lat="-0.001" lon="0.001"/><node id="5000000006" lat="0.001" lon="0.001"/><node id="5000000007" lat="0" lon="0.003"/>
<way id="9000000001"><nd ref="5000000001"/><nd ref="5000000002"/><tag k="highway" v="footway"/><tag k="name" v="合成道路"/><tag k="foot" v="designated"/><tag k="access" v="permissive"/></way>
<way id="9000000002"><nd ref="5000000002"/><nd ref="5000000003"/><tag k="highway" v="path"/><tag k="bridge" v="yes"/><tag k="layer" v="1"/><tag k="oneway:foot" v="yes"/></way>
<way id="9000000003"><nd ref="5000000005"/><nd ref="5000000004"/><nd ref="5000000006"/><tag k="highway" v="residential"/><tag k="foot" v="no"/></way>
<way id="9000000004"><nd ref="5000000003"/><nd ref="5000000007"/><tag k="highway" v="footway"/><tag k="tunnel" v="yes"/><tag k="layer" v="-1"/></way></osm>''')
  with osmium.SimpleWriter(str(self.pbf)) as writer:
   class Copy(osmium.SimpleHandler):
    def node(self,n):writer.add_node(n)
    def way(self,w):writer.add_way(w)
   Copy().apply_file(str(self.xml))
  self.sha=hashlib.sha256(self.pbf.read_bytes()).hexdigest()
 def tearDown(self):self.temp.cleanup()
 def run_builder(self,sha=None):return subprocess.run(['python3',str(BUILDER),str(self.pbf),str(self.map),str(self.output),'--pbf-sha256',sha or self.sha],capture_output=True,text=True)
 def build(self):
  r=self.run_builder();self.assertEqual(0,r.returncode,r.stderr)
  return sqlite3.connect(self.output)
 def test_preserves_64bit_identity_shared_nodes_and_distinct_coincident_nodes(self):
  with self.build() as db:
   self.assertEqual(7,db.execute('SELECT count(*) FROM nodes').fetchone()[0]);self.assertEqual(4,db.execute('SELECT count(*) FROM ways').fetchone()[0])
   self.assertEqual(2,db.execute('SELECT count(*) FROM way_nodes WHERE node_id=5000000002').fetchone()[0]);self.assertEqual(1,db.execute('SELECT count(*) FROM way_nodes WHERE node_id=5000000004').fetchone()[0])
   self.assertEqual(db.execute('SELECT lat,lon FROM nodes WHERE id=5000000002').fetchone(),db.execute('SELECT lat,lon FROM nodes WHERE id=5000000004').fetchone())
   self.assertEqual('ok',db.execute('PRAGMA integrity_check').fetchone()[0]);self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
 def test_preserves_walking_structure_tags_and_sha_association(self):
  with self.build() as db:
   tags={i:json.loads(t) for i,t in db.execute('SELECT id,tags FROM ways')}
   self.assertEqual('designated',tags[9000000001]['foot']);self.assertEqual('permissive',tags[9000000001]['access']);self.assertEqual('合成道路',tags[9000000001]['name'])
   self.assertEqual('yes',tags[9000000002]['bridge']);self.assertEqual('1',tags[9000000002]['layer']);self.assertEqual('yes',tags[9000000002]['oneway:foot']);self.assertEqual('no',tags[9000000003]['foot']);self.assertEqual('-1',tags[9000000004]['layer']);self.assertEqual('yes',tags[9000000004]['tunnel'])
   self.assertEqual((1,hashlib.sha256(self.map.read_bytes()).hexdigest(),self.sha),db.execute('SELECT * FROM metadata').fetchone())
  m=json.loads(self.output.with_suffix('.manifest.json').read_text());self.assertEqual(hashlib.sha256(self.output.read_bytes()).hexdigest(),m['topologySha256']);self.assertFalse(self.output.with_suffix('.pending').exists())
 def test_rejects_wrong_source_sha_without_publishing_database(self):
  r=self.run_builder('0'*64);self.assertNotEqual(0,r.returncode);self.assertIn('Fixed source PBF SHA differs',r.stderr);self.assertFalse(self.output.exists());self.assertFalse(self.output.with_suffix('.pending').exists())
 def test_refuses_overwriting_existing_artifact(self):
  with self.build():pass
  before=self.output.read_bytes();r=self.run_builder();self.assertNotEqual(0,r.returncode);self.assertIn('Refuse to replace',r.stderr);self.assertEqual(before,self.output.read_bytes())
if __name__=='__main__':
 spec=importlib.util.spec_from_file_location('p092_helpers',ROOT/'.github/scripts/p092_helpers.py');mod=importlib.util.module_from_spec(spec);spec.loader.exec_module(mod)
 r=unittest.TextTestRunner(verbosity=2,resultclass=mod.Result).run(unittest.defaultTestLoader.loadTestsFromTestCase(SyntheticProducer))
 folder=ROOT/'docs/p0-9-2/evidence/synthetic-producer';folder.mkdir(exist_ok=True)
 root=E.Element('testsuite',name='SYNTHETIC-producer-not-real-PBF',tests=str(r.testsRun),failures=str(len(r.failures)),errors=str(len(r.errors)),skipped=str(len(r.skipped)));root.extend(r.rows);E.ElementTree(root).write(folder/'TEST-synthetic-producer.xml',encoding='utf-8',xml_declaration=True)
 (folder/'provenance.json').write_text(json.dumps({'sourceCommit':subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip(),'producerSha256':hashlib.sha256(BUILDER.read_bytes()).hexdigest(),'osmium':'4.2.0','input':'Synthetic PBF with 7 nodes and 4 roads; dummy .map identity bytes, not a valid map','realPbfAcceptance':False,'noOfficialMapChanged':True},indent=2)+'\n')
 raise SystemExit(0 if r.wasSuccessful() else 1)
