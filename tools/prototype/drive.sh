#!/bin/bash
# Drives the Brise prototype in headless Chrome and takes a screenshot.
#
#   tools/prototype/drive.sh <name> '<javascript>'
#
# The JavaScript runs inside the page 400 ms after it loads, in an async function,
# with `sleep(ms)` available. Anything it assigns to `window.__log` is printed,
# together with any script error, at the bottom of the screenshot and on stdout.
# The page opens on the Tile Grid, without the boot. Output goes to $OUT, or /tmp/cobogos-prototype-check.
#
# Example: open the action center and count the notifications.
#   tools/prototype/drive.sh ac 'document.documentElement.dataset.motion="reduced";
#     const b=document.querySelector("#status-bar");
#     b.dispatchEvent(new PointerEvent("pointerdown",{bubbles:true,clientY:5}));
#     b.dispatchEvent(new PointerEvent("pointerup",{bubbles:true,clientY:5}));
#     await sleep(200); window.__log="notes="+document.querySelectorAll(".notification").length;'
#
# What this can and cannot show:
# - A screenshot shows where things are. Always look at it: an assertion can pass
#   while the surface is drawn in the wrong place.
# - Set data-motion="reduced" first, as above, to see final states. Headless Chrome
#   with virtual time does not advance animations reliably, so a screenshot taken
#   mid-animation proves nothing about motion.
set -e
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
OUT="${OUT:-/tmp/cobogos-prototype-check}"
NAME="$1"; SCRIPT="$2"
rm -rf "$OUT/prototype"; mkdir -p "$OUT"; cp -r "$ROOT/prototype" "$OUT/prototype"
python3 - "$OUT" "$NAME" "$SCRIPT" <<'P'
import sys
out, name, script = sys.argv[1:4]
page = open(f"{out}/prototype/index.html").read().replace('<link rel="icon" href="../brand/favicon.svg">\n', "")
page = page.replace("<head>", '<head><script>window.__e=[];addEventListener("error",e=>__e.push(e.message+" @"+e.lineno));'
                    'addEventListener("unhandledrejection",e=>__e.push("rejected: "+e.reason));try{localStorage.clear()}catch(e){}</script>')
page = page.replace("</body>", '<script>const sleep=ms=>new Promise(r=>setTimeout(r,ms));setTimeout(async()=>{try{' + script +
                    '}catch(e){__e.push(String(e))};await sleep(700);const d=document.createElement("pre");d.id="out";'
                    'd.style.cssText="position:fixed;left:430px;bottom:0;color:#f55;font:13px monospace;margin:0;white-space:pre-wrap;max-width:440px";'
                    'd.textContent=(__e.join("\\n")||"no errors")+(window.__log?"\\n"+window.__log:"");document.body.append(d)},400)</script></body>')
open(f"{out}/prototype/{name}.html", "w").write(page)
P
CHROME="${CHROME:-google-chrome}"
"$CHROME" --headless=new --disable-gpu --no-sandbox --hide-scrollbars --window-size=900,860 --virtual-time-budget=7000 \
  --screenshot="$OUT/$NAME.png" "file://$OUT/prototype/$NAME.html#home" >/dev/null 2>&1
"$CHROME" --headless=new --disable-gpu --no-sandbox --window-size=900,860 --virtual-time-budget=7000 \
  --dump-dom "file://$OUT/prototype/$NAME.html#home" 2>/dev/null | tr '\n' ' ' | grep -o '<pre id="out"[^>]*>[^<]*' | sed 's/<pre[^>]*>//'
echo "screenshot: $OUT/$NAME.png"
