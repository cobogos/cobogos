// Settings: a root of categories with search, one category built as a Pivot
// (Personalization, whose controls are the real preferences), and a system dialog.

(() => {
  const { onBack, motionAllowed } = window.brise;
  const { icon } = window.briseHome;
  const root = document.documentElement;
  const surface = document.querySelector('main.app[data-app="settings"]');
  const scrim = document.querySelector("#dialog-scrim");

  const GLYPHS = {
    network: "M2 9a15 15 0 0 1 20 0M5.5 12.5a10 10 0 0 1 13 0M9 16a5 5 0 0 1 6 0M12 19.5h.01",
    personal: "M12 4c3 4 5 6.5 5 9a5 5 0 0 1-10 0c0-2.5 2-5 5-9z",
    display: "M4 5h16v11H4zM9 20h6M12 16v4",
    bell: "M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 20h4",
    apps: "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z",
    battery: "M3 8h16v8H3zM21 11v2",
    system: "M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM12 3v3M12 18v3M3 12h3M18 12h3",
    about: "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 11v5M12 8h.01",
    theme: "M12 4a8 8 0 1 0 0 16zM12 4a8 8 0 0 1 0 16",
    home: "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z",
    sound: "M5 10v4h3l4 4V6l-4 4zM15.5 9a4 4 0 0 1 0 6",
  };
  const glyph = (name) => `<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="${GLYPHS[name]}"/></svg>`;

  const CATEGORIES = [
    ["network", "Network", "Wi-Fi, mobile data, hotspot"],
    ["personal", "Personalization", "Theme, colors, Home, sounds"],
    ["display", "Display", "Brightness, text size, timeout"],
    ["bell", "Notifications", "Per app, do not disturb"],
    ["apps", "Apps", "Installed apps, defaults"],
    ["battery", "Battery", "Usage, battery saver"],
    ["system", "System", "Navigation, language, updates"],
    ["about", "About", "CobogOS 1.0 Olinda"],
  ];
  const ACCENTS = [["cobogo", "Cobogó"], ["cobalto", "Cobalto"], ["anil", "Anil"], ["acai", "Açaí"], ["pitanga", "Pitanga"], ["urucum", "Urucum"],
    ["caramelo", "Caramelo"], ["ipe", "Ipê"], ["mata", "Mata"], ["jade", "Jade"], ["mare", "Maré"], ["grafite", "Grafite"]];

  let view = "root";       // "root", or a category id
  let section = 0;         // the Pivot section shown in a category

  const el = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };

  // A preference is changed through the prototype's own panel, so both stay in step.
  function setPreference(name, value) {
    document.querySelector(`.panel input[name="${name}"][value="${value}"]`)?.click();
    render();
  }

  // ---- the system dialog

  function ask({ title, text, confirm }) {
    return new Promise((resolve) => {
      scrim.querySelector("#dialog-title").textContent = title;
      scrim.querySelector("#dialog-text").textContent = text;
      const yes = scrim.querySelector("#dialog-confirm");
      const no = scrim.querySelector("#dialog-cancel");
      yes.textContent = confirm;
      scrim.hidden = false;
      no.focus();
      const done = (answer) => { scrim.hidden = true; yes.onclick = no.onclick = null; resolve(answer); };
      yes.onclick = () => done(true);
      no.onclick = () => done(false);
    });
  }
  scrim.addEventListener("keydown", (event) => { if (event.key === "Escape") scrim.querySelector("#dialog-cancel").click(); });
  onBack(() => { if (scrim.hidden) return false; scrim.querySelector("#dialog-cancel").click(); return true; });

  // ---- root: categories, with search

  function renderRoot(query = "") {
    delete surface.dataset.category;
    surface.replaceChildren(
      el('<header><h1 class="type-display">settings</h1></header>'),
      el('<input class="field" type="search" placeholder="Search settings" autocomplete="off" aria-label="Search settings">'),
      el('<div class="settings__list"></div>'));
    const input = surface.querySelector("input");
    const list = surface.querySelector(".settings__list");
    input.value = query;
    const fill = () => {
      const wanted = input.value.trim().toLowerCase();
      list.replaceChildren(...CATEGORIES.filter(([, name, detail]) => `${name} ${detail}`.toLowerCase().includes(wanted)).map(([id, name, detail]) => {
        const row = el(`<button class="setting-row" type="button">${glyph(id)}<span class="setting-row__text"><span class="type-title"></span><span class="type-caption text-secondary"></span></span></button>`);
        row.querySelector(".type-title").textContent = name;
        row.querySelector(".type-caption").textContent = detail;
        row.addEventListener("click", () => open(id));
        return row;
      }));
      if (!list.children.length) list.append(el('<p class="type-body text-secondary">Nothing found</p>'));
    };
    input.addEventListener("input", fill);
    fill();
  }

  // ---- a category: a Pivot of at most four sections

  function choiceGroup(label, name, options) {
    const group = el('<div class="setting-group"><p class="type-title"></p><div class="choices"></div></div>');
    group.querySelector("p").textContent = label;
    const current = root.dataset[name];
    group.querySelector(".choices").append(...options.map(([value, text]) => {
      const button = el('<button class="choice" type="button"></button>');
      button.textContent = text;
      button.setAttribute("aria-pressed", String(current === value));
      button.addEventListener("click", () => setPreference(name, value));
      return button;
    }));
    return group;
  }

  const PERSONAL = [
    ["theme", "Theme", () => [
      choiceGroup("Theme", "theme", [["dark", "Dark"], ["light", "Light"]]),
      choiceGroup("Corner style", "corner", [["classic", "Classic"], ["soft", "Soft"], ["modern", "Modern"]]),
      choiceGroup("Motion", "motion", [["full", "Full"], ["reduced", "Reduced"]]),
    ]],
    ["personal", "Colors", () => {
      const group = el('<div class="setting-group"><p class="type-title">Accent</p><p class="type-caption text-secondary"></p><div class="choices"></div></div>');
      group.querySelector(".type-caption").textContent = ACCENTS.find(([id]) => id === root.dataset.accent)?.[1] || "";
      group.querySelector(".choices").append(...ACCENTS.map(([id, name]) => {
        const button = el('<button class="choice choice--swatch" type="button"></button>');
        button.style.setProperty("--swatch", `var(--color-palette-${id}-fill)`);
        button.setAttribute("aria-label", name);
        button.setAttribute("aria-pressed", String(root.dataset.accent === id));
        button.addEventListener("click", () => setPreference("accent", id));
        return button;
      }));
      return [group];
    }],
    ["home", "Home", () => {
      const opacity = el('<label class="slider"><span class="type-title">Tile opacity</span><input type="range" min="0" max="100" step="1"></label>');
      const panelSlider = document.querySelector("#opacity");
      const input = opacity.querySelector("input");
      input.value = panelSlider.value;
      input.addEventListener("input", () => { panelSlider.value = input.value; panelSlider.dispatchEvent(new Event("input", { bubbles: true })); });
      const reset = el('<button class="setting-row" type="button"><span class="setting-row__text"><span class="type-title">Reset the Tile Grid</span><span class="type-caption text-secondary">Back to the factory arrangement</span></span></button>');
      reset.addEventListener("click", async () => {
        const yes = await ask({ title: "Reset the Tile Grid?", text: "Your arrangement, sizes, and colors will be lost.", confirm: "Reset" });
        if (yes) window.briseHome.reset();
      });
      return [choiceGroup("Grid density", "density", [["four", "Four"], ["six", "Six"]]), opacity, reset];
    }],
    // The sound of each app is sample content: it makes this section long enough to scroll.
    ["sound", "Sounds", () => [
      el('<div class="setting-group"><p class="type-title">Ringtone</p><p class="type-caption text-secondary">Brise</p></div>'),
      el('<div class="setting-group"><p class="type-title">Notification</p><p class="type-caption text-secondary">Brise</p></div>'),
      el('<div class="setting-group"><p class="type-title">Interface sounds</p><p class="type-caption text-secondary">On</p></div>'),
      ...["Calendar", "Clock", "Mail", "Messages", "Music", "Phone", "Workout"].map((app) => el(`<div class="setting-group"><p class="type-title">${app}</p><p class="type-caption text-secondary">Brise</p></div>`)),
    ]],
  ];

  // A page title always fits the screen. It starts at the Display size and steps
  // down, never below the Pivot size, until the whole word shows.
  function fit(title) {
    const floor = parseFloat(getComputedStyle(root).getPropertyValue("--type-pivot-font-size"));
    title.style.whiteSpace = "nowrap";
    title.style.fontSize = "";
    let size = parseFloat(getComputedStyle(title).fontSize);
    while (title.scrollWidth > title.clientWidth && size > floor) {
      size -= 2;
      title.style.fontSize = `${size}px`;
    }
  }

  // As a section scrolls, the title shrinks from its own size to the Pivot size and the line
  // above it and the icons of the sections fade, following the finger. The full title is back when the section is at its top.
  function shrinkTitle(head, pages) {
    const token = (name) => parseFloat(getComputedStyle(root).getPropertyValue(name));
    const title = head.querySelector("h1");
    const size = parseFloat(getComputedStyle(title).fontSize);
    const small = token("--type-pivot-font-size");
    const line = small * token("--type-pivot-line-height");
    const range = head.querySelector("header").offsetHeight + token("--space-5") - line - token("--space-2")
      + head.querySelector(".pivot__tab svg").getBoundingClientRect().height + token("--space-1");   // the icons leave too
    const set = (name, value) => { head.style.setProperty(name, value); pages.style.setProperty(name, value); };
    set("--range", `${range}px`);
    set("--rise", `${title.offsetTop - (line - small) / 2}px`);
    set("--small", small / size);
    const follow = () => {
      const progress = (page) => {
        const scrolled = Math.min(1, Math.max(0, (page?.scrollTop ?? 0) / range));
        return motionAllowed() ? scrolled : Math.floor(scrolled);   // with reduced motion, all at once
      };
      // Between two sections, the title is between what each of them asks for.
      const at = pages.scrollLeft / Math.max(1, pages.clientWidth);
      const left = Math.floor(at);
      const here = progress(pages.children[left]);
      const next = progress(pages.children[left + 1]);
      const between = motionAllowed() ? at - left : Math.round(at - left);
      set("--collapse", here + (next - here) * between);
    };
    // A page's own scroll does not bubble, so it is caught on the way down.
    pages.addEventListener("scroll", follow, { passive: true, capture: true });
    follow();
  }

  function renderCategory(id) {
    const [, name] = CATEGORIES.find(([key]) => key === id);
    const sections = id === "personal" ? PERSONAL : [["about", "General", () => [el('<p class="type-body text-secondary">This category is not part of the prototype.</p>')]]];
    section = Math.min(section, sections.length - 1);
    // Changing a preference draws the category again: each section stays where it was scrolled to.
    const scrolled = surface.dataset.category === id ? [...surface.querySelectorAll(".pivot__page")].map((page) => page.scrollTop) : [];
    surface.dataset.category = id;
    surface.replaceChildren(
      el('<div class="pivot-head"><header><p class="type-overline">Settings</p><h1 class="type-display"></h1></header><div class="pivot" role="tablist"></div></div>'),
      el('<div class="pivot__pages"></div>'));
    const title = surface.querySelector("h1");
    title.textContent = name.toLowerCase();
    fit(title);
    const tabs = surface.querySelector(".pivot");
    const pages = surface.querySelector(".pivot__pages");
    sections.forEach(([glyphName, label, build], index) => {
      const tab = el(`<button class="pivot__tab type-caption" type="button" role="tab">${glyph(glyphName)}<span></span></button>`);
      tab.querySelector("span").textContent = label;
      tab.setAttribute("aria-selected", String(index === section));
      tab.addEventListener("click", () => { section = index; pages.scrollTo({ left: index * pages.clientWidth, behavior: motionAllowed() ? "smooth" : "auto" }); mark(); });
      tabs.append(tab);
      const page = el('<div class="pivot__page" role="tabpanel"></div>');
      page.append(...build());
      pages.append(page);
    });
    tabs.hidden = sections.length < 2;
    const mark = () => [...tabs.children].forEach((tab, index) => tab.setAttribute("aria-selected", String(index === section)));
    // Swiping sideways switches section, and the tabs follow.
    pages.addEventListener("scroll", () => {
      const now = Math.round(pages.scrollLeft / Math.max(1, pages.clientWidth));
      if (now !== section) { section = now; mark(); }
    }, { passive: true });
    pages.scrollTo({ left: section * pages.clientWidth, behavior: "auto" });
    scrolled.forEach((top, index) => { pages.children[index].scrollTop = top; });
    // Without a layout there is nothing to measure: showing Settings renders it again.
    if (pages.clientWidth) shrinkTitle(surface.querySelector(".pivot-head"), pages);
  }

  function render() {
    if (view === "root") renderRoot(); else renderCategory(view);
  }

  function open(id) { view = id; section = 0; render(); }

  onBack(() => {
    if (window.brise.foreground() !== "settings" || view === "root") return false;
    view = "root";
    render();
    return true;
  });
  // The panel beside the phone changes the same preferences, so Settings follows it.
  document.querySelector(".panel").addEventListener("change", () => { if (window.brise.foreground() === "settings") render(); });
  document.addEventListener("brise:surface", (event) => { if (event.detail === "settings") render(); });

  window.briseSettings = { open: (id) => { open(id); } };
  render();
})();
