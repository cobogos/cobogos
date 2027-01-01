import json, sys, os, re
out = sys.argv[1]
COBOGO, OFF, INK, BLACK = '#B4491F', '#EAE6DF', '#0B0B0D', '#000000'
boot = open(os.path.join(out, 'boot.svg')).read()
css = re.search(r'<style>(.*?)</style>', boot, re.S).group(1)
intro = open(os.path.join(out, 'intro.svg')).read()
word = re.search(r'<path class="word" d="([^"]+)"', intro).group(1)
lock = open(os.path.join(out, 'lockup-on-dark.svg')).read()
vb = re.search(r'viewBox="0 0 ([\d.]+) ([\d.]+)"', lock)
LW, LH = float(vb.group(1)), float(vb.group(2))
ABOVE = 49.45                      # ascender room above the capitals, at full size
WORD_W = LW - 140                  # wordmark width at full size (capitals 96 tall)
DESC = LH - ABOVE - 96             # descender room below the baseline, at full size

SHAPES = '''    <rect class="m wide" width="96" height="44"/>
    <rect class="m temp" x="52" width="44" height="44"/>
    <rect class="m sq" y="52" width="44" height="44"/>
    <path class="m arc" d="M52 52h44a44 44 0 0 1-44 44z"/>'''
STATIC = 'M0 0h96v44H0zM0 52h44v44H0zM52 52h44a44 44 0 0 1-44 44z'

# stacked: the mark above, the wordmark centred below it
K = 0.30                           # wordmark scale: capitals 28.8 tall
GAP = 32
ww = WORD_W * K
W = round(ww + 4, 2)
mx = (W - 96) / 2
base = 96 + GAP + 96 * K           # baseline of the wordmark
Hs = round(base + DESC * K + 2, 2)
wxs = (W - ww) / 2

rise = '''
  .word { animation: none; }
  @media (prefers-reduced-motion: no-preference) {
    .word { animation: rise 2.5s cubic-bezier(.2,.8,.2,1) both; }
  }
  @keyframes rise {
    0%, 70% { opacity: 0; transform: translateY(22px); }
    100% { opacity: 1; transform: translateY(0); }
  }'''

def doc(w, h, style, body, label='CobogOS'):
    st = f'<style>{style}\n</style>\n' if style else ''
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" role="img" aria-label="{label}">\n{st}{body}\n</svg>\n'

def stacked_static(mark, text, bg=None):
    b = f'  <rect width="{W}" height="{Hs}" fill="{bg}"/>\n' if bg else ''
    return doc(W, Hs, '', b + f'  <path fill="{mark}" transform="translate({mx:.2f} 0)" d="{STATIC}"/>\n'
               f'  <path fill="{text}" transform="translate({wxs:.2f} {base:.2f}) scale({K})" d="{word}"/>')

w = lambda n, c: open(os.path.join(out, n), 'w').write(c)
w('lockup-stacked.svg', stacked_static('currentColor', 'currentColor'))
w('lockup-stacked-on-dark.svg', stacked_static(COBOGO, OFF))
w('lockup-stacked-on-light.svg', stacked_static(COBOGO, INK))

# boot: the mark assembles, then the name appears just below it
body = (f'  <g transform="translate({mx:.2f} 0)">\n{SHAPES}\n  </g>\n'
        f'  <g transform="translate({wxs:.2f} {base:.2f}) scale({K})"><path class="word" d="{word}"/></g>')
# It plays while the user waits, so it is shorter than the intro: its lengths are Brise Tokens.
tokens = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../brise/tokens/base.tokens.json')))['motion']['duration']
seconds = lambda name: '%gs' % (tokens[name]['$value']['value'] / 1000)
w('boot.svg', doc(W, Hs, (css + rise).replace('1.8s', seconds('bootMark')).replace('2.5s', seconds('bootName')), body))

# README cover: the intro sequence centred on black
CW, CH = 1280, 360
k = CW * 0.42 / LW
tx, ty = (CW - LW * k) / 2, (CH - 96 * k) / 2 - ABOVE * k
inner = re.search(r'</style>\n(.*)\n</svg>', intro, re.S).group(1)
icss = re.search(r'<style>(.*?)</style>', intro, re.S).group(1)
w('cover-readme.svg', doc(CW, CH, icss,
  f'  <rect width="{CW}" height="{CH}" fill="{BLACK}"/>\n  <g transform="translate({tx:.2f} {ty:.2f}) scale({k:.4f})">\n{inner}\n  </g>'))
print('stacked', W, Hs, 'cover scale', round(k, 3))
