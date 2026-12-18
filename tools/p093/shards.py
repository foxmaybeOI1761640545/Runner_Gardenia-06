"""Partition complete instrumented classes by the previous measured runtime."""
import collections
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

def groups():
    root = Path('docs/p0-9-2/evidence/final/junit/android')
    weights = collections.Counter()
    for path in root.rglob('TEST-*.xml'):
        for case in ET.parse(path).iter('testcase'):
            weights[case.get('classname')] += float(case.get('time',0))
    if not weights:
        raise ValueError('Missing P092 class list')
    weights['de.dennisguse.opentracks.p0.P093IntegrityTest'] = 48
    result = [[] for _ in range(9)]
    totals = [0]*len(result)
    for name, seconds in weights.most_common():
        slot = totals.index(min(totals))
        result[slot].append(name)
        totals[slot] += seconds
    return result

if __name__ == '__main__':
    print(','.join(groups()[int(sys.argv[1])]))
