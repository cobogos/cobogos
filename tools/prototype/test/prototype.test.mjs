// Tests of the prototype. Run: node --test tools/prototype/test/prototype.test.mjs
//
// They check behavior. Whether a surface looks right is still judged by looking at it.
import assert from "node:assert/strict";
import { after, afterEach, before, test } from "node:test";
import { launch } from "./browser.mjs";

let page;
before(async () => { page = await launch(); });
after(() => page?.close());
afterEach(() => assert.deepEqual(page.problems, [], "script errors or failed requests"));

const shown = (selector) => `!!document.querySelector('${selector}')?.getClientRects().length`;
const cards = `document.querySelectorAll(".task").length`;
const openRecents = async () => {
  await page.click('[data-action="recents"]');
  await page.until(`brise.foreground() === "overview" && ${cards} > 0`);
};

for (const corner of ["classic", "soft", "modern"]) {
  for (const theme of ["dark", "light"]) {
    test(`every surface opens in ${corner}, ${theme}`, async () => {
      await page.open({ corner, theme });
      assert.equal(await page.evaluate("document.documentElement.dataset.corner + document.documentElement.dataset.theme"), corner + theme);
      const surfaces = await page.evaluate(`[...document.querySelectorAll(".app")].map((app) => app.dataset.app)`);
      assert.ok(surfaces.length > 3);
      for (const app of surfaces) {
        await page.evaluate(`brise.openApp(${JSON.stringify(app)})`);
        await page.until(`brise.foreground() === ${JSON.stringify(app)}`);
      }
      const { wide, sizes } = await page.evaluate(`(() => {
        const screen = document.querySelector(".device__screen");
        return { wide: screen.scrollWidth > screen.clientWidth, sizes: [...document.images].filter((image) => image.complete && !image.naturalWidth).length };
      })()`);
      assert.equal(wide, false, "the screen overflows sideways");
      assert.equal(sizes, 0, "broken images");
      await openRecents();
    });
  }
}

test("the phone starts with the dark wallpaper, and the theme chosen in the setup changes it, but not later", async () => {
  await page.open();
  const wallpaper = () => page.evaluate(`document.documentElement.dataset.wallpaper`);
  const choose = (label) => page.evaluate(`[...document.querySelectorAll("#setup button")].find((button) => button.textContent.trim() === "${label}").click()`);
  assert.equal(await wallpaper(), "mural_dark");
  await page.evaluate(`briseSetup.start(); briseSetup.go(2)`);
  await choose("Light");
  assert.equal(await wallpaper(), "mural");
  await choose("Dark");
  assert.equal(await wallpaper(), "mural_dark");
  await page.evaluate(`briseSetup.go(7); document.querySelector("#setup .button").click()`);
  await page.evaluate(`document.querySelector('.panel input[name="theme"][value="light"]').click()`);
  assert.equal(await wallpaper(), "mural_dark", "after the setup the theme leaves it alone");
  await page.evaluate(`document.querySelector('.panel input[name="theme"][value="dark"]').click()`);
});

test("a Tile dropped on another takes its place, and a tap outside the held one lets it go", async () => {
  await page.open();
  const ids = () => page.evaluate(`[...document.querySelectorAll(".home .tile-grid .tile")].map((tile) => tile.dataset.id)`);
  const held = () => page.evaluate(`document.querySelector(".home .tile-grid").hasAttribute("data-arranging")`);
  const tile = (id) => `.home .tile-grid .tile[data-id="${id}"]`;
  const before = await ids();
  const from = await page.center(tile(before[0]));
  const to = await page.center(tile(before[1]));
  await page.hold(from);
  assert.ok(await held());
  await page.drag(from, [to[0] - from[0], to[1] - from[1]]);
  assert.deepEqual(await ids(), [before[1], before[2], before[0], ...before.slice(3)], "the two below take the place it left, and nobody else moves");
  assert.ok(await held(), "the end of a drag is not a tap outside");
  await page.click(tile(before[3]));
  assert.equal(await held(), false);
  assert.equal(await page.evaluate(`brise.foreground()`), "home", "and opens nothing");
  await page.evaluate(`localStorage.clear()`);
});

