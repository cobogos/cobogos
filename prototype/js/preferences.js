// The preferences of Brise, and the system navigation setting. Those that are
// closed sets are a data attribute on <html>, and the generated token file does the
// rest. Tile Transparency is a slider, so it sets the token's value directly.

const PREFERENCES = ["corner", "theme", "accent", "density", "motion", "navigation", "lock", "biometric", "wallpaper", "place"];
const KEY = "cobogos.prototype.preferences";
const root = document.documentElement;

function stored() {
  try {
    return JSON.parse(localStorage.getItem(KEY)) || {};
  } catch {
    return {};
  }
}

function apply(name, value) {
  root.dataset[name] = value;
  const saved = stored();
  saved[name] = value;
  try {
    localStorage.setItem(KEY, JSON.stringify(saved));
  } catch {
    // Storage may be unavailable; the choice still applies to this visit.
  }
}

const saved = stored();
for (const name of PREFERENCES) {
  const inputs = document.querySelectorAll(`input[name="${name}"]`);
  const known = [...inputs].map((input) => input.value);
  const initial = known.includes(saved[name]) ? saved[name] : [...inputs].find((input) => input.checked)?.value;
  for (const input of inputs) {
    input.checked = input.value === initial;
    input.addEventListener("change", () => apply(name, input.value));
  }
  if (initial) root.dataset[name] = initial;
}

// A picture of the user's as the wallpaper, or none, to go back to the ones of the system. The
// marks that sit on it are dark when its top is light.
window.brisePicture = async (file) => {
  root.style.removeProperty("--wallpaper");
  delete root.dataset.picture;
  delete root.dataset.pictureBottom;
  if (file) {
    const picture = await createImageBitmap(file);
    const small = document.createElement("canvas");
    small.width = small.height = 1;
    const pen = small.getContext("2d");
    // Each end of the picture answers for what sits on it.
    const shade = (from) => {
      pen.drawImage(picture, 0, picture.height * from, picture.width, picture.height / 10, 0, 0, 1, 1);
      const [red, green, blue] = pen.getImageData(0, 0, 1, 1).data;
      return 0.299 * red + 0.587 * green + 0.114 * blue > 150 ? "light" : "dark";
    };
    root.style.setProperty("--wallpaper", `url("${URL.createObjectURL(file)}")`);
    root.dataset.picture = shade(0);
    root.dataset.pictureBottom = shade(0.9);
  }
  document.querySelector(".panel").dispatchEvent(new Event("change"));
};
document.querySelectorAll('input[name="wallpaper"]').forEach((input) => input.addEventListener("change", () => window.brisePicture(null)));

const accentName = document.querySelector("#accent-name");
function showAccentName() {
  const checked = document.querySelector('input[name="accent"]:checked');
  if (accentName && checked) accentName.textContent = checked.dataset.label;
}
document.querySelectorAll('input[name="accent"]').forEach((input) => input.addEventListener("change", showAccentName));
showAccentName();


// Tile Transparency: a slider, as it was in Windows 10 Mobile. The token, and what is
// saved, hold how opaque a Tile is, which is the rest of it. Without a saved value
// the factory value from the token file applies. The wallpaper behind the Tiles and the
// wallpaper inside them each have a value of their own.
const opacity = document.querySelector("#opacity");
const opacityValue = document.querySelector("#opacity-value");
// Below the factory opacity the wallpaper behind the Tiles is darkened, so that their
// text stays legible whatever the picture (docs/brise/tile-grid.md).
const factoryOpacity = parseFloat(getComputedStyle(root).getPropertyValue("--tile-opacity"));
const factoryInside = parseFloat(getComputedStyle(root).getPropertyValue("--tile-opacity-inside"));
const inside = () => root.dataset.place === "inside";
function wallpaperScrim(value) {
  const number = (name) => parseFloat(getComputedStyle(root).getPropertyValue(name));
  const share = (factoryOpacity - value) / (factoryOpacity - number("--tile-scrim-full-at"));
  return number("--tile-scrim") * Math.min(1, Math.max(0, share));
}
function showOpacity(percent, store) {
  const scrim = wallpaperScrim(percent / 100);
  root.style.setProperty("--wallpaper-scrim", String(scrim));
  root.toggleAttribute("data-dimmed", scrim > 0 && !inside());
  root.style.setProperty("--tile-opacity", String(percent / 100));
  opacityValue.textContent = `${100 - percent}%`;
  if (store) apply(inside() ? "opacityInside" : "opacity", String(percent));
}
if (opacity) {
  const load = () => {
    const saved = stored()[inside() ? "opacityInside" : "opacity"];
    const factory = Math.round((inside() ? factoryInside : factoryOpacity) * 100);
    opacity.value = 100 - (saved !== undefined && Number.isFinite(Number(saved)) ? Number(saved) : factory);
    showOpacity(100 - opacity.value, false);
  };
  load();
  document.querySelectorAll('input[name="place"]').forEach((input) => input.addEventListener("change", load));
  opacity.addEventListener("input", () => showOpacity(100 - opacity.value, true));
}

// The wallpaper inside the Tiles: the picture stays still and each Tile is a window onto it, so
// a Tile has to know where it is on Home. Android does it by cutting the Tiles out of the
// background, which a page cannot.
const homePage = document.querySelector(".home");
const windows = homePage.querySelector(".tile-grid");
function placeWindows() {
  if (!inside()) return;
  const home = homePage.getBoundingClientRect();
  homePage.style.setProperty("--home-width", `${homePage.clientWidth}px`);
  homePage.style.setProperty("--home-height", `${homePage.clientHeight}px`);
  for (const tile of windows.querySelectorAll(".tile")) {
    const at = tile.getBoundingClientRect();
    tile.style.setProperty("--window-x", `${home.x - at.x}px`);
    tile.style.setProperty("--window-y", `${home.y - at.y}px`);
  }
}
windows.closest(".home__scroll").addEventListener("scroll", placeWindows, { passive: true });
new ResizeObserver(placeWindows).observe(windows);
new MutationObserver(() => requestAnimationFrame(placeWindows)).observe(windows, { childList: true });
new MutationObserver(placeWindows).observe(root, { attributes: true, attributeFilter: ["data-place", "data-density"] });
placeWindows();
