"""Audited P081 reservation; the only exception to baseline byte preservation."""
import json
from pathlib import Path
import re
import subprocess

BASE = 'c14512c1f13b12a884923007a45c87a8214e31c6'
VERSION = 'v0.1.0-p0.8.1'
TAG = 'test-p0-' + VERSION
REPO = 'foxmaybeOI1761640545/Runner_Gardenia-06'
BRANCH = 'feature/p0-8-1-history-visualization'
CERT = 'E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22'
APK = 'RunnerGardenia-P0-Release.apk'
AUDIT = Path('docs/p0-8-1/evidence/final/version-audit.json')

def git(*args):
    return subprocess.check_output(['git', *args], text=True).strip()

def validate(text, ledger, previous, audit, historical):
    from release_policy import properties
    p = properties(text)
    code = audit['maximumObservedCode'] + 1
    if set(p) != {'VERSION_NAME', 'VERSION_CODE', 'VERSION_NAME_FULL'} or p['VERSION_NAME'] != VERSION or p['VERSION_NAME_FULL'] != VERSION:
        raise ValueError('Only the audited exact P081 version is allowed')
    if not re.fullmatch(r'v\d+\.\d+\.\d+-p0\.\d+\.\d+', p['VERSION_NAME']) or p['VERSION_CODE'] != str(code) or not 6782 < code <= 2100000000:
        raise ValueError('Invalid format or non-monotonic versionCode')
    if historical['maximumObservedCode'] != audit['maximumObservedCode'] or audit['candidate'] != code:
        raise ValueError('Historical audit differs from allocation')
    if any(r['code'] >= code for r in audit['codeEvidence']):
        raise ValueError('Code is already observed remotely')
    old = previous['allocations']; rows = ledger['allocations']
    if len(rows) != len(old) + 1 or rows[:-1] != old or code <= previous['codeHighWater']:
        raise ValueError('Historical allocation changed or code not increasing')
    row = rows[-1]
    if row.get('versionName') != VERSION or row.get('versionCode') != code or row.get('classification') != 'reserved-p081-test' or row.get('commit') is not None or row.get('tag') != TAG or row.get('allocationBasisCommit') != '825c14335835e599cbf10659faa0095effc074da':
        raise ValueError('Reservation does not match audited P081 identity')
    codes = [r['versionCode'] for r in rows]; names = [r['versionName'] for r in rows]
    if len(set(codes)) != len(codes) or len(set(names)) != len(names) or ledger['schema'] != 1 or ledger['codeHighWater'] != max(codes):
        raise ValueError('Duplicate/inconsistent release ledger')
    series = dict(previous['seriesHighWater']); series['v0.1.0-p0.8.'] = 1
    if ledger['seriesHighWater'] != series:
        raise ValueError('Unexpected version series change')
    return code

def check():
    code = validate(Path('version.properties').read_text(), json.loads(Path('release-ledger.json').read_text()),
                    json.loads(git('show', BASE + ':release-ledger.json')), json.loads(AUDIT.read_text()),
                    json.loads(AUDIT.with_name('historical-allocations.json').read_text()))
    from release_policy import ledger_history
    ledger_history()
    return code

if __name__ == '__main__':
    print('Verified unique audited P081 versionCode', check())