test("the wallpaper darkens behind the Tiles only below the factory opacity", async () => {
  await page.open();
  // The slider sets the transparency, which is the rest of the opacity.
  const scrim = (percent) => page.evaluate(`(() => { const slider = document.querySelector("#opacity"); slider.value = ${100 - percent}; slider.dispatchEvent(new Event("input")); return parseFloat(getComputedStyle(document.documentElement).getPropertyValue("--wallpaper-scrim")); })()`);
  assert.equal(await scrim(100), 0);
  assert.equal(await scrim(85), 0);
  assert.ok(await scrim(75) > 0);
  assert.equal(await scrim(70), 0.55);
  assert.equal(await scrim(0), 0.55);
});

test("every icon on a Tile has the size its token gives", async () => {
  await page.open();
  await page.evaluate(`brise.openApp("sample")`);
  await page.until(`brise.foreground() === "sample"`);
  assert.deepEqual(await page.evaluate(`[...new Set([...document.querySelectorAll('[data-app="sample"] .tile svg')].map((icon) => icon.getBoundingClientRect().width))]`), [30]);
});

test("the prototype asks nothing of the network", async () => {
  await page.open();
  assert.ok(page.requests.length > 5);
  assert.deepEqual(page.requests.filter((url) => !/^(file|data|blob):/.test(url)), []);
});

test("Corner Style changes the radii on the screen", async () => {
  const radius = async (corner) => {
    await page.open({ corner });
    return page.evaluate(`getComputedStyle(document.documentElement).getPropertyValue("--radius-surface").trim()`);
  };
  assert.deepEqual([await radius("classic"), await radius("modern")], ["0px", "12px"]);
});

test("dragging the multitasking row brings another card to the middle", async () => {
  await page.open({ motion: "full" });
  await openRecents();
  const middle = `(() => {
    const row = document.querySelector(".multitask__row").getBoundingClientRect(), center = row.left + row.width / 2;
    const away = (task) => { const box = task.getBoundingClientRect(); return Math.abs(box.left + box.width / 2 - center); };
    return [...document.querySelectorAll(".task")].sort((a, b) => away(a) - away(b))[0].dataset.app;
  })()`;
  const first = await page.evaluate(middle);
  const [x, y] = await page.center(".device__screen");
  await page.drag([x - 60, y], [190, 6]);
  await page.until(`${middle} !== ${JSON.stringify(first)}`);
});

test("swiping a card up closes its app, and holding one shows its options", async () => {
  await page.open();
  await openRecents();
  const count = await page.evaluate(cards);
  const middle = await page.center(".device__screen");
  await page.drag(middle, [5, -200]);
  await page.until(`${cards} === ${count - 1}`);
  await page.hold(middle);
  await page.until(shown("#task-commands"));
  assert.equal(await page.evaluate(cards), count - 1);
});

test("a reply sent from a notification takes its card away", async () => {
  await page.open();
  await page.click("#status-bar");
  await page.until(shown("#action-center .notification__action"));
  const count = await page.evaluate(`document.querySelectorAll(".notification").length`);
  await page.click(".notification__action");
  await page.until(`document.activeElement.matches(".notification__reply")`);
  await page.type("<img src=x onerror=console.error('injected')>");
  await page.press("Enter", 13, "\r");
  await page.until(`document.querySelectorAll(".notification").length === ${count - 1}`);
});

test("opened by a visitor, it starts from the boot and ends on the lock screen", async () => {
  await page.open({}, "");
  assert.equal(await page.evaluate(`document.querySelector("#boot").hidden`), false);
  await page.until(`document.querySelector("#boot").hidden && !document.querySelector("#lock").hidden`, 12000);
});

test("opened at #home, it goes straight to the Tile Grid", async () => {
  await page.open();
  assert.ok(await page.evaluate(`document.querySelector("#boot").hidden && document.querySelector("#lock").hidden && brise.foreground() === "home"`));
});

test("restarting goes through the boot sequence to the lock screen", async () => {
  await page.open();
  await page.evaluate(`brise.openApp("settings"); document.querySelector("#restart-phone").click()`);
  await page.until(`!document.querySelector("#boot").hidden`);
  await page.until(`document.querySelector("#boot").hidden && !document.querySelector("#lock").hidden`, 12000);
  const [x, y] = await page.center(".device__screen");
  await page.drag([x, y + 200], [0, -400]);
  await page.until(`document.querySelector("#lock").hidden && brise.foreground() === "home"`);
});

