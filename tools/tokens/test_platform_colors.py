import json
import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import brise_tokens as brise  # noqa: E402
import platform_colors  # noqa: E402

# What Android writes on what, by the names of its roles.
PAIRS = [("on_surface", "surface"), ("on_surface", "surface_container"), ("on_surface", "surface_container_highest"),
         ("on_surface_variant", "surface"), ("on_surface_variant", "surface_container_high"), ("on_background", "background"),
         ("primary", "surface"), ("primary", "surface_container"), ("on_primary", "primary"), ("on_primary_container", "primary_container"),
         ("on_secondary_container", "secondary_container"), ("on_secondary", "secondary"), ("on_tertiary_container", "tertiary_container"),
         ("on_error", "error"), ("error", "surface"), ("on_error_container", "error_container"), ("inverse_on_surface", "inverse_surface"),
         ("on_shade_active", "shade_active"), ("on_shade_inactive", "shade_inactive"), ("on_theme_app", "theme_app")]


class PlatformColors(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.doc = brise.load(brise.DEFAULT_RESOLVER)
        cls.roles = json.loads(platform_colors.ROLES.read_text(encoding="utf-8"))

    def test_the_generated_files_are_current(self):
        files = platform_colors.outputs()
        for name, content in files.items():
            self.assertEqual((platform_colors.OUTPUT / name).read_text(encoding="utf-8"), content, name)
        self.assertEqual({str(path.relative_to(platform_colors.OUTPUT)) for path in platform_colors.OUTPUT.rglob("*.xml")}, set(files))

    def test_there_is_an_overlay_for_every_choice_but_the_factory_one(self):
        folders = {"/".join(name.split("/")[:3]) for name in platform_colors.outputs() if "/overlays/" in name}
        self.assertEqual(sum("accent_" in name for name in folders), 11)
        self.assertEqual(sum("corner_" in name for name in folders), 2 * len(self.roles["shapes"]))

    def test_a_color_of_both_themes_is_written_for_the_dark_one_too(self):
        files = platform_colors.outputs()
        for folder in ("framework/res", "framework/overlays/accent_mare/res"):
            night = files[f"{folder}/values-night/brise_colors.xml"]
            self.assertIn('name="system_primary_fixed_dim"', night)
            self.assertIn('name="system_accent1_200"', night)
            self.assertNotIn("_light", night)

    def test_a_color_that_is_the_same_in_both_themes_covers_the_names_of_each(self):
        colors = platform_colors.outputs()["framework/res/values/brise_colors.xml"]
        for name in ("system_primary_fixed_dim", "system_primary_fixed_dim_light", "system_primary_fixed_dim_dark", "system_on_primary_fixed_dark"):
            self.assertIn(f'name="{name}"', colors)
        self.assertNotIn("system_notification_accent_color_dark", colors)

    def test_every_token_exists(self):
        values = brise.resolve(self.doc, {})
        for name, token, _ in platform_colors.entries(self.roles):
            self.assertIn(token, values, name)

    def test_what_android_writes_is_legible_on_every_accent(self):
        weak = []
        for theme in ("dark", "light"):
            for accent in self.doc.modifiers["accent"].contexts:
                values = brise.resolve(self.doc, {"theme": theme, "accent": accent})
                for text, under in PAIRS:
                    ratio = brise.contrast(values[self.roles["themed"][text]], values[self.roles["themed"][under]])
                    # 4.5 for text, and 3 for the Accent, which Android uses for large words and marks.
                    if ratio < (3 if "primary" in (text, under) or "error" in text + under else 4.5):
                        weak.append(f"{theme} {accent}: {text} on {under} is {ratio:.2f}")
        self.assertEqual(weak, [])


if __name__ == "__main__":
    unittest.main()
