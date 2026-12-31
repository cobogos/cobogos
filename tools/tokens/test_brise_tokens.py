"""Tests for the Brise Token generator. Run: python3 -m unittest discover tools/tokens"""

import json
import tempfile
import unittest
from pathlib import Path
from xml.etree import ElementTree

import brise_tokens as bt

REPO = Path(__file__).resolve().parents[2]
RESOLVER = REPO / "brise" / "tokens" / "brise.resolver.json"


def px(value):
    return {"value": value, "unit": "px"}


def color(hex_value, components):
    return {"colorSpace": "srgb", "components": components, "hex": hex_value}


def chroma(value):
    """How vivid a resolved color is: its chroma in the OKLab color space."""
    r, g, b = (c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in value["components"])
    l = (0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b) ** (1 / 3)
    m = (0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b) ** (1 / 3)
    s = (0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b) ** (1 / 3)
    return ((1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s) ** 2
            + (0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s) ** 2) ** 0.5


class FlattenTest(unittest.TestCase):
    def test_token_inherits_type_from_closest_group(self):
        tokens = bt.flatten({"space": {"$type": "dimension", "small": {"$value": px(4)}}})
        self.assertEqual(tokens["space.small"].type, "dimension")

    def test_token_without_any_type_is_an_error(self):
        with self.assertRaises(bt.TokenError):
            bt.flatten({"space": {"small": {"$value": px(4)}}})

    def test_alias_may_omit_type(self):
        tokens = bt.flatten({"a": {"$value": "{b}"}, "b": {"$type": "number", "$value": 1}})
        self.assertIsNone(tokens["a"].type)

    def test_name_with_forbidden_character_is_an_error(self):
        for name in ("a.b", "a{b", "a}b", "$a"):
            with self.subTest(name=name), self.assertRaises(bt.TokenError):
                bt.flatten({"group": {name: {"$type": "number", "$value": 1}}})

    def test_token_with_children_is_an_error(self):
        with self.assertRaises(bt.TokenError):
            bt.flatten({"a": {"$type": "number", "$value": 1, "b": {"$value": 2}}})


class ValueShapeTest(unittest.TestCase):
    def check(self, type_name, value):
        bt.validate_value("t", type_name, value)

    def test_dimension_must_be_an_object_with_px_or_rem(self):
        self.check("dimension", px(16))
        for bad in ("16px", {"value": 16, "unit": "dp"}, {"value": "16", "unit": "px"}):
            with self.subTest(bad=bad), self.assertRaises(bt.TokenError):
                self.check("dimension", bad)

    def test_duration_must_use_ms_or_s(self):
        self.check("duration", {"value": 120, "unit": "ms"})
        with self.assertRaises(bt.TokenError):
            self.check("duration", {"value": 120, "unit": "min"})

    def test_color_must_be_an_object_not_a_hex_string(self):
        self.check("color", color("#ff0000", [1, 0, 0]))
        with self.assertRaises(bt.TokenError):
            self.check("color", "#ff0000")

    def test_color_hex_must_agree_with_components(self):
        with self.assertRaises(bt.TokenError):
            self.check("color", color("#00ff00", [1, 0, 0]))

    def test_cubic_bezier_needs_four_numbers(self):
        self.check("cubicBezier", [0.2, 0.8, 0.2, 1])
        with self.assertRaises(bt.TokenError):
            self.check("cubicBezier", [0.2, 0.8, 0.2])

    def test_font_weight_range(self):
        self.check("fontWeight", 300)
        with self.assertRaises(bt.TokenError):
            self.check("fontWeight", 1200)


