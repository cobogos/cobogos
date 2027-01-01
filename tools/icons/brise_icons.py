#!/usr/bin/env python3
"""Brise icon generator.

Reads brise/icons/icons.json and the SVG files it names, checks them against the
drawing rules (docs/brise/icons.md), and writes the icons for the prototype, for the Brise library, and as
Android drawables for the apps of the system that are not written with that library.

    python3 tools/icons/brise_icons.py
"""

import json
import re
import sys
from pathlib import Path
from xml.etree import ElementTree

REPO = Path(__file__).resolve().parents[2]
SOURCE = REPO / "brise" / "icons"
OUTPUT = REPO / "prototype" / "generated" / "icons.js"
KOTLIN = REPO / "brise" / "library" / "src" / "main" / "kotlin" / "org" / "cobogos" / "brise" / "BriseIcons.kt"
XML = REPO / "brise" / "xml" / "res" / "drawable"
STROKE = 1.8
SVG = "{http://www.w3.org/2000/svg}"
RULES = {"viewBox": "0 0 24 24", "fill": "none", "stroke": "currentColor", "stroke-linecap": "round",
         "stroke-linejoin": "round"}
SHAPES = {"path", "circle", "ellipse", "line", "polyline", "polygon", "rect"}
GEOMETRY = {"d", "cx", "cy", "r", "rx", "ry", "x", "y", "x1", "y1", "x2", "y2", "width", "height", "points"}


# The icons of the status bar are solid, in a box of their own size (docs/brise/icons.md).
STATUS_RULES = {"viewBox": "0 0 16 16", "fill": "currentColor"}
STATUS_ATTRIBUTES = {"d", "fill-rule", "opacity"}
OFF = "0.3"


class IconError(Exception):
    """An icon breaks the drawing rules."""


def elements(text, name):
    """Return the shapes inside an SVG, once it is known to follow the drawing rules."""
    root = ElementTree.fromstring(text)
    for attribute, value in RULES.items():
        if root.get(attribute) != value:
            raise IconError(f"{name}: {attribute} must be {value!r}, not {root.get(attribute)!r}")
    if not len(root):
        raise IconError(f"{name}: draws nothing")
    out = []
    for element in root:
        tag = element.tag.removeprefix(SVG)
        extra = set(element.attrib) - GEOMETRY
        if tag not in SHAPES or len(element) or extra:
            raise IconError(f"{name}: <{tag}> may only be a plain shape, with no color or weight of its own")
        out.append((tag, dict(element.attrib)))
    return out


def shapes(text, name):
    """Return the shapes inside an SVG, as SVG."""
    return "".join(f"<{tag} " + " ".join(f'{key}="{value}"' for key, value in attributes.items()) + "/>"
                   for tag, attributes in elements(text, name))


def path_data(tag, attributes):
    """Return a shape as SVG path data, the one form Android draws."""
    def number(key, default=0.0):
        return float(attributes.get(key, default))

    def pair(x, y):
        return f"{x:g},{y:g}"

    if tag == "path":
        return attributes["d"]
    if tag in ("circle", "ellipse"):
        cx, cy = number("cx"), number("cy")
        rx, ry = (number("r"),) * 2 if tag == "circle" else (number("rx"), number("ry"))
        return f"M{pair(cx - rx, cy)}A{rx:g},{ry:g} 0 1 0 {pair(cx + rx, cy)}A{rx:g},{ry:g} 0 1 0 {pair(cx - rx, cy)}Z"
    if tag == "line":
        return f"M{pair(number('x1'), number('y1'))}L{pair(number('x2'), number('y2'))}"
    if tag in ("polyline", "polygon"):
        values = attributes["points"].replace(",", " ").split()
        points = [f"{x},{y}" for x, y in zip(values[::2], values[1::2], strict=True)]
        return "M" + "L".join(points) + ("Z" if tag == "polygon" else "")
    x, y, width, height = (number(key) for key in ("x", "y", "width", "height"))
    rx = number("rx", attributes.get("ry", 0))
    ry = number("ry", attributes.get("rx", 0))
    rx, ry = min(rx, width / 2), min(ry, height / 2)
    if not rx or not ry:
        return f"M{pair(x, y)}h{width:g}v{height:g}h{-width:g}Z"
    turn = f"a{rx:g},{ry:g} 0 0 1 "
    return (f"M{pair(x + rx, y)}h{width - 2 * rx:g}{turn}{pair(rx, ry)}v{height - 2 * ry:g}{turn}{pair(-rx, ry)}"
            f"h{2 * rx - width:g}{turn}{pair(-rx, -ry)}v{2 * ry - height:g}{turn}{pair(rx, -ry)}Z")


NUMBER = r"[-+]?(?:\d+\.?\d*|\.\d+)"


def standalone(data):
    """Return path data that means the same after another path: it starts with an absolute move.

    Pairs that follow a relative move are relative lines, so they get their own command."""
    match = re.match(rf"m\s*({NUMBER})[\s,]*({NUMBER})[\s,]*", data)
    if not match:
        return data
    rest = data[match.end():]
    return f"M{match[1]} {match[2]}" + ("l" if re.match(r"[-+.\d]", rest) else "") + rest


