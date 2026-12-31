// Clock: alarms, other cities, a timer, and a stopwatch, as a Pivot, and the screen of an
// alarm that sounds (docs/brise/clock.md).

(() => {
  const { onBack, motionAllowed, duration } = window.brise;
  const screen = document.querySelector(".device__screen");
  const surface = document.querySelector('main.app[data-app="clock"]');
  const ringing = document.querySelector("#alarm");
  const el = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };
  const icon = (name) => window.briseIcon(name);
  const two = (number) => String(number).padStart(2, "0");

  const DAYS = ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"];
  const WORK = [1, 2, 3, 4, 5];
  const PRESETS = [1, 3, 5, 10, 15, 20, 30, 45];
  // The hours a city is ahead of the phone. Made up, as the phone could be anywhere.
  const CITIES = [["Olinda", 0], ["Lisbon", 3], ["Tokyo", 12]];

  let alarms = [
    { hour: 6, minute: 30, days: WORK, on: true },
    { hour: 8, minute: 0, days: [0, 6], on: true },
    { hour: 13, minute: 15, days: [], on: false },
  ];
  let section = 0;
  let editing = null;      // { index, hour, minute, days }: the alarm being set
  let timer = null;        // { total, left, running }
  let watch = { passed: 0, since: null, laps: [] };

  function days(chosen) {
    const key = [...chosen].sort().join();
    if (!key) return "Once";
    if (key === WORK.join()) return "Weekdays";
    if (key === "0,6") return "Weekends";
    if (chosen.length === 7) return "Every day";
    return [...chosen].sort().map((day) => DAYS[day].slice(0, 3)).join(", ");
  }

  // ---- alarms

  function alarmList() {
    const list = el('<div class="clock__list"></div>');
    list.append(...alarms.map((alarm, index) => {
      const row = el('<div class="alarm-row"><button type="button"><span class="type-display"></span><span class="type-caption text-secondary"></span></button><label class="toggle"><input type="checkbox"><span class="toggle__track"><span class="toggle__thumb"></span></span></label></div>');
      row.toggleAttribute("data-off", !alarm.on);
      row.querySelector(".type-display").textContent = `${two(alarm.hour)}:${two(alarm.minute)}`;
      row.querySelector(".type-caption").textContent = days(alarm.days);
      row.querySelector("button").addEventListener("click", () => { editing = { index, ...alarm }; render(); });
      const input = row.querySelector("input");
      input.checked = alarm.on;
      input.setAttribute("aria-label", `Alarm at ${two(alarm.hour)}:${two(alarm.minute)}`);
      input.addEventListener("change", () => { alarm.on = input.checked; row.toggleAttribute("data-off", !alarm.on); });
      return row;
    }));
    return list;
  }

  // A column of numbers that is turned with the finger, the chosen one in the middle.
  function wheel(count, value, label, change) {
    const column = el(`<div class="wheel" tabindex="0" role="spinbutton" aria-label="${label}" aria-valuemin="0" aria-valuemax="${count - 1}"></div>`);
    column.append(...Array.from({ length: count }, (_, number) => { const line = el('<span class="type-display"></span>'); line.textContent = two(number); return line; }));
    const mark = (number) => {
      [...column.children].forEach((line, index) => line.toggleAttribute("data-on", index === number));
      column.setAttribute("aria-valuenow", String(number));
      change(number);
    };
    const go = (number) => { column.scrollTop = number * column.firstElementChild.offsetHeight; };
    column.addEventListener("scroll", () => {
      // The last movement of a wheel can be told after its page is gone.
      if (!column.isConnected) return;
      const number = Math.min(count - 1, Math.max(0, Math.round(column.scrollTop / column.firstElementChild.offsetHeight)));
      if (String(number) !== column.getAttribute("aria-valuenow")) mark(number);
    }, { passive: true });
    column.addEventListener("click", (event) => { const at = [...column.children].indexOf(event.target); if (at >= 0) go(at); });
    column.addEventListener("keydown", (event) => {
      const step = { ArrowDown: 1, ArrowUp: -1 }[event.key];
      if (step) { event.preventDefault(); go(Math.min(count - 1, Math.max(0, Number(column.getAttribute("aria-valuenow")) + step))); }
    });
    mark(value);
    requestAnimationFrame(() => go(value));
    return column;
  }

  function renderEditor() {
    const page = el('<div class="alarm-edit"><header><h1 class="type-display">alarm</h1></header><div class="wheels"></div><div class="setting-group"><p class="type-title">Repeat</p><p class="type-caption text-secondary"></p><div class="choices choices--even"></div></div></div>');
    const colon = el('<span class="type-display" aria-hidden="true">:</span>');
    page.querySelector(".wheels").append(
      wheel(24, editing.hour, "Hour", (value) => { editing.hour = value; }), colon,
      wheel(60, editing.minute, "Minute", (value) => { editing.minute = value; }));
    const line = page.querySelector(".type-caption");
    line.textContent = days(editing.days);
    page.querySelector(".choices").append(...DAYS.map((name, day) => {
      const button = el('<button class="choice" type="button"></button>');
      button.textContent = name[0];
      button.setAttribute("aria-label", name);
      button.setAttribute("aria-pressed", String(editing.days.includes(day)));
      button.addEventListener("click", () => {
        editing.days = editing.days.includes(day) ? editing.days.filter((other) => other !== day) : [...editing.days, day];
        button.setAttribute("aria-pressed", String(editing.days.includes(day)));
        line.textContent = days(editing.days);
      });
      return button;
    }));
    const known = editing.index !== undefined;
    surface.replaceChildren(page, commands([["check", "Save", () => {
      const { hour, minute, days: chosen, index } = editing;
      const alarm = { hour, minute, days: chosen, on: true };
      if (known) alarms[index] = alarm; else alarms.push(alarm);
      editing = null;
      render();
    }], ...(known ? [["trash", "Delete", () => { alarms.splice(editing.index, 1); editing = null; render(); }]] : [])]));
  }

  // ---- other cities

  function cities() {
    const list = el('<div class="clock__list"></div>');
    list.append(...CITIES.map(([name, ahead]) => {
      const there = new Date(Date.now() + ahead * 3600000);
      const other = there.getDate() !== new Date().getDate();
      const row = el('<div class="city-row"><span class="setting-row__text"><span class="type-title"></span><span class="type-caption text-secondary"></span></span><span class="type-display"></span></div>');
      row.querySelector(".type-title").textContent = name;
      row.querySelector(".type-caption").textContent = ahead ? `${ahead} hours ahead${other ? ", tomorrow" : ""}` : "Here";
      row.querySelector(".type-display").textContent = `${two(there.getHours())}:${two(there.getMinutes())}`;
      return row;
    }));
    return list;
  }

  // ---- the timer: a block that empties

  const spell = (seconds) => `${Math.floor(seconds / 60)}:${two(Math.ceil(seconds) % 60)}`;

  function timerPage() {
    if (!timer) {
      const grid = el('<div class="tile-grid"></div>');
      grid.append(...PRESETS.map((minutes) => {
        const tile = el('<button class="tile tile--small" type="button"><span class="tile__center"><span class="type-pivot"></span><span class="type-caption">min</span></span></button>');
        tile.querySelector(".type-pivot").textContent = minutes;
        tile.setAttribute("aria-label", `Start ${minutes} minutes`);
        tile.addEventListener("click", () => { timer = { total: minutes * 60, left: minutes * 60, running: true }; render(); });
        return tile;
      }));
      return grid;
    }
    const page = el('<div class="timer"><div class="timer__block"><span class="timer__left"></span><span class="type-display clock__big"></span></div><div class="dialog__actions"><button class="button" type="button"></button><button class="button button--outlined" type="button">Cancel</button></div></div>');
    const [hold, cancel] = page.querySelectorAll("button");
    hold.textContent = timer.running ? "Pause" : "Resume";
    hold.addEventListener("click", () => { timer.running = !timer.running; hold.textContent = timer.running ? "Pause" : "Resume"; });
    cancel.addEventListener("click", () => { timer = null; render(); });
    showTimer(page);
    return page;
  }

  function showTimer(page = surface.querySelector(".timer")) {
    if (!page || !timer) return;
    page.querySelector(".clock__big").textContent = spell(timer.left);
    page.querySelector(".timer__left").style.transform = `scaleY(${timer.left / timer.total})`;
  }

  // ---- the stopwatch

  const passed = () => watch.passed + (watch.since ? Date.now() - watch.since : 0);
  const spellWatch = (ms) => `${Math.floor(ms / 60000)}:${two(Math.floor(ms / 1000) % 60)}.${Math.floor(ms / 100) % 10}`;

  function stopwatch() {
    const page = el('<div class="stopwatch"><p class="type-display clock__big"></p><div class="dialog__actions"><button class="button" type="button"></button><button class="button button--outlined" type="button"></button></div><ol class="laps"></ol></div>');
    const [go, other] = page.querySelectorAll("button");
    const show = () => {
      page.querySelector(".clock__big").textContent = spellWatch(passed());
      go.textContent = watch.since ? "Stop" : "Start";
      other.textContent = watch.since ? "Lap" : "Reset";
      other.hidden = !watch.since && !watch.passed;
      page.querySelector("ol").replaceChildren(...watch.laps.map((lap, index) => {
        const line = el('<li><span class="type-title"></span><span class="type-title text-secondary"></span></li>');
        line.firstElementChild.textContent = `Lap ${index + 1}`;
        line.lastElementChild.textContent = spellWatch(lap - (watch.laps[index - 1] ?? 0));
        return line;
      }).reverse());
    };
    go.addEventListener("click", () => {
      watch = watch.since ? { ...watch, passed: passed(), since: null } : { ...watch, since: Date.now() };
      show();
    });
    other.addEventListener("click", () => {
      if (watch.since) watch.laps.push(passed()); else watch = { passed: 0, since: null, laps: [] };
      show();
    });
    show();
    return page;
  }

  // ---- the app

  function commands(actions) {
    const bar = el('<div class="command-bar"></div>');
    bar.append(...actions.map(([glyph, label, act]) => {
      const button = el(`<button class="command-bar__action" type="button">${icon(glyph)}<span></span></button>`);
      button.lastElementChild.textContent = label;
      button.addEventListener("click", act);
      return button;
    }));
    return bar;
  }

  const SECTIONS = [
    ["alarm", "Alarm", () => [alarmList()]],
    ["browser", "World", () => [cities()]],
    ["hourglass", "Timer", () => [timerPage()]],
    ["timer", "Stopwatch", () => [stopwatch()]],
  ];

  // Only alarms have an action of their own; the other sections carry theirs in the page.
  function showCommands() {
    surface.querySelector(":scope > .command-bar")?.remove();
    if (section === 0) surface.append(commands([["add", "New alarm", () => { editing = { hour: 7, minute: 0, days: [] }; render(); }]]));
  }

  function render() {
    if (editing) { renderEditor(); return; }
    window.brisePivot.build(surface, { title: "clock", sections: SECTIONS, section, onSection: (index) => { section = index; showCommands(); } });
    showCommands();
  }

  setInterval(() => {
    if (timer?.running) {
      timer.left = Math.max(0, timer.left - 0.1);
      if (timer.left === 0) { timer = null; if (window.brise.foreground() === "clock" && !editing) render(); ring("Timer"); return; }
      showTimer();
    }
    const face = surface.querySelector(".stopwatch .clock__big");
    if (face && watch.since) face.textContent = spellWatch(passed());
  }, 100);

  // ---- an alarm that sounds takes the whole screen, as a call does

  function ring(what) {
    const now = new Date();
    const page = el('<div class="call__page"><header><p class="type-title"></p><h1 class="type-display clock__big"></h1></header><div class="call__middle"></div><div class="call__foot"><button class="call__action" type="button">Stop</button><button class="call__action call__action--plain" type="button"></button></div></div>');
    page.querySelector(".type-title").textContent = what;
    page.querySelector("h1").textContent = what === "Timer" ? "0:00" : `${two(now.getHours())}:${two(now.getMinutes())}`;
    const [stop, later] = page.querySelectorAll("button");
    later.textContent = what === "Timer" ? "1 more minute" : "Snooze";
    stop.addEventListener("click", quiet);
    later.addEventListener("click", () => { quiet(); if (what === "Timer") { timer = { total: 60, left: 60, running: true }; if (window.brise.foreground() === "clock") render(); } });
    ringing.replaceChildren(page);
    ringing.hidden = false;
    screen.dataset.cover = "alarm";
    if (motionAllowed()) ringing.animate([{ transform: "translateY(100%)" }, { transform: "none" }], { duration: duration("--motion-duration-panel"), easing: window.brise.token("--motion-easing-standard") });
  }

  function quiet() { ringing.hidden = true; delete screen.dataset.cover; }

  onBack(() => {
    if (!ringing.hidden) return true;      // it is stopped, never left
    if (window.brise.foreground() !== "clock" || !editing) return false;
    editing = null;
    render();
    return true;
  });
  document.addEventListener("brise:surface", (event) => { if (event.detail === "clock") render(); });
  document.querySelector("#ring-alarm").addEventListener("click", () => ring("Alarm"));
  window.briseClock = { ring, open: (index) => { editing = null; section = index; render(); }, start: (seconds, left = seconds) => { timer = { total: seconds, left, running: true }; render(); } };
})();
