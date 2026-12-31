#!/usr/bin/env python3
"""Render brand/boot.svg as the boot animation of Android.

    python3 tools/brand/boot_animation.py

Needs Google Chrome or Chromium, and Pillow. Every frame is one cell of a single page, with the
animation of the SVG paused at the time of that frame. Writes brand/bootanimation.zip.
"""

import io
import json
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

from PIL import Image

REPO = Path(__file__).resolve().parent.parent.parent
SOURCE = REPO / "brand/boot.svg"
OUTPUT = REPO / "brand/bootanimation.zip"
FPS = 60
WIDTH, HEIGHT, COLUMNS = 480, 496, 14
MARGIN = 12  # The parts grow a little past their size before they settle.
BACKGROUND = "#000000"


def length():
    """How long the sequence lasts, in milliseconds: until the name is in place."""
    tokens = json.loads((REPO / "brise/tokens/base.tokens.json").read_text(encoding="utf-8"))
    return tokens["motion"]["duration"]["bootName"]["$value"]["value"]


def frame_times(duration):
    """The time of each frame. The last is the finished mark, which then stays."""
    count = round(duration * FPS / 1000)
    return [duration * index / count for index in range(count + 1)]


def page(svg, times):
    cells = "".join(f'<div style="--t:{time:.3f}ms">{svg}</div>' for time in times)
    return f"""<!doctype html><style>
body {{ margin: 0; background: {BACKGROUND}; display: grid; grid-template-columns: repeat({COLUMNS}, {WIDTH}px); grid-auto-rows: {HEIGHT}px; }}
div {{ overflow: hidden; }} svg {{ width: {WIDTH - 2 * MARGIN}px; height: {HEIGHT - 2 * MARGIN}px; margin: {MARGIN}px; display: block; overflow: visible; }}
.m, .word {{ animation-delay: calc(var(--t) * -1) !important; animation-play-state: paused !important; }}
</style>{cells}"""


def screenshot(html, width, height):
    browser = next((found for name in ("google-chrome", "chromium", "chromium-browser") if (found := shutil.which(name))), None)
    if browser is None:
        sys.exit("needs Google Chrome or Chromium")
    with tempfile.TemporaryDirectory() as folder:
        source, target = Path(folder, "frames.html"), Path(folder, "frames.png")
        source.write_text(html, encoding="utf-8")
        subprocess.run([browser, "--headless", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1", f"--user-data-dir={folder}/profile",
                        f"--window-size={width},{height}", f"--screenshot={target}", source.as_uri()], check=True, capture_output=True, timeout=120)
        return Image.open(target).convert("RGB").copy()


def pack(frames):
    """Android reads the frames straight from the archive, so nothing in it is compressed."""
    description = f"{WIDTH} {HEIGHT} {FPS}\nc 1 0 part0 {BACKGROUND}\np 0 0 part1 {BACKGROUND}\n"
    files = [("desc.txt", description.encode())]
    for index, frame in enumerate(frames):
        data = io.BytesIO()
        frame.quantize(64, dither=Image.Dither.NONE).save(data, "PNG", optimize=True)
        files.append((f"part{0 if index < len(frames) - 1 else 1}/{index:03d}.png", data.getvalue()))
    archive = io.BytesIO()
    with zipfile.ZipFile(archive, "w", zipfile.ZIP_STORED) as out:
        for name, content in files:
            out.writestr(zipfile.ZipInfo(name, (2009, 1, 1, 0, 0, 0)), content)
    return archive.getvalue()


def main():
    svg = re.sub(r"<\?xml.*?\?>", "", SOURCE.read_text(encoding="utf-8"))
    times = frame_times(length())
    rows = -(-len(times) // COLUMNS)
    sheet = screenshot(page(svg, times), WIDTH * COLUMNS, HEIGHT * rows)
    frames = [sheet.crop((x, y, x + WIDTH, y + HEIGHT)) for index in range(len(times))
              for x, y in [(index % COLUMNS * WIDTH, index // COLUMNS * HEIGHT)]]
    OUTPUT.write_bytes(pack(frames))
    print(f"wrote {OUTPUT.relative_to(REPO)}: {len(frames)} frames, {OUTPUT.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
