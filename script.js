(function () {
  "use strict";
  var REPO = "saikotdas751-oss/SidNet";
  
  /* ---------- English / Bengali ---------- */
  var BN = {
    ".nav nav a:nth-child(1)": "ফিচার", ".nav nav a:nth-child(2)": "টুলস", ".nav nav a:nth-child(3)": "ইনস্টল", ".nav nav a:nth-child(4)": "প্রশ্নোত্তর", ".nav nav a.btn": "ডাউনলোড",
    ".badge": "<i></i> বিনামূল্যে · কোনো বিজ্ঞাপন নেই · কোনো ট্র্যাকিং নেই",
    "h1": "আপনার <span class=\"grad\">আসল স্পিড</span> জানুন।",
    ".lead": "আসল ডাউনলোড, আপলোড ও পিং। ওয়াইফাই সিগন্যাল, ব্যান্ড ও লিংক স্পিড। একটি অ্যাপে ১১টি নেটওয়ার্ক টুল।",
    "#heroDl span": "ডাউনলোড v1.0.0", ".btn-ghost": "ফিচার দেখুন",
    ".stats li:nth-child(1) small": "নেটওয়ার্ক টুল", ".stats li:nth-child(2) small": "বিজ্ঞাপন বা ট্র্যাকার", ".stats li:nth-child(3) small": "অ্যান্ড্রয়েড ৮.০+ (API)",
    "#features h2": "যারা সত্যিই <span class=\"grad\">ওয়াইফাই পরীক্ষা করেন</span> তাদের জন্য",
    "#features .card:nth-child(1) h3": "আসল স্পিড টেস্ট", "#features .card:nth-child(1) p": "আসল ডেটা ট্রান্সফার করে পিং, জিটার, ডাউনলোড ও আপলোড মাপা হয়। কোনো ভুয়া সংখ্যা নেই।",
    "#features .card:nth-child(2) h3": "ওয়াইফাই ম্যানেজার", "#features .card:nth-child(2) p": "SSID, dBm সিগন্যাল, ব্যান্ড, চ্যানেল, লিংক স্পিড, আইপি, গেটওয়ে, সাবনেট ও ডিএনএস এক জায়গায়।",
    "#features .card:nth-child(3) h3": "হিস্ট্রি ও চার্ট", "#features .card:nth-child(3) p": "প্রতিটি টেস্ট আপনার ফোনেই সেভ থাকে, সাথে চার্ট, বিস্তারিত তথ্য ও CSV এক্সপোর্ট।",
    "#features .card:nth-child(4) h3": "গোপনীয়তা নিশ্চিত", "#features .card:nth-child(4) p": "কোনো অ্যাকাউন্ট, বিজ্ঞাপন বা অ্যানালিটিক্স নেই। ওয়াইফাই পাসওয়ার্ড কখনও পড়া বা সংরক্ষণ করা হয় না।",
    "#features .card:nth-child(5) h3": "নিয়ন ডিজাইন", "#features .card:nth-child(5) p": "গ্লাস প্যানেল, গ্লো ও নরম সাউন্ড, সাথে ব্যাটারি বাঁচাতে রিডিউসড-মোশন মোড।",
    "#features .card:nth-child(6) h3": "ব্যাটারি-বান্ধব", "#features .card:nth-child(6) p": "ব্যাকগ্রাউন্ডে কিছুই চলে না। টুলগুলো শুধু আপনি দেখার সময়ই চলে।",
    "#tools h2": "১১টি টুল। <span class=\"grad\">একটি অ্যাপ।</span>",
    "#tools .pills span:nth-child(1)": "নেটওয়ার্ক ইনফো", "#tools .pills span:nth-child(2)": "সিগন্যাল অ্যানালাইজার", "#tools .pills span:nth-child(3)": "পিং", "#tools .pills span:nth-child(4)": "ডিএনএস লুকআপ", "#tools .pills span:nth-child(5)": "স্ট্যাবিলিটি টেস্ট", "#tools .pills span:nth-child(6)": "ডায়াগনস্টিকস", "#tools .pills span:nth-child(7)": "আইপি ইনফো", "#tools .pills span:nth-child(8)": "রিয়েল-টাইম মনিটর", "#tools .pills span:nth-child(9)": "ডেটা ব্যবহার", "#tools .pills span:nth-child(10)": "লোকাল নেটওয়ার্ক স্ক্যান", "#tools .pills span:nth-child(11)": "হিস্ট্রি",
    "#tools .note": "ইন্টারনেট স্পিড ও ওয়াইফাই লিংক স্পিড আলাদাভাবে দেখানো হয়, কারণ দুটি এক জিনিস নয়।",
    "#download h2": "অ্যান্ড্রয়েডের জন্য <span class=\"grad\">SidNet</span> ডাউনলোড করুন",
    "#lblVer": "সংস্করণ", "#lblUpd": "আপডেট", "#dlBtn span": "SidNet ডাউনলোড <b class=\"vtag\">v1.0.0</b>",
    ".trust li:nth-child(1)": "চিরকাল বিনামূল্যে", ".trust li:nth-child(2)": "কোনো বিজ্ঞাপন নেই", ".trust li:nth-child(3)": "কোনো ট্র্যাকিং নেই", ".trust li:nth-child(4)": "অ্যান্ড্রয়েড ৮.০ বা নতুন",
    "#install h2": "<span class=\"grad\">৪ ধাপে</span> ইনস্টল করুন",
    ".steps li:nth-child(1) h3": "ডাউনলোড", ".steps li:nth-child(1) p": "উপরের ডাউনলোড বাটনে চাপ দিন। ব্রাউজার APK ফাইল নিয়ে সতর্ক করলে \"Download anyway\" বেছে নিন।",
    ".steps li:nth-child(2) h3": "ফাইল খুলুন", ".steps li:nth-child(2) p": "নোটিফিকেশন বা ডাউনলোড ফোল্ডার থেকে ডাউনলোড হওয়া <code>SidNet-debug.apk</code> খুলুন।",
    ".steps li:nth-child(3) h3": "ইনস্টলের অনুমতি দিন", ".steps li:nth-child(3) p": "অ্যান্ড্রয়েড জিজ্ঞাসা করলে আপনার ব্রাউজার বা ফাইলস অ্যাপের জন্য \"Install unknown apps\" চালু করুন, তারপর Install চাপুন।",
    ".steps li:nth-child(4) h3": "প্রথম টেস্ট চালান", ".steps li:nth-child(4) p": "SidNet খুলে START SPEED TEST চাপুন। লোকেশন পারমিশন ঐচ্ছিক এবং শুধু ওয়াইফাইয়ের নাম দেখাতে লাগে।",
    "#faq h2": "প্রশ্নোত্তর",
    ".faq details:nth-child(1) summary": "SidNet কি সত্যিই বিনামূল্যে?", ".faq details:nth-child(1) p": "হ্যাঁ। কোনো বিজ্ঞাপন, সাবস্ক্রিপশন বা ইন-অ্যাপ কেনাকাটা নেই।",
    ".faq details:nth-child(2) summary": "কেন লোকেশন পারমিশন চায়?", ".faq details:nth-child(2) p": "অ্যান্ড্রয়েড শুধু লোকেশন পারমিশন থাকা অ্যাপকেই ওয়াইফাইয়ের নাম ও আশপাশের নেটওয়ার্ক দেখায়। SidNet আপনার লোকেশন কখনও পড়ে না বা সংরক্ষণ করে না, আর পারমিশনটি ঐচ্ছিক।",
    ".faq details:nth-child(3) summary": "আমার ইন্টারনেট স্পিড ওয়াইফাই লিংক স্পিডের চেয়ে কম কেন?", ".faq details:nth-child(3) p": "লিংক স্পিড শুধু ফোন ও রাউটারের মধ্যকার রেডিও রেট। ইন্টারনেট স্পিড হলো আসলে ওয়েব পর্যন্ত যা পৌঁছায়, এবং সেটি সাধারণত কম হয়।",
    ".faq details:nth-child(4) summary": "একটি টেস্টে কত ডেটা লাগে?", ".faq details:nth-child(4) p": "Light-এ সর্বোচ্চ প্রায় ৫৫ MB, Standard-এ প্রায় ১৬০ MB। মোবাইল ডেটায় Light বেছে নিন।",
    ".faq details:nth-child(5) summary": "এটি কি ওয়াইফাই পাসওয়ার্ড চুরি করে?", ".faq details:nth-child(5) p": "না। SidNet ওয়াইফাই পাসওয়ার্ড পড়তে পারে না এবং কোনো নিরাপত্তা ভাঙে না।",
    ".faq details:nth-child(6) summary": "এটি কি প্লে স্টোরে আছে?", ".faq details:nth-child(6) p": "এখনও না। আপাতত এই পেজ থেকেই সরাসরি APK ইনস্টল করুন।",
    "footer p": "SidNet · ওয়াইফাই স্পিড টেস্ট ও নেটওয়ার্ক ম্যানেজার", "footer a": "GitHub-এ সোর্স কোড"
  };
  var EN = {}, lang = "en", dlTotal = 0;
  Object.keys(BN).forEach(function (s) { var e = document.querySelector(s); if (e) EN[s] = e.innerHTML; });
  function renderCount() {
    var c = document.getElementById("count"); if (!dlTotal) return;
    c.hidden = false;
    c.textContent = lang === "bn" ? dlTotal.toLocaleString("bn-BD") + " বার ডাউনলোড হয়েছে" : dlTotal.toLocaleString() + " downloads so far";
  }
  function setLang(l) {
    lang = l; document.documentElement.lang = l;
    Object.keys(BN).forEach(function (s) { var e = document.querySelector(s); if (e) e.innerHTML = l === "bn" ? BN[s] : EN[s]; });
    document.getElementById("lang").textContent = l === "bn" ? "English" : "বাংলা";
    document.title = l === "bn" ? "SidNet - অ্যান্ড্রয়েডের জন্য ওয়াইফাই স্পিড টেস্ট ও নেটওয়ার্ক ম্যানেজার" : "SidNet - WiFi Speed Test & Network Manager for Android";
    renderCount();
    try { localStorage.setItem("sidnet-lang", l); } catch (e) {}
  }
  document.getElementById("lang").addEventListener("click", function () { setLang(lang === "bn" ? "en" : "bn"); });
  var saved = null; try { saved = localStorage.getItem("sidnet-lang"); } catch (e) {}
  if (saved === "bn") setLang("bn");

  /* live release info from GitHub (public API, no key); falls back to built-in links */
  fetch("https://api.github.com/repos/" + REPO + "/releases/tags/latest")
    .then(function (r) { return r.ok ? r.json() : Promise.reject(); })
    .then(function (rel) {
      var dbg = null, total = 0;
      rel.assets.forEach(function (a) {
        total += a.download_count;
        if (a.name === "SidNet-debug.apk") dbg = a;
      });
      /* main button = full build (~17 MB); small link = lightweight build */
      if (dbg) {
        document.getElementById("dlBtn").href = dbg.browser_download_url;
        document.getElementById("size").textContent = (dbg.size / 1048576).toFixed(1) + " MB";
        document.getElementById("date").textContent = new Date(dbg.updated_at).toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
      }
      dlTotal = total; renderCount();
    }).catch(function () {});
  var hd = document.getElementById("heroDl");
  if (hd) hd.addEventListener("click", function (e) { e.preventDefault(); document.getElementById("download").scrollIntoView(); });
})();
