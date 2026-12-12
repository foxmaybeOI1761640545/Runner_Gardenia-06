"""P09 additions may not change the P081 recording, database, sensor, route-core or test contracts."""
import subprocess
from pathlib import Path
BASE='89d5f80b766ec53e79bd2a30212ca37ece697889'
def git(*args):return subprocess.check_output(['git',*args],text=True).strip()
def check():
    roots=['src/test','src/androidTest','.github/tests','src/main/java/de/dennisguse/opentracks/services','src/main/java/de/dennisguse/opentracks/sensors','src/main/java/de/dennisguse/opentracks/data','src/main/java/de/dennisguse/opentracks/p0/data','src/main/java/de/dennisguse/opentracks/p0/gps','src/main/java/de/dennisguse/opentracks/p0/ble','src/main/java/de/dennisguse/opentracks/p0/recording','src/main/java/de/dennisguse/opentracks/p0/export','src/main/java/de/dennisguse/opentracks/p0/map','src/main/java/de/dennisguse/opentracks/p0/routes']
    paths=git('ls-tree','-r','--name-only',BASE,'--',*roots).splitlines()
    exceptions={'src/main/java/de/dennisguse/opentracks/p0/routes/ui/RouteLibraryActivity.java','.github/tests/test_p081_release_gates.py'}
    for p in paths:
        if p in exceptions:continue
        if not Path(p).is_file() or git('hash-object',p)!=git('rev-parse',BASE+':'+p):raise ValueError('Protected P081 file changed: '+p)
    historical='.github/tests/test_p081_release_gates.py'
    frozen=git('show',BASE+':'+historical)+'\n'
    frozen=frozen.replace("self.text=Path('version.properties').read_text();self.ledger=json.loads(Path('release-ledger.json').read_text())","self.text=version.git('show','89d5f80b766ec53e79bd2a30212ca37ece697889:version.properties')+'\\n';self.ledger=json.loads(version.git('show','89d5f80b766ec53e79bd2a30212ca37ece697889:release-ledger.json'))")
    if Path(historical).read_text()!=frozen:raise ValueError('P081 tests changed beyond pinning their immutable historical input fixture')
    library='src/main/java/de/dennisguse/opentracks/p0/routes/ui/RouteLibraryActivity.java'
    expected=git('show',BASE+':'+library)+'\n'
    expected=expected.replace('    @Override public boolean onCreateOptionsMenu(Menu menu) {\n','    @Override public boolean onCreateOptionsMenu(Menu menu) {\n        menu.add(0, 9, 0, R.string.p09_title).setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);\n')
    expected=expected.replace('        switch (item.getItemId()) {\n','        switch (item.getItemId()) {\n            case 9 -> startActivity(de.dennisguse.opentracks.p0.routes.planner.RoutePlannerActivity.intent(this));\n')
    if Path(library).read_text()!=expected:raise ValueError('Route library changed beyond the controlled planner entry')
    generic='.github/workflows/android-build.yml'
    previous=git('show',BASE+':'+generic)+'\n'
    original_scope="github.head_ref != 'feature/p0-8-1-history-visualization'"
    expected_scope=original_scope+" && github.head_ref != 'feature/p0-9-destination-route-planner'"
    if previous.count(original_scope)!=1 or Path(generic).read_text()!=previous.replace(original_scope,expected_scope):raise ValueError('Generic RC pipeline changed beyond exact P09 milestone routing')
    for manifest in ('src/main/AndroidManifest.xml','src/release/AndroidManifest.xml'):
        old=git('show',BASE+':'+manifest);current=Path(manifest).read_text()
        added='        <activity android:name="'+('.p0.routes.planner.RoutePlannerActivity' if '/main/' in manifest else 'de.dennisguse.opentracks.p0.routes.planner.RoutePlannerActivity')+'" android:exported="false" />\n'
        if current.replace(added,'',1)!=old+'\n':raise ValueError('Manifest changed beyond the single private planner Activity')
    for path in ('build.gradle','lint.xml','gradle.properties','proguard-p0.pro','src/main/java/de/dennisguse/opentracks/p0/app/P0Navigation.java'):
        if git('hash-object',path)!=git('rev-parse',BASE+':'+path):raise ValueError('Protected build/navigation changed')
    print('Preserved',len(paths)-len(exceptions),'P081 original tests and protected business files byte for byte')
if __name__=='__main__':check()