test("first-run setup skips what is not chosen, applies what is, and ends on the Tile Grid", async () => {
  await page.open();
  await page.evaluate(`briseSetup.start()`);
  await page.until(shown("#setup"));
  assert.equal(await page.evaluate(`document.querySelector("#setup header").innerText.replace(/\\s+/g, " ").trim()`), "welcome Let's get your phone ready. CobogOS Olinda");
  const button = `document.querySelector("#setup .dialog__actions .button").textContent`;
  await page.evaluate(`briseSetup.go(1)`);
  assert.equal(await page.evaluate(button), "Skip");
  await page.evaluate(`document.querySelector("#setup .setting-row").click()`);
  assert.equal(await page.evaluate(button), "Next");
  await page.evaluate(`briseSetup.go(3); document.querySelector("#setup .choice").click()`);
  assert.equal(await page.evaluate(`document.documentElement.dataset.corner`), "classic");
  assert.equal(await page.evaluate(`getComputedStyle(document.querySelector('[data-action="home"]')).visibility`), "hidden");
  await page.evaluate(`briseSetup.go(7); document.querySelector("#setup .button").click()`);
  await page.until(`!(${shown("#setup")}) && brise.foreground() === "home"`);
});

test("the status bar follows the quick controls", async () => {
  await page.open();
  const icons = `[...document.querySelectorAll("#status-icons svg")].map((icon) => icon.dataset.status).join(" ")`;
  assert.equal(await page.evaluate(icons), "signal3 wifi3 battery");
  await page.evaluate(`document.querySelector("#controls-expand").click()`);
  await page.evaluate(`for (const name of ["Airplane", "Do not disturb", "Wi-Fi"]) [...document.querySelectorAll("#quick-controls .tile")].find((tile) => tile.textContent.includes(name)).dispatchEvent(new KeyboardEvent("keydown", { key: "Enter", bubbles: true }))`);
  assert.equal(await page.evaluate(icons), "airplane battery dnd");
});

test("the keypad offers the person a number belongs to", async () => {
  await page.open();
  await page.evaluate(`brise.openApp("phone").then(() => brisePhone.open(1))`);
  await page.until(shown(".phone .keypad"));
  await page.evaluate(`for (const digit of "0142") [...document.querySelectorAll(".phone .keypad__key")].find((key) => key.firstElementChild.textContent === digit).click()`);
  assert.equal(await page.evaluate(`document.querySelector(".dialer__number .text-button").textContent`), "Ana");
});

test("a call goes on while another surface is used, and the top of the screen leads back", async () => {
  await page.open();
  await page.evaluate(`brisePhone.ring()`);
  assert.equal(await page.evaluate(shown("#call")), false, "in use, a call is a band");
  await page.evaluate(`document.querySelector("#arriving .call__action").click()`);
  await page.until(shown("#call"));
  await page.click('[data-action="home"]');
  await page.until(shown("#call-return"));
  assert.equal(await page.evaluate(shown("#call")), false);
  await page.click("#call-return");
  await page.until(shown("#call"));
  await page.evaluate(`document.querySelector(".call__foot button").click()`);
  assert.equal(await page.evaluate(shown("#call")) || await page.evaluate(shown("#call-return")), false);
});

// Waits for something the page draws on its own time.
const until = (condition) => page.evaluate(`new Promise((done, fail) => {
  const start = Date.now();
  (function look() { if (${condition}) done(true); else if (Date.now() - start > 3000) fail(new Error("it never came")); else setTimeout(look, 20); })();
})`);

test("an alarm set in Clock joins the list, and the command bar leaves with its section", async () => {
  await page.evaluate(`brise.openApp("clock").then(() => briseClock.open(0))`);
  await until(`document.querySelectorAll(".alarm-row").length === 3`);
  await page.evaluate(`document.querySelector(".clock .command-bar__action").click()`);
  await until(`document.querySelector(".wheels")`);
  await page.evaluate(`document.querySelector(".clock .command-bar__action").click()`);
  await until(`document.querySelectorAll(".alarm-row").length === 4`);
  await page.evaluate(`briseClock.open(2)`);
  await page.evaluate(`briseClock.start(600)`);
  await until(`document.querySelector(".timer")`);
  await page.evaluate(`new Promise((done) => setTimeout(done, 400))`);
  assert.equal(await page.evaluate(`Boolean(document.querySelector(".clock > .command-bar"))`), false);
});

