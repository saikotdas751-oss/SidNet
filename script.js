(function () {
  "use strict";
  var REPO = "saikotdas751-oss/SidNet";
  /* live release info from GitHub (public API, no key); falls back to built-in links */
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
    }).catch(function () {});
  var hd = document.getElementById("heroDl");
  if (hd) hd.addEventListener("click", function (e) { e.preventDefault(); document.getElementById("download").scrollIntoView(); });
})();
