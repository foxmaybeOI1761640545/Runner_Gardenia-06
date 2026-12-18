"""Same-input writer experiments. Never replaces the installed/official map."""
import argparse,hashlib,json,os,subprocess,urllib.request,zipfile,xml.etree.ElementTree as E
from pathlib import Path

def sha(p):
 with p.open('rb') as f:return hashlib.file_digest(f,'sha256').hexdigest()
def main():
 a=argparse.ArgumentParser();a.add_argument('--pbf-url',required=True);a.add_argument('--pbf-sha256',required=True);a.add_argument('--polygon-url',required=True);a.add_argument('--polygon-sha256',required=True);args=a.parse_args()
 work=Path('work/p092-production');out=Path('output/p092-production');work.mkdir(parents=True,exist_ok=True);out.mkdir(parents=True,exist_ok=True)
 for url,name,expected in [(args.pbf_url,'source.osm.pbf',args.pbf_sha256),(args.polygon_url,'coverage.geojson',args.polygon_sha256)]:
  if not url.startswith('https://'):raise ValueError('HTTPS source required')
  dest=work/name;urllib.request.urlretrieve(url,dest)
  if sha(dest)!=expected:raise ValueError('Fixed input SHA differs: '+name)
 def run(*cmd):subprocess.run(list(map(str,cmd)),check=True)
 source=work/'source.osm.pbf';region=work/'region.osm.pbf'
 run('osmium','extract','--overwrite','--strategy','smart','-S','types=multipolygon','--polygon',work/'coverage.geojson','--set-bounds','-o',region,source)
 info=json.loads(subprocess.check_output(['osmium','fileinfo','-j',str(region)],text=True));bounds=info['header']['boxes'][0];bbox=','.join(str(bounds[k]) for k in ('bottom','left','top','right')) if isinstance(bounds,dict) else ','.join(str(bounds[i]) for i in (1,0,3,2))
 writer=work/'writer.jar';urllib.request.urlretrieve('https://repo.maven.apache.org/maven2/org/mapsforge/mapsforge-map-writer/0.25.0/mapsforge-map-writer-0.25.0-jar-with-dependencies.jar',writer)
 # Task-local osmosis HOME, no user-home writes. Configuration is identical except the tested option.
 plugin=work/'osmosis-home/.openstreetmap/osmosis/plugins';plugin.mkdir(parents=True,exist_ok=True);(plugin/'writer.jar').write_bytes(writer.read_bytes())
 env=os.environ.copy();env['JAVACMD_OPTIONS']='-Xmx5G -Duser.home='+str((work/'osmosis-home').resolve())
 with zipfile.ZipFile(writer) as archive:
  name=next(n for n in archive.namelist() if n.endswith('tag-mapping.xml'));mapping=archive.read(name)
 config=work/'routing-tags.xml';tree=E.fromstring(mapping)
 # Preserve writer mapping and explicitly retain routing restrictions at detailed zoom.
 ways=next(e for e in tree.iter() if e.tag.endswith('ways'))
 for key in ('foot','access','foot:forward','foot:backward','oneway:foot','bridge','tunnel','layer','foot:conditional','access:conditional'):
  E.SubElement(ways,'osm-tag',key=key,value='%s',**{'zoom-appear':'16'})
 E.ElementTree(tree).write(config,encoding='utf-8',xml_declaration=True)
 configurations=[('baseline',{}),('way-no',{'way-clipping':'false'}),('polygon-no',{'polygon-clipping':'false'}),('simplification-zero',{'simplification-factor':'0'}),('tag-values',{'tag-values':'true'}),('routing-tag-conf',{'tag-values':'true','tag-conf-file':str(config.resolve())})]
 rows=[]
 for label,changes in configurations:
  params={'polygon-clipping':'true','way-clipping':'true','simplification-factor':'1.0','simplification-max-zoom':'12','tag-values':'false',**changes};target=out/(label+'.map')
  command=['osmosis','--rb','file='+str(region),'--mw','file='+str(target),'type=hd','threads=2','bbox='+bbox,'preferred-languages=zh,en',*[k+'='+v for k,v in params.items()]]
  log=out/(label+'.log')
  with log.open('w') as stream:result=subprocess.run(command,env=env,stdout=stream,stderr=subprocess.STDOUT)
  row={'label':label,'sourcePbfSha256':args.pbf_sha256,'coverageSha256':args.polygon_sha256,'regionPbfSha256':sha(region),'writerSha256':sha(writer),'parameters':params,'exitCode':result.returncode,'status':'BUILT_NEEDS_READER_COMPARISON' if result.returncode==0 else 'FAILED'}
  if result.returncode==0:row.update(bytes=target.stat().st_size,sha256=sha(target))
  rows.append(row);(out/'production-results.json').write_text(json.dumps(rows,indent=2)+'\n')
 if any(r['exitCode'] for r in rows):raise SystemExit(1)
if __name__=='__main__':main()
