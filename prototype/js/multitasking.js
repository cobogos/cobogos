// The system shell of the prototype: which surface is on screen, the navigation
// buttons, and multitasking (recent apps as a row of cards, swiped sideways).
//
// Motions used here:
//   Shrink     the current screen shrinks into its card; a chosen card grows back
//   Feather    the other apps arrive one just after another, and move away on leaving
//   Turnstile  an app opened from Home turns in like a door hinged on its left edge

window.brise = (() => {
  const root = document.documentElement;
  const home = document.querySelector('[data-surface="home"]');
  const overview = document.querySelector(".multitask");
  const row = overview.querySelector(".multitask__row");
  const apps = [...document.querySelectorAll(".app")];
  const byId = Object.fromEntries(apps.map((app) => [app.dataset.app, app]));
  const backHandlers = [];
  const taskCommands = document.querySelector("#task-commands");

  // Recent apps, oldest first. Home is never one of them.
  let recents = ["notes", "music", "messages", "sample"];
  // The app whose card is held, with its options in the Command Bar.
  let held = null;
  // What is on screen: "home", "overview", or an app id.
  let foreground = "home";

  const isOpen = () => foreground === "overview";

  function motionAllowed() {
    return root.dataset.motion !== "reduced" && !matchMedia("(prefers-reduced-motion: reduce)").matches;
  }

  function token(name) {
    return getComputedStyle(root).getPropertyValue(name).trim();
  }

  function duration(name) {
    const value = token(name);
    return value.endsWith("ms") ? parseFloat(value) : parseFloat(value) * 1000;
  }

  function surfaceOf(id) {
    return id === "home" ? home : byId[id];
  }

  function show(id) {
    hold(null);
    home.hidden = id !== "home";
    for (const app of apps) app.hidden = app.dataset.app !== id;
    overview.hidden = id !== "overview";
    foreground = id;
    document.dispatchEvent(new CustomEvent("brise:surface", { detail: id }));
  }

  function animateOnce(element, className) {
    return new Promise((resolve) => {
      let settled = false;
      const done = () => {
        if (settled) return;
        settled = true;
        element.classList.remove(className);
        resolve();
      };
      element.addEventListener("animationend", done, { once: true });
      element.classList.add(className);
      setTimeout(done, duration("--motion-duration-turnstile") + 80);
    });
  }

  // Turnstile between two full screens. When one of them is the Tile Grid, its
  // Tiles turn individually instead of the page turning as one piece.
  async function turnstile(toId, { tapped } = {}) {
    const from = surfaceOf(foreground);
    const to = surfaceOf(toId);
    if (!motionAllowed() || !from || from === to) { show(toId); return; }
    const onGrid = () => document.querySelector("#home-pages").scrollLeft === document.querySelector("#home-pages").clientWidth;
    if (foreground === "home" && onGrid()) await window.briseHome.leave(tapped);
    else await animateOnce(from, "turnstile-out");
    show(toId);
    if (toId === "home" && onGrid()) await window.briseHome.enter();
    else await animateOnce(to, "turnstile-in");
  }

  function openApp(id, options) {
    if (!byId[id]) return Promise.resolve();
    recents = recents.filter((other) => other !== id).concat(id);
    return turnstile(id, options);
  }

  function goHome() {
    if (foreground === "home") {
      return Promise.resolve();
    }
    if (isOpen()) { show("home"); return Promise.resolve(); }
    return turnstile("home");
  }

  // ---- multitasking

  // Animate a card between the full screen area and its place in the row.
  function shrink(card, area, { reverse }) {
    if (!motionAllowed()) return Promise.resolve();
    const to = card.getBoundingClientRect();
    const scale = area.width / to.width;
    const big = `translate(${area.left - to.left}px, ${area.top - to.top}px) scale(${scale})`;
    const frames = reverse ? [{ transform: "none" }, { transform: big }] : [{ transform: big }, { transform: "none" }];
    card.style.zIndex = "1";
    return card.animate(frames, { duration: duration("--motion-duration-shrink"), easing: token("--motion-easing-standard") })
      .finished.then(() => { card.style.zIndex = ""; }, () => {});
  }

  function cardFor(id, area) {
    const surface = byId[id];
    const width = parseFloat(token("--size-task-card-width"));
    const scale = width / area.width;

    const task = document.createElement("div");
    task.className = "task";
    task.dataset.app = id;

    const label = document.createElement("div");
    label.className = "task__label type-caption";
    label.innerHTML = '<span class="task__icon" aria-hidden="true"></span>';
    label.append(surface.dataset.name);

    const card = document.createElement("button");
    card.type = "button";
    card.className = "task__card brise";
    card.setAttribute("aria-label", `Open ${surface.dataset.name}. Hold, or press Space, for its options. Swipe up, or press Delete, to close it.`);
    card.style.height = `${area.height * scale}px`;

    const thumb = surface.cloneNode(true);
    thumb.hidden = false;
    thumb.classList.add("task__thumb");
    thumb.classList.remove("app");
    thumb.removeAttribute("aria-label");
    thumb.setAttribute("aria-hidden", "true");
    thumb.inert = true;
    thumb.style.width = `${area.width}px`;
    thumb.style.height = `${area.height}px`;
    thumb.style.transform = `scale(${scale})`;
    // The copy starts at the top of its content, so its title is at full size.
    for (const part of thumb.querySelectorAll(".pivot-head, .pivot__pages")) part.style.setProperty("--collapse", "0");
    card.append(thumb);

    card.addEventListener("click", () => {
      if (card.dataset.dragged) return;
      if (card.dataset.justHeld) { delete card.dataset.justHeld; return; }   // the end of the hold, not a tap
      // As on the Tile Grid: with one held, a tap on another holds that one instead.
      if (held) hold(id); else select(id);
    });
    card.addEventListener("keydown", (event) => {
      if (event.key === "Delete") close(id);
      if (event.key === " ") { event.preventDefault(); if (!event.repeat) hold(held === id ? null : id); }
    });
    card.addEventListener("keyup", (event) => { if (event.key === " ") event.preventDefault(); });
    swipeUpToClose(card, id);
    holdForOptions(card, id);

    task.append(label, card);
    return task;
  }

  // ---- a held card and its options

  function hold(id) {
    held = id;
    row.toggleAttribute("data-holding", Boolean(id));
    for (const task of row.querySelectorAll(".task")) task.toggleAttribute("data-selected", task.dataset.app === id);
    taskCommands.hidden = !id;
    if (id) taskCommands.setAttribute("aria-label", `Options for ${byId[id].dataset.name}`);
  }

  function holdForOptions(card, id) {
    let timer = null;
    let start = null;
    const cancel = () => { clearTimeout(timer); start = null; };
    card.addEventListener("pointerdown", (event) => {
      delete card.dataset.justHeld;
      if (event.button !== 0) return;
      start = { x: event.clientX, y: event.clientY };
      clearTimeout(timer);
      timer = setTimeout(() => { card.dataset.justHeld = ""; hold(id); }, duration("--motion-duration-hold"));
    });
    // Moving is a swipe, not a hold.
    card.addEventListener("pointermove", (event) => { if (start && Math.hypot(event.clientX - start.x, event.clientY - start.y) > 8) cancel(); });
    for (const type of ["pointerup", "pointercancel", "pointerleave"]) card.addEventListener(type, cancel);
    card.addEventListener("contextmenu", (event) => event.preventDefault());   // the browser's own long press
  }

  // A tap outside the cards finishes, and so does Escape.
  row.addEventListener("click", (event) => { if (!rowDragged && !event.target.closest(".task__card")) hold(null); });
  overview.addEventListener("keydown", (event) => {
    if (event.key !== "Escape" || !held) return;
    const card = row.querySelector(".task[data-selected] .task__card");
    hold(null);
    card?.focus();
  });
  // App information and split screen have no screens in the prototype: choosing one only finishes.
  taskCommands.addEventListener("click", (event) => { if (event.target.closest("[data-task-action]")) hold(null); });

  const isSideways = (dx, dy) => Math.abs(dx) > 6 && Math.abs(dx) > Math.abs(dy);

  // A finger scrolls the row natively. A mouse does not, so dragging with it is done
  // here: the row follows the pointer and settles on the card nearest to the center.
  let drag = null;
  let rowDragged = false;   // the click that ends a drag is not a tap outside the cards
  row.addEventListener("pointerdown", (event) => {
    rowDragged = false;
    if (event.pointerType === "mouse" && event.button === 0) drag = { x: event.clientX, y: event.clientY, left: row.scrollLeft, moving: false };
  });
  row.addEventListener("pointermove", (event) => {
    if (!drag) return;
    const dx = event.clientX - drag.x;
    const dy = event.clientY - drag.y;
    if (!drag.moving) {
      if (row.querySelector(".task__card[data-dragged]")) { drag = null; return; }   // the card is being swiped up
      if (!isSideways(dx, dy)) return;
      drag.moving = true;
      rowDragged = true;
      row.setPointerCapture(event.pointerId);     // the click that ends a drag no longer reaches the card
      row.style.scrollSnapType = "none";
    }
    row.scrollLeft = drag.left - dx;
  });
  const endDrag = () => {
    if (!drag) return;
    const { moving, left } = drag;
    drag = null;
    if (!moving) return;
    const tasks = [...row.querySelectorAll(".task")];
    const place = (task) => task.offsetLeft - (row.clientWidth - task.offsetWidth) / 2;
    const nearest = (at) => tasks.reduce((best, task, index) => (Math.abs(place(task) - at) < Math.abs(place(tasks[best]) - at) ? index : best), 0);
    const from = nearest(left);
    let to = nearest(row.scrollLeft);
    // A short but clear drag moves one card, as a flick of the finger does.
    const moved = row.scrollLeft - left;
    if (to === from && Math.abs(moved) > 40) to = Math.max(0, Math.min(tasks.length - 1, from + Math.sign(moved)));
    const settle = () => { if (!drag) row.style.scrollSnapType = ""; };
    if (motionAllowed()) {
      row.addEventListener("scrollend", settle, { once: true });
      setTimeout(settle, duration("--motion-duration-shrink") * 2);
      row.scrollTo({ left: place(tasks[to]), behavior: "smooth" });
    } else { row.scrollTo({ left: place(tasks[to]), behavior: "auto" }); settle(); }
  };
  row.addEventListener("pointerup", endDrag);
  row.addEventListener("pointercancel", endDrag);

  function swipeUpToClose(card, id) {
    let startX = 0;
    let startY = null;
    card.addEventListener("pointerdown", (event) => { startX = event.clientX; startY = event.clientY; delete card.dataset.dragged; });
    card.addEventListener("pointermove", (event) => {
      if (startY === null) return;
      // A sideways drag belongs to the row, not to the card.
      if (!card.dataset.dragged && isSideways(event.clientX - startX, event.clientY - startY)) { startY = null; return; }
      const dy = Math.min(0, event.clientY - startY);
      if (dy < -6) { card.dataset.dragged = "1"; card.setPointerCapture(event.pointerId); }
      if (card.dataset.dragged) card.style.transform = `translateY(${dy}px)`;
    });
    const end = (event) => {
      if (startY === null) return;
      const dy = event.clientY - startY;
      startY = null;
      if (dy < -90) close(id);
      else card.style.transform = "";
      setTimeout(() => delete card.dataset.dragged, 0);
    };
    card.addEventListener("pointerup", end);
    card.addEventListener("pointercancel", end);
  }

  function render(area) {
    row.replaceChildren();
    if (recents.length === 0) {
      const empty = document.createElement("p");
      empty.className = "multitask__empty type-body text-secondary";
      empty.textContent = "No recent apps";
      row.append(empty);
      return;
    }
    for (const id of recents) row.append(cardFor(id, area));
  }

  function center(id) {
    const task = row.querySelector(`.task[data-app="${id}"]`);
    if (task) row.scrollTo({ left: task.offsetLeft - (row.clientWidth - task.offsetWidth) / 2, behavior: "auto" });
  }

  function openOverview() {
    const from = foreground;
    const area = surfaceOf(from).getBoundingClientRect();
    show("overview");
    render(area);
    if (from === "home") {
      // From Home there is no screen to shrink: every app arrives, the newest in the center.
      center(recents[recents.length - 1]);
      arrive(null);
      return;
    }
    // The previous app sits in the center, so "open and tap" switches between the last two.
    center(recents[recents.length - 2] ?? from);
    const card = row.querySelector(`.task[data-app="${from}"] .task__card`);
    if (card) shrink(card, area, { reverse: false });
    arrive(from);
  }

  // The other apps arrive from the left, one just after another (Feather).
  function arrive(exceptId) {
    if (!motionAllowed()) return;
    const distance = token("--motion-distance-arrive");
    const step = duration("--motion-duration-feather-step");
    const others = [...row.querySelectorAll(".task")].filter((task) => task.dataset.app !== exceptId).reverse();
    others.forEach((task, index) => {
      // Animate what is inside the task, never the task itself: the task is the
      // scroll-snap target, and moving it would make the row re-snap mid-animation.
      for (const part of task.children) {
        part.animate(
          [{ transform: `translateX(-${distance})`, opacity: 0 }, { transform: "none", opacity: 1 }],
          { duration: duration("--motion-duration-shrink"), delay: index * step, easing: token("--motion-easing-standard"), fill: "backwards" });
      }
    });
    const ownLabel = exceptId && row.querySelector(`.task[data-app="${exceptId}"] .task__label`);
    if (ownLabel) ownLabel.animate([{ opacity: 0 }, { opacity: 1 }], { duration: duration("--motion-duration-shrink"), easing: token("--motion-easing-standard") });
  }

  // Leaving: the other apps move away from the chosen one, those on its left
  // to the left and those on its right to the right, while its card grows.
  function depart(chosenId) {
    if (!motionAllowed()) return;
    const distance = token("--motion-distance-arrive");
    const tasks = [...row.querySelectorAll(".task")];
    const chosen = tasks.findIndex((task) => task.dataset.app === chosenId);
    tasks.forEach((task, index) => {
      if (index === chosen) {
        task.querySelector(".task__label")?.animate([{ opacity: 1 }, { opacity: 0 }],
          { duration: duration("--motion-duration-shrink"), easing: token("--motion-easing-standard"), fill: "forwards" });
        return;
      }
      const away = index < chosen ? `-${distance}` : distance;
      for (const part of task.children) {
        part.animate([{ transform: "none", opacity: 1 }, { transform: `translateX(${away})`, opacity: 0 }],
          { duration: duration("--motion-duration-shrink"), easing: token("--motion-easing-standard"), fill: "forwards" });
      }
    });
  }

  async function select(id) {
    const card = row.querySelector(`.task[data-app="${id}"] .task__card`);
    const area = overview.getBoundingClientRect();
    depart(id);
    if (card) await shrink(card, area, { reverse: true });
    recents = recents.filter((other) => other !== id).concat(id);
    show(id);
  }

  function close(id) {
    if (held === id) hold(null);
    const task = row.querySelector(`.task[data-app="${id}"]`);
    recents = recents.filter((other) => other !== id);
    const finish = () => { task?.remove(); if (recents.length === 0) render(); };
    if (task && motionAllowed()) {
      task.animate([{ opacity: 1 }, { transform: "translateY(-60%)", opacity: 0 }],
        { duration: duration("--motion-duration-flip"), easing: token("--motion-easing-standard") }).finished.then(finish, finish);
    } else finish();
  }

  function leaveOverview() {
    // Leaving without choosing returns to the newest app; with none left, to Home.
    if (recents.length === 0) show("home");
    else select(recents[recents.length - 1]);
  }

  document.querySelector('[data-action="recents"]').addEventListener("click", () => (isOpen() ? leaveOverview() : openOverview()));
  document.querySelector('[data-action="back"]').addEventListener("click", () => {
    if (held) { hold(null); return; }
    if (isOpen()) { leaveOverview(); return; }
    for (const handler of backHandlers) if (handler()) return;
    if (foreground !== "home") goHome();
  });
  document.querySelector('[data-action="home"]').addEventListener("click", async () => {
    for (const handler of backHandlers) handler();
    // The home action always lands on the Tile Grid, whichever page Home was on.
    document.dispatchEvent(new CustomEvent("brise:home-target"));
    await goHome();
    document.dispatchEvent(new CustomEvent("brise:home"));
  });
  document.querySelector('[data-action="close-all"]').addEventListener("click", () => { recents = []; render(); });

  return {
    openApp,
    goHome,
    hasApp: (id) => Boolean(byId[id]),
    motionAllowed,
    token,
    duration,
    // A handler returns true when it consumed the back action.
    onBack: (handler) => backHandlers.push(handler),
    foreground: () => foreground,
  };
})();
