// Starting the phone: the loading mark turns over, the boot sequence assembles it
// and brings the name, and the lock screen follows. Swiping up from there plays the
// arrival of the Tiles.

(() => {
  const { motionAllowed, duration, goHome } = window.brise;
  const boot = document.querySelector("#boot");
  const button = document.querySelector("#restart-phone");
  // How long a real phone loads depends on the phone. Here it is two turns of the mark.
  const LOADING_LOOPS = 2;
  const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

  async function start() {
    if (button.disabled) return;
    button.disabled = true;
    boot.hidden = false;
    const animated = motionAllowed();

    // Behind the boot screen, the phone goes back to the Tile Grid and locks.
    document.querySelector("#dialog-cancel").click();
    document.dispatchEvent(new CustomEvent("brise:home-target"));

    if (animated) {
      boot.dataset.stage = "loading";
      const home = goHome();
      await wait(duration("--motion-duration-loading") * LOADING_LOOPS);
      await home;
      boot.dataset.stage = "turning-away";
      await wait(duration("--motion-duration-loading") * 0.27 + duration("--motion-duration-loading-step") * 2);
      boot.dataset.stage = "complete";
      await wait(duration("--motion-duration-boot-name"));
    } else {
      // With reduced motion nothing animates: the finished mark is shown, and stays longer.
      delete boot.dataset.stage;
      await goHome();
      await wait(duration("--motion-duration-loading"));
    }
    document.dispatchEvent(new CustomEvent("brise:home"));
    window.briseLock.lock();
    await wait(duration("--motion-duration-boot-rest"));

    if (animated) {
      boot.classList.add("boot--leaving");
      await wait(duration("--motion-duration-panel"));
      boot.classList.remove("boot--leaving");
    }
    boot.hidden = true;
    delete boot.dataset.stage;
    button.disabled = false;
  }

  button.addEventListener("click", start);
  // The page arrives with the boot screen on it, so nothing shows before it. Opened as
  // index.html#home, it goes straight to the Tile Grid: the tests and the captures do.
  if (location.hash === "#home") {
    boot.hidden = true;
    delete boot.dataset.stage;
  } else {
    start();
  }
})();
