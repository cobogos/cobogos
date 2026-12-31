// How the lock screen is opened: nothing but a swipe, a PIN, a pattern, or a password, and a
// fingerprint or a face in place of any of them (docs/brise/lock-screen.md).
//
// Nothing is checked for real: any PIN of four digits opens, any pattern of four blocks, and any
// password of four letters. What is wrong on purpose, to see it: 0000, and "wrong".

window.briseUnlock = (() => {
  const root = document.documentElement;
  const sheet = document.querySelector("#unlock");
  const el = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };
  const { motionAllowed, duration } = window.brise;
  const LENGTH = 4;
  const TRIES = 5;
  const WAIT = 30;

  let tries = 0;
  let until = 0;           // while it waits, when it may be tried again
  let opened = () => {};
  let ticking = null;

  const method = () => root.dataset.lock || "swipe";
  const TITLES = { pin: "enter pin", pattern: "draw pattern", password: "password" };

  function open(done) {
    opened = done;
    tries = 0;
    sheet.hidden = false;
    draw();
  }
  function close() { sheet.hidden = true; sheet.replaceChildren(); clearInterval(ticking); }

  function draw(message = "") {
    clearInterval(ticking);
    const waiting = until > Date.now();
    const page = el('<div class="unlock__page"><header><h1 class="type-display"></h1><p class="type-title" role="status"></p></header><div class="unlock__entry"></div><button class="unlock__emergency" type="button">Emergency call</button></div>');
    page.querySelector("h1").textContent = waiting ? "wait" : TITLES[method()];
    page.querySelector("p").textContent = message;
    page.querySelector(".unlock__emergency").addEventListener("click", () => { page.querySelector("p").textContent = "The prototype does not call."; });
    const entry = page.querySelector(".unlock__entry");
    if (waiting) {
      const left = el('<p class="type-display clock__big"></p>');
      const show = () => { left.textContent = Math.max(0, Math.ceil((until - Date.now()) / 1000)); if (until <= Date.now()) draw(); };
      page.querySelector("p").textContent = `Wrong ${TRIES} times. Try again in`;
      entry.append(left);
      ticking = setInterval(show, 250);
      show();
    } else entry.append(...{ pin, pattern, password }[method()]());
    sheet.replaceChildren(page);
    window.brisePivot.fit(page.querySelector("h1"));
    entry.querySelector("input")?.focus();
  }

  function answer(right) {
    if (right) { close(); opened(); return; }
    tries += 1;
    if (tries >= TRIES) { tries = 0; until = Date.now() + WAIT * 1000; draw(); return; }
    const left = TRIES - tries;
    draw(left <= 2 ? `Wrong. ${left === 1 ? "One try" : "Two tries"} left` : "Wrong. Try again");
    if (motionAllowed()) sheet.querySelector(".unlock__entry").animate([0, -10, 8, -4, 0].map((x) => ({ transform: `translateX(${x}px)` })), { duration: duration("--motion-duration-flip") });
  }

  // ---- PIN: a block for each digit, and the keys of Phone. The last digit is the answer.

  function pin() {
    let digits = "";
    const blocks = el(`<div class="unlock__blocks" aria-hidden="true">${"<span></span>".repeat(LENGTH)}</div>`);
    const show = () => [...blocks.children].forEach((block, index) => block.toggleAttribute("data-on", index < digits.length));
    const pad = el('<div class="keypad"></div>');
    const press = (digit) => {
      if (digits.length === LENGTH) return;
      digits += digit;
      show();
      if (digits.length === LENGTH) setTimeout(() => answer(digits !== "0000"), duration("--motion-duration-tilt"));
    };
    pad.append(...["1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "erase"].map((digit) => {
      if (!digit) return el("<span></span>");
      const key = el('<button class="keypad__key" type="button"><span class="type-pivot"></span></button>');
      if (digit === "erase") { key.innerHTML = window.briseIcon("erase"); key.setAttribute("aria-label", "Erase"); } else key.firstElementChild.textContent = digit;
      key.addEventListener("click", () => { if (digit === "erase") { digits = digits.slice(0, -1); show(); } else press(digit); });
      return key;
    }));
    return [blocks, pad];
  }

  // ---- pattern: nine blocks of a wall. The ones the finger passes are lit, and joined.

  function pattern() {
    const wall = el(`<div class="wall" role="group" aria-label="Pattern">${'<span class="wall__block"></span>'.repeat(9)}<svg aria-hidden="true" viewBox="0 0 300 300"><polyline></polyline></svg></div>`);
    const blocks = [...wall.querySelectorAll(".wall__block")];
    const line = wall.querySelector("polyline");
    let path = [];
    let drawing = false;
    const at = (index) => [50 + (index % 3) * 100, 50 + Math.floor(index / 3) * 100];
    const show = () => {
      blocks.forEach((block, index) => block.toggleAttribute("data-on", path.includes(index)));
      line.setAttribute("points", path.map((index) => at(index).join()).join(" "));
    };
    const pass = (event) => {
      const box = wall.getBoundingClientRect();
      const x = (event.clientX - box.left) / box.width * 3, y = (event.clientY - box.top) / box.height * 3;
      const index = Math.floor(y) * 3 + Math.floor(x);
      if (x < 0 || y < 0 || x >= 3 || y >= 3 || path.includes(index)) return;
      if (Math.hypot(x % 1 - 0.5, y % 1 - 0.5) > 0.38) return;   // between two blocks
      // A block jumped over on the way is passed too, as in Android.
      const last = path.at(-1);
      if (last !== undefined) {
        const middle = (last + index) / 2;
        if (Number.isInteger(middle) && Math.abs(last % 3 - index % 3) !== 1 && Math.abs(Math.floor(last / 3) - Math.floor(index / 3)) !== 1 && !path.includes(middle)) path.push(middle);
      }
      path.push(index);
      show();
    };
    wall.addEventListener("pointerdown", (event) => { event.stopPropagation(); path = []; drawing = true; wall.setPointerCapture(event.pointerId); pass(event); });
    wall.addEventListener("pointermove", (event) => { if (drawing) pass(event); });
    wall.addEventListener("pointerup", () => { drawing = false; if (path.length) answer(path.length >= LENGTH); });
    wall.briseShow = (some) => { path = some; show(); };
    return [wall];
  }

  // ---- password: one field, and the keyboard of the phone, which is not drawn here

  function password() {
    const form = el('<form class="unlock__password"><input class="field" type="password" autocomplete="off" aria-label="Password"><button class="button" type="submit">Unlock</button></form>');
    form.addEventListener("submit", (event) => { event.preventDefault(); const text = form.querySelector("input").value; answer(text.length >= LENGTH && text !== "wrong"); });
    return [form];
  }

  window.brise.onBack(() => { if (sheet.hidden) return false; close(); return true; });
  return { open, close, method, sheet };
})();
