"""Tests for the Brise Token generator. Run: python3 -m unittest discover tools/tokens"""

import json
import tempfile
import unittest
from pathlib import Path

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

    def test_accent_text_is_legible_on_the_background(self):
        for inputs in self.every_combination_of("accent", "theme"):
            tokens = bt.resolve(self.doc, inputs)
            ratio = bt.contrast(tokens["color.accent.text"], tokens["color.background"])
            with self.subTest(**inputs):
                self.assertGreaterEqual(ratio, 4.5)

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


if __name__ == "__main__":
    unittest.main()
