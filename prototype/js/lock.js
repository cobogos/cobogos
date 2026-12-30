// The lock screen: the clock, the date, the next event, and how many
// notifications each app has. Swiping up unlocks.

(() => {
  const { motionAllowed, duration } = window.brise;
  const { icon, enter } = window.briseHome;
  const lock = document.querySelector("#lock");
  const screen = document.querySelector(".device__screen");

  function tick() {
    const now = new Date();
    document.querySelector("#lock-clock").textContent = now.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
    document.querySelector("#lock-date").textContent = now.toLocaleDateString("en", { weekday: "long", day: "numeric", month: "long" });
  }
  tick();
  setInterval(tick, 20000);

  function showCounts() {
    const row = document.querySelector("#lock-counts");
    row.replaceChildren(...window.briseNotifications.counts().map(([glyph, count]) => {
      const item = document.createElement("span");
      item.className = "lock__count type-title";
      item.innerHTML = icon(glyph, "");
      item.append(String(count));
      return item;
    }));
  }

  function lockPhone() {
    window.briseNotifications.close();
    showCounts();
    lock.style.transform = "";
    lock.hidden = false;
    screen.dataset.locked = "";
  }

  function unlock() {
    if (lock.hidden) return;
    const finish = () => {
      lock.hidden = true;
      lock.classList.remove("lock--settling");
      lock.style.transform = "";
      delete screen.dataset.locked;
      // Arriving at the Tile Grid plays the classic arrival of the Tiles.
      if (window.brise.foreground() === "home") enter();
    };
    if (!motionAllowed()) { finish(); return; }
    lock.classList.add("lock--settling");
    lock.style.transform = "translateY(-100%)";
    setTimeout(finish, duration("--motion-duration-panel") + 30);
  }

  // The screen follows the finger; past a third of the way it unlocks, otherwise it settles back.
  let startY = null;
  lock.addEventListener("pointerdown", (event) => {
    startY = event.clientY;
    lock.classList.remove("lock--settling");
    lock.setPointerCapture(event.pointerId);
  });
  lock.addEventListener("pointermove", (event) => {
    if (startY === null) return;
    lock.style.transform = `translateY(${Math.min(0, event.clientY - startY)}px)`;
  });
  const end = (event) => {
    if (startY === null) return;
    const moved = event.clientY - startY;
    startY = null;
    if (moved < -lock.clientHeight / 3) { unlock(); return; }
    lock.classList.add("lock--settling");
    lock.style.transform = "";
  };
  lock.addEventListener("pointerup", end);
  lock.addEventListener("pointercancel", end);
  lock.addEventListener("keydown", (event) => {
    if (event.key === "Enter" || event.key === " " || event.key === "ArrowUp") { event.preventDefault(); unlock(); }
  });

  document.querySelector("#lock-phone")?.addEventListener("click", lockPhone);
  window.briseLock = { lock: lockPhone, unlock };
})();
