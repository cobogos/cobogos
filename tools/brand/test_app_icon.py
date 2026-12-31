import math
import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import app_icon  # noqa: E402


class AppIcon(unittest.TestCase):
    def test_the_files_are_up_to_date(self):
        for name, content in app_icon.files().items():
            self.assertEqual((app_icon.RES / name).read_text(encoding="utf-8"), content, name)

    def test_the_colors_are_those_of_the_avatar(self):
        avatar = (app_icon.REPO / "brand" / "avatar.svg").read_text(encoding="utf-8")
        colors = app_icon.files()["values/icon_colors.xml"]
        for value in ("#000000", "#B4491F"):
            self.assertIn(value, avatar)
            self.assertIn(value, colors)

    def test_no_phone_cuts_the_mark(self):
        self.assertLess(app_icon.SIDE * math.sqrt(2) / 2, 66 / 2)


if __name__ == "__main__":
    unittest.main()
