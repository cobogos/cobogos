// The pages of Home beside the Tile Grid: the Shelf (universal search) on the
// left and the App List (every app, alphabetically) on the right.

(() => {
  const { openApp, hasApp, motionAllowed, duration, onBack } = window.brise;
  // The status bar sits on the wallpaper only over the Tile Grid, and only until the Tiles go up behind it.
  const screenOfPhone = document.querySelector(".device__screen");
  const sideways = document.querySelector(".home__pages");
  const tilesPage = document.querySelector(".home__page--tiles");
  const upwards = tilesPage.querySelector(".home__scroll");
  upwards.addEventListener("scroll", () => screenOfPhone.toggleAttribute("data-under", upwards.scrollTop > 0), { passive: true });
  sideways.addEventListener("scroll", () => {
    screenOfPhone.toggleAttribute("data-aside", Math.abs(sideways.scrollLeft - tilesPage.offsetLeft) > sideways.clientWidth / 2);
  }, { passive: true });

  const { isPinned, pin, unpin, leaveArranging, icon } = window.briseHome;
  const pages = document.querySelector("#home-pages");
  const list = document.querySelector("#app-list");
  const search = document.querySelector("#shelf-search");
  const results = document.querySelector("#shelf-results");
  const appCommands = document.querySelector("#app-commands");
  const GRID = 1;
  let page = GRID;
  let selectedApp = null;

  const APPS = [
    ["browser", "Browser", "browser"], ["calculator", "Calculator", "calculator"], ["calendar", "Calendar", "calendar"], ["camera", "Camera", "camera"],
    ["clock", "Clock", "clock"], ["contacts", "Contacts", "contact"], ["files", "Files", "files"], ["maps", "Maps", "maps"],
    ["messages", "Messages", "message"], ["music", "Music", "music"], ["notes", "Notes", "note"], ["phone", "Phone", "phone"],
    ["photos", "Photos", "photo"], ["settings", "Settings", "gear"], ["sample", "Sample", "grid"], ["timer", "Timer", "timer"],
    ["weather", "Weather", "weather"], ["workout", "Workout", "workout"],
  ].map(([id, name, glyph]) => ({ id, name, icon: glyph }));
  const PEOPLE = ["Ana", "Bruno", "Carla"];
  const SETTINGS = ["Accent", "Corner style", "Grid density", "Motion level", "System navigation", "Theme"];

  // ---- paging

  function goTo(index, smooth = true) {
    page = index;
    pages.scrollTo({ left: index * pages.clientWidth, behavior: smooth && motionAllowed() ? "smooth" : "auto" });
  }

  pages.addEventListener("scroll", () => {
    const now = Math.round(pages.scrollLeft / Math.max(1, pages.clientWidth));
    if (now !== page) { page = now; leaveArranging(); clearSelection(); }
  }, { passive: true });

  document.querySelectorAll("[data-page]").forEach((button) => button.addEventListener("click", () => goTo(Number(button.dataset.page))));
  document.addEventListener("brise:home", () => {
    goTo(GRID);
    pages.querySelector(".home__scroll").scrollTo({ top: 0, behavior: motionAllowed() ? "smooth" : "auto" });
  });
  // The home action is about to show Home: it will land on the Tile Grid.
  document.addEventListener("brise:home-target", () => { page = GRID; });
  // A hidden surface loses its scroll position, so Home returns to the page it was on.
  document.addEventListener("brise:surface", (event) => { if (event.detail === "home") goTo(page, false); });
  onBack(() => {
    if (clearSelection()) return true;
    if (window.brise.foreground() === "home" && page !== GRID) { goTo(GRID); return true; }
    return false;
  });

  // ---- App List

  function row(app, { plain = false, detail = "" } = {}) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "app-row";
    button.dataset.app = app.id || "";
    button.innerHTML = `<span class="app-row__icon${plain ? " app-row__icon--plain" : ""}">${icon(app.icon, "")}</span>`
      + `<span class="app-row__text"><span class="type-title"></span>${detail ? '<span class="type-caption text-secondary"></span>' : ""}</span>`;
    button.querySelector(".type-title").textContent = app.name;
    if (detail) button.querySelector(".type-caption").textContent = detail;
    return button;
  }

  function renderList() {
    const title = document.createElement("h1");
    title.className = "type-display";
    title.textContent = "apps";
    list.replaceChildren(title);
    let letter = "";
    for (const app of APPS) {
      if (app.name[0] !== letter) {
        letter = app.name[0];
        const header = document.createElement("p");
        header.className = "app-letter type-pivot";
        header.dataset.letter = letter.toLowerCase();
        header.textContent = letter.toLowerCase();
        list.append(header);
      }
      const button = row(app);
      if (selectedApp === app.id) button.dataset.selected = "";
      list.append(button);
    }
    const app = APPS.find((candidate) => candidate.id === selectedApp);
    appCommands.hidden = !app;
    if (app) appCommands.querySelector("[data-label]").textContent = isPinned(app.id) ? "Unpin from Tile Grid" : "Pin to Tile Grid";
  }

  // The alphabet at the side: tap or slide along it to jump to a letter.
  const rail = document.querySelector("#app-rail");
  const letters = new Set(APPS.map((app) => app.name[0].toLowerCase()));
  rail.replaceChildren(...[..."abcdefghijklmnopqrstuvwxyz"].map((letter) => {
    const mark = document.createElement("span");
    mark.className = "type-caption";
    mark.textContent = letter;
    mark.dataset.letter = letter;
    if (letters.has(letter)) mark.dataset.has = "";
    return mark;
  }));

  function jumpTo(letter) {
    const header = list.querySelector(`.app-letter[data-letter="${letter}"]`);
    if (header) list.scrollTo({ top: header.offsetTop - list.offsetTop - 8, behavior: motionAllowed() ? "smooth" : "auto" });
  }

  function railLetterAt(y) {
    const marks = [...rail.children];
    const hit = marks.find((mark) => { const box = mark.getBoundingClientRect(); return y >= box.top && y <= box.bottom; });
    return hit && hit.dataset.has !== undefined ? hit.dataset.letter : null;
  }

  let sliding = false;
  rail.addEventListener("pointerdown", (event) => { sliding = true; rail.setPointerCapture(event.pointerId); const letter = railLetterAt(event.clientY); if (letter) jumpTo(letter); });
  rail.addEventListener("pointermove", (event) => { if (!sliding) return; const letter = railLetterAt(event.clientY); if (letter) jumpTo(letter); });
  const stopSliding = () => { sliding = false; };
  rail.addEventListener("pointerup", stopSliding);
  rail.addEventListener("pointercancel", stopSliding);

  function clearSelection() {
    if (!selectedApp) return false;
    selectedApp = null;
    renderList();
    return true;
  }

  // Holding an app selects it, the same gesture as holding a Tile.
  let hold = null;
  list.addEventListener("pointerdown", (event) => {
    const button = event.target.closest(".app-row");
    if (!button) return;
    hold = { id: button.dataset.app, x: event.clientX, y: event.clientY, fired: false };
    hold.timer = setTimeout(() => { if (hold) { hold.fired = true; selectedApp = hold.id; renderList(); } }, duration("--motion-duration-hold"));
  });
  list.addEventListener("pointermove", (event) => {
    if (hold && Math.hypot(event.clientX - hold.x, event.clientY - hold.y) > 8) { clearTimeout(hold.timer); hold = null; }
  });
  const release = () => { if (hold) clearTimeout(hold.timer); };
  list.addEventListener("pointerup", release);
  list.addEventListener("pointercancel", () => { release(); hold = null; });

  list.addEventListener("click", (event) => {
    const fired = hold?.fired;
    hold = null;
    if (fired) return;                                    // the hold selected it
    const button = event.target.closest(".app-row");
    if (!button) { clearSelection(); return; }
    if (selectedApp) { selectedApp = button.dataset.app; renderList(); return; }
    if (hasApp(button.dataset.app)) openApp(button.dataset.app);
  });
  list.addEventListener("keydown", (event) => {
    const button = event.target.closest(".app-row");
    if (button && event.key === " ") { event.preventDefault(); selectedApp = selectedApp === button.dataset.app ? null : button.dataset.app; renderList(); list.querySelector(`[data-app="${button.dataset.app}"]`)?.focus(); }
    if (event.key === "Escape") clearSelection();
  });

  appCommands.addEventListener("click", () => {
    const app = APPS.find((candidate) => candidate.id === selectedApp);
    if (!app) return;
    if (isPinned(app.id)) unpin(app.id); else pin(app);
    renderList();
  });

  // ---- Shelf: one search over apps, people, and settings

  function renderResults() {
    const query = search.value.trim().toLowerCase();
    results.replaceChildren();
    const matches = (text) => text.toLowerCase().includes(query);
    const groups = query
      ? [
          ["Apps", APPS.filter((app) => matches(app.name)).map((app) => row(app))],
          ["People", PEOPLE.filter(matches).map((name) => row({ name, icon: "contact" }, { plain: true, detail: "Contact" }))],
          ["Settings", SETTINGS.filter(matches).map((name) => row({ name, icon: "gear" }, { plain: true, detail: "Setting" }))],
        ]
      : [["Recent", ["messages", "music", "notes"].map((id) => row(APPS.find((app) => app.id === id)))]];
    let any = false;
    for (const [title, rows] of groups) {
      if (!rows.length) continue;
      any = true;
      const heading = document.createElement("p");
      heading.className = "shelf__group type-overline";
      heading.textContent = title;
      results.append(heading, ...rows);
    }
    if (!any) {
      const none = document.createElement("p");
      none.className = "type-body text-secondary";
      none.textContent = "Nothing found";
      results.append(none);
    }
  }

  search.addEventListener("input", renderResults);
  search.addEventListener("keydown", (event) => {
    if (event.key === "Enter") results.querySelector(".app-row")?.click();
  });
  results.addEventListener("click", (event) => {
    const button = event.target.closest(".app-row");
    if (button && hasApp(button.dataset.app)) openApp(button.dataset.app);
  });

  renderList();
  renderResults();
  goTo(GRID, false);
})();
