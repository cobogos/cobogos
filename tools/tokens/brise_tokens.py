#!/usr/bin/env python3
"""Brise Token generator.

Reads the Brise token files, written in the Design Tokens format (W3C Design
Tokens Community Group, version 2025.10: Format, Color, and Resolver modules),
and writes what each technology consumes: CSS custom properties for the prototype,
and Kotlin for Jetpack Compose.

It implements the part of the specification Brise uses: groups with inherited
$type, curly-brace aliases, and a resolver document with sets and modifiers.
It has no dependencies outside the Python standard library.

    python3 tools/tokens/brise_tokens.py check
    python3 tools/tokens/brise_tokens.py build
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
DEFAULT_RESOLVER = REPO / "brise" / "tokens" / "brise.resolver.json"
DEFAULT_CSS = REPO / "prototype" / "generated" / "tokens.css"
DEFAULT_KOTLIN = REPO / "brise" / "library" / "src" / "main" / "kotlin" / "org" / "cobogos" / "brise" / "BriseTokens.kt"

# The specification states both dates for the resolver version; accept either.
RESOLVER_VERSIONS = {"2025-10-01", "2025-11-01"}
ALIAS = re.compile(r"^\{([^{}]+)\}$")
GROUP_PROPERTIES = {"$type", "$description", "$extensions", "$deprecated", "$extends"}
FONT_WEIGHT_NAMES = {
    "thin": 100, "hairline": 100, "extra-light": 200, "ultra-light": 200, "light": 300,
    "normal": 400, "regular": 400, "book": 400, "medium": 500, "semi-bold": 600,
    "demi-bold": 600, "bold": 700, "extra-bold": 800, "ultra-bold": 800, "black": 900,
    "heavy": 900, "extra-black": 950, "ultra-black": 950,
}


class TokenError(Exception):
    """A token file or resolver document breaks the format or cannot be resolved."""


@dataclass
class Token:
    type: str | None
    value: object


@dataclass
class Modifier:
    contexts: dict[str, dict[str, Token]]
    default: str | None


@dataclass
class Document:
    order: list[tuple[str, str]]                      # ("set" | "modifier", name), in resolution order
    sets: dict[str, dict[str, Token]] = field(default_factory=dict)
    modifiers: dict[str, Modifier] = field(default_factory=dict)


# ---------------------------------------------------------------- reading


def alias_target(value):
    match = ALIAS.match(value) if isinstance(value, str) else None
    return match.group(1) if match else None


def is_number(value):
    return isinstance(value, (int, float)) and not isinstance(value, bool)


def validate_value(path, type_name, value):
    """Check a literal value against the shape its type requires."""

    def fail(why):
        raise TokenError(f"{path}: {why}")

    def part(name, inner_type, inner):
        if alias_target(inner) is None:
            validate_value(f"{path}.{name}", inner_type, inner)

    if type_name == "color":
        if not isinstance(value, dict) or "colorSpace" not in value or "components" not in value:
            fail("a color is an object with colorSpace and components, never a hex string")
        if value["colorSpace"] != "srgb":
            fail("Brise colors are written in the srgb color space")
        components = value["components"]
        if len(components) != 3 or not all(is_number(c) and 0 <= c <= 1 for c in components):
            fail("srgb components are three numbers from 0 to 1")
        if "hex" in value:
            if not re.fullmatch(r"#[0-9a-fA-F]{6}", value["hex"]):
                fail("hex is six-digit CSS notation")
            if to_hex(value).lower() != value["hex"].lower():
                fail(f"hex {value['hex']} disagrees with components, which give {to_hex(value)}")
    elif type_name in ("dimension", "duration"):
        units = ("px", "rem") if type_name == "dimension" else ("ms", "s")
        if not isinstance(value, dict) or not is_number(value.get("value")) or value.get("unit") not in units:
            fail(f"a {type_name} is an object with a numeric value and a unit of {' or '.join(units)}")
    elif type_name == "number":
        if not is_number(value):
            fail("a number is a JSON number")
    elif type_name == "fontFamily":
        names = value if isinstance(value, list) else [value]
        if not names or not all(isinstance(n, str) and n for n in names):
            fail("a fontFamily is a font name or a list of font names")
    elif type_name == "fontWeight":
        if isinstance(value, str):
            if value not in FONT_WEIGHT_NAMES:
                fail(f"unknown font weight name {value!r}")
        elif not is_number(value) or not 1 <= value <= 1000:
            fail("a fontWeight is a number from 1 to 1000 or a named weight")
    elif type_name == "cubicBezier":
        if not isinstance(value, list) or len(value) != 4 or not all(is_number(v) for v in value):
            fail("a cubicBezier is four numbers")
        if not (0 <= value[0] <= 1 and 0 <= value[2] <= 1):
            fail("the x coordinates of a cubicBezier are from 0 to 1")
    elif type_name == "typography":
        expected = {"fontFamily": "fontFamily", "fontSize": "dimension", "fontWeight": "fontWeight",
                    "letterSpacing": "dimension", "lineHeight": "number"}
        if not isinstance(value, dict) or set(value) != set(expected):
            fail(f"a typography value has exactly: {', '.join(expected)}")
        for name, inner_type in expected.items():
            part(name, inner_type, value[name])
    else:
        fail(f"type {type_name!r} is not one Brise uses")


def flatten(tree, prefix="", inherited=None):
    """Turn a token tree into {dotted.path: Token}, applying inherited $type."""
    tokens = {}
    group_type = tree.get("$type", inherited)
    for name, node in tree.items():
        if name.startswith("$"):
            if name not in GROUP_PROPERTIES:
                raise TokenError(f"{prefix or '(root)'}: unknown property {name}")
            continue
        if any(ch in name for ch in ".{}"):
            raise TokenError(f"{prefix}{name}: a name may not contain '.', '{{' or '}}'")
        path = f"{prefix}{name}"
        if not isinstance(node, dict):
            raise TokenError(f"{path}: expected a token or a group")
        if "$value" in node:
            children = [k for k in node if not k.startswith("$")]
            if children:
                raise TokenError(f"{path}: a token cannot also contain {children[0]}")
            value = node["$value"]
            type_name = node.get("$type", group_type)
            if alias_target(value) is None:
                if type_name is None:
                    raise TokenError(f"{path}: no $type on the token or any parent group")
                validate_value(path, type_name, value)
            else:
                type_name = node.get("$type")
            tokens[path] = Token(type_name, value)
        else:
            tokens.update(flatten(node, f"{path}.", group_type))
    return tokens


def load(resolver_path):
    """Read a resolver document and every token file it refers to."""
    resolver_path = Path(resolver_path)
    raw = json.loads(resolver_path.read_text(encoding="utf-8"))
    if raw.get("version") not in RESOLVER_VERSIONS:
        raise TokenError(f"resolver version must be one of {sorted(RESOLVER_VERSIONS)}")

    def sources(items, where):
        merged = {}
        for item in items:
            if set(item) == {"$ref"} and not item["$ref"].startswith("#"):
                file = resolver_path.parent / item["$ref"]
                try:
                    tree = json.loads(file.read_text(encoding="utf-8"))
                except OSError as error:
                    raise TokenError(f"{where}: cannot read {item['$ref']}") from error
            elif "$ref" in item:
                raise TokenError(f"{where}: only file references are supported as sources")
            else:
                tree = item
            merged.update(flatten(tree))
        return merged

    doc = Document(order=[])
    for name, definition in raw.get("sets", {}).items():
        doc.sets[name] = sources(definition.get("sources", []), f"set {name}")
    for name, definition in raw.get("modifiers", {}).items():
        contexts = definition.get("contexts", {})
        if not contexts:
            raise TokenError(f"modifier {name}: has no contexts")
        default = definition.get("default")
        if default is not None and default not in contexts:
            raise TokenError(f"modifier {name}: default {default!r} is not one of its contexts")
        doc.modifiers[name] = Modifier(
            {context: sources(items, f"modifier {name}/{context}") for context, items in contexts.items()},
            default)
    for entry in raw.get("resolutionOrder", []):
        match = re.fullmatch(r"#/(sets|modifiers)/(.+)", entry.get("$ref", ""))
        if not match:
            raise TokenError(f"resolutionOrder: cannot follow {entry!r}")
        kind, name = ("set" if match.group(1) == "sets" else "modifier"), match.group(2)
        known = doc.sets if kind == "set" else doc.modifiers
        if name not in known:
            raise TokenError(f"resolutionOrder: no {kind} named {name!r}")
        doc.order.append((kind, name))
    if not doc.order:
        raise TokenError("resolutionOrder is required and cannot be empty")
    return doc


# ---------------------------------------------------------------- resolving


def choose(doc, inputs):
    """Validate inputs and return the context chosen for every modifier."""
    for name, context in inputs.items():
        if name not in doc.modifiers:
            raise TokenError(f"input {name!r} is not a modifier")
        if context not in doc.modifiers[name].contexts:
            raise TokenError(f"input {name}={context!r} is not one of its contexts")
    chosen = {}
    for name, modifier in doc.modifiers.items():
        context = inputs.get(name, modifier.default)
        if context is None:
            raise TokenError(f"modifier {name!r} has no default and needs an input")
        chosen[name] = context
    return chosen


def merged(doc, inputs):
    """Flatten the resolution order into one {path: Token}. Aliases stay unresolved."""
    chosen = choose(doc, inputs)
    tokens = {}
    for kind, name in doc.order:
        tokens.update(doc.sets[name] if kind == "set" else doc.modifiers[name].contexts[chosen[name]])
    return tokens


def resolve(doc, inputs):
    """Return {path: value} with every alias followed, for one choice of contexts."""
    tokens = merged(doc, inputs)

    def follow(value, trail):
        target = alias_target(value)
        if target is not None:
            if target in trail:
                raise TokenError(f"circular alias: {' -> '.join(trail + [target])}")
            if target not in tokens:
                raise TokenError(f"{trail[-1]}: alias to {target!r}, which is not a token")
            return follow(tokens[target].value, trail + [target])
        if isinstance(value, dict):
            return {key: follow(inner, trail) for key, inner in value.items()}
        return value

    return {path: follow(token.value, [path]) for path, token in tokens.items()}


# ---------------------------------------------------------------- color


def to_hex(color):
    return "#" + "".join(f"{round(c * 255):02x}" for c in color["components"])


def luminance(color):
    def channel(c):
        return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
    r, g, b = (channel(c) for c in color["components"])
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def contrast(first, second):
    """WCAG contrast ratio between two resolved color values."""
    high, low = sorted((luminance(first), luminance(second)), reverse=True)
    return (high + 0.05) / (low + 0.05)


# ---------------------------------------------------------------- CSS


def css_name(path):
    kebab = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "-", path.replace(".", "-")).lower()
    return f"--{kebab}"


def css_number(value):
    return f"{value:g}"


def css_value(type_name, value):
    target = alias_target(value)
    if target is not None:
        return f"var({css_name(target)})"
    if type_name == "color":
        alpha = value.get("alpha", 1)
        if alpha == 1:
            return to_hex(value)
        r, g, b = (round(c * 255) for c in value["components"])
        return f"rgb({r} {g} {b} / {css_number(alpha)})"
    if type_name in ("dimension", "duration"):
        return f"{css_number(value['value'])}{value['unit']}"
    if type_name == "fontFamily":
        names = value if isinstance(value, list) else [value]
        generic = {"serif", "sans-serif", "monospace", "system-ui", "cursive", "fantasy"}
        return ", ".join(name if name in generic else f'"{name}"' for name in names)
    if type_name == "fontWeight":
        return str(FONT_WEIGHT_NAMES.get(value, value))
    if type_name == "cubicBezier":
        return f"cubic-bezier({', '.join(css_number(v) for v in value)})"
    return css_number(value)


def css_declarations(tokens, types):
    lines = []
    for path, token in tokens.items():
        type_name = token.type or types.get(path)
        if type_name == "typography" and isinstance(token.value, dict):
            parts = {"fontFamily": "fontFamily", "fontSize": "dimension", "fontWeight": "fontWeight",
                     "letterSpacing": "dimension", "lineHeight": "number"}
            for part, part_type in parts.items():
                lines.append(f"  {css_name(f'{path}.{part}')}: {css_value(part_type, token.value[part])};")
        else:
            lines.append(f"  {css_name(path)}: {css_value(type_name, token.value)};")
    return lines


def to_css(doc):
    """Custom properties: defaults on :root, every other context under a data attribute.

    An alias is written as var(), so it follows whatever the cascade resolves its
    target to. That is the resolver's own rule: aliases are resolved after merging.
    """
    types = {}
    for inputs in [{}] + [{name: context} for name, modifier in doc.modifiers.items() for context in modifier.contexts]:
        resolve(doc, inputs)                                    # every context must resolve
    for kind, name in doc.order:
        groups = [doc.sets[name]] if kind == "set" else doc.modifiers[name].contexts.values()
        for tokens in groups:
            for path, token in tokens.items():
                if token.type:
                    types[path] = token.type
    default = choose(doc, {})
    out = ["/* Generated by tools/tokens/brise_tokens.py from brise/tokens/. Do not edit. */", "", ":root {"]
    for kind, name in doc.order:
        tokens = doc.sets[name] if kind == "set" else doc.modifiers[name].contexts[default[name]]
        out.append(f"  /* {kind} {name}" + (f": {default[name]}" if kind == "modifier" else "") + " */")
        out += css_declarations(tokens, types)
    out.append("}")
    for kind, name in doc.order:
        if kind != "modifier":
            continue
        for context, tokens in doc.modifiers[name].contexts.items():
            if context == default[name]:
                continue
            out += ["", f':root[data-{name}="{context}"] {{'] + css_declarations(tokens, types) + ["}"]
    return "\n".join(out) + "\n"


# ---------------------------------------------------------------- Kotlin

KOTLIN_TYPES = {"color": "Color", "dimension": "Dp", "duration": "Int", "number": "Float",
                "fontFamily": "FontFamily", "fontWeight": "FontWeight", "cubicBezier": "CubicBezierEasing",
                "typography": "TextStyle"}
# The preferences by their names in CONTEXT.md, where the modifier's own name is shorter.
KOTLIN_PREFERENCES = {"corner": "CornerStyle", "density": "GridDensity", "motion": "MotionLevel"}
# Preferences that are not closed sets: the source holds the factory value, the caller may give another.
RUNTIME_TOKENS = {"tile.opacity"}


def kotlin_name(path):
    first, *rest = path.split(".")
    return first + "".join(part[0].upper() + part[1:] for part in rest)


def capitalized(name):
    return name[0].upper() + name[1:]


def kotlin_float(value):
    return f"{css_number(value)}f"


def kotlin_value(type_name, value):
    target = alias_target(value)
    if target is not None:
        return kotlin_name(target)
    if type_name == "color":
        return f"Color(0x{round(value.get('alpha', 1) * 255):02X}{to_hex(value)[1:].upper()})"
    if type_name == "dimension":
        if value["unit"] != "px":
            raise TokenError(f"a length in {value['unit']} has no Compose equivalent")
        return f"{kotlin_float(value['value'])}.dp"
    if type_name == "duration":
        return str(round(value["value"] * (1000 if value["unit"] == "s" else 1)))
    if type_name == "number":
        return kotlin_float(value)
    if type_name == "fontWeight":
        return f"FontWeight({FONT_WEIGHT_NAMES.get(value, value)})"
    if type_name == "cubicBezier":
        return f"CubicBezierEasing({', '.join(kotlin_float(v) for v in value)})"
    if type_name == "typography":
        def text_size(part):
            if alias_target(value[part]) is not None:
                raise TokenError(f"{part} of a typography value cannot be an alias in Kotlin")
            return kotlin_value("dimension", value[part]).removesuffix(".dp") + ".sp"
        if alias_target(value["fontFamily"]) is None:
            raise TokenError("the fontFamily of a typography value must be an alias to a fontFamily token")
        return (f"TextStyle(fontFamily = {kotlin_value('fontFamily', value['fontFamily'])}, "
                f"fontSize = {text_size('fontSize')}, "
                f"fontWeight = {kotlin_value('fontWeight', value['fontWeight'])}, "
                f"letterSpacing = {text_size('letterSpacing')}, "
                f"lineHeight = {kotlin_value('number', value['lineHeight'])}.em)")
    raise TokenError(f"type {type_name!r} has no Kotlin form")


def aliases_in(value):
    if isinstance(value, dict):
        return {target for inner in value.values() for target in aliases_in(inner)}
    target = alias_target(value)
    return {target} if target else set()


def to_kotlin(doc):
    """One immutable class: preferences go in, every token comes out as a property.

    An alias is written as a reference to the other property, so it follows the
    preferences as var() does in CSS. Kotlin initializes properties in order, so a
    property is written after the ones it refers to.
    """
    for inputs in [{}] + [{name: context} for name, modifier in doc.modifiers.items() for context in modifier.contexts]:
        resolve(doc, inputs)                                    # every context must resolve
    default = choose(doc, {})
    base, by_preference = {}, {}                                # path: Token; path: (modifier, {context: Token})
    for kind, name in doc.order:
        if kind == "set":
            base.update(doc.sets[name])
            continue
        contexts = doc.modifiers[name].contexts
        for path in dict.fromkeys(path for tokens in contexts.values() for path in tokens):
            if path in by_preference:
                raise TokenError(f"{path}: set by both {by_preference[path][0]} and {name}")
            values = {context: tokens.get(path, base.get(path)) for context, tokens in contexts.items()}
            missing = [context for context, token in values.items() if token is None]
            if missing:
                raise TokenError(f"{path}: {name}/{missing[0]} does not set it and the base has no value")
            by_preference[path] = (name, values)

    options = {path: [token] for path, token in base.items()}
    options.update({path: list(values.values()) for path, (_, values) in by_preference.items()})

    def type_of(path):
        for token in options[path]:
            if token.type:
                return token.type
        return type_of(alias_target(options[path][0].value))

    names = {name: f"preference {name}" for name in doc.modifiers}
    for path in options:
        other = names.setdefault(kotlin_name(path), path)
        if other != path:
            raise TokenError(f"{path} and {other} have the same Kotlin name")

    given = [path for path in options if type_of(path) == "fontFamily" or path in RUNTIME_TOKENS]
    ordered = []

    def place(path):
        if path in ordered:
            return
        for token in options[path]:
            for target in sorted(aliases_in(token.value)):
                place(target)
        ordered.append(path)

    for path in options:
        place(path)

    def preference(name):
        return KOTLIN_PREFERENCES.get(name, capitalized(name))

    out = ["// Generated by tools/tokens/brise_tokens.py from brise/tokens/. Do not edit.", "",
           "package org.cobogos.brise", "",
           "import androidx.compose.animation.core.CubicBezierEasing",
           "import androidx.compose.runtime.Immutable",
           "import androidx.compose.ui.graphics.Color",
           "import androidx.compose.ui.text.TextStyle",
           "import androidx.compose.ui.text.font.FontFamily",
           "import androidx.compose.ui.text.font.FontWeight",
           "import androidx.compose.ui.unit.Dp",
           "import androidx.compose.ui.unit.dp",
           "import androidx.compose.ui.unit.em",
           "import androidx.compose.ui.unit.sp", ""]
    for name, modifier in doc.modifiers.items():
        out.append(f"enum class {preference(name)} {{ {', '.join(capitalized(c) for c in modifier.contexts)} }}")
    out += ["", "/** Every Brise Token, resolved for one choice of the user's preferences. Durations are in milliseconds. */",
            "@Immutable", "class BriseTokens("]
    for path in given:
        type_name, token = type_of(path), options[path][0]
        if type_name == "fontFamily":
            names_in_source = token.value if isinstance(token.value, list) else [token.value]
            out += [f"    /** {', '.join(names_in_source)}. */", f"    val {kotlin_name(path)}: FontFamily,"]
        else:
            out.append(f"    val {kotlin_name(path)}: {KOTLIN_TYPES[type_name]} = {kotlin_value(type_name, token.value)},")
    for name in doc.modifiers:
        out.append(f"    val {name}: {preference(name)} = {preference(name)}.{capitalized(default[name])},")
    out.append(") {")
    for path in ordered:
        if path in given:
            continue
        type_name = type_of(path)
        head = f"    val {kotlin_name(path)}: {KOTLIN_TYPES[type_name]} = "
        if path not in by_preference:
            out.append(head + kotlin_value(type_name, options[path][0].value))
            continue
        name, values = by_preference[path]
        out.append(f"{head}when ({name}) {{")
        out += [f"        {preference(name)}.{capitalized(context)} -> {kotlin_value(type_name, token.value)}"
                for context, token in values.items()]
        out.append("    }")
    out.append("}")
    return "\n".join(out) + "\n"


# ---------------------------------------------------------------- command line


def main(argv=None):
    parser = argparse.ArgumentParser(description="Brise Token generator")
    parser.add_argument("command", choices=["check", "build"])
    parser.add_argument("--resolver", type=Path, default=DEFAULT_RESOLVER)
    parser.add_argument("--css", type=Path, default=DEFAULT_CSS)
    parser.add_argument("--kotlin", type=Path, default=DEFAULT_KOTLIN)
    args = parser.parse_args(argv)
    try:
        doc = load(args.resolver)
        outputs = {args.css: to_css(doc), args.kotlin: to_kotlin(doc)}
    except TokenError as error:
        print(f"error: {error}", file=sys.stderr)
        return 1
    if args.command == "build":
        for path, content in outputs.items():
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")
            print(f"wrote {path.relative_to(REPO) if path.is_relative_to(REPO) else path}")
    else:
        contexts = sum(len(m.contexts) for m in doc.modifiers.values())
        print(f"ok: {len(merged(doc, {}))} tokens, {len(doc.modifiers)} modifiers, {contexts} contexts")
    return 0


if __name__ == "__main__":
    sys.exit(main())