class ResolveTest(unittest.TestCase):
    def write(self, folder, name, data):
        (Path(folder) / name).write_text(json.dumps(data))

    def resolver(self, folder, modifiers=None):
        self.write(folder, "brise.resolver.json", {
            "version": "2025-10-01",
            "sets": {"base": {"sources": [{"$ref": "base.tokens.json"}]}},
            "modifiers": modifiers or {},
            "resolutionOrder": [{"$ref": "#/sets/base"}]
            + [{"$ref": f"#/modifiers/{name}"} for name in (modifiers or {})],
        })
        return Path(folder) / "brise.resolver.json"

    def test_later_source_overrides_earlier_and_alias_sees_the_override(self):
        with tempfile.TemporaryDirectory() as folder:
            self.write(folder, "base.tokens.json", {
                "n": {"$type": "number", "a": {"$value": 1}, "b": {"$value": "{n.a}"}}})
            self.write(folder, "two.tokens.json", {"n": {"$type": "number", "a": {"$value": 2}}})
            self.write(folder, "one.tokens.json", {"n": {"$type": "number", "a": {"$value": 1}}})
            path = self.resolver(folder, {"m": {
                "contexts": {"one": [{"$ref": "one.tokens.json"}], "two": [{"$ref": "two.tokens.json"}]},
                "default": "one"}})
            doc = bt.load(path)
            self.assertEqual(bt.resolve(doc, {"m": "two"})["n.b"], 2)
            self.assertEqual(bt.resolve(doc, {})["n.b"], 1)

    def test_circular_alias_is_an_error(self):
        with tempfile.TemporaryDirectory() as folder:
            self.write(folder, "base.tokens.json", {
                "n": {"$type": "number", "a": {"$value": "{n.b}"}, "b": {"$value": "{n.a}"}}})
            with self.assertRaises(bt.TokenError):
                bt.resolve(bt.load(self.resolver(folder)), {})

    def test_alias_to_missing_token_is_an_error(self):
        with tempfile.TemporaryDirectory() as folder:
            self.write(folder, "base.tokens.json", {"n": {"$type": "number", "a": {"$value": "{n.zz}"}}})
            with self.assertRaises(bt.TokenError):
                bt.resolve(bt.load(self.resolver(folder)), {})

    def test_unknown_input_is_an_error(self):
        with tempfile.TemporaryDirectory() as folder:
            self.write(folder, "base.tokens.json", {"n": {"$type": "number", "a": {"$value": 1}}})
            with self.assertRaises(bt.TokenError):
                bt.resolve(bt.load(self.resolver(folder)), {"theme": "dark"})

    def test_modifier_with_no_contexts_is_an_error(self):
        with tempfile.TemporaryDirectory() as folder:
            self.write(folder, "base.tokens.json", {"n": {"$type": "number", "a": {"$value": 1}}})
            with self.assertRaises(bt.TokenError):
                bt.load(self.resolver(folder, {"m": {"contexts": {}}}))


class CssTest(unittest.TestCase):
    def test_alias_becomes_a_var_and_default_context_lands_in_root(self):
        with tempfile.TemporaryDirectory() as folder:
            helper = ResolveTest()
            helper.write(folder, "base.tokens.json", {
                "radius": {"$type": "dimension", "big": {"$value": px(12)}, "card": {"$value": "{radius.big}"}}})
            helper.write(folder, "sharp.tokens.json", {"radius": {"$type": "dimension", "big": {"$value": px(0)}}})
            helper.write(folder, "round.tokens.json", {"radius": {"$type": "dimension", "big": {"$value": px(12)}}})
            path = helper.resolver(folder, {"corner": {
                "contexts": {"round": [{"$ref": "round.tokens.json"}], "sharp": [{"$ref": "sharp.tokens.json"}]},
                "default": "round"}})
            css = bt.to_css(bt.load(path))
            self.assertIn("--radius-card: var(--radius-big);", css)
            self.assertIn(':root[data-corner="sharp"] {\n  --radius-big: 0px;', css)
            self.assertNotIn('data-corner="round"', css)


