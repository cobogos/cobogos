#!/usr/bin/env python3
"""Pack Lawnicons, the community set of app symbols, into the one file Home reads.

    git clone https://github.com/LawnchairLauncher/lawnicons.git DIR   (at the commit in home/LAWNICONS.md)
    python3 tools/icons/lawnicons.py DIR

The pack is text compressed with zlib. Each line is one of:

    I <name> <shape>|<shape>...    a symbol, on a square of 192
    C <package>/<activity> <name>  the app it stands for

A shape is "F<path>" for a fill, "E<path>" for a fill by the even-odd rule, or
"S<width>,<cap>,<join>,<path>" for a stroke.
"""

import re
import sys
import xml.etree.ElementTree as ET
import zlib
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
PACK = REPO / "home/src/main/assets/lawnicons.pack"
SIDE = 192
INHERITED = ("fill", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin", "fill-rule")
COMPONENT = re.compile(r"ComponentInfo\{([\w.]+)/([\w.$]+)\}")


class Unsupported(ValueError):
    pass


def number(value):
    return f"{float(value):.3f}".rstrip("0").rstrip(".")


def outline(tag, at):
    """The path data of a shape."""
    def n(name, default="0"):
        return float(at.get(name, default))
    if tag == "path":
        return at.get("d", "")
    if tag in ("circle", "ellipse"):
        rx, ry = (n("r"), n("r")) if tag == "circle" else (n("rx"), n("ry"))
        cx, cy = n("cx"), n("cy")
        arc = f"a{number(rx)} {number(ry)} 0 1 0 "
        return f"M{number(cx - rx)} {number(cy)}{arc}{number(2 * rx)} 0{arc}{number(-2 * rx)} 0z"
    if tag == "rect":
        x, y, w, h = n("x"), n("y"), n("width"), n("height")
        rx = min(n("rx", at.get("ry", "0")), w / 2)
        ry = min(n("ry", at.get("rx", "0")), h / 2)
        if not rx or not ry:
            return f"M{number(x)} {number(y)}h{number(w)}v{number(h)}h{number(-w)}z"
        r = f"a{number(rx)} {number(ry)} 0 0 1 "
        return (f"M{number(x + rx)} {number(y)}h{number(w - 2 * rx)}{r}{number(rx)} {number(ry)}v{number(h - 2 * ry)}"
                f"{r}{number(-rx)} {number(ry)}h{number(2 * rx - w)}{r}{number(-rx)} {number(-ry)}v{number(2 * ry - h)}{r}{number(rx)} {number(-ry)}z")
    if tag == "line":
        return f"M{number(n('x1'))} {number(n('y1'))}L{number(n('x2'))} {number(n('y2'))}"
    if tag in ("polyline", "polygon"):
        return "M" + at.get("points", "").strip() + ("z" if tag == "polygon" else "")
    raise Unsupported(tag)


def shapes(svg):
    root = ET.fromstring(svg)
    box = (root.get("viewBox") or f"0 0 {root.get('width')} {root.get('height')}").split()
    if box != ["0", "0", str(SIDE), str(SIDE)]:
        raise Unsupported(f"box {box}")
    found = []

    def walk(node, style):
        style = {**style, **{name: node.get(name) for name in INHERITED if node.get(name)}}
        for name in ("transform", "style", "clip-path", "mask", "opacity", "fill-opacity", "stroke-opacity", "stroke-dasharray"):
            if node.get(name):
                raise Unsupported(name)
        for child in node:
            tag = child.tag.split("}")[-1]
            if tag == "g":
                walk(child, style)
                continue
            if tag in ("title", "desc"):
                continue
            own = {**style, **{name: child.get(name) for name in INHERITED if child.get(name)}}
            for name in ("transform", "style", "clip-path", "mask", "opacity", "fill-opacity", "stroke-opacity", "stroke-dasharray"):
                if child.get(name):
                    raise Unsupported(name)
            path = re.sub(r"\s+", " ", outline(tag, child)).strip()
            if not path or "|" in path or "\t" in path:
                raise Unsupported("an empty path")
            if own.get("fill", "#000") != "none":
                found.append(("E" if own.get("fill-rule") == "evenodd" else "F") + path)
            if own.get("stroke", "none") != "none":
                cap, join = own.get("stroke-linecap", "butt"), own.get("stroke-linejoin", "miter")
                found.append(f"S{number(own.get('stroke-width', '1'))},{cap[0]},{join[0]},{path}")

    walk(root, {})
    if not found:
        raise Unsupported("nothing drawn")
    return found


def pack(checkout):
    """Return (the text of the pack, the symbols that were left out and why)."""
    apps = {}
    for item in ET.parse(checkout / "app/assets/appfilter.xml").getroot():
        match = COMPONENT.fullmatch(item.get("component", ""))
        if item.tag == "item" and match and item.get("drawable"):
            package, activity = match.groups()
            apps[f"{package}/{package + activity if activity.startswith('.') else activity}"] = item.get("drawable")
    lines, left = [], {}
    for name in sorted(set(apps.values())):
        file = checkout / "svgs" / f"{name}.svg"
        try:
            lines.append(f"I\t{name}\t" + "|".join(shapes(file.read_text(encoding="utf-8"))))
        except (Unsupported, OSError, ET.ParseError) as error:
            left[name] = str(error)
    lines += [f"C\t{app}\t{name}" for app, name in sorted(apps.items()) if name not in left]
    return "\n".join(lines) + "\n", left


def main():
    text, left = pack(Path(sys.argv[1]).resolve())
    PACK.parent.mkdir(parents=True, exist_ok=True)
    PACK.write_bytes(zlib.compress(text.encode(), 9))
    print(f"{text.count(chr(10) + 'I') + 1} symbols, {text.count(chr(10) + 'C')} apps, {PACK.stat().st_size // 1024} KB, {len(left)} left out")
    for reason in sorted(set(left.values())):
        print(f"  {sum(1 for r in left.values() if r == reason)}: {reason}")


if __name__ == "__main__":
    main()
