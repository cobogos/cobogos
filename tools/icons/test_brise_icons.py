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


class RepositoryTest(unittest.TestCase):
    def test_generated_file_is_up_to_date(self):
        self.assertEqual(bi.OUTPUT.read_text(), bi.to_js(), "Regenerate with: python3 tools/icons/brise_icons.py")

    def test_every_drawing_is_used(self):
        used = set(json.loads((bi.SOURCE / "icons.json").read_text()).values())
        self.assertEqual({str(path.relative_to(bi.SOURCE)) for path in bi.SOURCE.rglob("*.svg")}, used)

    def test_every_icon_on_the_page_exists(self):
        page = (bi.REPO / "prototype" / "index.html").read_text()
        names = set(re.findall(r'data-icon="([^"]+)"', page))
        self.assertTrue(names)
        self.assertLessEqual(names, set(json.loads((bi.SOURCE / "icons.json").read_text())))


if __name__ == "__main__":
    unittest.main()
