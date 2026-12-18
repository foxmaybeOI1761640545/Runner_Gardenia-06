"""Local-only. Never log individual points, timestamps or paths."""
from math import radians,sin,cos,sqrt,asin
import xml.etree.ElementTree as ET,datetime,sys,json

def gap(a,b):
    dt=(b[0]-a[0])/1000
    m=12742000*asin(sqrt(sin(radians(b[1]-a[1])/2)**2+cos(radians(a[1]))*cos(radians(b[1]))*sin(radians(b[2]-a[2])/2)**2))
    return [dt,round(m,1),round(m*3.6/dt,3) if dt else None]

def analyze(path):
    tracks=[]
    for segment in ET.parse(path).iterfind('.//{*}trkseg'):
        points=[]
        for p in segment.findall('{*}trkpt'):
            meta=p.find('.//{*}point').attrib
            points.append((round(datetime.datetime.fromisoformat(p.findtext('{*}time').replace('Z','+00:00')).timestamp()*1000),
                           float(p.get('lat')),float(p.get('lon')),float(meta['accuracyMeters']),float(meta['speedMetersPerSecond'])))
        if points: tracks.append(points)
    gaps=[gap(a[-1],b[0]) for a,b in zip(tracks,tracks[1:])]
    speeds=[p[-1]*3.6 for t in tracks for p in t]
    return tracks,dict(points=len(speeds),segments=list(map(len,tracks)),maxKmh=round(max(speeds),5),gaps=gaps,
                       above72=sum(v>72 for v in speeds),gapSeconds=sum(g[0] for g in gaps),gapMetres=round(sum(g[1] for g in gaps),1))

if __name__=='__main__':
    for path in sys.argv[1:]:
        print(json.dumps(analyze(path)[1]))

# Only aggregates escape the local pipe. Original elapsed realtime is not in GPX.
if __name__=='__main__':
    import os,subprocess
    if 'PROBE_CP' in os.environ:
        for path in sys.argv[1:]:
            tracks,_=analyze(path)
            payload=''.join('segment\n'+''.join(','.join(map(str,(t-track[0][0]+1000,*fields)))+'\n' for t,*fields in track) for track in tracks)
            subprocess.run(['java','-cp',os.environ['PROBE_CP'],'Probe'],text=True,input=payload,check=True)