test("back does not leave an alarm that sounds, and Stop does", async () => {
  await page.evaluate(`briseClock.ring("Alarm")`);
  await page.evaluate(`document.querySelector('.system-nav [aria-label="Back"]').click()`);
  assert.equal(await page.evaluate(`document.querySelector("#alarm").hidden`), false);
  await page.evaluate(`document.querySelector("#alarm .call__action").click()`);
  assert.equal(await page.evaluate(`document.querySelector("#alarm").hidden`), true);
});

test("the camera keeps its mode while recording, and shows the last picture after", async () => {
  await page.evaluate(`brise.openApp("camera")`);
  await until(`document.querySelector(".camera__modes button")`);
  await page.evaluate(`briseCamera.change("Video")`);
  await page.evaluate(`document.querySelector(".camera__shutter").click()`);
  await page.evaluate(`briseCamera.change("Photo")`);
  assert.equal(await page.evaluate(`document.querySelector(".camera__page").dataset.mode`), "video");
  await page.evaluate(`document.querySelector(".camera__shutter").click()`);
  assert.equal(await page.evaluate(`document.querySelector(".camera__last").hasAttribute("data-taken")`), true);
});

test("a setting is found by its own name, and opens in its section", async () => {
  await page.evaluate(`brise.openApp("settings").then(() => briseSettings.open("root"))`);
  await page.evaluate(`(() => { const field = document.querySelector(".settings input"); field.value = "roaming"; field.dispatchEvent(new Event("input")); })()`);
  await page.evaluate(`document.querySelector(".settings__list .setting-row").click()`);
  assert.equal(await page.evaluate(`document.querySelector(".settings .pivot__tab[aria-selected=true]").textContent`), "Mobile");
});

test("a switch in Settings and its quick control are the same", async () => {
  await page.evaluate(`brise.openApp("settings").then(() => briseSettings.open("network", 2))`);
  const before = await page.evaluate(`briseControls.on("bluetooth")`);
  await page.evaluate(`document.querySelectorAll(".settings .pivot__page")[2].querySelector("input").click()`);
  assert.equal(await page.evaluate(`briseControls.on("bluetooth")`), !before);
  await page.evaluate(`briseControls.set("bluetooth", ${before})`);
});

test("no category of Settings has more than four sections, and none is wider than the screen", async () => {
  await page.evaluate(`brise.openApp("settings")`);
  for (const id of ["network", "personal", "display", "bell", "apps", "battery", "privacy", "accessibility", "system", "about"]) {
    await page.evaluate(`briseSettings.open("${id}")`);
    const { tabs, wide } = await page.evaluate(`({ tabs: document.querySelectorAll(".settings .pivot__tab").length,
      wide: [...document.querySelectorAll(".settings .pivot__page")].filter((one) => one.scrollWidth > one.clientWidth + 1).length })`);
    assert.ok(tabs <= 4, id);
    assert.equal(wide, 0, id);
  }
});

test("a PIN opens the phone, a wrong one says so, and five wrong ones make it wait", async () => {
  await page.evaluate(`document.querySelector('.panel input[name="lock"][value="pin"]').click()`);
  const type = async (digits) => { for (const digit of digits) await page.evaluate(`[...document.querySelectorAll("#unlock .keypad__key")].find((key) => key.textContent === "${digit}").click()`); };
  const said = () => page.evaluate(`document.querySelector("#unlock [role=status]")?.textContent`);
  await page.evaluate(`briseLock.lock(); briseLock.unlock()`);
  assert.equal(await page.evaluate(`document.querySelector("#lock").hidden`), false);
  await type("0000");
  await until(`document.querySelector("#unlock [role=status]").textContent.startsWith("Wrong")`);
  await type("1234");
  await until(`document.querySelector("#lock").hidden`);
  await page.evaluate(`briseLock.lock(); briseLock.unlock()`);
  for (let wrong = 1; wrong <= 5; wrong += 1) { await type("0000"); await until(`!document.querySelector("#unlock .unlock__blocks [data-on]")`); }
  assert.match(await said(), /Try again in/);
  assert.equal(await page.evaluate(`document.querySelectorAll("#unlock .keypad__key").length`), 0);
});

