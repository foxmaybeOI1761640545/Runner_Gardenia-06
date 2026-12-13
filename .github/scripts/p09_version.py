"""One audited P09 reservation, retaining every historical allocation and existing policy."""
import json,re,subprocess
from pathlib import Path
BASE='89d5f80b766ec53e79bd2a30212ca37ece697889'
VERSION='v0.1.0-p0.9.0'
TAG='test-p0-'+VERSION
REPO='foxmaybeOI1761640545/Runner_Gardenia-06'
BRANCH='feature/p0-9-destination-route-planner'
CERT='E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22'
APK='RunnerGardenia-P0-Release.apk'
AUDIT=Path('docs/p0-9/evidence/final-version-audit.json')
def git(*args):return subprocess.check_output(['git',*args],text=True).strip()
def validate(text,ledger,previous,audit):
    from release_policy import properties
    p=properties(text);code=audit['maximumObservedCode']+1
    if p!={'VERSION_NAME':VERSION,'VERSION_NAME_FULL':VERSION,'VERSION_CODE':str(code)} or not 6783<code<=2100000000:raise ValueError('P09 exact version identity differs')
    if audit['candidate']!=code or audit['candidateInUse'] is not False or audit['tagExists'] is not False:raise ValueError('Unaudited/conflicting P09 allocation')
    if ledger['schema']!=1 or ledger['allocations'][:-1]!=previous['allocations'] or len(ledger['allocations'])!=len(previous['allocations'])+1:raise ValueError('Historical allocation changed')
    row={'versionName':VERSION,'versionCode':code,'commit':None,'classification':'reserved-p09-test','tag':TAG,'allocationBasisCommit':BASE}
    if ledger['allocations'][-1]!=row or code<=previous['codeHighWater'] or ledger['codeHighWater']!=code:raise ValueError('P09 reservation differs')
    codes=[r['versionCode'] for r in ledger['allocations']];names=[r['versionName'] for r in ledger['allocations']]
    if len(codes)!=len(set(codes)) or len(names)!=len(set(names)):raise ValueError('Duplicate code or version')
    series={**previous['seriesHighWater'],'v0.1.0-p0.9.':0}
    if ledger['seriesHighWater']!=series:raise ValueError('Unexpected series allocation')
    return code
def check():
    result=validate(Path('version.properties').read_text(),json.loads(Path('release-ledger.json').read_text()),json.loads(git('show',BASE+':release-ledger.json')),json.loads(AUDIT.read_text()))
    from release_policy import ledger_history
    ledger_history();return result
if __name__=='__main__':print('Verified unique audited P09 code',check())
