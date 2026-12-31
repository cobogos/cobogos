import io
import pathlib
import sys
import unittest
import zipfile

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import boot_animation as boot  # noqa: E402
from PIL import Image  # noqa: E402


class BootAnimation(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.archive = zipfile.ZipFile(boot.OUTPUT)

    def frame(self, name):
        return Image.open(io.BytesIO(self.archive.read(name))).convert("RGB")

    def test_android_can_read_it(self):
        self.assertTrue(all(entry.compress_type == zipfile.ZIP_STORED for entry in self.archive.infolist()))
        names = self.archive.namelist()
        self.assertEqual(names, ["desc.txt", *sorted(names[1:])])
        self.assertEqual(self.archive.read("desc.txt").split(b"\n")[0].decode(), f"{boot.WIDTH} {boot.HEIGHT} {boot.FPS}")

    def test_it_lasts_what_the_tokens_say(self):
        self.assertEqual(len(self.archive.namelist()) - 1, round(boot.length() * boot.FPS / 1000) + 1)

    def test_it_starts_empty_and_nothing_is_cut_at_the_edge(self):
        names = self.archive.namelist()[1:]
        self.assertIsNone(self.frame(names[0]).getbbox())
        for name in names[1:]:
            box = self.frame(name).getbbox()
            if box:
                self.assertTrue(box[0] > 0 and box[1] > 0 and box[2] < boot.WIDTH and box[3] < boot.HEIGHT, f"{name}: {box}")


if __name__ == "__main__":
    unittest.main()