class KotlinTest(unittest.TestCase):
    def kotlin(self, base, modifiers=None, files=None):
        with tempfile.TemporaryDirectory() as folder:
            helper = ResolveTest()
            helper.write(folder, "base.tokens.json", base)
            for name, data in (files or {}).items():
                helper.write(folder, f"{name}.tokens.json", data)
            return bt.to_kotlin(bt.load(helper.resolver(folder, modifiers)))

    def test_each_type_becomes_its_compose_type(self):
        kotlin = self.kotlin({
            "c": {"$type": "color", "$value": color("#ff0000", [1, 0, 0])},
            "veil": {"$type": "color", "$value": {**color("#ff0000", [1, 0, 0]), "alpha": 0.5}},
            "d": {"$type": "dimension", "$value": px(12)},
            "t": {"$type": "duration", "$value": {"value": 0.5, "unit": "s"}},
            "n": {"$type": "number", "$value": 4},
            "e": {"$type": "cubicBezier", "$value": [0.2, 0.8, 0.2, 1]}})
        for line in ("val c: Color = Color(0xFFFF0000)", "val veil: Color = Color(0x80FF0000)",
                     "val d: Dp = 12f.dp", "val t: Int = 500", "val n: Float = 4f",
                     "val e: CubicBezierEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)"):
            with self.subTest(line=line):
                self.assertIn(f"    {line}\n", kotlin)

    def test_type_role_uses_sp_and_takes_the_font_from_the_caller(self):
        kotlin = self.kotlin({
            "font": {"$type": "fontFamily", "brise": {"$value": ["Source Sans 3"]}},
            "type": {"$type": "typography", "body": {"$value": {
                "fontFamily": "{font.brise}", "fontSize": px(16), "fontWeight": 400,
                "letterSpacing": px(0), "lineHeight": 1.4}}}})
        self.assertIn("    val fontBrise: FontFamily,\n", kotlin)
        self.assertIn("fontFamily = fontBrise", kotlin)
        self.assertIn("fontSize = 16f.sp", kotlin)
        self.assertIn("lineHeight = 1.4f.em", kotlin)

    def test_preference_becomes_an_enum_and_an_alias_follows_it(self):
        kotlin = self.kotlin(
            {"radius": {"$type": "dimension", "card": {"$value": "{radius.big}"}}},
            {"corner": {"contexts": {"round": [{"$ref": "round.tokens.json"}],
                                     "sharp": [{"$ref": "sharp.tokens.json"}]}, "default": "round"}},
            {"round": {"radius": {"$type": "dimension", "big": {"$value": px(12)}}},
             "sharp": {"radius": {"$type": "dimension", "big": {"$value": px(0)}}}})
        self.assertIn("enum class CornerStyle { Round, Sharp }", kotlin)
        self.assertIn("val corner: CornerStyle = CornerStyle.Round,", kotlin)
        self.assertIn("CornerStyle.Sharp -> 0f.dp", kotlin)
        self.assertIn("val radiusCard: Dp = radiusBig\n", kotlin)
        self.assertLess(kotlin.index("val radiusBig"), kotlin.index("val radiusCard"),
                        "Kotlin initializes properties in order")

    def test_context_that_lacks_a_token_falls_back_to_the_base(self):
        kotlin = self.kotlin(
            {"n": {"$type": "number", "a": {"$value": 1}, "b": {"$value": 5}}},
            {"m": {"contexts": {"one": [{"$ref": "one.tokens.json"}], "two": [{"$ref": "two.tokens.json"}]},
                   "default": "one"}},
            {"one": {"n": {"$type": "number", "a": {"$value": 2}}},
             "two": {"n": {"$type": "number", "b": {"$value": 6}}}})
        self.assertIn("M.One -> 2f\n        M.Two -> 1f", kotlin)
        self.assertIn("M.One -> 5f\n        M.Two -> 6f", kotlin)

    def test_context_that_lacks_a_token_with_no_base_is_an_error(self):
        with self.assertRaises(bt.TokenError):
            self.kotlin({"n": {"$type": "number", "$value": 1}},
                        {"m": {"contexts": {"one": [{"$ref": "one.tokens.json"}], "two": [{"$ref": "two.tokens.json"}]},
                               "default": "one"}},
                        {"one": {"a": {"$type": "number", "$value": 2}}, "two": {}})

    def test_token_set_by_two_preferences_is_an_error(self):
        one = {"contexts": {"only": [{"$ref": "one.tokens.json"}]}, "default": "only"}
        with self.assertRaises(bt.TokenError):
            self.kotlin({"b": {"$type": "number", "$value": 1}}, {"m": one, "o": one},
                        {"one": {"a": {"$type": "number", "$value": 2}}})

    def test_token_named_like_a_preference_does_not_collide_with_it(self):
        files = {"full": {"motion": {"$type": "number", "level": {"$value": 1}}}}
        modifier = {"contexts": {"full": [{"$ref": "full.tokens.json"}]}, "default": "full"}
        kotlin = self.kotlin({"n": {"$type": "number", "$value": 1}}, {"motion": modifier}, files)
        self.assertIn("val motion: MotionLevel = MotionLevel.Full,", kotlin)
        self.assertIn("val motionLevel: Float = when (motion) {", kotlin)
        with self.assertRaises(bt.TokenError):
            self.kotlin({"motion": {"$type": "number", "$value": 1}}, {"motion": modifier}, files)

    def test_two_tokens_with_the_same_kotlin_name_are_an_error(self):
        with self.assertRaises(bt.TokenError):
            self.kotlin({"a": {"$type": "number", "bC": {"$value": 1}, "b": {"c": {"$value": 2}}}})


