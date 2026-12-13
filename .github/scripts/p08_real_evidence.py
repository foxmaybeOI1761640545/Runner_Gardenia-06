"""Require actual original-map Android scenarios and complete source-bound native PNGs."""
import hashlib
import json
from pathlib import Path

SHA = '5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e'
CASES = {'reader', 'static', 'position', 'outside-position', 'route-coverage', 'missing', 'static-palettes', 'home-palettes', 'follow-states', 'recreation','geometry-views','ambiguity','gps-recovery','workout-isolation'}
SCENARIOS = {'static','zoom','pan','position','before-recenter','recenter','expired','position-outside','partial','route-outside','no-map','unreadable','following','off-route','paused','resumed','ended','recreated','single-segment','date-line','projection-limit','crossing-ambiguous','loop-ambiguous','reacquiring','reacquired','workout-following','workout-ended-route-retained'} | {kind+'-'+theme+'-'+mode for kind in ('static','home') for theme in ('precision','quiet','explorer','neon') for mode in ('light','dark')}


def collect(source, root=Path('.')):
    folders = list((root/'build/outputs').glob('**/p08-real-map'))
    if len(folders) != 1: raise ValueError('Missing unambiguous original-map native evidence')
    folder = folders[0]
    if {p.stem for p in folder.glob('*.json')} != CASES: raise ValueError('Missing original-map scenarios')
    captures = []
    for name in sorted(CASES):
        value = json.loads((folder/(name+'.json')).read_text())
        if (value.get('source'),value.get('api'),value.get('mapBytes'),value.get('mapSha256'),value.get('airplaneMode'),value.get('sourceUnchanged')) != (source,35,105834033,SHA,True,True):
            raise ValueError('Original-map scenario source/API/bytes/offline proof differs: '+name)
        if not value.get('device') or value.get('visualReview') != 'PENDING_ACTUAL_REVIEW': raise ValueError('Missing actual native device/review status')
        for row in value['captures']:
            filename = row['file']
            if Path(filename).name != filename or filename != 'p08-real-'+row['scenario']+'.png' or row.get('originalMapSha256') != SHA or row.get('native') is not True:
                raise ValueError('Invalid original-map screenshot identity')
            data = (folder.parent/'p0-ui'/filename).read_bytes()
            if not data.startswith(b'\x89PNG\r\n\x1a\n') or hashlib.sha256(data).hexdigest() != row['sha256']: raise ValueError('Original-map native PNG differs')
            captures.append(row)
    if len(captures) != len(SCENARIOS) or {r['scenario'] for r in captures} != SCENARIOS: raise ValueError('Incomplete/duplicate original-map screenshots')
    workout = {r['scenario']:r for r in captures if r['scenario'].startswith('workout-')}
    before, after = workout['workout-following'], workout['workout-ended-route-retained']
    if before.get('workoutRecording') is not True or after.get('workoutRecording') is not False or any(r.get('followPhase') != 'FOLLOWING' for r in (before,after)) or before.get('retainedRouteSha256') != after.get('retainedRouteSha256') or len(before.get('retainedRouteSha256','')) != 64:
        raise ValueError('Formal workout/independent route-following preservation evidence is missing')
    return {'source':source,'api':35,'mapSha256':SHA,'captures':captures,'visualReview':'PENDING_ACTUAL_REVIEW'}