test("a face opens it without asking, and the lock screen stays until the swipe", async () => {
  await page.evaluate(`document.querySelector('.panel input[name="biometric"][value="face"]').click()`);
  await page.evaluate(`briseLock.lock()`);
  await until(`document.querySelector("#lock-sensor").dataset.by === "open"`);
  assert.equal(await page.evaluate(`document.querySelector("#lock").hidden`), false);
  await page.evaluate(`briseLock.unlock()`);
  await until(`document.querySelector("#lock").hidden`);
  await page.evaluate(`for (const [name, value] of [["biometric", "none"], ["lock", "swipe"]]) document.querySelector('.panel input[name="' + name + '"][value="' + value + '"]').click()`);
});

test("the user's own picture takes the place of the wallpaper, and a wallpaper of the system takes it back", async () => {
  const shown = () => page.evaluate(`getComputedStyle(document.querySelector(".home")).backgroundImage`);
  await page.evaluate(`(async () => {
    const canvas = document.createElement("canvas"); canvas.width = canvas.height = 20;
    canvas.getContext("2d").fillRect(0, 0, 20, 20);
    await brisePicture(await new Promise((done) => canvas.toBlob(done)));
  })()`);
  assert.match(await shown(), /blob:/);
  assert.equal(await page.evaluate(`document.documentElement.dataset.picture`), "dark");
  await page.evaluate(`document.querySelector('.panel input[name="wallpaper"][value="wave"]').click()`);
  assert.match(await shown(), /wave\.jpg/);
  await page.evaluate(`document.querySelector('.panel input[name="wallpaper"][value="mural"]').click()`);
});

test("the wallpaper inside the Tiles stays still while they scroll, and has a transparency of its own", async () => {
  await page.open();
  const place = (name) => page.evaluate(`document.querySelector('.panel input[name="place"][value="${name}"]').click()`);
  const transparency = () => page.evaluate(`document.querySelector("#opacity").value`);
  const behind = await transparency();
  await place("inside");
  assert.equal(await transparency(), "50");
  assert.equal(await page.evaluate(`getComputedStyle(document.querySelector(".home")).backgroundImage`), "none");
  // Where the picture starts, seen from Home, for every Tile: the same place.
  const starts = () => page.evaluate(`(() => { const home = document.querySelector(".home").getBoundingClientRect(); return [...document.querySelectorAll(".home .tile-grid .tile")].map((tile) => {
    const at = tile.getBoundingClientRect(); return Math.round(at.y - home.y + parseFloat(tile.style.getPropertyValue("--window-y"))) + Math.round(at.x - home.x + parseFloat(tile.style.getPropertyValue("--window-x"))); }); })()`);
  await page.evaluate(`document.querySelector(".home__page--tiles .home__scroll").scrollTop = 150`);
  await until(`document.querySelector(".device__screen").hasAttribute("data-under")`);
  const all = await starts();
  assert.ok(all.length > 3 && all.every((start) => Math.abs(start) <= 1), String(all));
  await place("behind");
  assert.equal(await transparency(), behind);
  assert.match(await page.evaluate(`getComputedStyle(document.querySelector(".home")).backgroundImage`), /jpg/);
});

test("the status bar is read over whatever is behind it", async () => {
  // The color follows the picture, which takes a moment to load.
  const reads = (condition, what) => until(`(() => { const [r, g, b] = getComputedStyle(document.querySelector("#status-bar")).color.match(/\\d+/g).map(Number); return (r + g + b) / 765 ${condition}; })()`).catch(() => assert.fail(what));
  const choose = (name) => page.evaluate(`document.querySelector('.panel input[name="wallpaper"][value="${name}"]').click()`);
  // A transparency left by another test would darken the picture.
  await page.evaluate(`localStorage.clear()`);
  await page.open();
  await page.evaluate(`document.querySelector('.panel input[name="theme"][value="dark"]').click()`);
  await choose("mural");
  await reads("< 0.2", "dark over a light picture");
  await choose("mural_dark");
  await reads("> 0.8", "light over a dark picture");
  await choose("mural");
  await page.evaluate(`document.querySelector(".home__page--tiles .home__scroll").scrollTop = 200`);
  await until(`document.querySelector(".device__screen").hasAttribute("data-under")`);
  await reads("> 0.8", "light over the Tiles");
  await page.evaluate(`document.querySelector(".home__page--tiles .home__scroll").scrollTop = 0`);
  await until(`!document.querySelector(".device__screen").hasAttribute("data-under")`);
  await page.evaluate(`document.querySelector(".home__pages").scrollTo({ left: 99999, behavior: "instant" })`);
  await until(`document.querySelector(".device__screen").hasAttribute("data-aside")`);
  await reads("> 0.8", "the App List has the surface of the theme");
});

