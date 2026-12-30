import sys, os, re
out = sys.argv[1]
COBOGO, OFF = '#B4491F', '#EAE6DF'
lock = open(os.path.join(out, 'lockup-on-dark.svg')).read()
# reuse the outlined wordmark and its placement from the lockup
m = re.search(r'<path fill="#EAE6DF" transform="translate\(([\d.]+) ([\d.]+)\)" d="([^"]+)"', lock)
wx, wy, word = float(m.group(1)), float(m.group(2)), m.group(3)
vb = re.search(r'viewBox="0 0 ([\d.]+) ([\d.]+)"', lock)
LW, LH = float(vb.group(1)), float(vb.group(2))
top = wy - 96            # where the mark's top sits inside the lockup

SHAPES = '''    <rect class="m wide" width="96" height="44"/>
    <rect class="m temp" x="52" width="44" height="44"/>
    <rect class="m sq" y="52" width="44" height="44"/>
    <path class="m arc" d="M52 52h44a44 44 0 0 1-44 44z"/>'''

# The Flip: a module turns over on its horizontal axis (scaleY through 0) and comes back changed.
BOOT_CSS = '''
  .m { fill: %s; transform-box: fill-box; transform-origin: center; }
  .wide { transform-origin: left center; }
  .temp { opacity: 0; }
  .word { fill: %s; }
  @media (prefers-reduced-motion: no-preference) {
    .wide { animation: wide 1.8s cubic-bezier(.2,.8,.2,1) both; }
    .temp { animation: temp 1.8s cubic-bezier(.2,.8,.2,1) both; }
    .sq   { animation: sq 1.8s cubic-bezier(.2,.8,.2,1) both; }
    .arc  { animation: arc 1.8s cubic-bezier(.2,.8,.2,1) both; }
    .word { animation: word 2.5s cubic-bezier(.2,.8,.2,1) both; }
  }
  @keyframes wide {
    0%%   { transform: scale(.4583, 0); }
    14%%  { transform: scale(.4583, 1); }
    42%%  { transform: scale(.4583, 1); }
    52%%  { transform: scale(.4583, 0); }
    52.1%% { transform: scale(1, 0); }
    66%%  { transform: scale(1, 1.08); }
    74%%, 100%% { transform: scale(1, 1); }
  }
  @keyframes temp {
    0%%, 8%%  { opacity: 1; transform: scaleY(0); }
    22%% { opacity: 1; transform: scaleY(1); }
    42%% { opacity: 1; transform: scaleY(1); }
    52%%, 100%% { opacity: 0; transform: scaleY(0); }
  }
  @keyframes sq {
    0%%, 16%% { transform: scaleY(0); }
    30%%, 100%% { transform: scaleY(1); }
  }
  @keyframes arc {
    0%%, 66%% { transform: scaleY(0); }
    82%% { transform: scaleY(1.08); }
    90%%, 100%% { transform: scaleY(1); }
  }
  @keyframes word {
    0%%, 68%% { opacity: 0; transform: translateX(-14px); }
    100%% { opacity: 1; transform: translateX(0); }
  }''' % (COBOGO, OFF)

LOAD_CSS = '''
  .m { fill: %s; transform-box: fill-box; transform-origin: center; }
  .temp { display: none; }
  @media (prefers-reduced-motion: no-preference) {
    .wide { animation: turn 1.8s cubic-bezier(.4,0,.2,1) infinite; }
    .sq   { animation: turn 1.8s cubic-bezier(.4,0,.2,1) .18s infinite; }
    .arc  { animation: turn 1.8s cubic-bezier(.4,0,.2,1) .36s infinite; }
  }
  @keyframes turn {
    0%%, 55%%, 100%% { transform: scaleY(1); }
    27%% { transform: scaleY(0); }
  }''' % COBOGO

def doc(w, h, css, body, label):
    return ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 %s %s" role="img" aria-label="%s">\n<style>%s\n</style>\n%s\n</svg>\n'
            % (w, h, label, css, body))

open(os.path.join(out, 'boot.svg'), 'w').write(doc(96, 96, BOOT_CSS, '  <g>\n' + SHAPES + '\n  </g>', 'CobogOS'))
open(os.path.join(out, 'loading.svg'), 'w').write(doc(96, 96, LOAD_CSS, '  <g>\n' + SHAPES + '\n  </g>', 'Loading'))
intro = ('  <g transform="translate(0 %.2f)">\n%s\n  </g>\n  <path class="word" transform="translate(%.2f %.2f)" d="%s"/>'
         % (top, SHAPES, wx, wy, word))
# the word animates with a CSS transform, so its placement moves to a wrapper
intro = ('  <g transform="translate(0 %.2f)">\n%s\n  </g>\n  <g transform="translate(%.2f %.2f)"><path class="word" d="%s"/></g>'
         % (top, SHAPES, wx, wy, word))
open(os.path.join(out, 'intro.svg'), 'w').write(doc('%.2f' % LW, '%.2f' % LH, BOOT_CSS, intro, 'CobogOS'))
print('ok', LW, LH, top)
