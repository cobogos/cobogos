# Brand tools

The scripts that produced the files in [`brand/`](../../brand/README.md). They are kept so the mark, the wordmark, and the animations can be regenerated when the mark is refined.

## What they need

- Python 3 with `fontTools`.
- Inkscape and ImageMagick, to render the PNG and ICO files.
- Source Sans 3 in TTF, Light and Semibold, from <https://github.com/adobe-fonts/source-sans> (SIL Open Font License), in a folder of their own.

## How they were run

```
python3 tools/brand/make_brand.py   <folder with the TTF fonts> <output folder>
python3 tools/brand/make_motion.py  <output folder>
python3 tools/brand/make_stacked.py <output folder>
```

Run them in that order: the second and third read files the first one writes.

| Script | Writes |
|---|---|
| `make_brand.py` | The wordmark converted to outlines, the lockups, the avatars, the favicon, and the covers, as SVG |
| `make_motion.py` | `loading.svg` and `intro.svg` |
| `make_stacked.py` | The stacked lockups, `boot.svg`, and `cover-readme.svg` |

## The boot animation of Android

```
python3 tools/brand/boot_animation.py
python3 -m unittest discover tools/brand
```

It renders `boot.svg` as frames, at the length the Brise Tokens give, and writes `brand/bootanimation.zip`. It needs Google Chrome or Chromium, and Pillow. The sequence plays once and the finished mark stays until the system is ready.

## Raster files

The PNG and ICO files were rendered from the SVG files with Inkscape (`inkscape file.svg --export-type=png --export-filename=file.png -w <width>`) and ImageMagick (`magick favicon-16.png favicon-32.png favicon.ico`).

`mark.svg` was written by hand; it is the source the others copy the path from.

These scripts were written to be run once and are not tested. Read them before relying on them.
