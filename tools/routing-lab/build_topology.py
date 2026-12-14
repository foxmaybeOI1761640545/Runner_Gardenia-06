"""Build an atomic SQLite sidecar from verified, fixed OSM PBF bytes (requires osmium)."""
import argparse,hashlib,json,os,sqlite3
from pathlib import Path

def sha(p):
 with p.open('rb') as f:return hashlib.file_digest(f,'sha256').hexdigest()
def main():
 import osmium
 a=argparse.ArgumentParser();a.add_argument('pbf',type=Path);a.add_argument('map',type=Path);a.add_argument('output',type=Path);a.add_argument('--pbf-sha256',required=True);args=a.parse_args()
 if sha(args.pbf)!=args.pbf_sha256:raise ValueError('Fixed source PBF SHA differs')
 if args.output.exists():raise ValueError('Refuse to replace an existing topology artifact')
 tmp=args.output.with_suffix('.pending');tmp.unlink(missing_ok=True)
 db=sqlite3.connect(tmp);db.executescript('''PRAGMA foreign_keys=ON;
 CREATE TABLE metadata(schema_version INTEGER,map_sha256 TEXT,source_pbf_sha256 TEXT);
 CREATE TABLE nodes(id INTEGER PRIMARY KEY,lat REAL NOT NULL,lon REAL NOT NULL);
 CREATE TABLE ways(id INTEGER PRIMARY KEY,tags TEXT NOT NULL,min_lat REAL,max_lat REAL,min_lon REAL,max_lon REAL);
 CREATE TABLE way_nodes(way_id INTEGER REFERENCES ways(id),seq INTEGER,node_id INTEGER REFERENCES nodes(id),PRIMARY KEY(way_id,seq)) WITHOUT ROWID;
 CREATE INDEX way_bounds ON ways(min_lat,max_lat,min_lon,max_lon);''')
 class Roads(osmium.SimpleHandler):
  def way(self,w):
   tags=dict(w.tags)
   if 'highway' not in tags:return
   coords=[]
   for n in w.nodes:
    if not n.location.valid():raise ValueError('Incomplete original OSM way geometry')
    coords.append((n.ref,n.lat,n.lon))
   if len(coords)<2:return
   db.execute('INSERT INTO ways VALUES(?,?,?,?,?,?)',(w.id,json.dumps(tags,ensure_ascii=False),min(n[1] for n in coords),max(n[1] for n in coords),min(n[2] for n in coords),max(n[2] for n in coords)))
   for seq,(nid,lat,lon) in enumerate(coords):
    db.execute('INSERT OR IGNORE INTO nodes VALUES(?,?,?)',(nid,lat,lon));db.execute('INSERT INTO way_nodes VALUES(?,?,?)',(w.id,seq,nid))
 try:
  Roads().apply_file(str(args.pbf),locations=True,idx='sparse_file_array')
  db.execute('INSERT INTO metadata VALUES(1,?,?)',(sha(args.map),args.pbf_sha256));db.commit()
  if db.execute('PRAGMA integrity_check').fetchone()[0]!='ok' or db.execute('PRAGMA foreign_key_check').fetchone():raise ValueError('Invalid topology')
  counts={t:db.execute('SELECT count(*) FROM '+t).fetchone()[0] for t in ('nodes','ways','way_nodes')};db.close();os.replace(tmp,args.output)
  args.output.with_suffix('.manifest.json').write_text(json.dumps({'schema':1,'mapSha256':sha(args.map),'sourcePbfSha256':args.pbf_sha256,'topologySha256':sha(args.output),'counts':counts},indent=2)+'\n')
 finally:
  db.close();tmp.unlink(missing_ok=True)
if __name__=='__main__':main()
