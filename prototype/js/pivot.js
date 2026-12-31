// The Pivot: a large title, the sections of the screen below it, and their pages,
// swiped sideways (docs/brise/navigation.md). Used by Settings, Phone, and Clock.

window.brisePivot = (() => {
  const { motionAllowed } = window.brise;
  const root = document.documentElement;
  const el = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };

  // A page title always fits the screen. It starts at the Display size and steps
  // down, never below the Pivot size, until the whole word shows.
  function fit(title) {
    const floor = parseFloat(getComputedStyle(root).getPropertyValue("--type-pivot-font-size"));
    title.style.whiteSpace = "nowrap";
    title.style.fontSize = "";
    let size = parseFloat(getComputedStyle(title).fontSize);
    while (title.scrollWidth > title.clientWidth && size > floor) {
      size -= 2;
      title.style.fontSize = `${size}px`;
    }
  }

  // As a section scrolls, the title shrinks from its own size to the Pivot size and the line
  // above it and the icons of the sections fade, following the finger. The full title is back when the section is at its top.
  function shrinkTitle(head, pages) {
    const token = (name) => parseFloat(getComputedStyle(root).getPropertyValue(name));
    const title = head.querySelector("h1");
    const size = parseFloat(getComputedStyle(title).fontSize);
    const small = token("--type-pivot-font-size");
    const line = small * token("--type-pivot-line-height");
    const range = head.querySelector("header").offsetHeight + token("--space-5") - line - token("--space-2")
      + head.querySelector(".pivot__tab svg").getBoundingClientRect().height + token("--space-1");   // the icons leave too
    const set = (name, value) => { head.style.setProperty(name, value); pages.style.setProperty(name, value); };
    set("--range", `${range}px`);
    set("--rise", `${title.offsetTop - (line - small) / 2}px`);
    set("--small", small / size);
    const follow = () => {
      const progress = (page) => {
        const scrolled = Math.min(1, Math.max(0, (page?.scrollTop ?? 0) / range));
        return motionAllowed() ? scrolled : Math.floor(scrolled);   // with reduced motion, all at once
      };
      // Between two sections, the title is between what each of them asks for.
      const at = pages.scrollLeft / Math.max(1, pages.clientWidth);
      const left = Math.floor(at);
      const here = progress(pages.children[left]);
      const next = progress(pages.children[left + 1]);
      const between = motionAllowed() ? at - left : Math.round(at - left);
      set("--collapse", here + (next - here) * between);
    };
    // A page's own scroll does not bubble, so it is caught on the way down.
    pages.addEventListener("scroll", follow, { passive: true, capture: true });
    follow();
  }

  // Each section is [icon, label, build], where build returns the elements of its page.
  // The line above the title is left out when it would only repeat it.
  function build(surface, { overline, title: text, sections, section = 0, scrolled = [], onSection = () => {} }) {
    surface.replaceChildren(
      el('<div class="pivot-head"><header><p class="type-overline"></p><h1 class="type-display"></h1></header><div class="pivot" role="tablist"></div></div>'),
      el('<div class="pivot__pages"></div>'));
    const line = surface.querySelector(".type-overline");
    if (overline) line.textContent = overline; else line.remove();
    const title = surface.querySelector("h1");
    title.textContent = text;
    fit(title);
    const tabs = surface.querySelector(".pivot");
    const pages = surface.querySelector(".pivot__pages");
    const mark = () => [...tabs.children].forEach((tab, index) => tab.setAttribute("aria-selected", String(index === section)));
    const move = (index) => { section = index; mark(); onSection(index); };
    sections.forEach(([glyph, label, content], index) => {
      const tab = el(`<button class="pivot__tab type-caption" type="button" role="tab">${window.briseIcon(glyph)}<span></span></button>`);
      tab.querySelector("span").textContent = label;
      tab.addEventListener("click", () => { pages.scrollTo({ left: index * pages.clientWidth, behavior: motionAllowed() ? "smooth" : "auto" }); move(index); });
      tabs.append(tab);
      const page = el('<div class="pivot__page" role="tabpanel"></div>');
      page.append(...content());
      pages.append(page);
    });
    mark();
    tabs.hidden = sections.length < 2;
    // Swiping sideways switches section, and the tabs follow.
    pages.addEventListener("scroll", () => {
      if (!pages.isConnected) return;   // drawn again since: this one is gone, and reads as the first section
      const now = Math.round(pages.scrollLeft / Math.max(1, pages.clientWidth));
      if (now !== section) move(now);
    }, { passive: true });
    pages.scrollTo({ left: section * pages.clientWidth, behavior: "auto" });
    scrolled.forEach((top, index) => { pages.children[index].scrollTop = top; });
    // Without a layout there is nothing to measure: showing the surface draws it again.
    if (pages.clientWidth) shrinkTitle(surface.querySelector(".pivot-head"), pages);
  }

  return { build, fit };
})();