def solids(text, name):
    """Return the paths of a status bar icon as (path data, is off, has holes)."""
    root = ElementTree.fromstring(text)
    if dict(root.attrib) != STATUS_RULES or not len(root):
        raise IconError(f"{name}: a status bar icon has only {STATUS_RULES} and draws something")
    out = []
    for element in root:
        if element.tag != f"{SVG}path" or set(element.attrib) - STATUS_ATTRIBUTES:
            raise IconError(f"{name}: a status bar icon is made of paths, with no color or stroke")
        if element.get("opacity", OFF) != OFF or element.get("fill-rule", "evenodd") != "evenodd":
            raise IconError(f"{name}: a part is solid, or off at {OFF}")
        out.append((element.get("d"), "opacity" in element.attrib, "fill-rule" in element.attrib))
    return out


def status_icons(source=SOURCE):
    return {file.stem: solids(file.read_text(encoding="utf-8"), file.stem) for file in sorted((source / "status").glob("*.svg"))}


def to_kotlin(source=SOURCE):
    names = json.loads((source / "icons.json").read_text(encoding="utf-8"))
    lines = []
    for name, file in names.items():
        drawn = elements((source / file).read_text(encoding="utf-8"), name)
        data = "".join(standalone(path_data(*shape).strip()) for shape in drawn)
        lines.append(f'    val {name[0].upper() + name[1:]} = BriseIcon("{name}", "{data}")')
    return "\n".join(["// Generated by tools/icons/brise_icons.py from brise/icons/. Do not edit.",
                      "// Base set: Lucide, ISC License, Copyright (c) 2026 Lucide Icons and Contributors; some icons",
                      "// from Feather, MIT License, Copyright (c) 2013-present Cole Bemis. See brise/icons/base/LICENSE.md.",
                      "", "package org.cobogos.brise", "",
                      "import androidx.compose.runtime.Immutable", "import androidx.compose.ui.graphics.Path", "import androidx.compose.ui.graphics.vector.PathParser", "",
                      "/** An icon as path data in a 24 by 24 box, drawn as a stroke by [Icon]. */", "@Immutable",
                      "class BriseIcon(val name: String, val pathData: String) {",
                      "    /** Read once for the whole app: the same icon is on many lines of a list. */",
                      "    internal val path: Path by lazy(LazyThreadSafetyMode.PUBLICATION) { PathParser().parsePathString(pathData).toPath() }",
                      "}", "", "object BriseIcons {", *lines, "",
                      "    /** Every icon, by the name it has in brise/icons/icons.json. */",
                      "    val all: List<BriseIcon> = listOf(" + ", ".join(n[0].upper() + n[1:] for n in names) + ")",
                      "}", ""])


def to_xml(source=SOURCE):
    """Return {file name: vector drawable}. Drawn in white, for whoever shows it to tint."""
    out = {}
    for name, file in json.loads((source / "icons.json").read_text(encoding="utf-8")).items():
        drawn = elements((source / file).read_text(encoding="utf-8"), name)
        data = "".join(standalone(path_data(*shape).strip()) for shape in drawn)
        out[f"brise_icon_{name}.xml"] = f"""<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by tools/icons/brise_icons.py from brise/icons/. Do not edit.
     Base set: Lucide, ISC and MIT licenses. See brise/icons/base/LICENSE.md. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:pathData="{data}"
        android:strokeColor="#FFFFFFFF"
        android:strokeWidth="{STROKE}"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />
</vector>
"""
    for name, parts in status_icons(source).items():
        paths = "".join('    <path\n        android:fillColor="#FFFFFFFF"\n'
                        + (f'        android:fillAlpha="{OFF}"\n' if off else "")
                        + ('        android:fillType="evenOdd"\n' if holes else "")
                        + f'        android:pathData="{data}" />\n' for data, off, holes in parts)
        out[f"brise_status_{name}.xml"] = f"""<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by tools/icons/brise_icons.py from brise/icons/status/. Do not edit. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="16dp"
    android:height="16dp"
    android:viewportWidth="16"
    android:viewportHeight="16">
{paths}</vector>
"""
    return out


def to_js(source=SOURCE):
    names = json.loads((source / "icons.json").read_text(encoding="utf-8"))
    lines = [f"  {json.dumps(name)}: {json.dumps(shapes((source / file).read_text(encoding='utf-8'), name))},"
             for name, file in names.items()]
    status = [f"  {name}: " + json.dumps("".join(
        "<path " + ('fill-rule="evenodd" ' if holes else "") + (f'opacity="{OFF}" ' if off else "") + f'd="{data}"/>'
        for data, off, holes in parts)) + "," for name, parts in status_icons(source).items()]
    return "\n".join(["// Generated by tools/icons/brise_icons.py from brise/icons/. Do not edit.",
                      "// Base set: Lucide, ISC License, Copyright (c) 2026 Lucide Icons and Contributors; some icons",
                      "// from Feather, MIT License, Copyright (c) 2013-present Cole Bemis. See brise/icons/base/LICENSE.md.",
                      "window.briseIcons = {", *lines, "};", "",
                      "// The status bar, drawn for Brise: brise/icons/status/.", "window.briseStatusIcons = {", *status, "};", ""])


def main():
    try:
        drawables = {XML / name: text for name, text in to_xml().items()}
        written = {OUTPUT: to_js(), KOTLIN: to_kotlin()} | drawables
    except IconError as error:
        print(f"error: {error}", file=sys.stderr)
        return 1
    XML.mkdir(parents=True, exist_ok=True)
    for file in set(XML.glob("brise_*.xml")) - set(drawables):
        file.unlink()
    for file, text in written.items():
        file.write_text(text, encoding="utf-8")
    print(f"wrote {OUTPUT.relative_to(REPO)}, {KOTLIN.relative_to(REPO)}, and {len(drawables)} drawables in {XML.relative_to(REPO)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
