// Draws the icons, by name, from the generated file. Icons written in the page carry
// their name in data-icon and are drawn here once; the rest ask for theirs with briseIcon.

window.briseIcon = (name, { cls = "", weight = 1.8 } = {}) => {
  const shapes = window.briseIcons[name];
  if (!shapes) throw new Error(`no icon named ${name}`);
  return `<svg class="${cls}" aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${weight}" stroke-linecap="round" stroke-linejoin="round">${shapes}</svg>`;
};

// The icons of the status bar are solid, in a box of their own.
window.briseStatusIcon = (name) => {
  const shapes = window.briseStatusIcons[name];
  if (!shapes) throw new Error(`no status icon named ${name}`);
  return `<svg data-status="${name}" viewBox="0 0 16 16" fill="currentColor">${shapes}</svg>`;
};

for (const svg of document.querySelectorAll("svg[data-icon]")) svg.innerHTML = window.briseIcons[svg.dataset.icon];
