// Home: the Tile Grid. The system draws every Tile from data, in one of eight
// Tile Templates, and the user arranges the grid by holding and dragging.

(() => {
  const { openApp, hasApp, motionAllowed, duration, onBack } = window.brise;
  const { layoutOf, nearest, dropped, resized, withoutEmptyRows } = window.brisePlacement;
  const root = document.documentElement;
  const grid = document.querySelector("#tile-grid");
  const commands = document.querySelector("#tile-commands");
  const colors = document.querySelector("#tile-colors");
  const KEY = "cobogos.prototype.tiles.v3";

  const SIZES = ["small", "medium", "wide", "large"];
  // The Tile Sizes each Tile Template exists in.
  const TEMPLATE_SIZES = {
    icon: ["small", "medium", "wide", "large"],
    count: ["small", "medium", "wide"],
    text: ["medium", "wide", "large"],
    value: ["small", "medium", "wide"],
    image: ["small", "medium", "wide", "large"],
    media: ["medium", "wide", "large"],
    progress: ["medium", "wide"],
    list: ["wide", "large"],
  };
  const ACCENTS = ["cobogo", "cobalto", "anil", "acai", "pitanga", "urucum", "caramelo", "ipe", "mata", "jade", "mare", "grafite"];

  const ICON_CHOICES = ["message", "note", "music", "calendar", "photo", "weather", "timer", "workout", "phone", "camera", "gear", "grid"];

  const DEFAULT_TILES = [
    { id: "music", app: "music", name: "Music", icon: "music", size: "wide", template: "media", title: "Meant to Live", line: "Switchfoot", playing: true },
    { id: "messages", app: "messages", name: "Messages", icon: "message", size: "medium", template: "text", count: 3,
      lines: ["Ana: be there in ten minutes", "Bruno: did you see the new build?", "Carla: 2 new messages"] },
    { id: "workout", name: "Workout", icon: "workout", size: "medium", template: "progress", label: "Bench press", step: 3, steps: 4, actions: ["Done", "Skip"] },
    { id: "phone", name: "Phone", icon: "phone", size: "small", template: "count", count: 2 },
    { id: "camera", name: "Camera", icon: "camera", size: "small", template: "icon" },
    { id: "timer", name: "Timer", icon: "timer", size: "small", template: "value", seconds: 272, running: true, action: "Pause" },
    { id: "settings", app: "settings", name: "Settings", icon: "gear", size: "small", template: "icon" },
    { id: "calendar", name: "Calendar", icon: "calendar", size: "large", template: "list",
      rows: [["Design review", "2 to 3 pm"], ["Lunch with Ana", "12:30"], ["Gym", "6 pm"], ["Call home", "8 pm"], ["Read", "10 pm"]] },
    { id: "weather", name: "Weather", icon: "weather", size: "medium", template: "value", value: "19°", label: "Clear sky" },
    { id: "photos", name: "Photos", icon: "photo", size: "medium", template: "image" },
    { id: "notes", app: "notes", name: "Notes", icon: "note", size: "small", template: "icon" },
    { id: "sample", app: "sample", name: "Sample", icon: "grid", size: "small", template: "icon" },
  ];

  let tiles = load();
  let selected = null;       // id of the held Tile while arranging
  let lineIndex = 0;

  function load() {
    try {
      const saved = JSON.parse(localStorage.getItem(KEY));
      if (Array.isArray(saved) && saved.length) return saved;
    } catch { /* fall through to the defaults */ }
    return structuredClone(DEFAULT_TILES);
  }

  function save() {
    try { localStorage.setItem(KEY, JSON.stringify(tiles)); } catch { /* the arrangement still holds for this visit */ }
  }

  const density = () => (root.dataset.density === "six" ? 6 : 4);
  const escape = (text) => String(text).replace(/[&<>"]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c]));
  const icon = (name, cls = "tile__icon") => window.briseIcon(name, { cls, weight: 1.6 });
  const clock = (seconds) => `${String(Math.floor(seconds / 60)).padStart(2, "0")}:${String(seconds % 60).padStart(2, "0")}`;
  const footer = (tile, extra = "") => `<span class="tile__footer"><span class="tile__name type-caption">${escape(tile.name)}</span>${extra}</span>`;

  // The template actually drawn: a static Tile is always Icon, and at Grid Density
  // six a Small tile cannot hold a value.
  function effectiveTemplate(tile) {
    if (tile.static || tile.quiet) return "icon";
    if (tile.template === "value" && tile.size === "small" && density() === 6) return "icon";
    return tile.template;
  }

  function lineLimit(size) {
    const limit = { medium: 2, wide: 3, large: 5 }[size] || 0;
    return Math.max(1, density() === 6 ? limit - 1 : limit);
  }

  function body(tile) {
    const template = effectiveTemplate(tile);
    const small = tile.size === "small";
    switch (template) {
      case "count":
        return small
          ? `<span class="tile__center">${icon(tile.icon)}</span><span class="tile__badge type-caption tile__private">${tile.count}</span>`
          : `<span class="tile__center">${icon(tile.icon)}</span>${footer(tile, `<span class="tile__count tile__private">${tile.count}</span>`)}`;
      case "text": {
        const lines = tile.lines.slice(lineIndex % tile.lines.length).concat(tile.lines).slice(0, lineLimit(tile.size));
        return `<span class="tile__lines tile__private tile__flip">${lines.map((line) => `<span class="tile__line type-caption">${escape(line)}</span>`).join("")}</span>`
          + footer(tile, `<span class="tile__count tile__private">${tile.count}</span>`);
      }
      case "value": {
        const value = tile.seconds !== undefined ? clock(tile.seconds) : tile.value;
        const label = tile.label || tile.name;
        if (small) return `<span class="tile__center tile__private"><span class="tile__value">${escape(value)}</span><span class="type-caption">${escape(label)}</span></span>`;
        const action = tile.action ? `<span class="tile__actions"><button class="tile__action" type="button" data-act="toggle">${tile.running ? "Pause" : "Resume"}</button></span>` : "";
        return `<span class="tile__private"><span class="tile__value">${escape(value)}</span><br><span class="type-caption">${escape(label)}</span></span>${action || ""}${footer(tile)}`;
      }
      case "image":
        return `<span class="tile__image" aria-hidden="true"></span>${small ? "" : footer(tile)}`;
      case "media": {
        const toggle = `<button class="tile__action" type="button" data-act="toggle" aria-label="${tile.playing ? "Pause" : "Play"}">${icon(tile.playing ? "pause" : "play", "")}</button>`;
        const previous = `<button class="tile__action" type="button" data-act="prev" aria-label="Previous">${icon("prev", "")}</button>`;
        const next = `<button class="tile__action" type="button" data-act="next" aria-label="Next">${icon("next", "")}</button>`;
        // Medium: the artwork fills the Tile, with one action over it.
        if (tile.size === "medium") return `<span class="tile__art tile__art--fill" aria-hidden="true"></span><span class="tile__actions">${toggle}</span>`;
        // At Grid Density six every limit drops by one: two actions instead of three.
        const actions = density() === 6 && tile.size === "wide" ? toggle + next : previous + toggle + next;
        return `<span class="tile__media"><span class="tile__art" aria-hidden="true"></span><span class="tile__media-text"><span class="type-body tile__private tile__name">${escape(tile.title)}</span><span class="type-caption tile__private tile__name">${escape(tile.line)}</span><span class="tile__actions">${actions}</span></span></span>`;
      }
      case "progress": {
        const done = tile.step > tile.steps;
        const percent = Math.min(100, Math.round(((tile.step - 1) / tile.steps) * 100));
        const actions = done ? "" : `<span class="tile__actions">${tile.actions.map((label, index) => `<button class="tile__action" type="button" data-act="${index === 0 ? "advance" : "skip"}">${escape(label)}</button>`).join("")}</span>`;
        return `<span class="tile__private"><span class="type-body">${escape(done ? "Finished" : tile.label)}</span><br><span class="type-caption">${done ? "Well done" : `Set ${tile.step} of ${tile.steps}`}</span></span>`
          + `<span class="tile__bar" aria-hidden="true"><span class="tile__bar-fill" style="display:block;width:${done ? 100 : percent}%"></span></span>${actions}${done ? footer(tile) : ""}`;
      }
      case "list": {
        const limit = Math.max(1, (tile.size === "wide" ? 2 : 5) - (density() === 6 ? 1 : 0));
        return `<span class="tile__rows tile__private">${tile.rows.slice(0, limit).map(([title, detail]) => `<span class="tile__row"><span class="type-body">${escape(title)}</span><span class="type-caption">${escape(detail)}</span></span>`).join("")}</span>${footer(tile)}`;
      }
      default:
        return small ? `<span class="tile__center">${icon(tile.icon)}</span>` : `<span class="tile__center">${icon(tile.icon)}</span>${footer(tile)}`;
    }
  }

  function element(tile) {
    // A Tile is a group, not a button, because some templates hold buttons of their own.
    const node = document.createElement("div");
    node.className = `tile tile--${tile.size} tile--${effectiveTemplate(tile)}`;
    node.dataset.id = tile.id;
    node.tabIndex = 0;
    node.setAttribute("role", "button");
    node.setAttribute("aria-label", `${tile.name}. Hold to arrange.`);
    if (tile.color) node.style.setProperty("--tile-fill", `var(--color-palette-${tile.color}-fill)`);
    if (tile.hidden) node.dataset.hidden = "";
    node.innerHTML = body(tile);
    if (selected === tile.id) {
      node.dataset.selected = "";
      node.insertAdjacentHTML("beforeend",
        `<button class="tile__control tile__control--unpin" type="button" data-control="unpin" aria-label="Unpin ${escape(tile.name)}">${icon("unpin", "")}</button>`
        + `<button class="tile__control tile__control--resize" type="button" data-control="resize" aria-label="Change the size of ${escape(tile.name)}">${icon("resize", "")}</button>`);
    }
    return node;
  }

  function render() {
    if (selected && !tiles.some((tile) => tile.id === selected)) selected = null;
    grid.replaceChildren(...tiles.map(element));
    place(layoutOf(tiles, density()));
    grid.toggleAttribute("data-arranging", Boolean(selected));
    commands.hidden = !selected;
    if (!selected) colors.hidden = true;
    const tile = tiles.find((candidate) => candidate.id === selected);
    if (tile) {
      commands.querySelector('[data-tile-action="static"] [data-label]').textContent = tile.static ? "Live" : "Static";
      commands.querySelector('[data-tile-action="hide"] [data-label]').textContent = tile.hidden ? "Show" : "Hide";
    }
  }

  function place(layout) {
    for (const node of grid.children) {
      const { column, row, across, down } = layout.get(node.dataset.id);
      node.style.gridArea = `${row + 1} / ${column + 1} / span ${down} / span ${across}`;
    }
  }

  /** Keeps every Tile where a layout has it, at this Grid Density. */
  function keep(layout) {
    const order = [...layout.keys()];
    for (const tile of tiles) {
      const { column, row } = layout.get(tile.id);
      tile.spots = { ...tile.spots, [density()]: [column, row] };
    }
    tiles.sort((a, b) => order.indexOf(a.id) - order.indexOf(b.id));
  }

  function refresh(id) {
    const tile = tiles.find((candidate) => candidate.id === id);
    const old = grid.querySelector(`.tile[data-id="${id}"]`);
    if (!tile || !old) return;
    const node = element(tile);
    node.style.gridArea = old.style.gridArea;
    old.replaceWith(node);
  }

  // ---- what a Tile does when it is not being arranged

  function act(tile, action) {
    if (tile.template === "media") {
      if (action === "toggle") tile.playing = !tile.playing;
      else {
        const tracks = [["Meant to Live", "Switchfoot"], ["Dare You to Move", "Switchfoot"], ["Stars", "Switchfoot"]];
        const at = tracks.findIndex(([title]) => title === tile.title);
        [tile.title, tile.line] = tracks[(at + (action === "next" ? 1 : tracks.length - 1)) % tracks.length];
      }
    } else if (tile.template === "progress") {
      tile.step = Math.min(tile.steps + 1, tile.step + 1);
    } else if (tile.template === "value" && action === "toggle") {
      tile.running = !tile.running;
    }
    save();
    refresh(tile.id);
  }

  setInterval(() => {
    if (selected) return;
    for (const tile of tiles) {
      if (tile.template === "value" && tile.running && tile.seconds > 0) {
        tile.seconds -= 1;
        refresh(tile.id);
      }
    }
  }, 1000);

  // Flip: the messages Tile turns over to its next line every few seconds.
  setInterval(() => {
    if (selected || window.brise.foreground() !== "home") return;
    lineIndex += 1;
    for (const tile of tiles) if (effectiveTemplate(tile) === "text") refresh(tile.id);
  }, 5000);

  // ---- arranging: hold, drag, and the controls of a held Tile

  let sizing = null;   // the grid before the held Tile changed size: through all its sizes and back, nobody has moved

  function select(id) {
    sizing = null;
    selected = id;
    render();
  }

  function leaveArranging() {
    if (!selected) return false;
    selected = null;
    save();
    render();
    return true;
  }
  onBack(leaveArranging);

  function resize(tile) {
    const allowed = TEMPLATE_SIZES[tile.static ? "icon" : tile.template].filter((size) => !(density() === 6 && size === "small" && tile.template === "value" && !tile.static));
    sizing ||= layoutOf(tiles, density());
    tile.size = allowed[(allowed.indexOf(tile.size) + 1) % allowed.length] || allowed[0];
    keep(resized(sizing, tile.id, tile.size, density()));
  }

  let press = null;   // the pointer currently down on a Tile

  grid.addEventListener("pointerdown", (event) => {
    const node = event.target.closest(".tile");
    if (!node || event.target.closest("[data-control]")) return;
    if (!selected && event.target.closest(".tile__action")) return;
    press = { id: node.dataset.id, node, x: event.clientX, y: event.clientY, pointer: event.pointerId, dragging: false, held: false };
    if (!selected) {
      press.timer = setTimeout(() => {
        if (!press) return;
        press.held = true;
        select(press.id);
        press.node = grid.querySelector(`.tile[data-id="${press.id}"]`);
      }, duration("--motion-duration-hold"));
    }
  });

  grid.addEventListener("pointermove", (event) => {
    if (!press || event.pointerId !== press.pointer) return;
    const dx = event.clientX - press.x;
    const dy = event.clientY - press.y;
    const moved = Math.hypot(dx, dy) > 8;
    if (!selected) {
      if (moved) { clearTimeout(press.timer); press = null; }   // a scroll, not a hold
      return;
    }
    if (!press.dragging && moved) {
      if (selected !== press.id) { select(press.id); press.node = grid.querySelector(`.tile[data-id="${press.id}"]`); }
      press.dragging = true;
      sizing = null;
      press.layout = layoutOf(tiles, density());
      press.node.dataset.dragging = "";
      press.node.setPointerCapture(event.pointerId);
    }
    if (!press.dragging) return;
    event.preventDefault();
    press.at = { x: event.clientX, y: event.clientY };
    press.node.style.transform = `translate(${dx}px, ${dy}px) scale(${window.brise.token("--tile-lift")})`;
    // The others wait until the aim rests: a Tile on its way disturbs none of those it passes.
    const aimed = aim();
    if (press.next?.column === aimed.column && press.next.row === aimed.row) return;
    press.next = aimed;
    clearTimeout(press.resting);
    press.resting = setTimeout(makeRoom, duration("--motion-duration-rest"));
  });

  // The place the dragged Tile is aimed at, from where its top left corner is over the grid.
  function aim() {
    const area = grid.getBoundingClientRect();
    const box = press.node.getBoundingClientRect();
    const gap = parseFloat(getComputedStyle(grid).columnGap);
    const unit = (area.width + gap) / density();
    const cell = press.layout.get(press.id);
    const corner = (from, to, origin, units) => ((from + to) / 2 - origin - (units * unit - gap) / 2) / unit;
    return nearest(press.layout, press.id, corner(box.left, box.right, area.left, cell.across), corner(box.top, box.bottom, area.top, cell.down), density(), press.next);
  }

  // The Tiles under the dragged one go where they will be when it is let go, and it stays under the finger.
  function makeRoom() {
    if (!press?.dragging || !press.next) return;
    const spot = press.next;
    const before = new Map([...grid.children].map((node) => [node, node.getBoundingClientRect()]));
    place(dropped(press.layout, press.id, spot, density()));
    for (const [node, was] of before) {
      const now = node.getBoundingClientRect();
      const [dx, dy] = [was.left - now.left, was.top - now.top];
      if (node === press.node) {
        press.x -= dx;
        press.y -= dy;
        node.style.transform = `translate(${press.at.x - press.x}px, ${press.at.y - press.y}px) scale(${window.brise.token("--tile-lift")})`;
      } else if ((dx || dy) && motionAllowed()) {
        node.animate([{ transform: `translate(${dx}px, ${dy}px)` }, { transform: "none" }], { duration: duration("--motion-duration-flip"), easing: window.brise.token("--motion-easing-standard") });
      }
    }
  }

  function endPress(event) {
    if (!press || (event && event.pointerId !== press.pointer)) return;
    clearTimeout(press.timer);
    clearTimeout(press.resting);
    const { id, dragging, held, node, layout, next } = press;
    press = null;
    if (dragging) {
      node.style.transform = "";
      delete node.dataset.dragging;
      if (next) keep(withoutEmptyRows(dropped(layout, id, next, density())));
      save();
      render();
      return;
    }
    if (held) return;                                   // the hold just selected it
    if (selected) { if (selected !== id) leaveArranging(); return; }   // a tap outside the held Tile
    const tile = tiles.find((candidate) => candidate.id === id);
    if (tile && hasApp(tile.app)) openApp(tile.app, { tapped: tile.id });
  }
  grid.addEventListener("pointerup", endPress);
  grid.addEventListener("pointercancel", endPress);

  grid.addEventListener("click", (event) => {
    const control = event.target.closest("[data-control]");
    const action = event.target.closest(".tile__action");
    const node = event.target.closest(".tile");
    if (!node) { leaveArranging(); return; }             // a tap outside the Tiles
    const tile = tiles.find((candidate) => candidate.id === node.dataset.id);
    if (control && tile) {
      if (control.dataset.control === "unpin") { keep(layoutOf(tiles, density())); tiles = tiles.filter((other) => other !== tile); selected = null; }
      else resize(tile);
      save();
      render();
    } else if (action && tile && !selected) {
      act(tile, action.dataset.act);
    }
  });

  grid.addEventListener("keydown", (event) => {
    const node = event.target.closest(".tile");
    if (!node || event.target !== node) return;
    const tile = tiles.find((candidate) => candidate.id === node.dataset.id);
    if (event.key === "Enter" && !selected && tile && hasApp(tile.app)) openApp(tile.app);
    if (event.key === " ") { event.preventDefault(); select(selected === tile.id ? null : tile.id); grid.querySelector(`.tile[data-id="${tile.id}"]`)?.focus(); }
    if (event.key === "Escape") leaveArranging();
  });

  document.querySelector(".home__scroll").addEventListener("click", (event) => {
    if (event.target === event.currentTarget) leaveArranging();
  });

  commands.addEventListener("click", (event) => {
    const button = event.target.closest("[data-tile-action]");
    const tile = tiles.find((candidate) => candidate.id === selected);
    if (!button || !tile) return;
    const action = button.dataset.tileAction;
    if (action === "static") tile.static = !tile.static;
    if (action === "hide") tile.hidden = !tile.hidden;
    if (action === "static" && tile.static && !TEMPLATE_SIZES.icon.includes(tile.size)) tile.size = "medium";
    if (action === "color" || action === "icon") {
      const open = colors.dataset.kind === action && !colors.hidden;
      colors.hidden = open;
      colors.dataset.kind = action;
      if (!open) fillStrip(action, tile);
      return;
    }
    save();
    render();
  });

  function fillStrip(kind, tile) {
    const choices = kind === "color" ? ACCENTS : ICON_CHOICES;
    colors.replaceChildren(...choices.map((choice) => {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "swatch-strip__swatch";
      button.setAttribute("aria-label", choice);
      if (kind === "color") {
        button.style.setProperty("--swatch", `var(--color-palette-${choice}-fill)`);
        button.setAttribute("aria-pressed", String((tile.color || root.dataset.accent) === choice));
      } else {
        button.style.setProperty("--swatch", "var(--color-accent-fill)");
        button.innerHTML = icon(choice, "");
        button.setAttribute("aria-pressed", String(tile.icon === choice));
      }
      button.addEventListener("click", () => {
        if (kind === "color") tile.color = choice === root.dataset.accent ? undefined : choice;
        else tile.icon = choice;
        save();
        render();
        colors.hidden = false;
        fillStrip(kind, tile);
      });
      return button;
    }));
  }

  // Grid Density changes what a Tile can hold, so the grid is drawn again.
  new MutationObserver(render).observe(root, { attributes: true, attributeFilter: ["data-density"] });

  document.querySelector("#reset-tiles")?.addEventListener("click", () => {
    tiles = structuredClone(DEFAULT_TILES);
    selected = null;
    save();
    render();
  });

  // The classic arrival: every Tile turns in from the left edge of the screen, the
  // ones nearest that edge and the top first. Leaving is the same in reverse, and
  // the Tile that was tapped is the last to go.
  function sweep(className, tappedId) {
    if (!motionAllowed()) return Promise.resolve();
    const step = duration("--motion-duration-feather-step");
    const origin = grid.getBoundingClientRect();
    const screen = grid.closest(".home__scroll").getBoundingClientRect();
    let longest = 0;
    const nodes = [...grid.children].filter((node) => {
      const box = node.getBoundingClientRect();
      return box.bottom > screen.top && box.top < screen.bottom;      // only the Tiles on screen
    });
    const delays = new Map();
    for (const node of nodes) {
      const box = node.getBoundingClientRect();
      const order = Math.round((box.top - origin.top) / 60) + Math.round((box.left - origin.left) / 90);
      delays.set(node, order * step * 0.6);
    }
    // The tapped Tile lingers: it goes after every other Tile has started to leave.
    const last = Math.max(0, ...delays.values());
    for (const node of nodes) {
      const box = node.getBoundingClientRect();
      const delay = node.dataset.id === tappedId ? last + step * 2 : delays.get(node);
      longest = Math.max(longest, delay);
      node.style.setProperty("--delay", `${delay}ms`);
      node.style.setProperty("--pull", `${box.left - origin.left}px`);
      node.style.transformOrigin = "left center";
      node.classList.add(className);
    }
    return new Promise((resolve) => setTimeout(() => {
      if (className === "tile--entering") for (const node of nodes) node.classList.remove(className);
      resolve();
    }, longest + duration("--motion-duration-turnstile") + 40));
  }

  // What the other pages of Home need: pinning an app from the App List.
  window.briseHome = {
    enter: () => { render(); return sweep("tile--entering"); },
    leave: (tappedId) => sweep("tile--leaving", tappedId).then(render),
    isPinned: (appId) => tiles.some((tile) => tile.id === appId),
    pin(app) {
      if (tiles.some((tile) => tile.id === app.id)) return;
      tiles.push({ id: app.id, app: app.id, name: app.name, icon: app.icon, size: "small", template: "icon" });
      save();
      render();
    },
    unpin(appId) {
      tiles = tiles.filter((tile) => tile.id !== appId);
      if (selected === appId) selected = null;
      save();
      render();
    },
    leaveArranging,
    icon,
    reset() { tiles = structuredClone(DEFAULT_TILES); selected = null; save(); render(); },
    // A Derived Tile's count follows the app's notifications.
    setCount(appId, count) {
      const tile = tiles.find((candidate) => candidate.id === appId);
      if (!tile || tile.count === count) return;
      tile.count = count;
      if (tile.template === "count" || tile.template === "text") {
        // With nothing left to count, the Tile falls back to its icon.
        tile.quiet = count === 0;
      }
      save();
      refresh(appId);
    },
  };

  render();
})();
