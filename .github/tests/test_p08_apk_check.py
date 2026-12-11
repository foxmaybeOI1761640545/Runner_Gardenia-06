import sys
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET
sys.path.insert(0, str(Path(__file__).parents[1] / 'scripts'))
import p08_apk_check as check
import verify_p0_offline as audit


class P08ReleaseOfflineTests(unittest.TestCase):
    def manifest(self):
        root = ET.Element('manifest', {'package': 'com.fox.runner'})
        app = ET.SubElement(root, 'application', {audit.A + 'allowBackup': 'false'})
        with check.route_components():
            for tag, names in audit.COMPONENTS.items():
                for name in names:
                    attrs = {audit.A + 'name': name, audit.A + 'exported': str(name == audit.LAUNCHER).lower()}
                    if tag == 'provider':
                        attrs[audit.A + 'authorities'] = 'com.fox.runner.' + ('fileprovider' if name.endswith('FileProvider') else 'content')
                    ET.SubElement(app, tag, attrs)
        return root

    def test_only_four_private_route_screens_are_admitted(self):
        before = audit.COMPONENTS
        result = check.inspect_release(ET.tostring(self.manifest()))
        self.assertTrue(check.ROUTES.issubset(result['components']['activity']))
        self.assertIs(audit.COMPONENTS, before)

    def test_exported_route_screen_is_rejected(self):
        for name in check.ROUTES:
            root = self.manifest()
            next(n for n in root.find('application').findall('activity') if n.get(audit.A + 'name') == name).set(audit.A + 'exported', 'true')
            with self.assertRaises(ValueError):
                check.inspect_release(ET.tostring(root))

    def test_new_permission_or_second_gps_service_is_rejected(self):
        for permission in ('INTERNET', 'ACCESS_BACKGROUND_LOCATION', 'health.WRITE_EXERCISE'):
            root = self.manifest()
            ET.SubElement(root, 'uses-permission', {audit.A + 'name': 'android.permission.' + permission})
            with self.assertRaises(ValueError):
                check.inspect_release(ET.tostring(root))
        root = self.manifest()
        ET.SubElement(root.find('application'), 'service', {audit.A + 'name': 'SecondGpsService'})
        with self.assertRaises(ValueError):
            check.inspect_release(ET.tostring(root))

    def test_failed_audit_restores_original_release_policy(self):
        before = audit.COMPONENTS
        root = self.manifest()
        root.find('application').set(audit.A + 'allowBackup', 'true')
        with self.assertRaises(ValueError):
            check.inspect_release(ET.tostring(root))
        self.assertIs(audit.COMPONENTS, before)
