import sys
import tempfile
import unittest
import zipfile
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'scripts'))
from p08_map_bootstrap import transport_link,extract_verified


class P08DataBootstrapTests(unittest.TestCase):
    def test_fresh_direct_link_is_read_from_landing_page(self):
        html='<a class="download" href="https://tmpfiles.org/dl/fresh-token/map.zip">Download</a>'
        self.assertEqual('https://tmpfiles.org/dl/fresh-token/map.zip',transport_link(html))
    def test_ambiguous_missing_and_cross_origin_downloads_rejected(self):
        for html in ['<p>Expired</p>','<a class="download" href="https://tmpfiles.org/dl/a">x</a>'*2,'<a class="download" href="https://evil.example/dl/a">x</a>','<a class="download" href="http://tmpfiles.org/dl/a">x</a>','<a class="download" href="https://user:password@tmpfiles.org/dl/a">x</a>','<a class="download" href="file:///etc/passwd">x</a>']:
            with self.assertRaises(ValueError):transport_link(html)
    def test_transport_traversal_or_wrong_contents_cannot_create_files(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp);package=root/'bad.zip';out=root/'out';out.mkdir()
            with zipfile.ZipFile(package,'w') as z:z.writestr('../outside',b'bad')
            with self.assertRaises(ValueError):extract_verified(package,out)
            self.assertFalse((root/'outside').exists());self.assertEqual([],list(out.iterdir()))
