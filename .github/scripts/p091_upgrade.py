"""Disposable rooted API35: public P090 -> exact fixed-key P091 (retains historical fixture labels), no uninstall/clear."""
import hashlib
from decimal import Decimal, ROUND_HALF_UP
import json
import math
import os
from pathlib import Path
import re
import shutil
import sqlite3
import subprocess
import tempfile
import time
import uuid
import zipfile
import xml.etree.ElementTree as ET
from p091_release import digest, require
from p091_version import APK, CERT, VERSION
from p091_signing import OLD_SHA, inspect_apk
from p061_real_map import NAME as MAP_NAME, SHA as MAP_SHA, BYTES as MAP_BYTES

PACKAGE='com.fox.runner'
BASE='/data/user/0/'+PACKAGE
MAP_ID='06106106-1061-4061-8061-061061061061'
ROUTE_ID='08108108-1081-4081-8081-081081081081'
TITLE='P081 retained Guangzhou history'
FALLBACK='P081 retained standalone history'
LIBRARY_ACTIONS=frozenset(('p08_library_create','p08_library_import'))

def coordinate_label(label,value):
    """Match PlannerDraft.Stop.coordinates() / Java Locale.ROOT half-up display rounding.

    Raw input coordinates remain unchanged; Python float formatting rounds a
    boundary such as 117.4233515 differently from the app's Java formatter.
    """
    parts=[str(Decimal(part).quantize(Decimal('0.000001'),rounding=ROUND_HALF_UP)) for part in value.split(',')]
    require(len(parts)==2,'Coordinate label requires latitude,longitude')
    return label+' · '+','.join(parts)

def exact_editor(tree,identity,expected):
    """Read back the complete native EditText, including any wrapped suffix."""
    return next((n for n in tree.iter('node') if n.get('resource-id')==PACKAGE+':id/'+identity
                 and n.get('class')=='android.widget.EditText' and n.get('text')==expected),None)

def coordinate_fixture(receipt,source):
    """Only replay coordinates actually exercised by the exact-source native UI test."""
    require(receipt.get('source')==source and receipt.get('mapSha256')==MAP_SHA
            and receipt.get('coordinateEntryVerified') is True and receipt.get('coordinateRoadLegs')==2
            and receipt.get('roadPoints',0)>20 and receipt.get('roadMeters',0)>1000,
            'Exact-source native coordinate road proof missing')
    points=receipt.get('coordinateFixture',{})
    require(set(points)=={'start','end','via'},'Native coordinate fixture is incomplete')
    for value in points.values():
        require(isinstance(value,str) and len(value)<=128 and re.fullmatch(r'-?\d+(?:\.\d+)?,-?\d+(?:\.\d+)?',value),
                'Invalid native coordinate fixture text')
        latitude,longitude=map(float,value.split(','))
        require(math.isfinite(latitude) and math.isfinite(longitude) and abs(latitude)<=85.05112878 and abs(longitude)<=180,
                'Native coordinate fixture is outside Mercator bounds')
    return points

def library_action(tree,identity):
    """Fixed library actions use their real app window, never history-chart bounds."""
    if identity not in LIBRARY_ACTIONS:return None
    nodes=list(tree.iter('node'))
    if not any(n.get('resource-id')==PACKAGE+':id/p08_library_toolbar' for n in nodes):return None
    content=next((n for n in nodes if n.get('resource-id')=='android:id/content'),None)
    action=next((n for n in nodes if n.get('resource-id')==PACKAGE+':id/'+identity),None)
    if content is None or action is None or action.get('enabled')!='true' or action.get('clickable')!='true':return None
    def rectangle(node):
        match=re.fullmatch(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]',node.get('bounds',''))
        return tuple(map(int,match.groups())) if match else None
    viewport=rectangle(content);button=rectangle(action)
    if viewport is None or button is None:return None
    l,t,r,b=button;left,top,right,bottom=viewport
    # Preserve the existing default action height threshold and reject clipped controls.
    return action if r>l and b-t>=40 and left<=l and top<=t and r<=right and b<=bottom else None

def history_surface(tree):
    """Recognize list/retained known detail; never dismiss an unknown dialog."""
    nodes=list(tree.iter('node'))
    if any(n.get('resource-id')==PACKAGE+':id/p0_history_list' for n in nodes):return 'list'
    if any(n.get('resource-id')==PACKAGE+':id/p0_workout_details' and
           any(title in n.get('text','') for title in (TITLE,FALLBACK)) for n in nodes):return 'detail'
    return 'unknown'

