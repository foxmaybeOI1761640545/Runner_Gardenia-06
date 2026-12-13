"""P091 has one separately audited reservation; never reallocates at build time."""
from p09_version import APK,CERT,REPO,git
BASE='fb04f33c02095aa0467c5feee5164635f4c14f2e'
VERSION='v0.1.0-p0.9.1'
TAG='test-p0-'+VERSION
BRANCH='feature/p0-9-1-route-library-entry-localization'
def check():
    from p091_preserve import check as protect
    protect()
    from release_policy import properties
    from pathlib import Path
    return int(properties(Path('version.properties').read_text())['VERSION_CODE'])
