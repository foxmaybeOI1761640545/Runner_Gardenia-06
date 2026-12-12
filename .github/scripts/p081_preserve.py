"""P081 must preserve every existing test and the protected recording/data business path."""
import subprocess
BASE='c14512c1f13b12a884923007a45c87a8214e31c6'
def git(*args):return subprocess.check_output(['git',*args],text=True).strip()
paths=git('ls-tree','-r','--name-only',BASE,'--','src/test','src/androidTest','.github/tests','src/main/java/de/dennisguse/opentracks/services','src/main/java/de/dennisguse/opentracks/sensors','src/main/java/de/dennisguse/opentracks/data','src/main/java/de/dennisguse/opentracks/p0/data','src/main/java/de/dennisguse/opentracks/p0/gps','src/main/java/de/dennisguse/opentracks/p0/ble','src/main/java/de/dennisguse/opentracks/p0/recording','src/main/java/de/dennisguse/opentracks/p0/routes','src/main/java/de/dennisguse/opentracks/p0/export','src/main/java/de/dennisguse/opentracks/p0/app/P0Navigation.java','src/main/AndroidManifest.xml','version.properties').splitlines()
for path in paths:
    if path=='version.properties':
        from p081_version import check
        check()
        continue
    if git('hash-object',path)!=git('rev-parse',BASE+':'+path):raise SystemExit('Protected baseline file changed: '+path)
print('Preserved',len(paths)-1,'baseline files byte for byte; one strictly audited version exception')
