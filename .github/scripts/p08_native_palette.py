"""Reject observed starting-window and crossfade pixels; actual visual review remains mandatory."""
import json
from pathlib import Path
from collect_p02_home_ui import png_size
from p04_release_theme_ui import png_pixel


def validate(raw, row, palettes):
    if row.get('mode') not in (1, 2) or row.get('theme') not in palettes:
        raise ValueError('Unknown native theme/appearance')
    width, height = png_size(raw)
    expected = tuple(bytes.fromhex(palettes[row['theme']]['dark' if row['mode'] == 2 else 'light']['background'][1:]))
    actual = png_pixel(raw, 2, height // 10)
    if actual != expected:
        raise ValueError('Native page is in a starting/crossfade window or wrong palette: ' + row['file'] + ' ' + str((actual, expected)))
    return {'file': row['file'], 'sample': [2, height // 10], 'actual': actual, 'expected': expected}


def collect(gate, root=Path('.')):
    palettes = {r['id']: r for r in json.loads(Path('src/main/assets/gardenia-theme-tokens.json').read_text())['themes']}
    roots = list((root / 'build/outputs').glob('**/p0-ui'))
    if len(roots) != 1:
        raise ValueError('Native output is ambiguous')
    rows = [validate((roots[0] / r['file']).read_bytes(), r, palettes)
            for key, value in gate.items() if key.startswith('native') and key.endswith('Screenshots')
            for r in value['captures']]
    if len(rows) != 91:
        raise ValueError('Every P08 native image must be checked')
    folders = list((root / 'build/outputs').glob('**/p08-capture'))
    if len(folders) != 1:
        raise ValueError('Actual capture environment receipt missing')
    environment = json.loads((folders[0] / 'environment.json').read_text())
    if environment != {'source': gate['plan']['commit'], 'api': 35, 'testDeviceOnly': True,
                       'scales': {key: 0 for key in ('window_animation_scale', 'transition_animation_scale', 'animator_duration_scale')}}:
        raise ValueError('Actual managed-device transitions were not disabled')
    return {'passed': True, 'environment': environment, 'images': rows,
            'scope': 'Palette and transition safeguard only; independent actual native pixel review is still required'}
