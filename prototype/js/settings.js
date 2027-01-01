// Settings: a root of categories with search, each category as a Pivot, and a system
// dialog. Personalization is here; the other categories are in settings-pages.js.

(() => {
  const { onBack, motionAllowed } = window.brise;
  const { icon } = window.briseHome;
  const root = document.documentElement;
  const surface = document.querySelector('main.app[data-app="settings"]');
  const scrim = document.querySelector("#dialog-scrim");

  const glyph = (name) => window.briseIcon(name);

  const CATEGORIES = [
    ["network", "Network", "Wi-Fi, mobile data, hotspot"],
    ["personal", "Personalization", "Theme, colors, Home, sounds"],
    ["display", "Display", "Brightness, text size, timeout"],
    ["bell", "Notifications", "Per app, do not disturb"],
    ["apps", "Apps", "Installed apps, defaults"],
    ["battery", "Battery", "Usage, battery saver"],
    ["privacy", "Privacy", "Screen lock, permissions, emergency"],
    ["accessibility", "Accessibility", "Seeing, hearing, touch"],
    ["system", "System", "Navigation, updates, storage"],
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
      // A setting is found by its own name too, and opens where it is.
      if (wanted) list.append(...everything().filter(({ name }) => name.toLowerCase().includes(wanted)).map(({ id, at, name, where }) => {
        const row = el('<button class="setting-row" type="button"><span class="setting-row__text"><span class="type-title"></span><span class="type-caption text-secondary"></span></span></button>');
        row.querySelector(".type-title").textContent = name;
        row.querySelector(".type-caption").textContent = where;
        row.addEventListener("click", () => open(id, at));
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

  // Any picture of the user's, beside the ones that come with the system. It stays in the page,
  // and lasts as long as the visit.
  function ownPicture() {
    const cell = el(`<label class="wallpapers__one wallpapers__one--own">${glyph("photo")}<span class="type-caption">Your picture</span><input type="file" accept="image/*" aria-label="Choose a picture"></label>`);
    const chosen = root.style.getPropertyValue("--wallpaper");
    if (chosen) { cell.dataset.chosen = ""; cell.style.backgroundImage = chosen; }
    cell.querySelector("input").addEventListener("change", (event) => { if (event.target.files[0]) window.brisePicture(event.target.files[0]); });
    return cell;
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
      const opacity = el('<label class="slider"><span class="type-title">Tile transparency</span><input type="range" min="0" max="100" step="1"></label>');
      const panelSlider = document.querySelector("#opacity");
      const input = opacity.querySelector("input");
      input.value = panelSlider.value;
      input.addEventListener("input", () => { panelSlider.value = input.value; panelSlider.dispatchEvent(new Event("input", { bubbles: true })); });
      const reset = el('<button class="setting-row" type="button"><span class="setting-row__text"><span class="type-title">Reset the Tile Grid</span><span class="type-caption text-secondary">Back to the factory arrangement</span></span></button>');
      reset.addEventListener("click", async () => {
        const yes = await ask({ title: "Reset the Tile Grid?", text: "Your arrangement, sizes, and colors will be lost.", confirm: "Reset" });
        if (yes) window.briseHome.reset();
      });
      const wallpaper = el('<div class="setting-group"><p class="type-title">Wallpaper</p><div class="wallpapers"></div></div>');
      wallpaper.querySelector(".wallpapers").append(...[...document.querySelectorAll('.panel input[name="wallpaper"]')].map(({ value, nextElementSibling }) => {
        const button = el('<button class="wallpapers__one" type="button"></button>');
        button.style.backgroundImage = `url(wallpapers/${value}.jpg)`;
        button.setAttribute("aria-label", nextElementSibling.textContent);
        button.setAttribute("aria-pressed", String(root.dataset.wallpaper === value && !root.style.getPropertyValue("--wallpaper")));
        button.addEventListener("click", () => { window.brisePicture(null); setPreference("wallpaper", value); });
        return button;
      }), ownPicture());
      return [wallpaper, choiceGroup("Where the wallpaper is", "place", [["behind", "Behind the Tiles"], ["inside", "Inside the Tiles"]]), choiceGroup("Grid density", "density", [["four", "Four"], ["six", "Six"]]), opacity, reset];
    }],
    // The sound of each app is sample content: it makes this section long enough to scroll.
    ["sound", "Sounds", () => [
      el('<div class="setting-group"><p class="type-title">Ringtone</p><p class="type-caption text-secondary">Brise</p></div>'),
      el('<div class="setting-group"><p class="type-title">Notification</p><p class="type-caption text-secondary">Brise</p></div>'),
      el('<div class="setting-group"><p class="type-title">Interface sounds</p><p class="type-caption text-secondary">On</p></div>'),
      ...["Calendar", "Clock", "Mail", "Messages", "Music", "Phone", "Workout"].map((app) => el(`<div class="setting-group"><p class="type-title">${app}</p><p class="type-caption text-secondary">Brise</p></div>`)),
    ]],
  ];

  const PAGES = { personal: PERSONAL, ...window.briseSettingsPages({ el, choiceGroup, ask, open }) };

  // Every setting by its name, and the section it is in: what search looks through.
  let index = null;
  const everything = () => (index ??= CATEGORIES.flatMap(([id, category]) => PAGES[id].flatMap(([, label, content], at) =>
    content().flatMap((node) => [...node.querySelectorAll(".type-title")]).map((name) => ({ id, at, name: name.textContent, where: PAGES[id].length > 1 && label !== category ? `${category}, ${label}` : category })))));

  function renderCategory(id) {
    const [, name] = CATEGORIES.find(([key]) => key === id);
    const sections = PAGES[id];
    section = Math.min(section, sections.length - 1);
    // Changing a preference draws the category again: each section stays where it was scrolled to.
    const scrolled = surface.dataset.category === id ? [...surface.querySelectorAll(".pivot__page")].map((page) => page.scrollTop) : [];
    surface.dataset.category = id;
    window.brisePivot.build(surface, { overline: "Settings", title: name.toLowerCase(), sections, section, scrolled, onSection: (index) => { section = index; } });
  }

  function render() {
    if (view === "root") renderRoot(); else renderCategory(view);
  }

  function open(id, at = 0) { view = id; section = at; render(); }

  onBack(() => {
    if (window.brise.foreground() !== "settings" || view === "root") return false;
    view = "root";
    render();
    return true;
  });
  // The panel beside the phone changes the same preferences, so Settings follows it.
  document.querySelector(".panel").addEventListener("change", () => { if (window.brise.foreground() === "settings") render(); });
  document.addEventListener("brise:surface", (event) => { if (event.detail === "settings") render(); });

  window.briseSettings = { open };
  render();
})();
