"""Tests for the Brise icons. Run: python3 -m unittest discover tools/icons"""

import json
import re
import unittest

import brise_icons as bi

HEAD = ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
        'stroke-linecap="round" stroke-linejoin="round">')


class ShapesTest(unittest.TestCase):
    def test_plain_shapes_pass(self):
        self.assertEqual(bi.shapes(f'{HEAD}<path d="M1 1h2"/><circle cx="4" cy="4" r="1"/></svg>', "x"),
                         '<path d="M1 1h2"/><circle cx="4" cy="4" r="1"/>')

    def test_icon_that_breaks_a_drawing_rule_is_an_error(self):
        for svg in (f'{HEAD}</svg>', f'{HEAD}<path d="M1 1" fill="red"/></svg>', f'{HEAD}<path d="M1 1" stroke-width="3"/></svg>',
                    f'{HEAD}<path d="M1 1" onclick="x()"/></svg>', f'{HEAD}<script>x()</script></svg>',
                    f'{HEAD}<g><path d="M1 1"/></g></svg>', HEAD.replace("0 0 24 24", "0 0 16 16") + '<path d="M1 1"/></svg>',
                    HEAD.replace('linecap="round"', 'linecap="butt"') + '<path d="M1 1"/></svg>'):
            with self.subTest(svg=svg), self.assertRaises(bi.IconError):
                bi.shapes(svg, "x")


class PathDataTest(unittest.TestCase):
    def test_every_shape_becomes_path_data(self):
        for tag, attributes, wanted in (
                ("circle", {"cx": "4", "cy": "5", "r": "1"}, "M3,5A1,1 0 1 0 5,5A1,1 0 1 0 3,5Z"),
                ("line", {"x1": "1", "x2": "2", "y1": "3", "y2": "4"}, "M1,3L2,4"),
                ("polyline", {"points": "1 2 3 4"}, "M1,2L3,4"),
                ("polygon", {"points": "1,2 3,4"}, "M1,2L3,4Z"),
                ("rect", {"x": "1", "y": "2", "width": "3", "height": "4"}, "M1,2h3v4h-3Z")):
            with self.subTest(tag=tag):
                self.assertEqual(bi.path_data(tag, attributes), wanted)

    def test_a_path_keeps_its_meaning_after_another(self):
        self.assertEqual(bi.standalone("m7 7 10 10-5 5"), "M7 7l10 10-5 5")
        self.assertEqual(bi.standalone("m4.93-4.93l1 1"), "M4.93 -4.93l1 1")
        self.assertEqual(bi.standalone("M20 6 9 17l-5-5"), "M20 6 9 17l-5-5")


class RepositoryTest(unittest.TestCase):
    def test_generated_kotlin_is_up_to_date(self):
        self.assertEqual(bi.KOTLIN.read_text(), bi.to_kotlin(), "Regenerate with: python3 tools/icons/brise_icons.py")

    def test_generated_drawables_are_up_to_date(self):
        written = {file.name: file.read_text() for file in bi.XML.glob("brise_*.xml")}
        self.assertEqual(written, bi.to_xml(), "Regenerate with: python3 tools/icons/brise_icons.py")

    def test_generated_file_is_up_to_date(self):
        self.assertEqual(bi.OUTPUT.read_text(), bi.to_js(), "Regenerate with: python3 tools/icons/brise_icons.py")

    def test_a_status_icon_is_solid_or_off_and_nothing_else(self):
        head = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16" fill="currentColor">'
        self.assertEqual(bi.solids(f'{head}<path d="M0 0h1"/><path opacity="0.3" fill-rule="evenodd" d="M1 1h2"/></svg>', "x"),
                         [("M0 0h1", False, False), ("M1 1h2", True, True)])
        for shape in ("", '<path stroke="red" d="M0 0"/>', '<path opacity="0.5" d="M0 0"/>', '<circle r="1"/>'):
            with self.subTest(shape=shape), self.assertRaises(bi.IconError):
                bi.solids(f"{head}{shape}</svg>", "x")

    def test_every_drawing_is_used(self):
        used = set(json.loads((bi.SOURCE / "icons.json").read_text()).values())
        self.assertEqual({str(path.relative_to(bi.SOURCE)) for path in bi.SOURCE.rglob("*.svg") if path.parent.name != "status"}, used)

    def test_every_icon_on_the_page_exists(self):
        page = (bi.REPO / "prototype" / "index.html").read_text()
        names = set(re.findall(r'data-icon="([^"]+)"', page))
        self.assertTrue(names)
        self.assertLessEqual(names, set(json.loads((bi.SOURCE / "icons.json").read_text())))


if __name__ == "__main__":
    unittest.main()
