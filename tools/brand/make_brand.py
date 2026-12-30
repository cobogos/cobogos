import sys, os
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen

fonts_dir, out = sys.argv[1], sys.argv[2]
os.makedirs(out, exist_ok=True)
COBOGO, OFF, BLACK, INK = '#B4491F', '#EAE6DF', '#000000', '#0B0B0D'
MARK = 'M0 0h96v44H0zM0 52h44v44H0zM52 52h44a44 44 0 0 1-44 44z'

def run(font, text, x0, scale):
    gs, cmap, hmtx = font.getGlyphSet(), font.getBestCmap(), font['hmtx']
    d, x = [], x0
    for ch in text:
        g = cmap[ord(ch)]
        pen = SVGPathPen(gs)
        gs[g].draw(TransformPen(pen, (scale, 0, 0, -scale, x, 0)))
        d.append(pen.getCommands())
        x += hmtx[g][0] * scale
    return ''.join(d), x

light = TTFont(os.path.join(fonts_dir, 'SourceSans3-Light.ttf'))
semi = TTFont(os.path.join(fonts_dir, 'SourceSans3-Semibold.ttf'))
upm = light['head'].unitsPerEm
cap = light['OS/2'].sCapHeight
desc = -light['OS/2'].sTypoDescender
H = 96.0                      # cap height in drawing units = height of the mark
s = H / cap
d1, x = run(light, 'cobog', 0, s)
d2, wend = run(semi, 'OS', x, s)
word = d1 + d2                # baseline at y=0, caps reach y=-96
below = desc * s              # room for the descender of "g"
above = max(0.0, (light['OS/2'].sTypoAscender - cap) * s)   # room for the ascender of "b"
GAP = 44.0                    # one module

def svg(w, h, body, vb=None):
    vb = vb or f'0 0 {w:.2f} {h:.2f}'
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}" role="img" aria-label="CobogOS">\n{body}\n</svg>\n'

def write(name, content):
    open(os.path.join(out, name), 'w').write(content)

# wordmark alone
ww, wh = wend, above + H + below
write('wordmark.svg', svg(ww, wh, f'  <path fill="currentColor" transform="translate(0 {above + H})" d="{word}"/>'))

# lockup: mark at the left, cap-height tall, one module away from the wordmark
lw = 96 + GAP + wend
def lockup(mark_fill, text_fill, bg=None, pad=0):
    W, Hh = lw + 2 * pad, wh + 2 * pad
    parts = []
    if bg: parts.append(f'  <rect width="{W:.2f}" height="{Hh:.2f}" fill="{bg}"/>')
    parts.append(f'  <path fill="{mark_fill}" transform="translate({pad} {pad + above:.2f})" d="{MARK}"/>')
    parts.append(f'  <path fill="{text_fill}" transform="translate({pad + 96 + GAP} {pad + above + H:.2f})" d="{word}"/>')
    return svg(W, Hh, '\n'.join(parts))
write('lockup.svg', lockup('currentColor', 'currentColor'))
write('lockup-on-dark.svg', lockup(COBOGO, OFF))
write('lockup-on-light.svg', lockup(COBOGO, INK))

# square: mark with one module of clear space on every side
def square(fg, bg):
    side = 96 + 2 * GAP
    return svg(side, side, f'  <rect width="{side}" height="{side}" fill="{bg}"/>\n  <path fill="{fg}" transform="translate({GAP} {GAP})" d="{MARK}"/>')
write('avatar.svg', square(COBOGO, BLACK))
write('avatar-light.svg', square(COBOGO, OFF))
write('avatar-mono.svg', square(OFF, BLACK))

# covers: lockup centred on black
def cover(W, Hc, frac):
    k = W * frac / lw
    tx, ty = (W - lw * k) / 2, (Hc - H * k) / 2      # centre on the mark and cap height
    body = (f'  <rect width="{W}" height="{Hc}" fill="{BLACK}"/>\n'
            f'  <g transform="translate({tx:.2f} {ty:.2f}) scale({k:.4f})">\n'
            f'    <path fill="{COBOGO}" d="{MARK}"/>\n'
            f'    <path fill="{OFF}" transform="translate({96 + GAP} {H})" d="{word}"/>\n  </g>')
    return svg(W, Hc, body)
write('cover-github.svg', cover(1280, 640, 0.5))
write('cover-site.svg', cover(1200, 630, 0.5))
print(f'upm={upm} cap={cap} lockup={lw:.1f}x{wh:.1f} wordmark={ww:.1f}')

# favicon: tighter margin so the 8-unit gaps survive at 16 and 32 px
def tight(fg, bg, m=8):
    side = 96 + 2 * m
    return svg(side, side, f'  <rect width="{side}" height="{side}" fill="{bg}"/>\n  <path fill="{fg}" transform="translate({m} {m})" d="{MARK}"/>')
write('favicon.svg', tight(COBOGO, BLACK))
