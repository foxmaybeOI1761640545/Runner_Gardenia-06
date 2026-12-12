"""Regression for signed driver failure: existing tab reselection retains detail."""
import sys
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET
sys.path.insert(0,str(Path('.github/scripts').resolve()))
from p081_upgrade import history_surface,PACKAGE,TITLE,FALLBACK

class SignedHistoryNavigationTest(unittest.TestCase):
    def tree(self,identity,text=''):
        root=ET.Element('hierarchy');ET.SubElement(root,'node',{'resource-id':PACKAGE+':id/'+identity,'text':text});return root
    def test_existing_history_list_does_not_require_back(self):
        self.assertEqual('list',history_surface(self.tree('p0_history_list')))
    def test_both_retained_workout_details_require_normal_back_to_list(self):
        for title in (TITLE,FALLBACK):
            with self.subTest(title=title):self.assertEqual('detail',history_surface(self.tree('p0_workout_details',title+'\nSamples 40')))
    def test_unknown_dialog_or_empty_loading_state_must_not_be_dismissed(self):
        self.assertEqual('unknown',history_surface(self.tree('p0_workout_details')))
        self.assertEqual('unknown',history_surface(self.tree('permission_deny_button','Unexpected dialog')))

if __name__=='__main__':unittest.main()
