// First-run setup: one decision per page, in few words, and the choices about how the
// phone looks change it at once (docs/brise/first-run.md).

(() => {
  const { onBack, motionAllowed, duration } = window.brise;
  const root = document.documentElement;
  const screen = document.querySelector(".device__screen");
  const surface = document.querySelector("#setup");
  const el = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };

  const ACCENTS = [...document.querySelectorAll('.panel input[name="accent"]')].map((input) => [input.value, input.dataset.label]);
  // The name of the version, as About gives it. A 0.x version has a number in place of the codename.
  // The name of the version, or its number while it has no name.
  const VERSION = "CobogOS Olinda";
  const LANGUAGES = ["English", "Português (Brasil)", "Español"];
  const NETWORKS = ["Olinda", "Café da Praça", "Marina's phone"];
  const LOCKS = [["pin", "PIN"], ["pattern", "Pattern"], ["password", "Password"]];

  let step = 0;
  let language = LANGUAGES[0];
  let choosingLanguage = false;
  let network = null;
  let lock = null;
  let location = false;

  // ---- parts

  function choices(options, current, choose, { swatch } = {}) {
    const group = el(`<div class="choices${swatch ? " choices--swatches" : " choices--even"}"></div>`);
    group.append(...options.map(([value, label]) => {
      const button = el(`<button class="choice${swatch ? " choice--swatch" : ""}" type="button"></button>`);
      if (swatch) { button.style.setProperty("--swatch", `var(--color-palette-${value}-fill)`); button.setAttribute("aria-label", label); } else button.textContent = label;
      button.setAttribute("aria-pressed", String(value === current()));
      button.addEventListener("click", () => {
        choose(value);
        for (const other of group.children) other.setAttribute("aria-pressed", String(other === button));
      });
      return button;
    }));
    return group;
  }

  // The preferences are the real ones: the panel beside the phone holds them.
  const preference = (name, options, extra) => choices(options, () => root.dataset[name],
    (value) => {
      const set = (preference, to) => document.querySelector(`.panel input[name="${preference}"][value="${to}"]`).click();
      set(name, value);
      // The theme chosen here also chooses the wallpaper to start with. Later, only the user changes it.
      if (name === "theme") set("wallpaper", value === "light" ? "mural" : "mural_dark");
    }, extra);

  function rows(items, chosen, choose) {
    const list = el('<div class="setup__rows"></div>');
    list.append(...items.map(([value, label, icon, state]) => {
      const row = el(`<button class="setting-row" type="button">${icon ? window.briseIcon(icon) : ""}<span class="setting-row__text"><span class="type-title"></span></span></button>`);
      row.querySelector(".type-title").textContent = label;
      row.setAttribute("aria-pressed", String(value === chosen));
      if (value === chosen) {
        if (state) { const line = el('<span class="type-caption text-accent"></span>'); line.textContent = state; row.querySelector(".setting-row__text").append(line); }
        row.append(el(window.briseIcon("check")));
      }
      row.addEventListener("click", () => choose(value));
      return row;
    }));
    return list;
  }

  const tileIcon = (name) => window.briseIcon(name).replace("<svg", '<svg class="tile__icon"');

  // A corner of the Tile Grid, so that a choice is seen where it matters.
  const preview = () => el(`<div class="tile-grid setup__preview" aria-hidden="true">
    <div class="tile tile--medium"><span class="type-caption">Ana: be there in ten minutes</span><span class="tile__footer"><span class="type-caption">Messages</span><span class="tile__count">3</span></span></div>
    <div class="tile tile--small"><span class="tile__center">${tileIcon("phone")}</span></div>
    <div class="tile tile--small"><span class="tile__center">${tileIcon("camera")}</span></div>
    <div class="tile tile--small"><span class="tile__center">${tileIcon("music")}</span></div>
    <div class="tile tile--small"><span class="tile__center">${tileIcon("gear")}</span></div>
  </div>`);

  // The sideways swipe is learned by doing it, on words the size of a title.
  function lesson() {
    const words = ["swipe", "sideways", "that's it"];
    const part = el('<div class="lesson"><div class="lesson__words" tabindex="0" aria-label="Swipe sideways"></div><div class="lesson__marks" aria-hidden="true"></div></div>');
    const strip = part.firstElementChild;
    const marks = part.lastElementChild;
    strip.append(...words.map((word) => { const line = el('<p class="type-display"></p>'); line.textContent = word; return line; }));
    marks.append(...words.map(() => el("<span></span>")));
    const mark = () => {
      const at = Math.round(strip.scrollLeft / Math.max(1, strip.clientWidth));
      [...marks.children].forEach((bar, index) => bar.toggleAttribute("data-on", index === at));
    };
    strip.addEventListener("scroll", mark, { passive: true });
    marks.firstElementChild.setAttribute("data-on", "");
    return part;
  }

  // Buttons are the factory default. The line says what the choice means.
  function navigation() {
    const LINES = { buttons: "Back, home, and recent apps, always below", gestures: "Swipe up for home, from the edge to go back" };
    const group = el('<div class="setting-group"><p class="type-title">Navigation</p><p class="type-caption text-secondary"></p></div>');
    const explain = () => { group.querySelector(".type-caption").textContent = LINES[root.dataset.navigation]; };
    const options = preference("navigation", [["buttons", "Buttons"], ["gestures", "Gestures"]]);
    options.addEventListener("click", explain);
    explain();
    group.append(options);
    return group;
  }

  // ---- the pages: title, line, content, and what can be done at the bottom

  const PAGES = [
    () => (choosingLanguage ? {
      title: "language",
      content: [rows(LANGUAGES.map((name) => [name, name]), language, (name) => { language = name; choosingLanguage = false; draw(); })],
      actions: [],
    } : {
      welcome: true,
      title: "welcome",
      line: "Let's get your phone ready.",
      version: VERSION,
      content: [],
      actions: [["Start", next], [language, () => { choosingLanguage = true; draw(); }, true]],
      quiet: ["Emergency call", "Accessibility"],
    }),
    () => ({
      title: "internet",
      line: "Choose a Wi-Fi network.",
      content: [rows(NETWORKS.map((name) => [name, name, "wifi", "Connected"]), network, (name) => { network = name; draw(); })],
      actions: network ? [["Next", next]] : [["Skip", next, true]],
    }),
    () => ({
      title: "color",
      content: [preview(), preference("accent", ACCENTS, { swatch: true }), preference("theme", [["dark", "Dark"], ["light", "Light"]])],
      actions: [["Next", next]],
    }),
    () => ({
      title: "shape",
      content: [preview(), preference("corner", [["classic", "Classic"], ["soft", "Soft"], ["modern", "Modern"]])],
      actions: [["Next", next]],
    }),
    () => ({
      title: "lock",
      line: "Choose how to unlock it.",
      content: [rows(LOCKS.map(([id, name]) => [id, name]), lock, (id) => { lock = id; document.querySelector(`.panel input[name="lock"][value="${id}"]`)?.click(); draw(); })],
      actions: lock ? [["Next", next]] : [["Skip", next, true]],
    }),
    () => {
      const row = el('<label class="toggle setup__toggle"><span class="setting-row__text"><span class="type-title">Use location</span><span class="type-caption text-secondary">Each app still asks</span></span><input type="checkbox"><span class="toggle__track"><span class="toggle__thumb"></span></span></label>');
      const input = row.querySelector("input");
      input.checked = location;
      input.addEventListener("change", () => { location = input.checked; });
      return { title: "location", content: [row], actions: [["Next", next]] };
    },
    () => ({
      title: "move",
      line: "Screens sit side by side. Try it.",
      content: [lesson(), navigation()],
      actions: [["Next", next]],
    }),
    () => ({ welcome: true, title: "all set", line: "Your phone is ready.", content: [], actions: [["Go to Home", finish]] }),
  ];

  // ---- drawing and moving

  function draw() {
    const { title, line, version, content, actions, welcome, quiet } = PAGES[step]();
    const page = el('<div class="setup__page"><header><h1 class="type-display"></h1></header><div class="setup__content"></div></div>');
    page.toggleAttribute("data-welcome", Boolean(welcome));
    page.querySelector("h1").textContent = title;
    if (welcome) page.querySelector("header").prepend(el('<svg class="setup__mark" aria-hidden="true" viewBox="0 0 96 96" fill="currentColor"><path d="M0 0h96v44H0zM0 52h44v44H0zM52 52h44a44 44 0 0 1-44 44z"/></svg>'));
    if (line) { const text = el('<p class="type-title text-secondary"></p>'); text.textContent = line; page.querySelector("header").append(text); }
    if (version) { const text = el('<p class="type-caption text-secondary"></p>'); text.textContent = version; page.querySelector("header").append(text); }
    page.querySelector(".setup__content").append(...content);

    const foot = el('<div class="setup__foot"></div>');
    if (!welcome && !choosingLanguage) {
      const steps = PAGES.length - 2;
      const progress = el(`<div class="setup__steps" role="img" aria-label="Step ${step} of ${steps}"></div>`);
      progress.append(...Array.from({ length: steps }, (_, index) => { const bar = el("<span></span>"); bar.toggleAttribute("data-on", index < step); return bar; }));
      foot.append(progress);
    }
    const bar = el('<div class="dialog__actions"></div>');
    bar.append(...actions.map(([label, act, outlined]) => {
      const button = el(`<button class="button${outlined ? " button--outlined" : ""}" type="button"></button>`);
      button.textContent = label;
      button.addEventListener("click", act);
      return button;
    }));
    if (actions.length) foot.append(bar);
    if (quiet) {
      const row = el('<div class="setup__quiet"></div>');
      row.append(...quiet.map((label) => { const button = el('<button class="text-button" type="button"></button>'); button.textContent = label; return button; }));
      foot.append(row);
    }
    surface.replaceChildren(page, foot);
    window.brisePivot.fit(page.querySelector("h1"));
  }

  const once = (element, name) => new Promise((resolve) => {
    if (!motionAllowed()) { resolve(); return; }
    element.classList.add(name);
    setTimeout(() => { element.classList.remove(name); resolve(); }, duration("--motion-duration-turnstile"));
  });

  let turning = false;
  async function turn(to) {
    if (turning) return;
    turning = true;
    await once(surface.querySelector(".setup__page"), "turnstile-out");
    step = to;
    draw();
    turning = false;
    await once(surface.querySelector(".setup__page"), "turnstile-in");
  }
  function next() { turn(step + 1); }

  async function finish() {
    await once(surface, "turnstile-out");
    close();
    await window.briseHome.enter();
  }

  function close() {
    surface.hidden = true;
    delete screen.dataset.cover;
  }

  async function start() {
    step = 0; choosingLanguage = false; network = null; lock = null; location = false;
    await window.brise.goHome();
    document.dispatchEvent(new CustomEvent("brise:home-target"));
    surface.hidden = false;
    screen.dataset.cover = "setup";
    draw();
  }

  onBack(() => {
    if (surface.hidden) return false;
    if (choosingLanguage) { choosingLanguage = false; draw(); } else if (step > 0) turn(step - 1);
    return true;   // there is nothing behind the first page
  });
  document.querySelector("#start-setup").addEventListener("click", start);
  window.briseSetup = { start, go: (to) => { step = to; draw(); } };
})();
