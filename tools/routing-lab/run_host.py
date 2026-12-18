"""Compile the production Java reader/graph in a dedicated JVM. No Android SDK."""
import os,subprocess,urllib.request
from pathlib import Path

def main():
 root=Path.cwd();work=root/'work/p092-host';lib=work/'lib';lib.mkdir(parents=True,exist_ok=True);classes=work/'classes';classes.mkdir(exist_ok=True)
 for artifact in ('core','map','map-reader'):
  name='mapsforge-'+artifact;file=lib/(name+'.jar')
  if not file.exists():urllib.request.urlretrieve(f'https://repo.maven.apache.org/maven2/org/mapsforge/{name}/0.25.0/{name}-0.25.0.jar',file)
 cp=os.pathsep.join(str(f) for f in lib.glob('*.jar'));source=root/'src/main/java/de/dennisguse/opentracks/p0/routes/planner'
 subprocess.run(['javac','--release','17','-cp',cp,'-d',str(classes),*[str(source/(s+'.java')) for s in ('RoadGraph','PlaceNames','MapsforgeRoadReader','RoutingExperiments')],'tools/routing-lab/RunMatrix.java'],check=True)
 subprocess.run(['java','-Xmx768m','-cp',str(classes)+os.pathsep+cp,'RunMatrix',os.environ['RG_REAL_MAP'],'5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e',os.environ['GITHUB_SHA'],'build/reports/p092/matrix'],check=True)
if __name__=='__main__':main()
