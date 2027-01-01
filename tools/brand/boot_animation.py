#!/usr/bin/env python3
"""Render the start of the phone as the boot animation of Android.

    python3 tools/brand/boot_animation.py

The loading mark turns for as long as the system takes. When the system is ready the mark turns
away, and the sequence of brand/boot.svg assembles it and brings the name, as in the prototype.

Needs Google Chrome or Chromium, and Pillow. Every frame is one cell of a page, with the animation
paused at the time of that frame. Writes brand/bootanimation.zip.
"""

import io
import json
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


def durations():
    """The Brise Tokens of the boot, in milliseconds."""
    tokens = json.loads((REPO / "brise/tokens/base.tokens.json").read_text(encoding="utf-8"))["motion"]
    return {name: token["$value"]["value"] for name, token in tokens["duration"].items() if isinstance(token, dict) and "$value" in token}


# The same turn as brand/loading.svg, one module after another. In boot.svg the wide module leads.
TURN = "cubic-bezier(.4, 0, .2, 1)"
# The modules turn away one after another: each takes this share of the whole, and waits the other for the one before.
AWAY, AWAY_STEP = 0.6, 0.2
STAGES = {
    "loading": "@keyframes load { 0%, 55%, 100% { transform: none; } 27% { transform: scaleY(0); } } .m { animation: load var(--loading) " + TURN + " infinite !important; }",
    "away": "@keyframes away { to { transform: scaleY(0); } } .m { animation: away calc(var(--away) * " + str(AWAY) + ") " + TURN + " both !important; }",
}
CASCADE = ".sq { --turn: 1; } .arc { --turn: 2; } .temp, .word { opacity: 0 !important; animation: none !important; }"


def times(stage, tokens):
    """The time of each frame of a stage."""
    if stage == "loading":  # A full loop once every module has joined it. The last frame would repeat the first.
        count = round(tokens["loading"] * FPS / 1000)
        return [tokens["loading"] * (1 + index / count) for index in range(count)]
    length = tokens["bootAway"] if stage == "away" else tokens["bootName"]
    count = round(length * FPS / 1000)
    return [length * index / count for index in range(1, count + 1)]


def page(svg, stage, tokens):
    style = STAGES.get(stage, "") + (CASCADE if stage in STAGES else "")
    step = tokens["bootAway"] * AWAY_STEP if stage == "away" else tokens["loadingStep"]
    cells = "".join(f'<div style="--t:{time:.3f}ms">{svg}</div>' for time in times(stage, tokens))
    return f"""<!doctype html><style>
body {{ margin: 0; background: {BACKGROUND}; display: grid; grid-template-columns: repeat({COLUMNS}, {WIDTH}px); grid-auto-rows: {HEIGHT}px; }}
div {{ overflow: hidden; }} svg {{ width: {WIDTH - 2 * MARGIN}px; height: {HEIGHT - 2 * MARGIN}px; margin: {MARGIN}px; display: block; overflow: visible; }}
:root {{ --loading: {tokens["loading"]}ms; --away: {tokens["bootAway"]}ms; --step: {step}ms; }} {style}
.m, .word {{ animation-delay: calc(var(--turn, 0) * var(--step) - var(--t)) !important; animation-play-state: paused !important; }}
</style>{cells}"""


def render(svg, stage, tokens):
    count = len(times(stage, tokens))
    sheet = screenshot(page(svg, stage, tokens), WIDTH * COLUMNS, HEIGHT * -(-count // COLUMNS))
    corners = [(index % COLUMNS * WIDTH, index // COLUMNS * HEIGHT) for index in range(count)]
    return [sheet.crop((x, y, x + WIDTH, y + HEIGHT)) for x, y in corners]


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


def png(frame):
    data = io.BytesIO()
    frame.quantize(64, dither=Image.Dither.NONE).save(data, "PNG", optimize=True)
    return data.getvalue()


def pack(stages, rest):
    """Android reads the frames straight from the archive, so nothing in it is compressed.

    A part of type "c" plays to its end even when the system is ready: the loop closes, and the rest
    follows. The pause that a part may declare is skipped then, so the rest is a part of its own.
    """
    loading, away, complete = stages["loading"], stages["away"], stages["boot"]
    parts = [(0, loading), (1, away), (1, complete), (round(rest * FPS / 1000), complete[-1:])]
    lines = [f"{WIDTH} {HEIGHT} {FPS}", *(f"c {count} 0 part{index}" for index, (count, _) in enumerate(parts))]
    files = [("desc.txt", ("\n".join(lines) + "\n").encode())]
    for index, (count, frames) in enumerate(parts):
        box = (0, 0, WIDTH, HEIGHT)
        if count != 1:  # Android keeps the frames of these in memory, so only the drawn area goes in.
            boxes = [frame.getbbox() for frame in frames if frame.getbbox()]
            box = (min(b[0] for b in boxes), min(b[1] for b in boxes), max(b[2] for b in boxes), max(b[3] for b in boxes))
        files += [(f"part{index}/{number:03d}.png", png(frame.crop(box))) for number, frame in enumerate(frames)]
        files.append((f"part{index}/trim.txt", f"{box[2] - box[0]}x{box[3] - box[1]}+{box[0]}+{box[1]}\n".encode() * len(frames)))
    archive = io.BytesIO()
    with zipfile.ZipFile(archive, "w", zipfile.ZIP_STORED) as out:
        for name, content in files:
            out.writestr(zipfile.ZipInfo(name, (2009, 1, 1, 0, 0, 0)), content)
    return archive.getvalue()


def main():
    svg = SOURCE.read_text(encoding="utf-8")
    tokens = durations()
    stages = {stage: render(svg, stage, tokens) for stage in ("loading", "away", "boot")}
    OUTPUT.write_bytes(pack(stages, tokens["bootRest"]))
    print(f"wrote {OUTPUT.relative_to(REPO)}: {sum(map(len, stages.values()))} frames, {OUTPUT.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
