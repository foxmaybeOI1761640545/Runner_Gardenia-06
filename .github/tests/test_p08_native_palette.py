import json
from pathlib import Path
import sys
import unittest
import zipfile
sys.path.insert(0, str(Path(__file__).parents[1] / 'scripts'))
from p08_native_palette import validate


class NativePaletteEvidenceTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.palettes = {r['id']: r for r in json.loads(Path('src/main/assets/gardenia-theme-tokens.json').read_text())['themes']}
        cls.images = {}
        with zipfile.ZipFile('docs/p0-8-0/evidence/stage-E-attempt12/raw-artifact.zip') as z:
            for file in ('p08-library-precision-light.png', 'p08-library-explorer-light.png', 'p08-library-neon-dark.png'):
                names = [n for n in z.namelist() if n.endswith('/p0-ui/' + file)]
                if len(names) != 1:
                    raise ValueError('Original source159 regression evidence missing')
                cls.images[file] = z.read(names[0])

    def test_original_correctly_rendered_palette_is_admitted(self):
        name = 'p08-library-precision-light.png'
        validate(self.images[name], {'file': name, 'theme': 'precision', 'mode': 1}, self.palettes)

    def test_observed_blank_starting_window_is_rejected(self):
        name = 'p08-library-explorer-light.png'
        with self.assertRaises(ValueError):
            validate(self.images[name], {'file': name, 'theme': 'explorer', 'mode': 1}, self.palettes)

    def test_observed_crossfade_window_is_rejected(self):
        name = 'p08-library-neon-dark.png'
        with self.assertRaises(ValueError):
            validate(self.images[name], {'file': name, 'theme': 'neon', 'mode': 2}, self.palettes)

    def test_unknown_appearance_metadata_is_rejected(self):
        name = 'p08-library-precision-light.png'
        for theme, mode in [('precision', 0), ('unknown', 1)]:
            with self.subTest(theme=theme, mode=mode), self.assertRaises(ValueError):
                validate(self.images[name], {'file': name, 'theme': theme, 'mode': mode}, self.palettes)
