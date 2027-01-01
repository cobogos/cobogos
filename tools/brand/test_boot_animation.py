import io
import pathlib
import sys
import unittest
import zipfile

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import boot_animation as boot  # noqa: E402
from PIL import Image, ImageChops  # noqa: E402


class BootAnimation(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.archive = zipfile.ZipFile(boot.OUTPUT)

    def frames(self, part):
        """The frames of a part, each put back where Android draws it."""
        names = sorted(name for name in self.archive.namelist() if name.startswith(f"part{part}/") and name.endswith(".png"))
        trims = self.archive.read(f"part{part}/trim.txt").decode().split()
        self.assertEqual(len(names), len(trims))
        whole = []
        for name, trim in zip(names, trims):
            frame = Image.new("RGB", (boot.WIDTH, boot.HEIGHT))
            image = Image.open(io.BytesIO(self.archive.read(name))).convert("RGB")
            size, x, y = trim.split("+")
            self.assertEqual(size, f"{image.width}x{image.height}")
            frame.paste(image, (int(x), int(y)))
            whole.append(frame)
        return whole

    def assertAlike(self, first, second):
        """Alike to the eye: antialiasing may differ by a little."""
        worst = max(high for _, high in ImageChops.difference(first, second).getextrema())
        self.assertLess(worst, 60)

    def test_the_loading_mark_turns_until_the_system_is_ready_and_the_sequence_follows(self):
        self.assertTrue(all(entry.compress_type == zipfile.ZIP_STORED for entry in self.archive.infolist()))
        rest = round(boot.durations()["bootRest"] * boot.FPS / 1000)
        self.assertEqual(self.archive.read("desc.txt").decode().split("\n"),
                         [f"{boot.WIDTH} {boot.HEIGHT} {boot.FPS}", "c 0 0 part0", "c 1 0 part1", "c 1 0 part2", f"c {rest} 0 part3", ""])

    def test_each_stage_lasts_what_the_tokens_say(self):
        tokens = boot.durations()
        self.assertEqual(len(self.frames(0)), round(tokens["loading"] * boot.FPS / 1000))
        self.assertEqual(len(self.frames(1)), round(tokens["bootAway"] * boot.FPS / 1000))
        self.assertEqual(len(self.frames(2)), round(tokens["bootName"] * boot.FPS / 1000))

    def test_the_user_waits_no_more_than_two_seconds_for_the_end(self):
        """The phone is ready when the loop ends, and everything after it is waited for."""
        tokens = boot.durations()
        self.assertLessEqual(tokens["bootAway"] + tokens["bootName"] + tokens["bootRest"], 2000)

    def test_one_stage_ends_where_the_next_begins(self):
        loading, away, complete = self.frames(0), self.frames(1), self.frames(2)
        self.assertAlike(loading[-1], loading[0])   # The loop closes.
        # The whole mark, which one frame into turning away has moved by a pixel at most.
        for before, after in zip(loading[0].getbbox(), away[0].getbbox()):
            self.assertLessEqual(abs(before - after), 1)
        self.assertIsNone(away[-1].getbbox())       # Nothing left, and the sequence starts from nothing.
        self.assertAlike(complete[-1], self.frames(3)[0])

    def test_nothing_is_cut_at_the_edge(self):
        for part in range(4):
            for number, frame in enumerate(self.frames(part)):
                box = frame.getbbox()
                if box:
                    self.assertTrue(box[0] > 0 and box[1] > 0 and box[2] < boot.WIDTH and box[3] < boot.HEIGHT, f"part{part} {number}: {box}")


if __name__ == "__main__":
    unittest.main()
