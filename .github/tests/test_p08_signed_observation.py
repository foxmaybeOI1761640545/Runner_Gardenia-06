import sys
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'scripts'))
from p08_signed_routes import wait
from p071_runtime import published_gpx_exports


class SignedNativeObservationTests(unittest.TestCase):
    def test_existing_leaf_node_is_ready(self):
        node = ET.Element('node', {'text': 'Theme and appearance'})
        self.assertEqual(0, len(node))
        self.assertIs(node, wait(lambda: node, 'existing native text', seconds=1))

    def test_absence_and_false_retry_until_actual_leaf_exists(self):
        node = ET.Element('node', {'class': 'android.widget.CheckBox'})
        observed = iter((None, False, node))
        with patch('p08_signed_routes.time.sleep') as pause:
            self.assertIs(node, wait(lambda: next(observed), 'actual GPX candidate', seconds=1))
        self.assertEqual(2, pause.call_count)

    def test_false_predicate_still_times_out(self):
        with patch('p08_signed_routes.time.monotonic', side_effect=(0, 0, 1, 2)), patch('p08_signed_routes.time.sleep'):
            with self.assertRaisesRegex(ValueError, 'timed out: no actual native result'):
                wait(lambda: False, 'no actual native result', seconds=2)

    def test_pending_export_is_not_published_and_ambiguity_is_preserved(self):
        root = '/data/user/0/com.fox.runner/cache/p0_exports/'
        pending = root + '.pending-123/Workout-991001.gpx'
        first = root + 'batch-123/Workout-991001.gpx'
        second = root + 'batch-456/Workout-991001.gpx'
        self.assertEqual([], published_gpx_exports(pending))
        self.assertEqual([first], published_gpx_exports(pending + '\n' + first))
        self.assertEqual([first, second], published_gpx_exports(first + '\n' + second))
        self.assertEqual([], published_gpx_exports('/sdcard/batch-123/Workout-991001.gpx'))
