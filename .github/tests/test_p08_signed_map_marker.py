"""Native marker observation rejects absent, wrong-color and off-center actual pixels."""
import struct
import sys
import unittest
import zlib
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'scripts'))
from p08_signed_routes import rgb565_color, position_marker_pixels, centered


def image_with_marker(center=(48, 48), radius=12, color=(156, 61, 197)):
    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))
    rows = bytearray()
    for y in range(96):
        rows.append(0)
        for x in range(96):
            inside = (x - center[0]) ** 2 + (y - center[1]) ** 2 <= radius ** 2
            rows.extend(color if inside else (255, 255, 255))
    return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 96, 96, 8, 2, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(rows)) + chunk(b'IEND', b''))


class SignedMapMarkerTests(unittest.TestCase):
    def test_source_paint_normalizes_to_documented_rgb565_precision(self):
        self.assertEqual((156, 61, 197), rgb565_color((155, 61, 200)))

    def test_real_format_marker_still_requires_visible_centered_pixels(self):
        proof = position_marker_pixels(image_with_marker(), (0, 0, 96, 96))
        self.assertGreaterEqual(proof['pixels'], 10)
        self.assertAlmostEqual(48, proof['x'], delta=1)
        self.assertAlmostEqual(48, proof['y'], delta=1)
        centered(proof)

    def test_wrong_color_and_unconverted_paint_do_not_pass(self):
        for color in ((156, 61, 196), (155, 61, 200), (255, 255, 255)):
            with self.subTest(color=color), self.assertRaisesRegex(ValueError, 'marker is missing'):
                position_marker_pixels(image_with_marker(color=color), (0, 0, 96, 96))

    def test_sparse_correct_pixels_do_not_pass(self):
        with self.assertRaisesRegex(ValueError, 'marker is missing'):
            position_marker_pixels(image_with_marker(radius=2), (0, 0, 96, 96))

    def test_outside_canvas_marker_does_not_pass(self):
        with self.assertRaisesRegex(ValueError, 'marker is missing'):
            position_marker_pixels(image_with_marker(center=(12, 12)), (32, 32, 96, 96))

    def test_visible_off_center_marker_still_fails_original_eight_pixel_limit(self):
        proof = position_marker_pixels(image_with_marker(center=(72, 48)), (0, 0, 96, 96))
        self.assertGreaterEqual(proof['pixels'], 10)
        with self.assertRaisesRegex(ValueError, 'did not center'):
            centered(proof)