test("a notification arriving can be ignored, put away, dismissed, and answered", async () => {
  await page.open();
  const count = () => page.evaluate(`briseNotifications.counts().reduce((sum, [, number]) => sum + number, 0)`);
  const away = () => until(`document.querySelector("#arriving").hidden`);
  const swipe = (dx, dy) => page.evaluate(`(() => { const band = document.querySelector("#arriving"); band.setPointerCapture = () => {}; const at = (type, x, y) => band.firstElementChild.dispatchEvent(new PointerEvent(type, { bubbles: true, pointerId: 1, clientX: 200 + x, clientY: 40 + y })); at("pointerdown", 0, 0); at("pointermove", ${dx} / 2, ${dy} / 2); at("pointermove", ${dx}, ${dy}); at("pointerup", ${dx}, ${dy}); })()`);
  await page.evaluate(`briseControls.set("dnd", false)`);
  const before = await count();
  await page.evaluate(`briseArriving.arrive(0)`);
  assert.equal(await page.evaluate(`document.querySelector("#arriving strong").textContent`), "Ana");
  await swipe(0, -60);
  await away();
  assert.equal(await count(), before + 1, "up keeps it");
  await page.evaluate(`briseArriving.arrive(1)`);
  await swipe(150, 0);
  await away();
  assert.equal(await count(), before + 1, "sideways dismisses it");
  await page.evaluate(`briseArriving.arrive(0)`);
  await swipe(0, 80);
  await page.evaluate(`document.querySelector(".arriving__action").click()`);
  await page.evaluate(`briseArriving.arrive(1)`);
  assert.equal(await page.evaluate(`document.querySelector("#arriving strong").textContent`), "Ana", "one being answered is not replaced");
  await page.evaluate(`(() => { const field = document.querySelector("#arriving input"); field.value = "On my way"; field.dispatchEvent(new Event("input", { bubbles: true })); field.form.requestSubmit(); })()`);
  await away();
  assert.equal(await count(), before + 2, "answered, it is gone; the one that came meanwhile waits");
  await page.evaluate(`briseControls.set("dnd", true); briseArriving.arrive(0)`);
  assert.ok(await page.evaluate(`document.querySelector("#arriving").hidden`), "nothing shows with Do not disturb");
  await page.evaluate(`briseControls.set("dnd", false)`);
});

test("a call arriving in use waits in its band, and one arriving locked takes the screen", async () => {
  await page.open();
  await page.evaluate(`document.documentElement.style.setProperty("--motion-duration-notification", "50ms"); briseControls.set("dnd", false); brisePhone.ring()`);
  await page.evaluate(`briseArriving.arrive(0)`);
  await page.evaluate(`new Promise((done) => setTimeout(done, 200))`);
  assert.equal(await page.evaluate(`document.querySelector("#arriving strong").textContent`), "Marina", "it neither leaves nor is replaced");
  await page.evaluate(`document.querySelector("#arriving").dispatchEvent(new KeyboardEvent("keydown", { key: "Delete" }))`);
  assert.equal(await page.evaluate(shown("#arriving")), true, "dismissing is not declining");
  await page.evaluate(`document.querySelector("#arriving").dispatchEvent(new KeyboardEvent("keydown", { key: "ArrowUp" }))`);
  await until(shown("#call-return"));
  await page.evaluate(`document.querySelector("#call-return").click()`);
  assert.equal(await page.evaluate(`document.querySelector("#call-state").textContent`), "Incoming call");
  await page.evaluate(`document.querySelector("#call .call__action--plain").click()`);
  assert.equal(await page.evaluate(shown("#call")), false);
  await page.evaluate(`briseLock.lock()`);
  await page.evaluate(`brisePhone.ring()`);
  assert.equal(await page.evaluate(`(() => { const box = document.querySelector("#call .call__action").getBoundingClientRect(); return document.elementFromPoint(box.x + box.width / 2, box.y + box.height / 2).textContent; })()`), "Answer", "locked, it is in front of the lock screen");
  await page.evaluate(`document.querySelector("#call .call__action--plain").click()`);
});
