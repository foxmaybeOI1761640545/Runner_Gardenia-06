"""Execute every helper test and persist actual execution counts, even on failure."""
import json
import os
from pathlib import Path
import unittest

if __name__=='__main__':
    suite=unittest.defaultTestLoader.discover('.github/tests')
    result=unittest.TextTestRunner(verbosity=2).run(suite)
    skipped=len(result.skipped);failures=len(result.failures);errors=len(result.errors)
    proof={'source':os.environ.get('GITHUB_SHA'),'tests':result.testsRun,'executed':result.testsRun-skipped,
           'passed':result.testsRun-skipped-failures-errors,'failures':failures,'errors':errors,'skipped':skipped}
    folder=Path('build/reports/p081');folder.mkdir(parents=True,exist_ok=True)
    (folder/'helpers.json').write_text(json.dumps(proof,indent=2)+'\n')
    if not result.wasSuccessful() or not result.testsRun or skipped:raise SystemExit('Helper execution failed/empty/skipped')