class XmlTest(unittest.TestCase):
    DEFAULTS = "res/values/brise_tokens.xml"

    def xml(self, base, modifiers=None, files=None):
        with tempfile.TemporaryDirectory() as folder:
            helper = ResolveTest()
            helper.write(folder, "base.tokens.json", base)
            for name, data in (files or {}).items():
                helper.write(folder, f"{name}.tokens.json", data)
            return bt.to_xml(bt.load(helper.resolver(folder, modifiers)))

    def modifier(self, default, *contexts):
        return {"contexts": {c: [{"$ref": f"{c}.tokens.json"}] for c in contexts}, "default": default}

    def test_each_type_becomes_its_resource(self):
        files = self.xml({
            "c": {"$type": "color", "onDark": {"$value": color("#ff0000", [1, 0, 0])}},
            "d": {"$type": "dimension", "$value": px(12)},
            "t": {"$type": "duration", "$value": {"value": 0.5, "unit": "s"}},
            "n": {"$type": "number", "$value": 0.85},
            "f": {"$type": "fontFamily", "$value": ["Source Sans 3", "sans-serif"]},
            "e": {"$type": "cubicBezier", "$value": [0.2, 0.8, 0.2, 1]}})
        for line in ('<color name="brise_c_on_dark">#FFFF0000</color>', '<dimen name="brise_d">12dp</dimen>',
                     '<integer name="brise_t">500</integer>',
                     '<item name="brise_n" type="dimen" format="float">0.85</item>',
                     '<string name="brise_f" translatable="false">source-sans-3</string>'):
            with self.subTest(line=line):
                self.assertIn(f"    {line}\n", files[self.DEFAULTS])
        self.assertIn('android:controlX1="0.2"', files["res/interpolator/brise_e.xml"])

    def test_type_role_becomes_a_style(self):
        files = self.xml({
            "font": {"$type": "fontFamily", "brise": {"$value": ["Source Sans 3"]}},
            "type": {"$type": "typography", "bodyStrong": {"$value": {
                "fontFamily": "{font.brise}", "fontSize": px(20), "fontWeight": 600,
                "letterSpacing": px(1), "lineHeight": 1.4}}}})
        for line in ('<style name="Brise.Type.BodyStrong" parent="">',
                     '    <item name="android:fontFamily">@string/brise_font_brise</item>',
                     '    <item name="android:textFontWeight">600</item>',
                     '    <item name="android:textSize">20sp</item>',
                     '    <item name="android:letterSpacing">0.05</item>',
                     '    <item name="android:lineHeight">28sp</item>'):
            with self.subTest(line=line):
                self.assertIn(f"    {line}\n", files[self.DEFAULTS])

    def test_theme_uses_night_resources_and_keeps_its_aliases(self):
        files = self.xml(
            {"c": {"$type": "color", "ink": {"$value": color("#000000", [0, 0, 0])},
                   "white": {"$value": color("#ffffff", [1, 1, 1])}}},
            {"theme": self.modifier("dark", "dark", "light")},
            {"dark": {"text": {"$value": "{c.white}"}}, "light": {"text": {"$value": "{c.ink}"}}})
        self.assertIn('<color name="brise_text">@color/brise_c_ink</color>', files[self.DEFAULTS])
        self.assertIn('<color name="brise_text">@color/brise_c_white</color>',
                      files["res/values-night/brise_tokens.xml"])
        self.assertFalse([path for path in files if path.startswith("overlays/")])

    def test_every_other_context_becomes_an_overlay_with_plain_values(self):
        files = self.xml(
            {"p": {"$type": "color", "red": {"$value": color("#ff0000", [1, 0, 0])},
                   "blue": {"$value": color("#0000ff", [0, 0, 1])}}, "link": {"$value": "{fill}"}},
            {"accent": self.modifier("warm", "warm", "cold")},
            {"warm": {"fill": {"$value": "{p.red}"}}, "cold": {"fill": {"$value": "{p.blue}"}}})
        overlay = files["overlays/accent_cold/res/values/brise_tokens.xml"]
        self.assertIn('<color name="brise_fill">#FF0000FF</color>', overlay)
        self.assertNotIn("brise_link", overlay)
        self.assertIn('<color name="brise_link">@color/brise_fill</color>', files[self.DEFAULTS])
        self.assertNotIn("overlays/accent_warm/res/values/brise_tokens.xml", files)

    def test_overlay_value_that_depends_on_another_preference_is_an_error(self):
        with self.assertRaises(bt.TokenError):
            self.xml({"z": {"$type": "number", "$value": 1}},
                     {"m": self.modifier("one", "one", "two"), "o": self.modifier("three", "three")},
                     {"one": {"a": {"$type": "number", "$value": 1}}, "two": {"a": {"$value": "{b}"}},
                      "three": {"b": {"$type": "number", "$value": 3}}})

    def test_build_removes_a_generated_file_that_is_no_longer_written(self):
        with tempfile.TemporaryDirectory() as folder:
            old = Path(folder) / "overlays" / "accent_gone" / "brise_tokens.xml"
            kept = Path(folder) / "by_hand.xml"
            old.parent.mkdir(parents=True)
            old.write_text(f"<!-- {bt.GENERATED} -->")
            kept.write_text("<resources/>")
            bt.write_tree(Path(folder), {"res/a.xml": "x"})
            self.assertFalse(old.exists())
            self.assertTrue(kept.exists())
            self.assertEqual((Path(folder) / "res" / "a.xml").read_text(), "x")


