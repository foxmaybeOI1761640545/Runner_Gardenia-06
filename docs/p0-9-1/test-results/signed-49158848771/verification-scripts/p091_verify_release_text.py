"""Confirm core English/Chinese UI text survived actual Release resource optimization."""
import hashlib,json,sys,zipfile,xml.etree.ElementTree as E
from pathlib import Path
KEYS=['p09_title','p09_create','p09_import','p09_waypoints','p09_input_hint','p09_search','p09_calculate','p09_save','p09_start','p09_end','p09_via','p09_replace','p09_fit','p09_library','p09_open_saved','p09_route_name','p09_name_required','p09_saved','p09_save_failed','p09_error_no_map','p09_error_corrupt_map','p09_error_outside_map','p09_error_snap','p09_error_limit','p09_error_cancelled','p09_planner_description','p09_planner_type']
def verify(apk):
    with zipfile.ZipFile(apk) as z:binary=z.read('resources.arsc');assert not any(n.lower().endswith('.map') for n in z.namelist())
    counts={}
    for directory in ('values','values-zh'):
        catalog={n.get('name'):''.join(n.itertext()) for n in E.parse(Path('src/main/res')/directory/'p09_strings.xml').getroot()}
        for key in KEYS:
            value=catalog[key];assert value.encode('utf-8') in binary or value.encode('utf-16-le') in binary,(directory,key)
        counts[directory]=len(KEYS)
    return {'apkSha256':hashlib.sha256(Path(apk).read_bytes()).hexdigest(),'coreCompiledEnglishAndChineseTextsVerified':counts,'releaseMapBundlingAbsent':True,'scope':'Actual signed resources.arsc byte verification; not a claim of additional signed Chinese emulator UI execution.'}
if __name__=='__main__':print(json.dumps(verify(sys.argv[1]),indent=2))
