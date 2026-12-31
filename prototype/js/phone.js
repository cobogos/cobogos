// Phone: recent calls, the keypad, and people, as a Pivot, and the screen of a call
// (docs/brise/phone.md). Every person and number here is made up.

(() => {
  const { onBack, motionAllowed, duration } = window.brise;
  const screen = document.querySelector(".device__screen");
  const surface = document.querySelector('main.app[data-app="phone"]');
  const callSurface = document.querySelector("#call");
  const returnButton = document.querySelector("#call-return");
  const el = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };
  const icon = (name) => window.briseIcon(name);

  const PEOPLE = [
    { name: "Ana", number: "81 5550 0142", favorite: true },
    { name: "Bruno", number: "81 5550 0177", favorite: true },
    { name: "Carla", number: "81 5550 0113" },
    { name: "Davi", number: "81 5550 0165" },
    { name: "Helena", number: "81 5550 0198", favorite: true },
    { name: "Marina", number: "81 5550 0121", favorite: true },
    { name: "Rafael", number: "81 5550 0134" },
    { name: "Tereza", number: "81 5550 0186" },
  ];
  const RECENT = [
    ["Today", [["Marina", "Missed, 14:02", true], ["Unknown number", "Missed, 11:40", true, "81 5550 0109"], ["Ana", "Outgoing, 9:15"]]],
    ["Yesterday", [["Bruno", "Incoming, 20:31"], ["Helena", "Outgoing, 18:05"], ["Tereza", "Incoming, 12:20"]]],
  ];
  const KEYS = [["1", ""], ["2", "ABC"], ["3", "DEF"], ["4", "GHI"], ["5", "JKL"], ["6", "MNO"], ["7", "PQRS"], ["8", "TUV"], ["9", "WXYZ"], ["*", ""], ["0", "+"], ["#", ""]];

  const digits = (text) => text.replace(/\D/g, "");
  const byName = (name) => PEOPLE.find((person) => person.name === name);
  // The same grouping as the numbers above: 81 5550 0142.
  const spaced = (text) => (/^\d+$/.test(text) ? [text.slice(0, 2), text.slice(2, 6), text.slice(6)].filter(Boolean).join(" ") : text);

  let section = 0;
  let person = null;       // the person whose page is open
  let dialed = "";

  // ---- the keypad, in the app and during a call

  function keypad(press) {
    const pad = el('<div class="keypad"></div>');
    pad.append(...KEYS.map(([digit, letters]) => {
      const key = el('<button class="keypad__key" type="button"><span class="type-pivot"></span><span class="type-caption text-secondary"></span></button>');
      key.firstElementChild.textContent = digit;
      key.lastElementChild.textContent = letters;
      key.addEventListener("click", () => press(digit));
      return key;
    }));
    return pad;
  }

  function dialer() {
    const page = el(`<div class="dialer">
      <div class="dialer__number"><output class="type-display"></output><button class="text-button" type="button" hidden></button></div>
      <div class="dialer__actions"><button class="button" type="button">${icon("phone")}Call</button><button class="icon-button" type="button" aria-label="Erase">${icon("erase")}</button></div>
    </div>`);
    const number = page.querySelector("output");
    const match = page.querySelector(".text-button");
    const [call, erase] = page.querySelectorAll(".dialer__actions button");
    const known = () => (digits(dialed).length > 2 ? PEOPLE.find((one) => digits(one.number).includes(digits(dialed))) : null);
    const show = () => {
      number.textContent = spaced(dialed);
      window.brisePivot.fit(number);
      const found = known();
      match.hidden = !found;
      match.textContent = found ? found.name : "";
      call.disabled = !dialed;
      erase.hidden = !dialed;
    };
    match.addEventListener("click", () => { dialed = digits(known().number); show(); });
    erase.addEventListener("click", () => { dialed = dialed.slice(0, -1); show(); });
    call.addEventListener("click", () => {
      const found = PEOPLE.find((one) => digits(one.number) === digits(dialed));
      dial(found ? found.name : spaced(dialed), found ? found.number : "");
    });
    page.querySelector(".dialer__number").after(keypad((digit) => { dialed += digit; show(); }));
    requestAnimationFrame(show);
    return page;
  }

  // ---- recent calls and people

  function callRow(name, line, { missed, number } = {}) {
    const row = el(`<div class="call-row"><button class="setting-row" type="button"><span class="setting-row__text"><span class="type-title"></span><span class="type-caption text-secondary"></span></span></button><button class="icon-button icon-button--plain" type="button">${icon("phone")}</button></div>`);
    const [open, call] = row.querySelectorAll("button");
    row.querySelector(".type-title").textContent = name;
    const caption = row.querySelector(".type-caption");
    if (line) caption.textContent = line; else caption.remove();
    if (missed) caption.classList.add("text-missed");
    call.setAttribute("aria-label", `Call ${name}`);
    const known = byName(name);
    if (known) open.addEventListener("click", () => { person = known; render(); }); else open.disabled = true;
    call.addEventListener("click", () => dial(name, known ? known.number : number));
    return row;
  }

  const heading = (text) => { const line = el('<p class="type-overline text-secondary"></p>'); line.textContent = text; return line; };

  const SECTIONS = [
    ["clock", "Recent", () => RECENT.map(([day, calls]) => {
      const group = el('<div class="call-group"></div>');
      group.append(heading(day), ...calls.map(([name, line, missed, number]) => callRow(name, line, { missed, number })));
      return group;
    })],
    ["keypad", "Keypad", () => [dialer()]],
    ["contact", "People", () => {
      // The people called most are Tiles, as everything that matters most is.
      const tiles = el('<div class="tile-grid people-tiles"></div>');
      tiles.append(...PEOPLE.filter((one) => one.favorite).map((one) => {
        const tile = el('<button class="tile tile--small" type="button"><span class="tile__value"></span><span class="tile__footer"><span class="type-caption tile__name"></span></span></button>');
        tile.querySelector(".tile__value").textContent = one.name[0];
        tile.querySelector(".tile__name").textContent = one.name;
        tile.addEventListener("click", () => { person = one; render(); });
        return tile;
      }));
      const list = el('<div class="call-group"></div>');
      list.append(...PEOPLE.map((one) => callRow(one.name)));
      return [tiles, list];
    }],
  ];

  function renderPerson() {
    const page = el('<div class="person"><header><h1 class="type-display"></h1></header><div class="person__rows"></div></div>');
    page.querySelector("h1").textContent = person.name;
    const action = (glyph, label, line, act) => {
      const row = el(`<button class="setting-row" type="button">${icon(glyph)}<span class="setting-row__text"><span class="type-title"></span><span class="type-caption text-secondary"></span></span></button>`);
      row.querySelector(".type-title").textContent = label;
      row.querySelector(".type-caption").textContent = line;
      row.addEventListener("click", act);
      return row;
    };
    const { name, number } = person;
    page.querySelector(".person__rows").append(
      action("phone", "Call", number, () => dial(name, number)),
      action("message", "Message", number, () => window.brise.openApp("messages")));
    surface.replaceChildren(page);
    window.brisePivot.fit(page.querySelector("h1"));
  }

  function render() {
    if (person) renderPerson();
    else window.brisePivot.build(surface, { title: "phone", sections: SECTIONS, section, onSection: (index) => { section = index; } });
  }

  // ---- a call: the whole screen in the Accent, and the name as its title

  let call = null;         // { name, number, state, since, on: Set, more, keys, tones }
  let clock = null;

  const time = () => {
    const seconds = Math.floor((Date.now() - call.since) / 1000);
    return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;
  };

  function control(id, glyph, label, press) {
    const button = el(`<button class="call__control" type="button">${icon(glyph)}<span class="type-caption"></span></button>`);
    button.lastElementChild.textContent = label;
    button.setAttribute("aria-pressed", String(call.on.has(id)));
    button.addEventListener("click", press || (() => { if (!call.on.delete(id)) call.on.add(id); drawCall(); }));
    return button;
  }

  function wide(label, act, plain) {
    const button = el(`<button class="call__action${plain ? " call__action--plain" : ""}" type="button"></button>`);
    button.textContent = label;
    button.addEventListener("click", act);
    return button;
  }

  function drawCall() {
    const page = el('<div class="call__page"><header><p class="type-title" id="call-state"></p><h1 class="type-display"></h1><p class="type-title call__number"></p></header><div class="call__middle"></div><div class="call__foot"></div></div>');
    page.querySelector("h1").textContent = call.name;
    page.querySelector(".call__number").textContent = call.number || "";
    const middle = page.querySelector(".call__middle");
    const foot = page.querySelector(".call__foot");
    if (call.state === "incoming") {
      foot.append(wide("Answer", answer), wide("Decline", hangUp, true));
    } else {
      if (call.keys) {
        page.querySelector(".call__number").textContent = call.tones || "\u00a0";
        middle.append(keypad((digit) => { call.tones += digit; callSurface.querySelector(".call__number").textContent = call.tones; }));
      } else {
        const controls = el('<div class="call__controls"></div>');
        controls.append(
          control("mute", "micoff", "Mute"),
          control("speaker", "sound", "Speaker"),
          control("keys", "keypad", "Keypad", () => { call.keys = true; drawCall(); }),
          control("more", "more", "More", () => { call.more = !call.more; drawCall(); }));
        if (call.more) controls.append(control("hold", "pause", "Hold"), control("add", "addperson", "Add call"));
        controls.children[3].setAttribute("aria-expanded", String(Boolean(call.more)));
        middle.append(controls);
      }
      foot.append(wide("End call", hangUp));
    }
    callSurface.replaceChildren(page);
    window.brisePivot.fit(page.querySelector("h1"));
    tick();
  }

  function tick() {
    const line = callSurface.querySelector("#call-state");
    if (call) returnButton.textContent = `${call.name} · ${call.state === "incoming" ? "Incoming call" : time()}`;
    if (line && call) line.textContent = { incoming: "Incoming call", dialing: "Calling" }[call.state] || (call.on.has("hold") ? "On hold" : time());
  }

  function showCall(state, name, number) {
    clearInterval(clock);
    call = { name, number, state, since: Date.now(), on: new Set(), more: false, keys: false, tones: "" };
    cover();
    drawCall();
    clock = setInterval(tick, 1000);
    if (motionAllowed()) callSurface.animate([{ transform: "translateY(100%)" }, { transform: "none" }], { duration: duration("--motion-duration-panel"), easing: window.brise.token("--motion-easing-standard") });
  }

  function cover() { callSurface.hidden = false; returnButton.hidden = true; screen.dataset.cover = "call"; }

  // The call goes on while the phone is used for something else, and the top of the screen leads back to it.
  function stepAside() {
    if (!call || "locked" in screen.dataset || callSurface.hidden) return;
    callSurface.hidden = true;
    returnButton.hidden = false;
    delete screen.dataset.cover;
    tick();
  }

  // Locked, a call takes the whole screen. In use, it is a band, and the app stays.
  function ring(name, number) {
    if (call) return;
    if ("locked" in screen.dataset || screen.dataset.cover) { showCall("incoming", name, number); return; }
    call = { name, number, state: "incoming", since: Date.now(), on: new Set(), more: false, keys: false, tones: "" };
    clock = setInterval(tick, 1000);
    window.briseArriving.hold({
      icon: "phone", title: name, text: "Incoming call",
      buttons: [wide("Answer", answer), wide("Decline", hangUp, true)],
      enter: openCall,
      away: () => { returnButton.hidden = false; tick(); },
    });
  }

  function openCall() { window.briseArriving.leave("up"); cover(); drawCall(); }

  function answer() { call.state = "active"; call.since = Date.now(); openCall(); }

  function dial(name, number) {
    showCall("dialing", name, number);
    const started = call;
    // The other side answers by itself, a moment later.
    setTimeout(() => { if (call === started) answer(); }, duration("--motion-duration-loading"));
  }

  function hangUp() {
    window.briseArriving.leave("up");
    clearInterval(clock);
    call = null;
    callSurface.hidden = true;
    returnButton.hidden = true;
    delete screen.dataset.cover;
  }

  returnButton.addEventListener("click", openCall);
  for (const action of ["home", "recents"]) document.querySelector(`[data-action="${action}"]`).addEventListener("click", stepAside);
  onBack(() => {
    if (call && !callSurface.hidden) {
      if (call.keys) { call.keys = false; drawCall(); } else stepAside();
      return true;
    }
    if (window.brise.foreground() !== "phone" || !person) return false;
    person = null;
    render();
    return true;
  });
  document.addEventListener("brise:surface", (event) => { if (event.detail === "phone") render(); });
  document.querySelector("#ring-phone").addEventListener("click", () => ring("Marina", byName("Marina").number));
  window.brisePhone = { dial, ring: () => ring("Marina", byName("Marina").number), open: (index) => { person = null; section = index; render(); } };
})();
