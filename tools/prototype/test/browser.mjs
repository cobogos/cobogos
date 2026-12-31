// Opens the prototype in headless Chrome and drives it with real mouse and keyboard
// input, in real time, through the DevTools protocol. No dependencies outside Node.
import { spawn } from "node:child_process";
import { mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { pathToFileURL } from "node:url";

const PAGE = pathToFileURL(join(import.meta.dirname, "../../../prototype/index.html")).href;
export const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

export async function launch() {
  const profile = mkdtempSync(join(tmpdir(), "cobogos-chrome-"));
  const chrome = spawn(process.env.CHROME ?? "google-chrome", [
    "--headless=new", "--disable-gpu", "--no-sandbox", "--no-first-run", "--remote-debugging-port=0",
    `--user-data-dir=${profile}`, "--window-size=900,1100", "about:blank",
  ]);
  const host = await new Promise((resolve, reject) => {
    let output = "";
    chrome.on("error", reject);
    chrome.on("exit", () => reject(new Error(`Chrome did not start: ${output}`)));
    chrome.stderr.on("data", (data) => {
      output += data;
      const match = output.match(/ws:\/\/([^/]+)\//);
      if (match) resolve(match[1]);
    });
  });
  const target = (await (await fetch(`http://${host}/json`)).json()).find((entry) => entry.type === "page");
  const socket = new WebSocket(target.webSocketDebuggerUrl);
  await new Promise((resolve) => { socket.onopen = resolve; });

  let id = 0;
  const pending = new Map();
  const problems = [];                                       // script errors and failed requests
  const requests = [];
  socket.onmessage = ({ data }) => {
    const message = JSON.parse(data);
    if (message.id) {
      const { resolve, reject } = pending.get(message.id);
      pending.delete(message.id);
      if (message.error) reject(new Error(message.error.message)); else resolve(message.result);
    } else if (message.method === "Runtime.exceptionThrown") {
      const { exception, text } = message.params.exceptionDetails;
      problems.push(exception?.description ?? text);
    } else if (message.method === "Runtime.consoleAPICalled" && message.params.type === "error") {
      problems.push(message.params.args.map((arg) => arg.value ?? arg.description).join(" "));
    } else if (message.method === "Network.requestWillBeSent") {
      requests.push(message.params.request.url);
    } else if (message.method === "Network.loadingFailed" && !message.params.canceled) {
      problems.push(`request failed: ${message.params.errorText}`);
    }
  };
  const send = (method, params = {}) => new Promise((resolve, reject) => {
    pending.set(++id, { resolve, reject });
    socket.send(JSON.stringify({ id, method, params }));
  });
  for (const domain of ["Runtime", "Network", "Page"]) await send(`${domain}.enable`);

  const evaluate = async (expression) => {
    const { result, exceptionDetails } = await send("Runtime.evaluate", { expression, returnByValue: true, awaitPromise: true });
    if (exceptionDetails) throw new Error(exceptionDetails.exception?.description ?? exceptionDetails.text);
    return result.value;
  };
  // Waits for an expression to be true, so that a slow machine is not a failure.
  const until = async (expression, limit = 8000) => {
    for (const end = Date.now() + limit; Date.now() < end; await sleep(50)) if (await evaluate(expression)) return;
    throw new Error(`never became true: ${expression}`);
  };
  const mouse = (type, x, y, buttons = 0) => send("Input.dispatchMouseEvent", {
    type, x, y, buttons, button: type === "mouseMoved" && !buttons ? "none" : "left", clickCount: type === "mouseMoved" ? 0 : 1,
  });
  const center = (selector) => evaluate(`(() => {
    const box = document.querySelector(${JSON.stringify(selector)}).getBoundingClientRect();
    return [box.left + box.width / 2, box.top + box.height / 2];
  })()`);

  let visits = 0;
  return {
    problems, requests, evaluate, until, center,
    /** Opens the prototype on the Tile Grid, or with another `hash` as a visitor would. */
    async open(preferences = {}, hash = "#home") {
      problems.length = requests.length = 0;
      // Without a new query, going from one hash to another would not load the page again.
      const url = `${PAGE}?${++visits}${hash}`;
      await send("Page.navigate", { url });
      await until(`location.href === ${JSON.stringify(url)} && document.readyState === "complete" && !!window.brise`);
      for (const [name, value] of Object.entries({ motion: "reduced", ...preferences })) {
        await evaluate(`document.querySelector('.panel input[name="${name}"][value="${value}"]').click()`);
      }
    },
    async click(selector) {
      const [x, y] = Array.isArray(selector) ? selector : await center(selector);
      await mouse("mouseMoved", x, y);
      await mouse("mousePressed", x, y, 1);
      await mouse("mouseReleased", x, y);
    },
    async hold([x, y], ms = 650) {
      await mouse("mouseMoved", x, y);
      await mouse("mousePressed", x, y, 1);
      await sleep(ms);
      await mouse("mouseReleased", x, y);
    },
    async drag([x, y], [dx, dy]) {
      await mouse("mouseMoved", x, y);
      await mouse("mousePressed", x, y, 1);
      for (let step = 1; step <= 12; step++) {
        await mouse("mouseMoved", x + (dx * step) / 12, y + (dy * step) / 12, 1);
        await sleep(12);
      }
      await mouse("mouseReleased", x + dx, y + dy);
    },
    type: (text) => send("Input.insertText", { text }),
    async press(key, windowsVirtualKeyCode, text) {
      for (const type of ["keyDown", "keyUp"]) await send("Input.dispatchKeyEvent", { type, key, code: key, windowsVirtualKeyCode, text: type === "keyDown" ? text : undefined });
    },
    async close() {
      const gone = new Promise((resolve) => chrome.once("exit", resolve));
      send("Browser.close").catch(() => {});                  // lets Chrome stop its own processes
      const slow = setTimeout(() => chrome.kill("SIGKILL"), 5000);
      await gone;
      clearTimeout(slow);
      // One of them may still be writing. A leftover temporary folder is not a failed test.
      try { rmSync(profile, { recursive: true, force: true, maxRetries: 10, retryDelay: 100 }); } catch {}
    },
  };
}