class BriseTokensTest(unittest.TestCase):
    """The real token files of the project."""

    @classmethod
    def setUpClass(cls):
        cls.doc = bt.load(RESOLVER)

    def every_combination_of(self, *names):
        modifiers = {name: self.doc.modifiers[name] for name in names}
        def walk(rest, chosen):
            if not rest:
                yield dict(chosen)
                return
            name = rest[0]
            for context in modifiers[name].contexts:
                yield from walk(rest[1:], chosen + [(name, context)])
        yield from walk(list(names), [])

    def test_every_context_of_every_modifier_resolves(self):
        for name, modifier in self.doc.modifiers.items():
            for context in modifier.contexts:
                with self.subTest(modifier=name, context=context):
                    bt.resolve(self.doc, {name: context})

    def test_text_on_accent_is_legible_on_every_accent(self):
        for inputs in self.every_combination_of("accent", "theme"):
            tokens = bt.resolve(self.doc, inputs)
            ratio = bt.contrast(tokens["color.text.onAccent"], tokens["color.accent.fill"])
            with self.subTest(**inputs):
                self.assertGreaterEqual(ratio, 4.5)

    def test_a_see_through_tile_never_reads_worse_than_the_factory_allows(self):
        """Over a white wallpaper, the worst there is, darkened as the tokens say."""
        every = [bt.resolve(self.doc, inputs) for inputs in self.every_combination_of("accent")]

        def ratio(tokens, opacity):
            factory = tokens["tile.opacity"]
            share = (factory - opacity) / (factory - tokens["tile.scrimFullAt"])
            ground = 1 - tokens["tile.scrim"] * min(1, max(0, share))
            fill = {**tokens["color.accent.fill"], "components": [
                opacity * part + (1 - opacity) * ground
                for part in tokens["color.accent.fill"]["components"]]}
            return bt.contrast(tokens["color.text.onAccent"], fill)

        floor = min(ratio(tokens, tokens["tile.opacity"]) for tokens in every)
        for percent in range(101):
            with self.subTest(percent=percent):
                self.assertGreaterEqual(min(ratio(tokens, percent / 100) for tokens in every), floor)

    def test_accent_text_is_legible_on_the_background(self):
        for inputs in self.every_combination_of("accent", "theme"):
            tokens = bt.resolve(self.doc, inputs)
            ratio = bt.contrast(tokens["color.accent.text"], tokens["color.background"])
            with self.subTest(**inputs):
                self.assertGreaterEqual(ratio, 4.5)

    def test_a_page_over_the_wallpaper_is_legible(self):
        """The Shelf and the App List cover the wallpaper: text there reads over the worst one."""
        for inputs in self.every_combination_of("theme"):
            tokens = bt.resolve(self.doc, inputs)
            cover = tokens["surface.scrim"]
            for wallpaper in (0, 1):
                ground = {**tokens["color.background"], "components": [
                    cover * part + (1 - cover) * wallpaper
                    for part in tokens["color.background"]["components"]]}
                with self.subTest(wallpaper=wallpaper, **inputs):
                    self.assertGreaterEqual(bt.contrast(tokens["color.text.primary"], ground), 4.5)

    def test_text_is_legible_on_background_and_surfaces(self):
        for inputs in self.every_combination_of("theme"):
            tokens = bt.resolve(self.doc, inputs)
            for text in ("color.text.primary", "color.text.secondary"):
                for ground in ("color.background", "color.surface"):
                    with self.subTest(text=text, ground=ground, **inputs):
                        self.assertGreaterEqual(bt.contrast(tokens[text], tokens[ground]), 4.5)

    def test_semantic_colors_are_legible_on_background_and_surface(self):
        for inputs in self.every_combination_of("theme"):
            tokens = bt.resolve(self.doc, inputs)
            for state in ("error", "warning", "success"):
                for ground in ("color.background", "color.surface"):
                    with self.subTest(state=state, ground=ground, **inputs):
                        self.assertGreaterEqual(bt.contrast(tokens[f"color.{state}"], tokens[ground]), 4.5)

    def test_error_is_more_vivid_than_the_reddish_accents(self):
        for inputs in self.every_combination_of("theme"):
            tokens = bt.resolve(self.doc, inputs)
            for accent in ("cobogo", "urucum"):
                with self.subTest(accent=accent, **inputs):
                    self.assertGreater(chroma(tokens["color.error"]), chroma(tokens[f"color.palette.{accent}.fill"]))

    def test_radius_scale_never_grows_inwards(self):
        for inputs in self.every_combination_of("corner"):
            tokens = bt.resolve(self.doc, inputs)
            surface, control, inner = (tokens[f"radius.{step}"]["value"] for step in ("surface", "control", "inner"))
            with self.subTest(**inputs):
                self.assertGreaterEqual(surface, control)
                self.assertGreaterEqual(control, inner)

    def test_generated_css_in_the_repository_is_up_to_date(self):
        generated = REPO / "prototype" / "generated" / "tokens.css"
        self.assertEqual(generated.read_text(), bt.to_css(self.doc),
                         "Regenerate with: python3 tools/tokens/brise_tokens.py build")

    def test_generated_kotlin_in_the_repository_is_up_to_date(self):
        self.assertEqual(bt.DEFAULT_KOTLIN.read_text(), bt.to_kotlin(self.doc),
                         "Regenerate with: python3 tools/tokens/brise_tokens.py build")

    def test_generated_xml_in_the_repository_is_up_to_date(self):
        written = {str(path.relative_to(bt.DEFAULT_XML)): path.read_text() for path in bt.DEFAULT_XML.rglob("*.xml")
                   if path.parent.name != "drawable"}  # the icons, which tools/icons writes
        self.assertEqual(written, bt.to_xml(self.doc),
                         "Regenerate with: python3 tools/tokens/brise_tokens.py build")

    def test_xml_gives_the_values_of_the_source_for_every_combination(self):
        """Reads the resources as Android does: overlays win, and references are followed afterwards."""
        files = {path: {item.get("name"): item.text for item in ElementTree.fromstring(content.encode())
                        if item.tag != "style"}
                 for path, content in bt.to_xml(self.doc).items() if "/interpolator/" not in path}
        defaults = bt.choose(self.doc, {})
        _, _, type_of = bt.by_token(self.doc)
        for inputs in self.every_combination_of(*self.doc.modifiers):
            table = dict(files["res/values/brise_tokens.xml"])
            if inputs["theme"] == "dark":
                table.update(files["res/values-night/brise_tokens.xml"])
            for name, context in inputs.items():
                if name != "theme" and context != defaults[name]:
                    table.update(files[f"overlays/{name}_{context}/res/values/brise_tokens.xml"])
            for path, value in bt.resolve(self.doc, inputs).items():
                if type_of(path) in ("typography", "cubicBezier"):
                    continue
                text = table[bt.xml_name(path)]
                while text.startswith("@"):
                    text = table[text.split("/")[1]]
                if text != bt.xml_value(type_of(path), value):
                    self.fail(f"{path} with {inputs}: XML has {text}, the source has {value}")

    def test_tile_opacity_is_given_at_runtime(self):
        self.assertIn("    val tileOpacity: Float = 0.85f,\n", bt.to_kotlin(self.doc))


if __name__ == "__main__":
    unittest.main()
