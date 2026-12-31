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

  const glyph = (id) => window.briseIcon(id === "battery" ? "saver" : id);

  const DEFAULT_CONTROLS = [
    ["wifi", "Wi-Fi", true], ["bluetooth", "Bluetooth", false], ["dnd", "Do not disturb", false], ["torch", "Torch", false],
    ["data", "Mobile data", true], ["plane", "Airplane", false], ["rotation", "Rotation", true], ["location", "Location", true],
    ["battery", "Saver", false], ["hotspot", "Hotspot", false], ["theme", "Dark", true],
  ].map(([id, name, on]) => ({ id, name, on }));

  let controls = load();
  let expanded = false;
  let selected = null;
  let notifications = [
    { id: 1, app: "messages", appName: "Messages", icon: "message", title: "Ana", text: "Be there in ten minutes", actions: ["Reply", "Mark as read"] },
    { id: 2, app: "messages", appName: "Messages", icon: "message", title: "Bruno", text: "Did you see the new build?", actions: ["Reply", "Mark as read"] },
    { id: 3, app: "messages", appName: "Messages", icon: "message", title: "Carla", text: "2 new messages", actions: ["Reply", "Mark as read"] },
    { id: 4, app: "phone", appName: "Phone", icon: "phone", title: "Missed call", text: "Marina, 14:02", actions: ["Call back", "Message"] },
    { id: 5, app: "phone", appName: "Phone", icon: "phone", title: "Missed call", text: "Unknown number, 11:40", actions: ["Call back", "Message"] },
    { id: 6, app: "calendar", appName: "Calendar", icon: "calendar", title: "Design review", text: "In 30 minutes" },
  ];

  // The cards whose actions are showing.
  let expandedCards = new Set();
  // The reply being written, if any: which notification it answers, and its text so far.
  let reply = null;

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
    // The hour is strong and the rest light, whatever the format of the language.
    document.querySelector("#status-clock").replaceChildren(...new Intl.DateTimeFormat([], { hour: "2-digit", minute: "2-digit" })
      .formatToParts(now).map(({ type, value }) => {
        if (type !== "hour") return value;
        const hour = document.createElement("strong");
        hour.textContent = value;
        return hour;
      }));
    document.querySelector("#action-date").textContent = now.toLocaleDateString("en", { weekday: "long", day: "numeric", month: "long" });
  }
  tick();
  setInterval(tick, 20000);

  // The status bar follows the quick controls. How strong a signal is, and the battery, are made up.
  function showStatus() {
    const on = (id) => controls.find((control) => control.id === id).on;
    const icons = [on("plane") ? "airplane" : "signal3", on("wifi") && "wifi3", "battery", on("dnd") && "dnd"].filter(Boolean);
    document.querySelector("#status-icons").innerHTML = icons.map(window.briseStatusIcon).join("");
  }
  showStatus();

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
    // The first card with actions arrives expanded, which shows that cards have them.
    expandedCards = new Set(notifications.filter((item) => item.actions).slice(0, 1).map((item) => item.id));
    renderControls();
    renderNotifications();
    animate("action-center--arriving");
  }

  async function close() {
    if (!isOpen()) return false;
    selected = null;
    reply = null;
    await animate("action-center--leaving");
    panel.hidden = true;
    bar.setAttribute("aria-expanded", "false");
    return true;
  }
  onBack(() => { if (!isOpen()) return false; if (reply) cancelReply(); else close(); return true; });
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
  panel.addEventListener("pointerdown", (event) => { if (!event.target.closest("button, input, .notification")) panelY = event.clientY; });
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
    showStatus();
    if (control.id === "theme") {
      const input = document.querySelector(`input[name="theme"][value="${control.on ? "dark" : "light"}"]`);
      if (input) input.click();
    }
    save();
    renderControls();
  }

  // For Settings, which shows the same controls.
  window.briseControls = {
    on: (id) => controls.find((control) => control.id === id).on,
    set(id, on) { const control = controls.find((one) => one.id === id); if (control.on !== on) toggle(control); },
  };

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

  // ---- notifications: cards grouped by app. Tap a card to open its app, swipe it
  // sideways to dismiss it, or swipe the app's heading to dismiss all of that app's.

  // A Derived Tile takes its count from the app's notifications.
  function syncTiles() {
    for (const app of ["messages", "phone"]) setCount(app, notifications.filter((item) => item.app === app).length);
  }

  const CHEVRON = window.briseIcon("down");

  function button(className, label) {
    const node = document.createElement("button");
    node.type = "button";
    node.className = className;
    if (label) node.textContent = label;
    return node;
  }

  const SEND = window.briseIcon("send");

  function replyField(item) {
    const field = document.createElement("input");
    field.type = "text";
    field.className = "field notification__reply";
    field.placeholder = "Reply";
    field.setAttribute("aria-label", `Reply to ${item.title}`);
    field.value = reply.text;
    const send = button("notification__send");
    send.innerHTML = SEND;
    send.setAttribute("aria-label", "Send");
    send.disabled = !reply.text.trim();
    field.addEventListener("input", () => { reply.text = field.value; send.disabled = !reply.text.trim(); });
    return [field, send];
  }

  function startReply(id) {
    reply = { id, text: "" };
    renderNotifications();
    const card = list.querySelector(`.notification[data-id="${id}"]`);
    card.querySelector(".notification__reply").focus({ preventScroll: true });
    card.scrollIntoView({ block: "center", behavior: motionAllowed() ? "smooth" : "auto" });
  }

  function cancelReply() {
    const { id } = reply;
    reply = null;
    renderNotifications();
    list.querySelector(`.notification[data-id="${id}"] .notification__action`)?.focus({ preventScroll: true });
  }

  // The prototype has nowhere to send a reply to: sending answers the notification, which leaves.
  function sendReply(card) {
    if (!reply?.text.trim()) return;
    reply = null;
    dismiss(card);
  }

  function cardFor(item) {
    const card = document.createElement("div");
    card.className = "notification";
    card.dataset.id = item.id;
    const head = document.createElement("div");
    head.className = "notification__head";
    const body = button("notification__body");
    body.setAttribute("aria-label", `${item.appName}: ${item.title}, ${item.text}. Swipe sideways, or press Delete, to dismiss.`);
    body.innerHTML = '<span class="type-title"></span><span class="type-caption text-secondary"></span>';
    body.children[0].textContent = item.title;
    body.children[1].textContent = item.text;
    head.append(body);
    card.append(head);
    if (item.actions) {
      const open = expandedCards.has(item.id);
      const toggleActions = button("icon-button notification__expand");
      toggleActions.innerHTML = CHEVRON;
      toggleActions.setAttribute("aria-label", `Actions for ${item.title}`);
      toggleActions.setAttribute("aria-expanded", String(open));
      const actions = document.createElement("div");
      actions.className = "notification__actions";
      actions.hidden = !open;
      if (reply?.id === item.id) actions.append(...replyField(item));
      else actions.append(...item.actions.map((label) => button("notification__action", label)));
      head.append(toggleActions);
      card.append(actions);
    }
    return card;
  }

  function renderNotifications() {
    list.replaceChildren();
    if (notifications.length === 0) {
      const empty = document.createElement("p");
      empty.className = "type-body text-secondary";
      empty.textContent = "No notifications";
      list.append(empty);
    }
    let group = null;
    for (const item of notifications) {
      if (item.app !== group?.dataset.app) {
        group = document.createElement("section");
        group.className = "notifications__app";
        group.dataset.app = item.app;
        const heading = document.createElement("p");
        heading.className = "notifications__group type-overline";
        heading.tabIndex = 0;
        heading.setAttribute("aria-label", `${item.appName}. Swipe sideways, or press Delete, to dismiss all of its notifications.`);
        heading.innerHTML = icon(item.icon, "");
        heading.append(item.appName);
        group.append(heading);
        list.append(group);
      }
      group.append(cardFor(item));
    }
    document.querySelector("#clear-notifications").disabled = notifications.length === 0;
  }

  // Removes the notifications a card, or a whole app's group, stands for.
  function dismiss(node, direction = 1) {
    const { id, app } = node.dataset;
    if (reply && (app ? notifications.some((item) => item.id === reply.id && item.app === app) : reply.id === Number(id))) reply = null;
    notifications = notifications.filter((item) => (app ? item.app !== app : item.id !== Number(id)));
    syncTiles();
    const finish = () => renderNotifications();
    if (motionAllowed()) {
      const from = node.style.transform || "none";
      node.animate([{ transform: from, opacity: 1 }, { transform: `translateX(${direction * 100}%)`, opacity: 0 }],
        { duration: duration("--motion-duration-flip"), easing: window.brise.token("--motion-easing-standard"), fill: "forwards" }).finished.then(finish, finish);
    } else finish();
  }

  // What a swipe or the Delete key acts on: the card, or the group when it starts on the heading.
  const dismissable = (target) => target.closest(".notification") || target.closest(".notifications__group")?.parentNode;

  let swipe = null;
  list.addEventListener("pointerdown", (event) => {
    const node = !event.target.closest("input") && dismissable(event.target);
    if (node) swipe = { node, x: event.clientX, moved: false };
  });
  list.addEventListener("pointermove", (event) => {
    if (!swipe) return;
    const dx = event.clientX - swipe.x;
    if (!swipe.moved && Math.abs(dx) > 8) { swipe.moved = true; swipe.node.setPointerCapture(event.pointerId); }
    if (swipe.moved) swipe.node.style.transform = `translateX(${dx}px)`;
  });
  const endSwipe = (event) => {
    if (!swipe) return;
    const { node, x, moved } = swipe;
    const dx = event.clientX - x;
    swipe = null;
    if (!moved) return;
    list.dataset.swiped = "1";
    setTimeout(() => delete list.dataset.swiped, 0);
    if (event.type === "pointerup" && Math.abs(dx) > 90) dismiss(node, Math.sign(dx)); else node.style.transform = "";
  };
  list.addEventListener("pointerup", endSwipe);
  list.addEventListener("pointercancel", endSwipe);
  list.addEventListener("click", async (event) => {
    const card = event.target.closest(".notification");
    if (!card || list.dataset.swiped) return;
    const item = notifications.find((candidate) => candidate.id === Number(card.dataset.id));
    if (!item) return;
    const expandButton = event.target.closest(".notification__expand");
    if (expandButton) {
      const open = !expandedCards.has(item.id);
      if (open) expandedCards.add(item.id); else expandedCards.delete(item.id);
      expandButton.setAttribute("aria-expanded", String(open));
      card.querySelector(".notification__actions").hidden = !open;
      return;
    }
    const action = event.target.closest(".notification__action");
    if (action) {
      // Call back and Message do nothing in the prototype.
      if (action.textContent === "Reply") startReply(item.id);
      if (action.textContent === "Mark as read") dismiss(card);
      return;
    }
    if (event.target.closest(".notification__send")) { sendReply(card); return; }
    if (!event.target.closest(".notification__body")) return;
    await close();
    if (hasApp(item.app)) openApp(item.app);
  });
  list.addEventListener("keydown", (event) => {
    if (event.target.closest(".notification__reply")) {
      if (event.key === "Enter" && !event.isComposing) { event.preventDefault(); sendReply(event.target.closest(".notification")); }
      if (event.key === "Escape") { event.preventDefault(); event.stopPropagation(); cancelReply(); }
      return;
    }
    const node = event.key === "Delete" && dismissable(event.target);
    if (node) dismiss(node);
  });
  document.querySelector("#clear-notifications").addEventListener("click", () => {
    notifications = [];
    reply = null;
    syncTiles();
    renderNotifications();
  });

  // What the lock screen needs: how many notifications each app has.
  window.briseNotifications = {
    // Notifications that arrive while the phone is in use (arriving.js).
    add(item) {
      notifications = [item, ...notifications.filter((one) => one.app === item.app), ...notifications.filter((one) => one.app !== item.app)];
      syncTiles();
      if (isOpen()) renderNotifications();
    },
    remove(id) {
      notifications = notifications.filter((item) => item.id !== id);
      syncTiles();
      if (isOpen()) renderNotifications();
    },
    isOpen,
    counts() {
      const byApp = new Map();
      for (const item of notifications) byApp.set(item.icon, (byApp.get(item.icon) || 0) + 1);
      return [...byApp];
    },
    close,
  };

  syncTiles();
})();
