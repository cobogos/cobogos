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
  await page.click('[data-action="home"]');
  assert.equal(await page.evaluate(shown("#call")), true, "an incoming call has to be answered or declined");
  await page.evaluate(`document.querySelector(".call__action").click()`);
  await page.click('[data-action="home"]');
  await page.until(shown("#call-return"));
  assert.equal(await page.evaluate(shown("#call")), false);
  await page.click("#call-return");
  await page.until(shown("#call"));
  await page.evaluate(`document.querySelector(".call__foot button").click()`);
  assert.equal(await page.evaluate(shown("#call")) || await page.evaluate(shown("#call-return")), false);
});
