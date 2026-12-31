// A notification, or a call, arriving while the phone is in use: one band at the top of the screen
// (docs/brise/status-and-actions.md). Every message here is made up.

(() => {
  const { onBack, hasApp, openApp, motionAllowed, duration, token } = window.brise;
  const screen = document.querySelector(".device__screen");
  const band = document.querySelector("#arriving");
  const AWAY = 60;          // how far a swipe goes before it counts
  const MESSAGES = [
    { app: "messages", appName: "Messages", icon: "message", title: "Ana", text: "I am here, where are you?", actions: ["Reply", "Mark as read"] },
    { app: "messages", appName: "Messages", icon: "message", title: "Bruno", text: "The new build is up", actions: ["Reply", "Mark as read"] },
    { app: "calendar", appName: "Calendar", icon: "calendar", title: "Gym", text: "In 15 minutes" },
  ];

  let shown = null;
  let open = false;         // pulled down: its actions show, and it waits
  let writing = false;
  let timer = null;
  let turn = 0;             // a motion that ends late must not touch the next notification
  let next = 0;
  let id = 1000;

  const el = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };
  const thin = () => Boolean(screen.dataset.over) && !open && !shown.stays;

  function wait() {
    clearTimeout(timer);
    // Time to read, and not a movement: Reduced motion does not shorten it.
    if (!open && !shown.stays) timer = setTimeout(() => leave("up"), parseFloat(token("--motion-duration-notification")));
  }

  function render() {
    band.toggleAttribute("data-thin", thin());
    band.toggleAttribute("data-open", open);
    const body = el(`<button class="arriving__body" type="button">${window.briseIcon(shown.icon)}<span class="arriving__words"><strong></strong><span></span></span></button>`);
    body.querySelector("strong").textContent = shown.title;
    body.querySelector("strong + span").textContent = shown.text;
    body.setAttribute("aria-label", `${shown.appName}: ${shown.title}, ${shown.text}`);
    body.addEventListener("click", enter);
    band.replaceChildren(body);
    if (shown.stays) {
      const row = el('<div class="arriving__actions"></div>');
      row.append(...shown.buttons);
      band.append(row);
    }
    if (open && shown.actions) band.append(writing ? replyRow() : actionRow());
    // It says that there is more below.
    if (shown.actions) band.append(el('<span class="arriving__handle" aria-hidden="true"></span>'));
  }

  function actionRow() {
    const row = el('<div class="arriving__actions"></div>');
    row.append(...shown.actions.map((label) => {
      const button = el('<button class="arriving__action" type="button"></button>');
      button.textContent = label;
      button.addEventListener("click", () => {
        if (label !== "Reply") { dismiss(1); return; }
        writing = true;
        render();
        band.querySelector("input").focus({ preventScroll: true });
      });
      return button;
    }));
    return row;
  }

  function replyRow() {
    const row = el(`<form class="arriving__actions"><input class="field" type="text" placeholder="Reply" autocomplete="off"><button class="arriving__action arriving__send" type="submit" aria-label="Send" disabled>${window.briseIcon("send")}</button></form>`);
    const [field, send] = row.children;
    field.setAttribute("aria-label", `Reply to ${shown.title}`);
    field.addEventListener("input", () => { send.disabled = !field.value.trim(); });
    // There is nowhere to send it to: answering is what makes the notification leave.
    row.addEventListener("submit", (event) => { event.preventDefault(); if (field.value.trim()) dismiss(1); });
    return row;
  }

  // Over the lock screen and a call, and with the action center open, there is already a place for it.
  const quiet = () => window.briseControls.on("dnd") || window.briseNotifications.isOpen() || screen.dataset.cover || "locked" in screen.dataset;

  function arrive(message) {
    const item = { ...message, id: ++id };
    window.briseNotifications.add(item);
    // One being answered is not taken away: the new one waits in the action center.
    if (quiet() || open || shown?.stays) return;
    present(item);
  }

  function present(item) {
    const replaces = Boolean(shown);
    turn += 1;
    shown = item;
    band.hidden = false;
    band.style.transform = "";
    band.getAnimations().forEach((animation) => animation.cancel());
    screen.toggleAttribute("data-arriving", true);
    render();
    if (motionAllowed()) {
      const target = replaces ? band.querySelector(".arriving__body") : band;
      target.animate([{ transform: `perspective(${token("--motion-turnstile-perspective")}) rotateX(${replaces ? 90 : -90}deg)` }, { transform: "none" }],
        { duration: duration("--motion-duration-turnstile"), easing: token("--motion-easing-standard") });
    }
    wait();
  }

  // A call: { icon, title, text, buttons, enter, away }. It waits for an answer, and a swipe
  // to a side does nothing, so that no call is declined by accident.
  function hold(item) {
    open = false;
    writing = false;
    present({ ...item, stays: true });
  }

  function pull() {
    if (!shown || shown.stays) return;
    if (!shown.actions) { wait(); return; }
    open = true;
    render();
    wait();
  }

  // Up only takes it out of the way; to a side, it is dismissed.
  async function leave(way) {
    if (!shown) return;
    clearTimeout(timer);
    const mine = ++turn;
    shown = null;
    open = false;
    writing = false;
    if (motionAllowed()) {
      const to = way === "up" ? "translateY(-100%)" : `translateX(${way * 100}%)`;
      await band.animate([{ transform: band.style.transform || "none" }, { transform: to }],
        { duration: duration("--motion-duration-flip"), easing: token("--motion-easing-standard"), fill: "forwards" }).finished.catch(() => {});
    }
    if (mine !== turn) return;
    band.hidden = true;
    band.replaceChildren();
    band.style.transform = "";
    band.getAnimations().forEach((animation) => animation.cancel());
    screen.toggleAttribute("data-arriving", false);
  }

  function putAway() {
    const { away } = shown;
    leave("up");
    away?.();
  }

  function dismiss(direction) {
    if (shown.stays) return;
    window.briseNotifications.remove(shown.id);
    leave(direction);
  }

  function enter() {
    if (!shown || band.dataset.swiped) return;
    if (shown.stays) { shown.enter(); return; }
    const { app, id: read } = shown;
    leave("up");
    if (!hasApp(app)) return;
    window.briseNotifications.remove(read);
    openApp(app);
  }

  // The first direction a finger takes is the one the band follows.
  let drag = null;
  band.addEventListener("pointerdown", (event) => {
    if (!shown || event.target.closest("input")) return;
    clearTimeout(timer);
    drag = { x: event.clientX, y: event.clientY, axis: null };
  });
  band.addEventListener("pointermove", (event) => {
    if (!drag) return;
    const dx = event.clientX - drag.x, dy = event.clientY - drag.y;
    if (!drag.axis && Math.hypot(dx, dy) > 8) { drag.axis = Math.abs(dx) > Math.abs(dy) ? "x" : "y"; band.setPointerCapture(event.pointerId); }
    if (drag.axis === "x") band.style.transform = `translateX(${dx}px)`;
    if (drag.axis === "y") band.style.transform = `translateY(${Math.min(0, dy)}px)`;
  });
  const drop = (event) => {
    if (!drag) return;
    const { x, y, axis } = drag;
    drag = null;
    if (!axis) { wait(); return; }
    band.dataset.swiped = "1";
    setTimeout(() => delete band.dataset.swiped, 0);
    const dx = event.clientX - x, dy = event.clientY - y;
    if (event.type === "pointerup" && axis === "x" && Math.abs(dx) > AWAY && !shown.stays) { dismiss(Math.sign(dx)); return; }
    if (event.type === "pointerup" && axis === "y" && dy < -AWAY / 3) { putAway(); return; }
    band.style.transform = "";
    if (event.type === "pointerup" && axis === "y" && dy > AWAY / 3) pull(); else wait();
  };
  band.addEventListener("pointerup", drop);
  band.addEventListener("pointercancel", drop);
  band.addEventListener("keydown", (event) => {
    if (event.target.closest("input") && event.key !== "Escape") return;
    const act = { Delete: () => dismiss(1), ArrowDown: pull, ArrowUp: putAway, Escape: putAway }[event.key];
    if (act && shown) { event.preventDefault(); event.stopPropagation(); act(); }
  });
  band.addEventListener("focusin", () => clearTimeout(timer));
  band.addEventListener("focusout", (event) => { if (shown && !band.contains(event.relatedTarget)) wait(); });

  // Back leaves the reply first, and then the notification, before the app behind it.
  onBack(() => {
    if (!shown || !open) return false;
    if (writing) { writing = false; render(); } else leave("up");
    return true;
  });

  document.querySelector("#send-notification").addEventListener("click", () => { arrive(MESSAGES[next++ % MESSAGES.length]); });
  window.briseArriving = { arrive: (index = 0) => arrive(MESSAGES[index]), pull, leave, hold };
})();