def menu_item(tree,label):
    """Android ActionMenuItemView may uppercase text while preserving its title."""
    expected=label.casefold()
    return next((n for n in tree.iter('node') if n.get('enabled')=='true' and
                 any(n.get(key,'').casefold()==expected for key in ('text','content-desc'))),None)

def validate(before,after,code):
    require(before['versionCode']==6784 and after['versionCode']==code and code>6784,'Incorrect actual installed upgrade versions')
    for key in ('database','privateFiles','preferences','preferencesSha256','map','routeSelection','publicGpx'):
        require(before[key]==after[key],'Upgrade changed retained '+key)
    require(before['database']['schema']==43 and before['database']['counts']=={'tracks':2,'trackpoints':88,'heart_rate_samples':80},'Controlled baseline GPS/HR data missing')
    require(before['map']['sha256']==MAP_SHA and before['map']['bytes']==MAP_BYTES,'Original map bytes differ')
    require(before['routeSelection']=={'schema':1,'phase':'SELECTED','route':ROUTE_ID},'Selected route missing')
    require(before['preferences']['gardenia_theme_family']=='precision','Baseline theme selection missing')

def run():
    info=json.loads(Path('dist/build-info.json').read_text());sdk=Path(os.environ['ANDROID_HOME'])
    apk=Path('dist',APK).resolve();old=Path('work/p090-public',APK).resolve()
    require(digest(apk.read_bytes())==info['apkSha256'] and digest(old.read_bytes())==OLD_SHA,'Upgrade APK bytes changed')
    inspect_apk(old,'v0.1.0-p0.9.0',6784);inspect_apk(apk,VERSION,info['versionCode'])
    output=Path('build/reports/p091-upgrade');output.mkdir(parents=True,exist_ok=True)
    temp=Path(tempfile.mkdtemp(prefix='p091-upgrade-',dir=os.environ['RUNNER_TEMP']));process=None
    adb=sdk/'platform-tools/adb';serial='emulator-5562';avd='p091-upgrade';photos=[]
    def device(*args,check=True,timeout=60):
        values=list(map(str,args))
        require('uninstall' not in values and not ('pm' in values and 'clear' in values),'Destructive upgrade action prohibited')
        r=subprocess.run([str(adb),'-s',serial,*values],text=True,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,timeout=timeout)
        if check:require(r.returncode==0,'ADB command failed: '+r.stdout)
        return r.stdout.strip()
    def dump():
        device('shell','rm','-f','/sdcard/p081-window.xml')
        status=device('shell','CLASSPATH=/data/local/tmp/p081-native-window.jar','app_process','/system/bin','NativeWindowDump','/sdcard/p081-window.xml')
        require('FRESH_NATIVE_WINDOW' in status,'Fresh native accessibility window missing')
        raw=device('shell','cat','/sdcard/p081-window.xml')
        (output/'last-window.xml').write_text(raw)
        return ET.fromstring(raw)
    def wait(predicate,label,seconds=35):
        until=time.monotonic()+seconds
        while time.monotonic()<until:
            value=predicate()
            if isinstance(value,ET.Element) or value:return value
            time.sleep(.3)
        raise ValueError('Signed upgrade native UI timed out: '+label)
    def node(identity):
        if identity=='p081_route_container':
            return next((n for n in dump().iter('node') if '40 GPS points' in n.get('content-desc','')),None)
        return next((n for n in dump().iter('node') if n.get('resource-id')==PACKAGE+':id/'+identity),None)
    def bounds(n):
        b=list(map(int,re.findall(r'\d+',n.get('bounds',''))))
        require(len(b)==4 and b[2]>b[0] and b[3]>b[1],'Native control not visible')
        return b
    def click(n):
        l,t,r,b=bounds(n);device('shell','input','tap',str((l+r)//2),str((t+b)//2));time.sleep(.25)
    def text(label):
        click(wait(lambda:next((n for n in dump().iter('node') if n.get('text')==label),None),label))
    def reveal(identity):
        if identity in LIBRARY_ACTIONS:
            return wait(lambda:library_action(dump(),identity),'fully visible fixed library action '+identity)
        # Native history content scrolls; keep target clear of fixed navigation bars.
        minimum={'p081_route_container':688,'p081_route':688,'p081_speed_chart':550,'p03_history_chart':605}.get(identity,40)
        for attempt in range(36):
            tree=dump();nodes=list(tree.iter('node'))
            n=next((n for n in nodes if ('40 GPS points' in n.get('content-desc','') if identity=='p081_route_container' else n.get('resource-id')==PACKAGE+':id/'+identity)),None)
            # Planner controls use their actual native ScrollView viewport.
            # Historical fixed fallback bounds do not describe this new page.
            pane_id='p09_panel' if identity.startswith('p09_') else 'p0_workout_pane'
            pane=next((n for n in nodes if n.get('resource-id')==PACKAGE+':id/'+pane_id),None)
            top_limit,bottom_limit=(bounds(pane)[1],bounds(pane)[3]) if pane is not None else (370,2092)
            upward=(identity!='p0_workout_details') if attempt<18 else (identity=='p0_workout_details')
            if n is not None:
                l,t,r,b=bounds(n)
                # Fixed bottom navigation sits below the scrollable content on
                # 1080x2400. It must not be treated as an off-screen chart.
                nav=identity in ('p0_all_history','p04_nav_run','p04_nav_heart','p03_settings')
                bottom=2350 if nav else bottom_limit
                if b-t>=minimum-1 and t>=(100 if nav else top_limit) and b<=bottom:return n
                # Accessibility bounds are clipped to the ScrollView. A sliver
                # is not a complete map/chart suitable for pixel inspection.
                upward=not (t<=top_limit+2 and b<bottom_limit-2)
            # The unchanged map correctly consumes gestures that start inside
            # it. Small gutter swipes avoid jumping over an entire chart.
            device('shell','input','swipe','30','1850' if upward else '650','30','1400' if upward else '1100','250')
        raise ValueError('Scrollable native control missing: '+identity)
    def tap(identity):click(reveal(identity))
    def photo(label):
        tree=dump();focus=device('shell','dumpsys','window')
        require(any('mCurrentFocus=' in line and 'P0HistoryActivity' in line for line in focus.splitlines()),'Historical Activity is not focused')
        png=output/(label+'.png');xml=output/(label+'.xml')
        with png.open('wb') as f:subprocess.run([str(adb),'-s',serial,'exec-out','screencap','-p'],stdout=f,check=True,timeout=30)
        xml.write_bytes(ET.tostring(tree,encoding='utf-8'))
        require(png.read_bytes().startswith(b'\x89PNG\r\n\x1a\n'),'Actual native PNG missing')
        row={'file':png.name,'sha256':digest(png.read_bytes()),'nativeWindowFile':xml.name,'nativeWindowSha256':digest(xml.read_bytes())};photos.append(row)
        return tree
    def start():
        device('shell','am','start','-W','-f','0x10008000','-n',PACKAGE+'/de.dennisguse.opentracks.introduction.IntroductionActivity')
    def stop():device('shell','am','force-stop',PACKAGE)
    def prefs():
        raw=device('shell','cat',BASE+'/shared_prefs/'+PACKAGE+'_preferences.xml')
        return raw,{n.get('name'):n.text if n.tag=='string' else n.get('value') for n in ET.fromstring(raw)}
    def write_pref(values):
        raw,_=prefs();root=ET.fromstring(raw)
        for n in list(root):
            if n.get('name') in values:root.remove(n)
        for k,v in values.items():
            if isinstance(v,bool):ET.SubElement(root,'boolean',{'name':k,'value':str(v).lower()})
            else:ET.SubElement(root,'string',{'name':k}).text=v
        p=temp/'preferences.xml';p.write_bytes(ET.tostring(root,encoding='utf-8',xml_declaration=True))
        remote=BASE+'/shared_prefs/'+PACKAGE+'_preferences.xml';device('push',p,remote);device('shell','chown',uid+':'+uid,remote)
    def pull_db(label):
        directory=temp/label;directory.mkdir();device('pull',BASE+'/databases/',directory)
        paths=list(directory.rglob('database.db'));require(len(paths)==1,'Actual app database missing');return paths[0]
    def snapshot(label):
        db=pull_db(label)
        with sqlite3.connect(db) as con:
            require(con.execute('PRAGMA integrity_check').fetchone()[0]=='ok','Database integrity failed')
            data={table:con.execute('SELECT * FROM '+table+' ORDER BY _id').fetchall() for table in ('tracks','trackpoints','heart_rate_samples')}
            schema=con.execute('PRAGMA user_version').fetchone()[0]
        raw=json.dumps(data,sort_keys=True,default=lambda x:x.hex() if isinstance(x,bytes) else str(x)).encode()
        raw_pref,p=prefs()
        file_rows={}
        for directory in ('files/route-library','files/route-follow','files/offline-maps','files/p081-gpx'):
            for file in device('shell','find',BASE+'/'+directory,'-type','f').splitlines():
                require(file.startswith(BASE+'/files/'),'Unexpected fixture path')
                file_rows[file.removeprefix(BASE+'/')]={'sha256':device('shell','sha256sum',file).split()[0],'bytes':int(device('shell','stat','-c','%s',file))}
        versions=re.findall(r'\bversionCode=(\d+)\b',device('shell','dumpsys','package',PACKAGE));require(len(set(versions))==1,'Ambiguous installed version')
        mapfile=BASE+'/files/offline-maps/'+MAP_ID+'.map'
        proof={'versionCode':int(versions[0]),'database':{'schema':schema,'counts':{k:len(v) for k,v in data.items()},'rowsSha256':digest(raw),'databaseFileSha256':digest(db.read_bytes())},
               'privateFiles':file_rows,'preferences':p,'preferencesSha256':digest(raw_pref.encode()),
               'map':{'bytes':int(device('shell','stat','-c','%s',mapfile)),'sha256':device('shell','sha256sum',mapfile).split()[0]},
               'routeSelection':json.loads(device('shell','cat',BASE+'/files/route-follow/state.json')),
               'publicGpx':device('shell','sha256sum','/sdcard/Download/P081-retained.gpx').split()[0]}
        (output/(label+'.json')).write_text(json.dumps(proof,indent=2)+'\n');return proof
    def history(title):
        start();tap('p0_all_history');left_detail=False
        def list_ready():
            nonlocal left_detail
            surface=history_surface(dump())
            if surface=='list':return True
            if surface=='detail' and not left_detail:
                # Tab reselection deliberately retains its existing detail.
                # Exercise the original normal Back-to-list flow explicitly.
                device('shell','input','keyevent','4');left_detail=True
            return False
        wait(list_ready,'history list after explicit detail Back');text(title)
        def loaded():
            n=node('p081_route_status')
            return n if n is not None and n.get('text','').startswith(('Offline map:','Recorded GPS track')) else None
        return wait(loaded,'loaded historical geometry')
    try:
        subprocess.run([shutil.which('avdmanager'),'create','avd','-n',avd,'-k','system-images;android-35;default;x86_64','-d','pixel_6','-p',str(temp/'avd'),'-f'],input='no\n',text=True,check=True,timeout=60)
        log=(output/'emulator.log').open('w')
        process=subprocess.Popen([str(sdk/'emulator/emulator'),'-avd',avd,'-port','5562','-no-window','-no-audio','-no-snapshot','-no-boot-anim','-partition-size','2048','-gpu','swiftshader_indirect','-memory','2048','-cores','2'],stdout=log,stderr=subprocess.STDOUT)
        wait(lambda:device('shell','getprop','sys.boot_completed',check=False,timeout=10)=='1','API35 boot',240)
        device('root');device('wait-for-device');require('uid=0' in device('shell','id'),'Controlled fixture inspection requires disposable AOSP root')
        require(device('shell','getprop','ro.build.version.sdk')=='35','Upgrade must run on API35')
        device('shell','cmd','alarm','set-timezone','Asia/Singapore')
        device('shell','wm','size','1080x2400');device('shell','wm','density','440')
        for k in ('window_animation_scale','transition_animation_scale','animator_duration_scale'):device('shell','settings','put','global',k,'0')
        classes=temp/'classes';classes.mkdir();dex=temp/'dex';dex.mkdir();android=sdk/'platforms/android-37.0/android.jar'
        subprocess.run(['javac','--release','8','-cp',str(android),'-d',str(classes),'.github/scripts/NativeWindowDump.java'],check=True)
        subprocess.run([str(sdk/'build-tools/36.0.0/d8'),'--lib',str(android),'--min-api','35','--output',str(dex),str(classes/'NativeWindowDump.class')],check=True)
        jar=temp/'native.jar'
        with zipfile.ZipFile(jar,'w') as z:z.write(dex/'classes.dex','classes.dex')
        device('push',jar,'/data/local/tmp/p081-native-window.jar')
        install_old=device('install','-r',old,timeout=120);require('Success' in install_old,'P090 original Release install failed')
        start();time.sleep(2)
        for _ in range(5):
            deny=next((n for n in dump().iter('node') if n.get('resource-id')=='com.android.permissioncontroller:id/permission_deny_button'),None)
            if deny is None:break
            click(deny)
        stop();db=pull_db('baseline-initial');remote=BASE+'/databases/database.db';uid=device('shell','stat','-c','%u',remote)
        stamp=1762308000000
        with sqlite3.connect(db) as con:
            require(con.execute('PRAGMA user_version').fetchone()[0]==43 and con.execute('SELECT COUNT(*) FROM tracks').fetchone()[0]==0,'Fresh baseline database expected')
            for track_id,title,lat,lon in [(991081,TITLE,23.1291,113.2644),(991082,FALLBACK,1.3,103.8)]:
                con.execute('INSERT INTO tracks (_id,uuid,name,description,activity_type,activity_type_localized,time_offset,time_start,time_stop,duration_total,duration_moving,distance,speed_max) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)',(track_id,uuid.uuid4().bytes,title,'Controlled retained API35 fixture','running','Running',28800,stamp,stamp+143000,44000,40000,174,5))
                for section in range(2):
                    offset=section*120
                    con.execute('INSERT INTO trackpoints(trackid,type,time) VALUES(?,?,?)',(track_id,-2,stamp+offset*1000))
                    for i in range(20):
                        angle=(i+section*20)*math.pi*1.7/39
                        latitude=round((lat+.0003*math.sin(angle))*1_000_000);longitude=round((lon+.0003*math.cos(angle))*1_000_000)
                        tick=stamp+(offset+i+1)*1000;speed=None if i%7==0 else 3+2*math.sin(i*.3)
                        con.execute('INSERT INTO trackpoints(trackid,type,time,latitude,longitude,elevation,accuracy,speed,sensor_heartrate) VALUES(?,?,?,?,?,?,?,?,?)',(track_id,0,tick,latitude,longitude,12,2,speed,90+i*2))
                        key=str(uuid.uuid4());metadata={'schema':1,'source':'ble_sig_heart_rate','sampleId':key,'connectionId':'p081-upgrade','capturedAt':time.strftime('%Y-%m-%dT%H:%M:%SZ',time.gmtime(tick/1000)),'deviceAddress':'AA:BB:CC:DD:EE:FF','deviceName':'P081 controlled strap','contactDetected':True,'energyExpended':12,'rr1024':[1024,1000]}
                        con.execute('INSERT INTO heart_rate_samples(trackid,time,sample_key,bpm,metadata) VALUES(?,?,?,?,?)',(track_id,tick,key,90+i*2,json.dumps(metadata)))
                    con.execute('INSERT INTO trackpoints(trackid,type,time) VALUES(?,?,?)',(track_id,1,stamp+(offset+22)*1000))
            con.commit();con.execute('PRAGMA wal_checkpoint(TRUNCATE)')
        device('shell','rm','-f',remote+'-wal',remote+'-shm');device('push',db,remote);device('shell','chown',uid+':'+uid,remote)
        write_pref({'statsUnits':'METRIC','statsRate':'SPEED','gardenia_theme_family':'precision','bluetoothSensor':'NONE','p0_hr_connection_enabled':False,'p0_hr_auto_reconnect':False,'bluetoothGPSSensor':'NONE','minRecordingIntervalV2':'7'})
        files=temp/'files';files.mkdir();maps=files/'offline-maps';maps.mkdir();shutil.copy2(Path('work/real-map')/MAP_NAME,maps/(MAP_ID+'.map'))
        (maps/'index.json').write_text(json.dumps({'schema':1,'selected':MAP_ID,'maps':[{'id':MAP_ID,'name':MAP_NAME}]}))
        gpx=files/'p081-gpx';gpx.mkdir();gpx_file=gpx/'P081-retained.gpx'
        gpx_file.write_text('<?xml version="1.0"?><gpx xmlns="http://www.topografix.com/GPX/1/1" version="1.1" creator="P081 controlled fixture"><trk><name>P081 retained planned route</name><trkseg><trkpt lat="23.1291" lon="113.2644"/><trkpt lat="23.1292" lon="113.2645"/></trkseg></trk></gpx>')
        host_classes=temp/'host-route';host_classes.mkdir()
        subprocess.run(['javac','--release','17','-sourcepath','src/main/java','-d',str(host_classes),'.github/scripts/P081RouteFixture.java'],check=True)
        subprocess.run(['java','-cp',str(host_classes),'P081RouteFixture',str(files/'route-library'),digest(gpx_file.read_bytes())],check=True)
        follow=files/'route-follow';follow.mkdir();(follow/'state.json').write_text(json.dumps({'schema':1,'phase':'SELECTED','route':ROUTE_ID}))
        device('push',str(files)+'/.',BASE+'/files/',timeout=180);device('shell','chown','-R',uid+':'+uid,BASE+'/files')
        device('push',gpx_file,'/sdcard/Download/P081-retained.gpx')
        # Read the original app's list before upgrading, then checkpoint stopped app bytes.
        start();tap('p0_all_history');wait(lambda:node('p0_history_list'),'P081 history list');text(TITLE)
        def baseline_loaded():
            n=node('p0_workout_details')
            return n if n is not None and TITLE in n.get('text','') and 'Samples 40' in n.get('text','') else None
        baseline_stats=wait(baseline_loaded,'P081 loaded original statistics and raw HR').get('text','')
        stop();before=snapshot('before-install-r')
        install_new=device('install','-r',apk,timeout=120);require('Success' in install_new,'P09 install-r failed')
        after=snapshot('after-install-r');validate(before,after,info['versionCode'])
        (output/'install.txt').write_text('P090: '+install_old+'\nP091 adb install -r: '+install_new+'\n')
        # Only now open actual upgraded signed Release, with saved data, no instrumentation APK.
        photos_by_theme=[]
        for family in ('precision','quiet','explorer','neon'):
            for mode in ('light','dark'):
                stop();write_pref({'gardenia_theme_family':family});device('shell','cmd','uimode','night','yes' if mode=='dark' else 'no')
                history(TITLE)
                require(reveal('p0_workout_details').get('text','')==baseline_stats,'Saved history statistics/raw HR changed after upgrade')
                status=wait(lambda:node('p081_route_status') if node('p081_route_status') is not None and node('p081_route_status').get('text','').startswith('Offline map:') else None,'complete real offline history map',60)
                reveal('p081_route_container');time.sleep(3);photo(f'{family}-{mode}-map')
                reveal('p081_speed_chart');photo(f'{family}-{mode}-speed')
                require('GPS estimates' in node('p081_speed_chart').get('content-desc',''),'Estimated speed accessibility explanation missing')
                reveal('p03_history_chart');heart=photo(f'{family}-{mode}-heart')
                require(any(n.get('resource-id')==PACKAGE+':id/p03_history_chart' and '40' in n.get('content-desc','') for n in heart.iter('node')),'Original saved raw HR chart missing')
                stop();history(FALLBACK)
                wait(lambda:node('p081_route_status') if node('p081_route_status') is not None and 'no suitable offline map' in node('p081_route_status').get('text','') else None,'standalone fallback')
                route=reveal('p081_route');require('40 GPS points' in route.get('content-desc','') and 'Gaps remain disconnected' in route.get('content-desc',''),'Recorded Canvas geometry/endpoints missing')
                photo(f'{family}-{mode}-standalone');photos_by_theme.append({'family':family,'mode':mode})
        # Real existing GPX Share operation from the upgraded signed app, without sending.
        tap('p0_share_gpx');wait(lambda:'ChooserActivity' in device('shell','dumpsys','window') or 'ResolverActivity' in device('shell','dumpsys','window'),'system share chooser')
        device('shell','input','keyevent','4');time.sleep(.5)
        exports=[p for p in device('shell','find',BASE+'/cache/p0_exports','-name','*.gpx').splitlines() if '/batch-' in p]
        require(exports,'Actual upgraded GPX export not published')
        exported=device('shell','cat',exports[-1]);root=ET.fromstring(exported);require(len(root.findall('.//{http://www.topografix.com/GPX/1/1}trkpt'))==40,'Upgraded actual GPX export lost GPS data')
        (output/'upgraded-export.gpx').write_text(exported)
        stop();write_pref({'gardenia_theme_family':'precision'});final=snapshot('after-native-history')
        require(final['database']['rowsSha256']==before['database']['rowsSha256'] and final['database']['counts']==before['database']['counts'],'Native history viewing/share changed saved data')
        require(final['privateFiles']==before['privateFiles'] and final['map']==before['map'],'Native history viewing changed route/map/GPX files')
        # Retained route following and new planner are exercised on the actual signed APK.
        # The immediate before/after receipt above preserves the original selected route exactly.
        def visible_text(label):return next((n for n in dump().iter('node') if n.get('text')==label),None)
        def menu_text(label):
            n=menu_item(dump(),label)
            if n is None:
                more=next((n for n in dump().iter('node') if n.get('content-desc')=='More options'),None)
                require(more is not None,'Native toolbar menu unavailable: '+label);click(more)
                n=wait(lambda:menu_item(dump(),label),'enabled native menu item '+label)
            click(n)
        def fill(identity,value):
            click(wait(lambda:node(identity),identity))
            # MOVE_END only reaches the current visual line in a multiline editor.
            # Standard native Ctrl+A/Delete replaces the whole field, regardless of caret position.
            device('shell','input','keycombination','113','29');device('shell','input','keyevent','67')
            device('shell','input','text',value)
            wait(lambda:exact_editor(dump(),identity,value),'exact complete native input '+identity)
            device('shell','input','keyevent','4')
        def phase(expected):
            def current():
                raw=device('shell','cat',BASE+'/files/route-follow/state.json',check=False)
                try:value=json.loads(raw)
                except (ValueError,TypeError):return None
                return value if value.get('phase')==expected else None
            return wait(current,'actual signed follow phase '+expected)
        def actual_follow(latitude,longitude):
            tap('p08_follow_start_pause');phase('FOLLOWING')
            def matched():
                device('emu','geo','fix',str(longitude),str(latitude),'12','8','4');time.sleep(1)
                n=node('p08_follow_status');return n is not None and 'Following the planned route' in n.get('text','')
            wait(matched,'fresh actual signed route following',60)
            tap('p08_follow_start_pause');phase('PAUSED')
        for permission in ('ACCESS_COARSE_LOCATION','ACCESS_FINE_LOCATION'):
            device('shell','pm','grant',PACKAGE,'android.permission.'+permission)
        start();tap('p08_home_routes');wait(lambda:node('p08_route_list'),'retained route library')
        text('P081 retained planned route');wait(lambda:node('p08_detail_name'),'retained route details')
        actual_follow(23.1291,113.2644);retained_follow_verified=True
        device('shell','input','keyevent','4');wait(lambda:node('p08_route_list'),'library after retained following')
        tap('p08_library_create');wait(lambda:node('p09_input'),'signed route planner')
        fixture=coordinate_fixture(json.loads(Path('gate/build/reports/p091/results.json').read_text())['entryE2E'],info['commit'])
        fill('p09_input',fixture['start']);tap('p09_search')
        fill('p09_input',fixture['end']);tap('p09_search')
        def road_ready():
            n=node('p09_status');return n if n is not None and n.get('text','').startswith('Road route') else None
        wait(road_ready,'actual signed offline road route',60)
        tap('p09_target');text('Add waypoint · maximum 20')
        fill('p09_input',fixture['via']);tap('p09_search');status=wait(road_ready,'signed ordered waypoint route',60).get('text','')
        distance=re.match(r'^Road route · ([\d.]+) m · (\d+) legs(?:\n|$)',status)
        require(distance is not None and float(distance[1])>1000 and int(distance[2])==2,'Actual signed multi-leg road distance missing')
        tap('p09_manage')
        def signed_stops():
            tree=dump();return tree if menu_item(tree,'Route order · 1 / 20 waypoints') is not None else None
        stops=wait(signed_stops,'actual signed stops dialog')
        labels={n.get('text') for n in stops.iter('node')}
        for key,label in (('start','S'),('via','W1'),('end','E')):
            require(coordinate_label(label,fixture[key]) in labels,'Signed native stop differs from tested coordinate '+key)
        (output/'signed-coordinate-stops.xml').write_bytes(ET.tostring(stops,encoding='utf-8'))
        device('shell','input','keyevent','4')
        menu_text('Show entire route');time.sleep(3)
        planner_photos=[]
        def planner_photo(label,activity):
            tree=dump();require(activity in device('shell','dumpsys','window'),'Wrong signed planner Activity')
            png=output/(label+'.png');xml=output/(label+'.xml')
            with png.open('wb') as f:subprocess.run([str(adb),'-s',serial,'exec-out','screencap','-p'],stdout=f,check=True,timeout=30)
            xml.write_bytes(ET.tostring(tree,encoding='utf-8'));require(png.read_bytes().startswith(b'\x89PNG\r\n\x1a\n'),'Signed planner PNG missing')
            planner_photos.append({'file':png.name,'sha256':digest(png.read_bytes()),'nativeWindowFile':xml.name,'nativeWindowSha256':digest(xml.read_bytes())})
        planner_photo('p091-signed-real-road-preview','RoutePlannerActivity')
        tap('p09_save');wait(lambda:next((n for n in dump().iter('node') if n.get('class')=='android.widget.EditText' and n.get('text')=='Offline route'),None),'signed route name')
        fill('p09_name_input','P09_signed_offline_road')
        click(wait(lambda:next((n for n in dump().iter('node') if n.get('resource-id')=='android:id/button1'),None),'save route confirmation'))
        wait(lambda:node('p08_library_create') is not None and visible_text('P09_signed_offline_road'),'save returned to actual route library')
        stop();start();tap('p08_home_routes');wait(lambda:visible_text('P09_signed_offline_road'),'saved route reopened from library');text('P09_signed_offline_road')
        def saved_details():
            n=node('p08_detail_metadata');return n if n is not None and 'W1' in n.get('text','') and 'Offline pedestrian plan P0.9' in n.get('text','') else None
        wait(saved_details,'persisted planner metadata and waypoint');planner_photo('p091-signed-saved-route','RouteDetailActivity')
        tap('p08_follow_select');selected=phase('SELECTED');require(selected['route']!=ROUTE_ID,'New saved route was not selected')
        actual_follow(*map(float,fixture['start'].split(',')));planner_photo('p091-signed-route-follow','RouteDetailActivity')
        stop();planned_after=snapshot('after-signed-planner')
        require(all(planned_after['database'][key]==before['database'][key] for key in ('schema','counts','rowsSha256')) and planned_after['map']==before['map'] and planned_after['publicGpx']==before['publicGpx'],'Planner/following changed original workout/map/GPX data')
        for path,row in before['privateFiles'].items():
            if path in ('files/route-follow/state.json','files/route-library/index.bin','files/route-library/index.mirror'):continue
            require(planned_after['privateFiles'].get(path)==row,'Planner changed retained source file '+path)
        route_files=[k for k in planned_after['privateFiles'] if k.startswith('files/route-library/routes/') and k.endswith('.route')]
        require(len(route_files)==2,'Expected retained original plus exactly one new planned route')
        proof={'passed':True,'source':info['commit'],'apkSha256':info['apkSha256'],'certificateSha256':CERT,'api':35,
               'baselineApkSha256':OLD_SHA,'baselineVersionCode':6784,'versionCode':info['versionCode'],
               'installMode':'adb install -r','installOutput':install_new,'uninstalled':False,'dataCleared':False,
               'before':before,'after':after,'afterNativeHistory':final,'baselineStatisticsText':baseline_stats,
               'actualSignedHistoryMap':True,'actualSignedStandaloneCanvas':True,'actualSignedSpeedAndOriginalHeart':True,
               'actualGpxShareChooserAndExport':True,'actualRetainedRouteFollowing':retained_follow_verified,'actualSignedRoadPlanner':True,'actualWaypointSaveReopenAndFollow':True,'coordinateFixture':fixture,'actualNativeCoordinateReadback':True,'plannerStatus':status,'plannerScreenshots':planner_photos,'afterSignedPlanner':planned_after,'themeCombinations':photos_by_theme,'screenshots':photos,'physicalDevices':'NEEDS_DEVICE_VALIDATION'}
        Path('dist/p091-upgrade-retention.json').write_text(json.dumps(proof,indent=2)+'\n');(output/'result.json').write_text(json.dumps(proof,indent=2)+'\n')
    except BaseException as failure:
        (output/'failure.json').write_text(json.dumps({'passed':False,'source':info['commit'],'apkSha256':info['apkSha256'],'exceptionType':type(failure).__name__,'message':str(failure)},indent=2)+'\n')
        if process is not None and process.poll() is None:
            for name,args in [('failure-window.txt',('shell','dumpsys','window')),('failure-activities.txt',('shell','dumpsys','activity','activities')),('failure-logcat.txt',('logcat','-d','-t','3000','-v','threadtime'))]:
                try:(output/name).write_text(device(*args,check=False))
                except Exception as diagnostic:(output/(name+'.error')).write_text(str(diagnostic))
            try:
                with (output/'failure.png').open('wb') as f:subprocess.run([str(adb),'-s',serial,'exec-out','screencap','-p'],stdout=f,timeout=30)
            except Exception:pass
        raise
    finally:
        if process is not None:
            if process.poll() is None:
                device('emu','kill',check=False);process.wait(timeout=30)
        shutil.rmtree(temp)

if __name__=='__main__':run()
