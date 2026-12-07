(function () {
  "use strict";
  var reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  var REPO = "saikotdas751-oss/SidNet";

  /* scroll progress + nav (rAF-throttled, transform only) */
  var bar = document.getElementById("progress"), nav = document.getElementById("nav"), ticking = false, scrolled = false;
  function onScroll() {
    if (ticking) return; ticking = true;
    requestAnimationFrame(function () {
      var h = document.documentElement;
      bar.style.transform = "scaleX(" + (h.scrollTop / (h.scrollHeight - h.clientHeight || 1)) + ")";
      var s = h.scrollTop > 30; if (s !== scrolled) { scrolled = s; nav.classList.toggle("scrolled", s); }
      ticking = false;
    });
  }
  addEventListener("scroll", onScroll, { passive: true }); onScroll();
  var lite = matchMedia("(max-width:900px),(pointer:coarse)").matches;

  /* reveal on scroll */
  var io = new IntersectionObserver(function (es) {
    es.forEach(function (e) { if (e.isIntersecting) { e.target.classList.add("in"); io.unobserve(e.target); } });
  }, { threshold: 0.12 });
  document.querySelectorAll(".reveal").forEach(function (el, i) {
    if (!lite) el.style.transitionDelay = (i % 4) * 90 + "ms"; io.observe(el);
  });

  /* typed text */
  var phrases = ["Real download, upload and ping.", "WiFi signal, band and link speed.", "11 network tools in one app.", "Free. No ads. No tracking."];
  var el = document.getElementById("typed"), pi = 0, ci = 0, del = false;
  function type() {
    var t = phrases[pi];
    if (reduce) { el.textContent = t; return; }
    ci += del ? -1 : 1; el.textContent = t.slice(0, ci);
    var d = del ? 28 : 55;
    if (!del && ci === t.length) { del = true; d = 1500; }
    else if (del && ci === 0) { del = false; pi = (pi + 1) % phrases.length; d = 350; }
    setTimeout(type, d);
  }
  type();

  /* count-up */
  var cio = new IntersectionObserver(function (es) {
    es.forEach(function (e) {
      if (!e.isIntersecting) return; cio.unobserve(e.target);
      var n = e.target, end = +n.dataset.count, t0 = performance.now();
      (function step(t) {
        var p = Math.min((t - t0) / 1200, 1);
        n.textContent = Math.round(end * (1 - Math.pow(1 - p, 3)));
        if (p < 1) requestAnimationFrame(step);
      })(t0);
    });
  });
  document.querySelectorAll("[data-count]").forEach(function (n) { cio.observe(n); });

  /* decorative demo gauge (animated preview, not a measurement). Paused when off-screen. */
  var arc = document.getElementById("arc"), num = document.getElementById("gnum");
  var m = { dl: document.getElementById("mDl"), ul: document.getElementById("mUl"), pg: document.getElementById("mPing"), jt: document.getElementById("mJit") };
  var targets = [86, 94, 72, 101], gaugeOn = true, lastInt = -1, lastT = 0;
  function runGauge() {
    var t0 = performance.now(), to = targets[Math.floor(Math.random() * targets.length)];
    m.dl.textContent = m.ul.textContent = m.pg.textContent = m.jt.textContent = "--";
    (function step(t) {
      if (!gaugeOn) return setTimeout(function () { requestAnimationFrame(function (n) { t0 += n - t; step(n); }); }, 300);
      if (t - lastT < 50) return requestAnimationFrame(step); /* ~20 fps is plenty for a number */
      lastT = t;
      var p = Math.min((t - t0) / 3200, 1), e = 1 - Math.pow(1 - p, 3), v = Math.max(0, to * e);
      var r = Math.round(v);
      if (r !== lastInt) { lastInt = r; num.textContent = r; arc.style.strokeDashoffset = 100 - Math.min(v / 150, 1) * 100; }
      if (p < 1) return requestAnimationFrame(step);
      m.dl.textContent = to + " Mbps"; m.ul.textContent = Math.round(to * 0.4) + " Mbps";
      m.pg.textContent = "18 ms"; m.jt.textContent = "3 ms";
      setTimeout(runGauge, 3500);
    })(t0);
  }
  if (reduce) { num.textContent = "86"; arc.style.strokeDashoffset = 100 - (86 / 150) * 100; } else {
    new IntersectionObserver(function (es) { gaugeOn = es[0].isIntersecting; document.getElementById("phone").classList.toggle("paused", !gaugeOn); }).observe(document.getElementById("phone"));
    runGauge();
  }

  /* card tilt (desktop mouse only) */
  if (!reduce && !lite) {
    document.querySelectorAll(".tilt").forEach(function (c) {
      var raf = 0, ex = 0, ey = 0;
      c.addEventListener("mousemove", function (e) {
        ex = e.clientX; ey = e.clientY; if (raf) return;
        raf = requestAnimationFrame(function () {
          raf = 0; var r = c.getBoundingClientRect(), x = (ex - r.left) / r.width - .5, y = (ey - r.top) / r.height - .5;
          c.style.transform = "perspective(800px) rotateY(" + x * 10 + "deg) rotateX(" + -y * 10 + "deg)";
        });
      });
      c.addEventListener("mouseleave", function () { c.style.transform = ""; });
    });
  }

  /* particle background: desktop only, light, ~30 fps, pauses when tab hidden */
  var cv = document.getElementById("bg");
  if (!reduce && !lite && cv) {
    var cx = cv.getContext("2d"), W, H, pts = [], running = true, last = 0;
    var size = function () {
      W = cv.width = innerWidth; H = cv.height = innerHeight; pts = [];
      for (var i = 0; i < 32; i++) pts.push({ x: Math.random() * W, y: Math.random() * H, vx: (Math.random() - .5) * .3, vy: (Math.random() - .5) * .3 });
    };
    size(); addEventListener("resize", size);
    document.addEventListener("visibilitychange", function () { running = !document.hidden; if (running) requestAnimationFrame(draw); });
    var draw = function (t) {
      if (!running) return; requestAnimationFrame(draw);
      if (t - last < 33) return; last = t;
      cx.clearRect(0, 0, W, H); cx.fillStyle = "rgba(125,249,255,.7)";
      for (var i = 0; i < pts.length; i++) {
        var a = pts[i]; a.x += a.vx; a.y += a.vy;
        if (a.x < 0 || a.x > W) a.vx *= -1; if (a.y < 0 || a.y > H) a.vy *= -1;
        cx.fillRect(a.x, a.y, 2.5, 2.5);
        for (var k = i + 1; k < pts.length; k++) {
          var b = pts[k], dx = a.x - b.x, dy = a.y - b.y, d = dx * dx + dy * dy;
          if (d < 14000) { cx.strokeStyle = "rgba(95,140,200," + (1 - d / 14000) * .3 + ")"; cx.beginPath(); cx.moveTo(a.x, a.y); cx.lineTo(b.x, b.y); cx.stroke(); }
        }
      }
    };
    requestAnimationFrame(draw);
  }

  /* live release info + download counter from GitHub (public API, no key) */
  fetch("https://api.github.com/repos/" + REPO + "/releases/tags/latest")
    .then(function (r) { return r.ok ? r.json() : Promise.reject(); })
    .then(function (rel) {
      var apk = null, dbg = null, total = 0;
      rel.assets.forEach(function (a) {
        total += a.download_count;
        if (a.name === "SidNet.apk") apk = a; else if (/debug/.test(a.name)) dbg = a;
      });
      if (apk) {
        document.getElementById("dlBtn").href = apk.browser_download_url;
        document.getElementById("size").textContent = (apk.size / 1048576).toFixed(1) + " MB";
        document.getElementById("date").textContent = new Date(apk.updated_at).toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
      }
      if (dbg) {
        document.getElementById("dlDebug").href = dbg.browser_download_url;
        document.getElementById("dlDebug").textContent = "App won't open? Try the compatibility build (" + Math.round(dbg.size / 1048576) + " MB)";
      }
      if (total > 0) { var c = document.getElementById("count"); c.hidden = false; c.textContent = total.toLocaleString() + " downloads so far"; }
    }).catch(function () { /* keep the built-in fallback links */ });

  document.getElementById("heroDl").addEventListener("click", function (e) {
    e.preventDefault(); document.getElementById("download").scrollIntoView({ behavior: reduce ? "auto" : "smooth" });
  });
})();
