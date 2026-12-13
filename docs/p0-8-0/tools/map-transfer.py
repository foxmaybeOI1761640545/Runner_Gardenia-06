#!/usr/bin/env python3
"""Transfer the unchanged original map in four attachment-sized binary parts.

Split: python map-transfer.py split PATH/RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map --out map-parts
Join:  python map-transfer.py join map-parts --output PATH/RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map
Neither command overwrites existing files. This is transport, not map acceptance.
"""
import argparse
import hashlib
import json
from pathlib import Path

NAME = 'RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map'
SIZE = 105834033
SHA = '5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e'
CHUNK = 30 * 1024 * 1024
COUNT = (SIZE + CHUNK - 1) // CHUNK


def digest(path):
    with path.open('rb') as src:
        return hashlib.file_digest(src, 'sha256').hexdigest()


def split(source, directory):
    if not source.is_file() or source.stat().st_size != SIZE or digest(source) != SHA:
        raise ValueError('Original map size/SHA-256 does not match. No parts created.')
    directory.mkdir(exist_ok=False)
    whole = hashlib.sha256()
    rows = []
    with source.open('rb') as src:
        for number in range(1, COUNT + 1):
            data = src.read(CHUNK)
            expected = min(CHUNK, SIZE - (number - 1) * CHUNK)
            if len(data) != expected:
                raise ValueError('Original map changed while splitting; do not upload parts.')
            whole.update(data)
            name = NAME + f'.part{number:02d}'
            with (directory / name).open('xb') as dst:
                dst.write(data)
            rows.append({'name': name, 'bytes': len(data), 'sha256': hashlib.sha256(data).hexdigest()})
        if src.read(1) or whole.hexdigest() != SHA:
            raise ValueError('Original map changed while splitting; do not upload parts.')
    manifest = {'schema': 1, 'mapName': NAME, 'mapBytes': SIZE, 'mapSha256': SHA, 'chunkBytes': CHUNK, 'parts': rows}
    with (directory / 'map-transfer.json').open('x', encoding='utf-8') as dst:
        json.dump(manifest, dst, indent=2)
        dst.write('\n')
    print('Verified original map; created four binary parts and map-transfer.json in', directory)


def join(directory, output):
    manifest = json.loads((directory / 'map-transfer.json').read_text(encoding='utf-8'))
    expected = {'schema': 1, 'mapName': NAME, 'mapBytes': SIZE, 'mapSha256': SHA, 'chunkBytes': CHUNK}
    if any(manifest.get(k) != v for k, v in expected.items()) or len(manifest.get('parts', [])) != COUNT:
        raise ValueError('Transfer manifest identity differs from the required original map.')
    # Validate paths and sizes before creating any output; never trust file names from metadata.
    for number, row in enumerate(manifest['parts'], 1):
        if row.get('name') != NAME + f'.part{number:02d}' or row.get('bytes') != min(CHUNK, SIZE - (number - 1) * CHUNK):
            raise ValueError('Unexpected part name or size.')
        part = directory / row['name']
        if part.stat().st_size != row['bytes'] or digest(part) != row.get('sha256'):
            raise ValueError('Part is missing or has the wrong digest: ' + row['name'])
    # Exclusive creation protects an existing user map. Remove only this newly created file on failure.
    dst = output.open('xb')
    try:
        whole = hashlib.sha256()
        with dst:
            for row in manifest['parts']:
                with (directory / row['name']).open('rb') as src:
                    while data := src.read(1024 * 1024):
                        whole.update(data)
                        dst.write(data)
        if output.stat().st_size != SIZE or whole.hexdigest() != SHA or digest(output) != SHA:
            raise ValueError('Reassembled map identity does not match the original.')
    except BaseException:
        output.unlink(missing_ok=True)
        raise
    print('Reassembled and verified', output, SIZE, SHA)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest='command', required=True)
    splitting = commands.add_parser('split')
    splitting.add_argument('source', type=Path)
    splitting.add_argument('--out', type=Path, required=True, help='New directory; must not already exist')
    joining = commands.add_parser('join')
    joining.add_argument('directory', type=Path)
    joining.add_argument('--output', type=Path, required=True, help='New map path; must not already exist')
    args = parser.parse_args()
    try:
        if args.command == 'split':
            split(args.source, args.out)
        else:
            join(args.directory, args.output)
    except (OSError, ValueError, KeyError, TypeError) as error:
        parser.exit(1, str(error) + '\n')


if __name__ == '__main__':
    main()
