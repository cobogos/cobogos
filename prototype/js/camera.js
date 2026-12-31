// Camera: the picture fills the screen, and everything that is touched sits at the bottom
// (docs/brise/camera.md). The scene is drawn: no camera is used.

(() => {
  const { onBack, motionAllowed, duration } = window.brise;
  const surface = document.querySelector('main.app[data-app="camera"]');
  const screen = document.querySelector(".device__screen");
  const el = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };
  const icon = (name) => window.briseIcon(name);

  const MODES = ["Video", "Photo", "Scan"];
  const ZOOMS = [[0.6, ".6"], [1, "1"], [2, "2"]];
  const FLASH = ["Off", "Auto", "On"];

  let mode = "Photo";
  let zoom = 1;
  let flash = 1;
  let more = false;
  let front = false;
  let taken = 0;
  let recording = null;    // when the recording began
  const options = { timer: false, guides: false };

  const page = el(`<div class="camera__page">
    <div class="camera__scene" aria-hidden="true"><div class="camera__view"><span class="camera__sun"></span><span class="camera__hill"></span><span class="camera__sea"></span></div><div class="camera__guides"></div></div>
    <p class="camera__time type-title" role="timer" hidden></p>
    <div class="camera__controls">
      <div class="camera__more" hidden></div>
      <div class="camera__row">
        <button class="camera__button" type="button" data-do="flash">${icon("bolt")}<span class="type-caption"></span></button>
        <div class="camera__zooms" role="group" aria-label="Zoom"></div>
        <button class="camera__button" type="button" data-do="more" aria-label="More">${icon("more")}</button>
      </div>
      <div class="camera__row">
        <button class="camera__last" type="button" aria-label="Last picture"></button>
        <button class="camera__shutter" type="button"><span></span></button>
        <button class="camera__button" type="button" data-do="flip" aria-label="Change camera">${icon("flip")}</button>
      </div>
      <div class="camera__modes" role="tablist"></div>
    </div>
  </div>`);
  surface.append(page);
  const part = (name) => page.querySelector(`.camera__${name}`);
  const button = (name) => page.querySelector(`[data-do="${name}"]`);

  function render() {
    page.dataset.mode = mode.toLowerCase();
    page.toggleAttribute("data-front", front);
    page.toggleAttribute("data-recording", Boolean(recording));
    part("view").style.setProperty("--zoom", zoom);
    part("guides").hidden = !options.guides;
    part("time").hidden = !recording;
    part("more").hidden = !more || mode === "Scan";
    part("more").replaceChildren(...[["timer", "timer", "Timer"], ["guides", "guides", "Grid"]].map(([id, glyph, label]) => {
      const tile = el(`<button class="call__control" type="button">${icon(glyph)}<span class="type-caption">${label}</span></button>`);
      tile.setAttribute("aria-pressed", String(options[id]));
      tile.addEventListener("click", () => { options[id] = !options[id]; render(); });
      return tile;
    }));
    button("flash").lastElementChild.textContent = FLASH[flash];
    button("flash").setAttribute("aria-label", `Flash: ${FLASH[flash]}`);
    button("more").setAttribute("aria-expanded", String(more));
    part("zooms").replaceChildren(...ZOOMS.map(([value, text]) => {
      const choice = el('<button type="button"></button>');
      choice.textContent = value === zoom ? `${text}×` : text;
      choice.setAttribute("aria-pressed", String(value === zoom));
      choice.addEventListener("click", () => { zoom = value; render(); });
      return choice;
    }));
    part("last").toggleAttribute("data-taken", taken > 0);
    part("shutter").setAttribute("aria-label", mode === "Video" ? (recording ? "Stop" : "Record") : "Take a picture");
    part("shutter").hidden = mode === "Scan";
    part("modes").replaceChildren(...MODES.map((name) => {
      const tab = el('<button type="button" role="tab"></button>');
      tab.textContent = name;
      tab.setAttribute("aria-selected", String(name === mode));
      tab.addEventListener("click", () => change(name));
      return tab;
    }));
  }

  function change(name) {
    if (recording || !name) return;
    mode = name;
    render();
  }

  button("flash").addEventListener("click", () => { flash = (flash + 1) % FLASH.length; render(); });
  button("more").addEventListener("click", () => { more = !more; render(); });
  button("flip").addEventListener("click", () => {
    front = !front;
    render();
    if (motionAllowed()) part("scene").animate([{ transform: "rotateY(90deg)" }, { transform: "none" }], { duration: duration("--motion-duration-flip"), easing: window.brise.token("--motion-easing-standard") });
  });
  part("shutter").addEventListener("click", () => {
    if (mode === "Video") {
      recording = recording ? null : Date.now();
      if (!recording) taken += 1;
    } else {
      taken += 1;
      if (motionAllowed()) part("scene").animate([{ opacity: 0 }, { opacity: 1 }], { duration: duration("--motion-duration-tilt") });
    }
    render();
    tick();
  });

  // Dragging the picture sideways changes the mode, as it changes the section of a Pivot.
  let from = null;
  part("scene").addEventListener("pointerdown", (event) => { from = event.clientX; });
  part("scene").addEventListener("pointerup", (event) => {
    const moved = event.clientX - (from ?? event.clientX);
    from = null;
    if (Math.abs(moved) > parseFloat(window.brise.token("--size-touch-target"))) change(MODES[MODES.indexOf(mode) + (moved < 0 ? 1 : -1)]);
  });

  function tick() {
    if (!recording) return;
    const seconds = Math.floor((Date.now() - recording) / 1000);
    part("time").textContent = `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;
  }
  setInterval(tick, 500);

  onBack(() => {
    if (window.brise.foreground() !== "camera" || !more) return false;
    more = false;
    render();
    return true;
  });
  document.addEventListener("brise:surface", (event) => {
    if (event.detail === "camera") { screen.dataset.over = "camera"; render(); } else { delete screen.dataset.over; recording = null; }
  });
  window.briseCamera = { change };
})();
