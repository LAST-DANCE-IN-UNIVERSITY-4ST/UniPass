(function () {
  const slides = Array.from(document.querySelectorAll(".deck .slide"));
  const total = slides.length;
  const fill = document.getElementById("progress-fill");
  const pill = document.getElementById("page-pill");
  const btnFs = document.getElementById("btn-fullscreen");
  let index = 0;
  let busy = false;

  function setProgress(i) {
    const pct = ((i + 1) / total) * 100;
    if (fill) fill.style.width = pct + "%";
    if (pill) pill.textContent = String(i + 1).padStart(2, "0") + " / " + String(total).padStart(2, "0");
  }

  function show(next, dir) {
    if (busy || next === index || next < 0 || next >= total) return;
    busy = true;
    const current = slides[index];
    const target = slides[next];

    slides.forEach((s) => {
      s.classList.remove("is-active", "is-exit", "is-prev-enter");
    });

    if (dir < 0) {
      target.classList.add("is-prev-enter");
    }

    current.classList.add("is-exit");
    target.classList.add("is-active");

    index = next;
    setProgress(index);

    window.setTimeout(() => {
      slides.forEach((s) => s.classList.remove("is-exit", "is-prev-enter"));
      busy = false;
    }, 720);
  }

  function next() {
    show(index + 1, 1);
  }
  function prev() {
    show(index - 1, -1);
  }

  slides[0].classList.add("is-active");
  setProgress(0);

  document.addEventListener("keydown", (e) => {
    if (e.key === "ArrowRight" || e.key === "ArrowDown" || e.key === "PageDown" || e.key === " ") {
      e.preventDefault();
      next();
    } else if (e.key === "ArrowLeft" || e.key === "ArrowUp" || e.key === "PageUp") {
      e.preventDefault();
      prev();
    } else if (e.key === "Home") {
      e.preventDefault();
      show(0, -1);
    } else if (e.key === "End") {
      e.preventDefault();
      show(total - 1, 1);
    } else if (e.key === "f" || e.key === "F") {
      toggleFs();
    }
  });

  document.querySelector(".tap-next")?.addEventListener("click", next);
  document.querySelector(".tap-prev")?.addEventListener("click", prev);

  let touchX = 0;
  document.addEventListener(
    "touchstart",
    (e) => {
      touchX = e.changedTouches[0].screenX;
    },
    { passive: true },
  );
  document.addEventListener(
    "touchend",
    (e) => {
      const dx = e.changedTouches[0].screenX - touchX;
      if (Math.abs(dx) > 50) {
        if (dx < 0) next();
        else prev();
      }
    },
    { passive: true },
  );

  function toggleFs() {
    if (!document.fullscreenElement) {
      document.documentElement.requestFullscreen?.();
    } else {
      document.exitFullscreen?.();
    }
  }

  btnFs?.addEventListener("click", toggleFs);
})();