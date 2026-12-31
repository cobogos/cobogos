// What each category of Settings holds, except Personalization, whose controls are real and
// live in settings.js. Wi-Fi, Bluetooth, and the other quick controls are the ones of the
// Action Center, and the choices of the system and of the screen lock are real too. The rest is sample content.

window.briseSettingsPages = ({ el, choiceGroup, ask, open }) => {
  const words = (node, name, detail) => {
    node.querySelector(".type-title").textContent = name;
    const line = node.querySelector(".type-caption");
    if (detail) line.textContent = detail; else line.remove();
    return node;
  };
  const TEXT = '<span class="setting-row__text"><span class="type-title"></span><span class="type-caption text-secondary"></span></span>';

  // What was changed here lasts as long as the visit.
  const kept = {};
  const keep = (name, first) => (kept[name] ??= first);

  const value = (name, detail) => words(el(`<div class="setting-row">${TEXT}</div>`), name, detail);
  const link = (name, detail, act) => { const row = words(el(`<button class="setting-row" type="button">${TEXT}</button>`), name, detail); row.addEventListener("click", act); return row; };
  const heading = (text) => { const line = el('<h2 class="type-overline settings__heading"></h2>'); line.textContent = text; return line; };

  function toggle(name, detail, on, change = () => {}) {
    const row = words(el(`<label class="setting-row toggle">${TEXT}<input type="checkbox"><span class="toggle__track"><span class="toggle__thumb"></span></span></label>`), name, detail);
    const input = row.querySelector("input");
    input.checked = keep(name, on);
    input.addEventListener("change", () => { kept[name] = input.checked; change(input.checked); });
    return row;
  }
  // The same control as in the Action Center.
  function quick(id, name, detail) {
    const row = toggle(name, detail, false, (on) => window.briseControls.set(id, on));
    row.querySelector("input").checked = window.briseControls.on(id);
    return row;
  }
  function choice(name, options) {
    const group = el('<div class="setting-group"><p class="type-title"></p><div class="choices choices--even"></div></div>');
    group.querySelector("p").textContent = name;
    keep(name, options[0]);
    group.querySelector(".choices").append(...options.map((text) => {
      const button = el('<button class="choice" type="button"></button>');
      button.textContent = text;
      button.setAttribute("aria-pressed", String(kept[name] === text));
      button.addEventListener("click", () => {
        kept[name] = text;
        for (const other of button.parentElement.children) other.setAttribute("aria-pressed", String(other === button));
      });
      return button;
    }));
    return group;
  }
  function slider(name, first, change = () => {}) {
    const row = el('<label class="slider"><span class="type-title"></span><input type="range" min="0" max="100" step="1"></label>');
    row.querySelector("span").textContent = name;
    const input = row.querySelector("input");
    input.value = keep(name, first);
    input.addEventListener("input", () => { kept[name] = input.value; change(Number(input.value)); });
    return row;
  }
  // A share of something: a name, how much, and a bar as long as it is.
  function share(name, detail, percent) {
    const row = el('<div class="share"><span class="type-title"></span><span class="type-caption text-secondary"></span><span class="share__bar"><span></span></span></div>');
    row.style.setProperty("--share", `${percent}%`);
    return words(row, name, detail);
  }
  const block = (percent, big, line) => {
    const node = el('<div class="timer__block settings__block"><span class="timer__left"></span><span class="settings__level"><span class="type-display clock__big"></span><span class="type-body"></span></span></div>');
    node.querySelector(".timer__left").style.transform = `scaleX(${percent / 100})`;
    node.querySelector(".clock__big").textContent = big;
    node.querySelector(".type-body").textContent = line;
    return node;
  };

  function textSize() {
    const sample = el('<p class="type-body settings__sample">The breeze comes in through the wall, and the light with it.</p>');
    const resize = (size) => { sample.style.fontSize = `calc(var(--type-body-font-size) * ${0.85 + size / 100 * 0.65})`; };
    const row = slider("Text size", 23, resize);
    resize(Number(kept["Text size"]));
    return [sample, row];
  }

  const app = (name) => toggle(name, "", true);

  return {
    network: [
      ["wifi", "Wi-Fi", () => [quick("wifi", "Wi-Fi", ""), heading("Networks"), value("Casa", "Connected"), value("Varanda", "Saved"), value("Padaria", "Open to anyone")]],
      ["data", "Mobile", () => [quick("data", "Mobile data", ""), toggle("Roaming", "Data in other countries", false), quick("plane", "Airplane mode", "Turns every radio off"),
        share("Used this month", "3.2 GB of 10 GB", 32)]],
      ["bluetooth", "Bluetooth", () => [quick("bluetooth", "Bluetooth", ""), heading("Devices"), value("Headphones", "Battery at 80%"), value("Car", "Saved")]],
      ["hotspot", "Sharing", () => [quick("hotspot", "Hotspot", "Shares mobile data over Wi-Fi"), value("Name and password", "CobogOS"), value("VPN", "None")]],
    ],
    display: [
      ["display", "Screen", () => [slider("Brightness", 70), toggle("Automatic brightness", "Follows the light around", true), quick("rotation", "Turn with the phone", ""), choice("Turn off after", ["30 s", "1 min", "5 min"])]],
      ["accessibility", "Text", () => [...textSize(), toggle("Bold text", "", false)]],
      ["eyeoff", "Night", () => [toggle("Night light", "Warmer colors, easier on the eyes", false), choice("When", ["At sunset", "Set hours"]), slider("Warmth", 50)]],
    ],
    bell: [
      ["apps", "Apps", () => ["Calendar", "Clock", "Mail", "Messages", "Music", "Phone", "Photos", "Workout"].map(app)],
      ["dnd", "Quiet", () => [quick("dnd", "Do not disturb", "No sound, and nothing on the screen"), choice("Who may still call", ["Favorites", "Anyone", "Nobody"]), toggle("Alarms still sound", "", true)]],
      ["lock", "Lock screen", () => [choice("Show", ["Everything", "Only who", "Nothing"]), toggle("Wake the screen", "When a notification arrives", false)]],
    ],
    apps: [
      ["apps", "Installed", () => [["Browser", 310], ["Camera", 84], ["Clock", 22], ["Maps", 420], ["Messages", 96], ["Music", 640], ["Phone", 41], ["Photos", 130], ["Workout", 58]].map(([name, size]) => value(name, `${size} MB`))],
      ["check", "Defaults", () => [value("Browser", "Browser"), value("Calls", "Phone"), value("Messages", "Messages"), value("Home", "CobogOS")]],
    ],
    battery: [
      ["battery", "Battery", () => [block(64, "64%", "About a day left"), quick("battery", "Battery saver", "Less in the background"), toggle("Saver at 20%", "On by itself", true), toggle("Percentage in the status bar", "", false)]],
      ["timer", "Usage", () => [share("Screen", "38%", 38), share("Music", "17%", 17), share("Maps", "12%", 12), share("Messages", "6%", 6), share("Everything else", "27%", 27)]],
    ],
    privacy: [
      ["lock", "Lock", () => [choiceGroup("Screen lock", "lock", [["swipe", "Swipe"], ["pin", "PIN"], ["pattern", "Pattern"], ["password", "Password"]]),
        choiceGroup("Or by", "biometric", [["none", "Nothing else"], ["fingerprint", "Fingerprint"], ["face", "Face"]]), choice("Lock after", ["At once", "5 s", "1 min"])]],
      ["privacy", "Permissions", () => [quick("location", "Location", "Turns it off for every app"), toggle("Camera access", "For every app", true), toggle("Microphone access", "For every app", true),
        value("Who used them today", "Maps, Camera, Phone")]],
      ["emergency", "Emergency", () => [value("Emergency contacts", "Marina"), toggle("Emergency call", "Press the power button five times", true)]],
    ],
    accessibility: [
      ["eyeoff", "Seeing", () => [value("Screen reader", "Off"), toggle("Magnify", "Three taps enlarge the screen", false), choice("Colors", ["As they are", "Corrected"])]],
      ["sound", "Hearing", () => [toggle("Live captions", "Writes what is being said", false), toggle("One channel", "The same sound in both ears", false)]],
      ["personal", "Touch", () => [choiceGroup("Motion", "motion", [["full", "Full"], ["reduced", "Reduced"]]), choice("Hold for", ["Short", "Medium", "Long"])]],
    ],
    system: [
      ["system", "General", () => [choiceGroup("Navigation", "navigation", [["buttons", "Buttons"], ["gestures", "Gestures"]]), value("Language", "English"), value("Region", "Brazil"), toggle("Set the time by itself", "", true)]],
      ["restart", "Updates", () => [value("Up to date", "Checked today"), toggle("Download by itself", "Over Wi-Fi", true)]],
      ["storage", "Storage", () => [block(41, "52 GB", "used of 128 GB"), share("Photos", "21 GB", 40), share("Apps", "14 GB", 27), share("System", "11 GB", 21), share("Music", "6 GB", 12)]],
      ["trash", "Reset", () => [link("Reset settings", "Your files and apps stay", () => ask({ title: "Reset settings?", text: "Every setting goes back to how it came.", confirm: "Reset" })),
        link("Erase everything", "Back to the first start", async () => {
          if (await ask({ title: "Erase everything?", text: "Your files, apps, and accounts leave this phone. This cannot be undone.", confirm: "Erase" })) { open("root"); window.briseSetup.start(); }
        })]],
    ],
    about: [
      ["about", "About", () => {
        const page = el('<svg class="setup__mark" aria-hidden="true" viewBox="0 0 96 96" fill="currentColor"><path d="M0 0h96v44H0zM0 52h44v44H0zM52 52h44a44 44 0 0 1-44 44z"/></svg>');
        return [page, value("CobogOS Olinda", "Version 1.0"), value("Android", "17"), value("Name of this phone", "CobogOS"), value("Licenses", "The free software it is made of")];
      }],
    ],
  };
};
