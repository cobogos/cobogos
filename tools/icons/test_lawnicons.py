import pathlib
import sys
import tempfile
import unittest
import zlib

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import lawnicons  # noqa: E402


def svg(body, more=""):
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="192" height="192" {more}>{body}</svg>'


class Pack(unittest.TestCase):
    def test_strokes_take_the_style_of_their_parents(self):
        text = svg('<g stroke-width="8"><path stroke-linejoin="round" d="M1 2 3 4"/></g>', 'fill="none" stroke="#000"')
        self.assertEqual(lawnicons.shapes(text), ["S8,b,r,M1 2 3 4"])

    def test_other_shapes_become_paths(self):
        self.assertEqual(lawnicons.shapes(svg('<circle cx="96" cy="96" r="42"/>')), ["FM54 96a42 42 0 1 0 84 0a42 42 0 1 0 -84 0z"])
        self.assertEqual(lawnicons.shapes(svg('<rect x="1" y="2" width="3" height="4" fill-rule="evenodd"/>')), ["EM1 2h3v4h-3z"])

    def test_what_would_come_out_wrong_is_refused(self):
        for body in ('<path transform="scale(2)" d="M1 1"/>', '<path stroke-dasharray="1" d="M1 1"/>', "<text>a</text>", ""):
            with self.assertRaises(lawnicons.Unsupported):
                lawnicons.shapes(svg(body))

    def test_an_app_without_a_symbol_is_not_listed(self):
        with tempfile.TemporaryDirectory() as folder:
            root = pathlib.Path(folder)
            (root / "app/assets").mkdir(parents=True)
            (root / "svgs").mkdir()
            (root / "svgs/one.svg").write_text(svg('<path d="M1 1h2"/>'))
            (root / "app/assets/appfilter.xml").write_text(
                '<resources><item component="ComponentInfo{org.a/.Main}" drawable="one"/><item component="ComponentInfo{org.b/org.b.Main}" drawable="two"/></resources>')
            text, left = lawnicons.pack(root)
        self.assertEqual(text, "I\tone\tFM1 1h2\nC\torg.a/org.a.Main\tone\n")
        self.assertEqual(list(left), ["two"])

    def test_the_bundled_pack_is_whole(self):
        lines = zlib.decompress(lawnicons.PACK.read_bytes()).decode().splitlines()
        symbols = {line.split("\t")[1] for line in lines if line[0] == "I"}
        self.assertGreater(len(symbols), 10_000)
        self.assertTrue(all(line.split("\t")[2] in symbols for line in lines if line[0] == "C"))


if __name__ == "__main__":
    unittest.main()
