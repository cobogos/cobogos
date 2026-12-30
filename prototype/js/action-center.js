// The status bar, and the action center it opens: quick controls above,
// notifications below, on one screen.

(() => {
  const { openApp, hasApp, motionAllowed, duration, onBack } = window.brise;
  const { icon, setCount } = window.briseHome;
  const root = document.documentElement;
  const bar = document.querySelector("#status-bar");
  const panel = document.querySelector("#action-center");
  const controlsGrid = document.querySelector("#quick-controls");
  const list = document.querySelector("#notifications");
  const screen = document.querySelector(".device__screen");
  const expand = document.querySelector("#controls-expand");
  const KEY = "cobogos.prototype.controls.v1";

  const GLYPHS = {
    wifi: "M2 9a15 15 0 0 1 20 0M5.5 12.5a10 10 0 0 1 13 0M9 16a5 5 0 0 1 6 0M12 19.5h.01",
    bluetooth: "M7 7l10 10-5 4V3l5 4L7 17",
    dnd: "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM8 12h8",
    torch: "M8 3h8v4l-2 3v11h-4V10L8 7zM8 7h8",
    data: "M7 20V5M4 8l3-3 3 3M17 4v15M14 16l3 3 3-3",
    plane: "M12 3l2 7 7 4v2l-7-2-1 5 2 1v1l-3-1-3 1v-1l2-1-1-5-7 2v-2l7-4z",
    rotation: "M4 12a8 8 0 0 1 13.7-5.7M20 4v4h-4M20 12a8 8 0 0 1-13.7 5.7M4 20v-4h4",
    location: "M12 21s7-6.5 7-11.5a7 7 0 0 0-14 0C5 14.5 12 21 12 21zM12 12a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5z",
    battery: "M3 8h16v8H3zM21 11v2M10 10l-2 2h3l-2 2",
    hotspot: "M12 13.5h.01M8.5 10a5 5 0 0 1 7 0M5.500 7a9.5 9.5 0 0 1 13 0M12 13.5V21",
    theme: "M12 4a8 8 0 1 0 0 16zM12 4a8 8 0 0 1 0 16",
  };
  const glyph = (name) => `<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="${GLYPHS[name]}"/></svg>`;

  const DEFAULT_CONTROLS = [
    ["wifi", "Wi-Fi", true], ["bluetooth", "Bluetooth", false], ["dnd", "Do not disturb", false], ["torch", "Torch", false],
    ["data", "Mobile data", true], ["plane", "Airplane", false], ["rotation", "Rotation", true], ["location", "Location", true],
    ["battery", "Saver", false], ["hotspot", "Hotspot", false], ["theme", "Dark", true],
  ].map(([id, name, on]) => ({ id, name, on }));

  let controls = load();
  let expanded = false;
  let selected = null;
  let notifications = [
    { id: 1, app: "messages", appName: "Messages", icon: "message", title: "Ana", text: "Be there in ten minutes" },
    { id: 2, app: "messages", appName: "Messages", icon: "message", title: "Bruno", text: "Did you see the new build?" },
    { id: 3, app: "messages", appName: "Messages", icon: "message", title: "Carla", text: "2 new messages" },
    { id: 4, app: "phone", appName: "Phone", icon: "phone", title: "Missed call", text: "Marina, 14:02" },
    { id: 5, app: "phone", appName: "Phone", icon: "phone", title: "Missed call", text: "Unknown number, 11:40" },
    { id: 6, app: "calendar", appName: "Calendar", icon: "calendar", title: "Design review", text: "In 30 minutes" },
  ];

  function load() {
    try {
      const saved = JSON.parse(localStorage.getItem(KEY));
      if (Array.isArray(saved) && saved.length === DEFAULT_CONTROLS.length) return saved;
    } catch { /* fall through */ }
    return structuredClone(DEFAULT_CONTROLS);
  }
  const save = () => { try { localStorage.setItem(KEY, JSON.stringify(controls)); } catch { /* still applies to this visit */ } };

  // ---- status bar

  function tick() {
    const now = new Date();
    document.querySelector("#status-clock").textContent = now.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
    document.querySelector("#action-date").textContent = now.toLocaleDateString("en", { weekday: "long", day: "numeric", month: "long" });
  }
  tick();
  setInterval(tick, 20000);

  const isOpen = () => !panel.hidden;

  function animate(className) {
    if (!motionAllowed()) return Promise.resolve();
    return new Promise((resolve) => {
      let settled = false;
      const done = () => { if (settled) return; settled = true; panel.classList.remove(className); resolve(); };
      panel.addEventListener("animationend", done, { once: true });
      panel.classList.add(className);
      setTimeout(done, duration("--motion-duration-panel") + 80);
    });
  }

  function open() {
    if (isOpen()) return;
    panel.hidden = false;
    bar.setAttribute("aria-expanded", "true");
    renderControls();
    renderNotifications();
    animate("action-center--arriving");
  }

  async function close() {
    if (!isOpen()) return false;
    selected = null;
    await animate("action-center--leaving");
    panel.hidden = true;
    bar.setAttribute("aria-expanded", "false");
    return true;
  }
  onBack(() => { if (!isOpen()) return false; close(); return true; });
  document.querySelector('[data-action="recents"]').addEventListener("click", () => { if (isOpen()) { panel.hidden = true; bar.setAttribute("aria-expanded", "false"); } }, true);

  // A tap opens or closes it; so does a swipe down from the bar, or a swipe up on the panel.
  let dragY = null;
  bar.addEventListener("pointerdown", (event) => { dragY = event.clientY; });
  bar.addEventListener("pointerup", (event) => {
    const moved = dragY === null ? 0 : event.clientY - dragY;
    dragY = null;
    if (isOpen() && moved <= 0) close(); else open();
  });
  let panelY = null;
  panel.addEventListener("pointerdown", (event) => { if (!event.target.closest("button, input")) panelY = event.clientY; });
  panel.addEventListener("pointerup", (event) => { if (panelY !== null && event.clientY - panelY < -60) close(); panelY = null; });
  bar.addEventListener("keydown", (event) => { if (event.key === "Enter" || event.key === " ") { event.preventDefault(); if (isOpen()) close(); else open(); } });

  // ---- quick controls: Small tiles, Accent when on and neutral when off

  function renderControls() {
    const shown = expanded ? controls : controls.slice(0, 4);
    controlsGrid.replaceChildren(...shown.map((control) => {
      const tile = document.createElement("button");
      tile.type = "button";
      tile.className = "tile tile--small";
      tile.dataset.id = control.id;
      tile.setAttribute("aria-pressed", String(control.on));
      if (selected === control.id) tile.dataset.selected = "";
      tile.innerHTML = `${glyph(control.id)}<span class="type-caption tile__name"></span>`;
      tile.querySelector("span").textContent = control.id === "theme" ? (root.dataset.theme === "light" ? "Light" : "Dark") : control.name;
      return tile;
    }));
    controlsGrid.toggleAttribute("data-arranging", Boolean(selected));
    expand.setAttribute("aria-expanded", String(expanded));
    expand.setAttribute("aria-label", expanded ? "Show fewer controls" : "Show all controls");
  }

  function toggle(control) {
    control.on = !control.on;
    if (control.id === "theme") {
      const input = document.querySelector(`input[name="theme"][value="${control.on ? "dark" : "light"}"]`);
      if (input) input.click();
    }
    save();
    renderControls();
  }

  // Hold to arrange, drag to reorder: the same gesture as on the Tile Grid.
  let press = null;
  controlsGrid.addEventListener("pointerdown", (event) => {
    const node = event.target.closest(".tile");
    if (!node) return;
    press = { id: node.dataset.id, node, x: event.clientX, y: event.clientY, pointer: event.pointerId, dragging: false, held: false };
    if (!selected) press.timer = setTimeout(() => {
      if (!press) return;
      press.held = true;
      selected = press.id;
      renderControls();
      press.node = controlsGrid.querySelector(`.tile[data-id="${press.id}"]`);
    }, duration("--motion-duration-hold"));
  });
  controlsGrid.addEventListener("pointermove", (event) => {
    if (!press || event.pointerId !== press.pointer) return;
    const dx = event.clientX - press.x, dy = event.clientY - press.y;
    const moved = Math.hypot(dx, dy) > 8;
    if (!selected) { if (moved) { clearTimeout(press.timer); press = null; } return; }
    if (!press.dragging && moved) { press.dragging = true; press.node.setPointerCapture(event.pointerId); press.node.style.transition = "none"; }
    if (!press.dragging) return;
    press.node.style.transform = `translate(${dx}px, ${dy}px)`;
    press.node.style.pointerEvents = "none";
    const under = document.elementFromPoint(event.clientX, event.clientY)?.closest(".tile");
    press.node.style.pointerEvents = "";
    if (under && under !== press.node && under.parentNode === controlsGrid) {
      const before = press.node.getBoundingClientRect();
      const nodes = [...controlsGrid.children];
      if (nodes.indexOf(press.node) < nodes.indexOf(under)) under.after(press.node); else under.before(press.node);
      const after = press.node.getBoundingClientRect();
      press.x += after.left - before.left;
      press.y += after.top - before.top;
      press.node.style.transform = `translate(${event.clientX - press.x}px, ${event.clientY - press.y}px)`;
    }
  });
  const release = (event) => {
    if (!press || (event && event.pointerId !== press.pointer)) return;
    clearTimeout(press.timer);
    const { id, dragging, held } = press;
    press = null;
    if (dragging) {
      const order = [...controlsGrid.children].map((child) => child.dataset.id);
      const rest = controls.filter((control) => !order.includes(control.id));
      controls = order.map((key) => controls.find((control) => control.id === key)).concat(rest);
      save();
      renderControls();
      return;
    }
    if (held) return;
    if (selected) { selected = selected === id ? null : id; renderControls(); return; }
    toggle(controls.find((control) => control.id === id));
  };
  controlsGrid.addEventListener("pointerup", release);
  controlsGrid.addEventListener("pointercancel", release);
  controlsGrid.addEventListener("keydown", (event) => {
    const node = event.target.closest(".tile");
    if (node && (event.key === "Enter" || event.key === " ")) { event.preventDefault(); toggle(controls.find((control) => control.id === node.dataset.id)); controlsGrid.querySelector(`[data-id="${node.dataset.id}"]`)?.focus(); }
    if (event.key === "Escape" && selected) { selected = null; renderControls(); }
  });
  panel.querySelector(".action-center__scroll").addEventListener("click", (event) => {
    if (selected && !event.target.closest(".tile")) { selected = null; renderControls(); }
  });

  expand.addEventListener("click", () => { expanded = !expanded; renderControls(); });
  document.querySelector("#brightness").addEventListener("input", (event) => {
    screen.style.filter = event.target.value === "100" ? "" : `brightness(${event.target.value}%)`;
  });

  // ---- notifications: cards grouped by app; swipe sideways to dismiss, tap to open

  // A Derived Tile takes its count from the app's notifications.
  function syncTiles() {
    for (const app of ["messages", "phone"]) setCount(app, notifications.filter((item) => item.app === app).length);
  }

  function renderNotifications() {
    list.replaceChildren();
    if (notifications.length === 0) {
      const empty = document.createElement("p");
      empty.className = "type-body text-secondary";
      empty.textContent = "No notifications";
      list.append(empty);
    }
    let group = "";
    for (const item of notifications) {
      if (item.app !== group) {
        group = item.app;
        const heading = document.createElement("p");
        heading.className = "notifications__group type-overline";
        heading.innerHTML = icon(item.icon, "");
        heading.append(item.appName);
        list.append(heading);
      }
      const card = document.createElement("button");
      card.type = "button";
      card.className = "notification";
      card.dataset.id = item.id;
      card.setAttribute("aria-label", `${item.appName}: ${item.title}, ${item.text}. Swipe sideways, or press Delete, to dismiss.`);
      card.innerHTML = '<span class="type-title"></span><span class="type-caption text-secondary"></span>';
      card.children[0].textContent = item.title;
      card.children[1].textContent = item.text;
      list.append(card);
    }
    document.querySelector("#clear-notifications").disabled = notifications.length === 0;
  }

  function dismiss(id, direction = 1) {
    const card = list.querySelector(`.notification[data-id="${id}"]`);
    notifications = notifications.filter((item) => item.id !== id);
    syncTiles();
    const finish = () => renderNotifications();
    if (card && motionAllowed()) {
      card.animate([{ opacity: 1 }, { transform: `translateX(${direction * 100}%)`, opacity: 0 }],
        { duration: duration("--motion-duration-flip"), easing: window.brise.token("--motion-easing-standard") }).finished.then(finish, finish);
    } else finish();
  }

  let swipe = null;
  list.addEventListener("pointerdown", (event) => {
    const card = event.target.closest(".notification");
    if (card) swipe = { card, id: Number(card.dataset.id), x: event.clientX, moved: false };
  });
  list.addEventListener("pointermove", (event) => {
    if (!swipe) return;
    const dx = event.clientX - swipe.x;
    if (Math.abs(dx) > 8) { swipe.moved = true; swipe.card.setPointerCapture(event.pointerId); }
    if (swipe.moved) swipe.card.style.transform = `translateX(${dx}px)`;
  });
  const endSwipe = (event) => {
    if (!swipe) return;
    const { card, id, x, moved } = swipe;
    const dx = event.clientX - x;
    swipe = null;
    if (!moved) return;
    card.dataset.swiped = "1";
    setTimeout(() => delete card.dataset.swiped, 0);
    if (Math.abs(dx) > 90) dismiss(id, Math.sign(dx)); else card.style.transform = "";
  };
  list.addEventListener("pointerup", endSwipe);
  list.addEventListener("pointercancel", endSwipe);
  list.addEventListener("click", async (event) => {
    const card = event.target.closest(".notification");
    if (!card || card.dataset.swiped) return;
    const item = notifications.find((candidate) => candidate.id === Number(card.dataset.id));
    if (!item) return;
    await close();
    if (hasApp(item.app)) openApp(item.app);
  });
  list.addEventListener("keydown", (event) => {
    const card = event.target.closest(".notification");
    if (card && event.key === "Delete") dismiss(Number(card.dataset.id));
  });
  document.querySelector("#clear-notifications").addEventListener("click", () => {
    notifications = [];
    syncTiles();
    renderNotifications();
  });

  // What the lock screen needs: how many notifications each app has.
  window.briseNotifications = {
    counts() {
      const byApp = new Map();
      for (const item of notifications) byApp.set(item.icon, (byApp.get(item.icon) || 0) + 1);
      return [...byApp];
    },
    close,
  };

  syncTiles();
})();
