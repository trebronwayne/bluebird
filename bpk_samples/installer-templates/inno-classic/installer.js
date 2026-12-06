/*! Bluebird installer template "inno-classic" (Inno Setup (classic)).
 *  This file = the shared Bluebird Installer SDK v2 + this template's page flow (the BBFlow.start call below the SDK).
 *  Design size (client area, dp): 503 x 404. Put the same numbers in metadata/installer.json.
 *  A build can inject window.__BRAND before this file (manifest, accent, tile, installedBytes, sizeBytes, size);
 *  the lines below only add defaults for when it does not.
 */
window.__BRAND = window.__BRAND || {};
window.__BRAND.size = window.__BRAND.size || { width: 503, height: 404 };
// Desktop-browser preview only (never inside Bluebird, where the host supplies the real manifest): sample app data.
if (!window.BluebirdInstaller && !window.__BRAND.manifest) {
  window.__BRAND.manifest = { id: "io.example.app", name: "Example App", version: "1.0.0", publisher: "Example Publisher",
    description: "A short description of what the app does, shown on the details page.", permissions: ["app_storage", "internet"] };
  window.__BRAND.installedBytes = 168837;
}
/*! Bluebird Installer SDK v2 — shared by every installer template.
 *  Works with hosts that only expose install()/cancel() (API v1) and with the
 *  rich bridge (API v2). Outside Bluebird it installs a mock so you can design,
 *  preview and screenshot a template in any desktop browser.
 */
(function () {
  "use strict";
  var BRAND = window.__BRAND || {};
  var Host = window.BluebirdInstaller;
  var native = !!Host;
  function has(n) { return native && typeof Host[n] === "function"; }
  function J(s, d) { try { return JSON.parse(s); } catch (e) { return d; } }
  // Desktop-browser preview only: inside Bluebird the host serves the real app icon as icon.png.
  var PREVIEW_ICON = "data:image/svg+xml;charset=utf-8," + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64"><rect width="64" height="64" rx="14" fill="#2b79d8"/><rect x="14" y="16" width="36" height="32" rx="4" fill="#fff"/><rect x="14" y="16" width="36" height="8" rx="4" fill="#cfe2fb"/><circle cx="19" cy="20" r="1.6" fill="#2b79d8"/><circle cx="24" cy="20" r="1.6" fill="#2b79d8"/></svg>');

  var CAP = {
    app_storage: "Save its own data in Bluebird Storage",
    internet: "Connect to the Internet",
    file_picker: "Open files that you choose",
    media_picker: "Open photos, videos and music that you choose",
    brightness_control: "Change the screen brightness",
    logs: "Write diagnostic logs",
    video_playback: "Play video",
    audio_playback: "Play audio"
  };
  function capLabel(c) { return CAP[c] || c; }

  /* ------------------------------ mock host ------------------------------ */
  var mock = null;
  if (!native) {
    var mm = BRAND.manifest || { id: "io.example.app", name: "Example App", version: "1.0.0", publisher: "Example", description: "", permissions: [] };
    var root = "/Bluebird Storage/Program Files/";
    mock = { path: root + mm.name, opts: { addToStart: false, pinToTaskbar: false, createDesktopShortcut: false }, st: { phase: "ready", progress: 0, stage: "", label: "", error: "" }, timer: null };
  }
  var STAGES = [
    ["copying", "Installing application files…", 0.05, 0.55], ["optimizing", "Optimizing web assets…", 0.60, 0.14],
    ["launcher", "Creating application launcher…", 0.76, 0.10], ["cache", "Preparing reinstall package…", 0.87, 0.06], ["register", "Registering application…", 0.94, 0.06]
  ];

  /* ------------------------------ state + events ------------------------------ */
  var state = { phase: "ready", progress: 0, stage: "", label: "", error: "" };
  var subs = [];
  function emit(d) {
    for (var k in d) state[k] = d[k];
    for (var i = 0; i < subs.length; i++) { try { subs[i](state); } catch (e) { /* ignore */ } }
  }
  window.addEventListener("bluebird-installer", function (e) { if (e.detail) emit(e.detail); });

  var legacyTimer = null;
  function legacyProgress() { // API v1 hosts give no progress; keep the UI moving
    var p = 0.05; clearInterval(legacyTimer);
    legacyTimer = setInterval(function () { p = Math.min(0.92, p + (0.92 - p) * 0.06); emit({ phase: "installing", progress: p, label: "Installing…" }); }, 220);
  }

  var api = {
    native: native,
    apiVersion: has("getApiVersion") ? Host.getApiVersion() : (native ? 1 : 2),
    capLabel: capLabel,
    brand: BRAND,
    manifest: function () {
      var m = has("getManifest") ? J(Host.getManifest(), {}) : (BRAND.manifest || {});
      if (!m.permissions) m.permissions = (BRAND.manifest && BRAND.manifest.permissions) || [];
      return m;
    },
    info: function () {
      if (has("getPackageInfo")) return J(Host.getPackageInfo(), {});
      return { fileName: (api.manifest().name || "app") + ".bpk", sizeBytes: BRAND.sizeBytes || 0, installedBytes: BRAND.installedBytes || 0, sha256: "", hasCustomInstaller: true };
    },
    theme: function () {
      if (has("getTheme")) return Host.getTheme();
      return window.matchMedia && matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light";
    },
    path: function () { return has("getInstallPath") ? Host.getInstallPath() : (mock ? mock.path : ""); },
    setPath: function (p) {
      if (has("setInstallPath")) { var r = Host.setInstallPath(p); var j = J(r, null); return j || { ok: true }; }
      if (mock) { mock.path = p; return { ok: true }; }
      return { ok: true };
    },
    folders: function () {
      if (has("getStorageFolders")) return J(Host.getStorageFolders(), []);
      var n = api.manifest().name, r = "/Bluebird Storage/";
      return [{ name: "Program Files", path: r + "Program Files", target: r + "Program Files/" + n },
              { name: "Documents", path: r + "Documents", target: r + "Documents/" + n },
              { name: "Downloads", path: r + "Downloads", target: r + "Downloads/" + n }];
    },
    options: function () {
      if (has("getInstallOptions")) return J(Host.getInstallOptions(), {});
      return mock ? mock.opts : { addToStart: false, pinToTaskbar: false, createDesktopShortcut: false };
    },
    setOptions: function (o) {
      if (has("setInstallOptions")) Host.setInstallOptions(JSON.stringify(o));
      else if (mock) mock.opts = o;
    },
    state: function () { return state; },
    on: function (fn) { subs.push(fn); },
    install: function () {
      emit({ phase: "installing", progress: 0.02, label: STAGES[0][1], error: "" });
      if (has("installSelfManaged")) { Host.installSelfManaged(); return; }
      if (has("install")) { Host.install(); legacyProgress(); return; }
      // mock timeline
      var t = 0, total = 3600;
      clearInterval(mock.timer);
      mock.timer = setInterval(function () {
        t += 80; var f = Math.min(1, t / total), s = STAGES[0];
        for (var i = 0; i < STAGES.length; i++) if (f >= (STAGES[i][2] - 0.05) / 0.95) s = STAGES[i];
        emit({ phase: "installing", progress: Math.min(0.99, 0.02 + f * 0.97), stage: s[0], label: s[1] });
        if (f >= 1) { clearInterval(mock.timer); emit({ phase: "done", progress: 1, label: "Installation completed" }); }
      }, 80);
    },
    finish: function () { if (has("finish")) Host.finish(); else if (!native) { document.body.setAttribute("data-closed", "1"); } },
    cancel: function () { if (has("cancel")) Host.cancel(); else if (!native) { clearInterval(mock && mock.timer); document.body.setAttribute("data-closed", "1"); } },
    retry: function () { api.install(); }
  };
  // late-binding poll for hosts that expose getProgress but cannot push events
  if (has("getProgress")) setInterval(function () { if (state.phase === "installing") { var p = J(Host.getProgress(), null); if (p) emit(p); } }, 400);
  window.BB = api;

  /* ------------------------------ Flow: page navigation + data binding ------------------------------ */
  function $all(s, r) { return [].slice.call((r || document).querySelectorAll(s)); }
  function fmtBytes(n) { if (!n) return "—"; var u = ["B", "KB", "MB", "GB"], i = 0; while (n >= 1024 && i < 3) { n /= 1024; i++; } return (n < 10 && i ? n.toFixed(1) : Math.round(n)) + " " + u[i]; }
  function mmss(s) { var m = Math.floor(s / 60), x = s % 60; return (m < 10 ? "0" : "") + m + ":" + (x < 10 ? "0" : "") + x; }

  window.BBFlow = {
    start: function (cfg) {
      var pages = cfg.pages, idx = 0, m = api.manifest(), inf = api.info(), t0 = 0, elapsedTimer = null;
      var pageEls = {}; $all("[data-page]").forEach(function (e) { pageEls[e.getAttribute("data-page")] = e; });
      document.documentElement.setAttribute("data-theme", api.theme());
      if (BRAND.accent) document.documentElement.style.setProperty("--brand", BRAND.accent);
      if (BRAND.tile) document.documentElement.style.setProperty("--tile", BRAND.tile);

      function fill() {
        var perms = m.permissions || [];
        var map = { name: m.name, publisher: m.publisher, version: m.version, id: m.id, description: m.description || "", path: api.path(),
          size: fmtBytes(inf.installedBytes || inf.sizeBytes), pkg: inf.fileName || "", hash: (inf.sha256 || "").slice(0, 16) };
        $all("[data-fill]").forEach(function (e) { var k = e.getAttribute("data-fill"); if (map[k] != null) e.textContent = map[k]; });
        $all("[data-fill-icon]").forEach(function (e) { e.src = native ? "icon.png" : PREVIEW_ICON; e.alt = ""; });
        $all("[data-perms]").forEach(function (e) {
          e.innerHTML = ""; var tpl = e.getAttribute("data-perms") || "li";
          if (!perms.length) { var n = document.createElement(tpl); n.textContent = "Runs in Bluebird’s sandbox without extra permissions"; e.appendChild(n); return; }
          perms.slice(0, 4).forEach(function (c) { var n = document.createElement(tpl); n.textContent = api.capLabel(c); e.appendChild(n); });
          if (perms.length > 4) { var more = document.createElement(tpl); more.textContent = "+" + (perms.length - 4) + " more"; e.appendChild(more); }
        });
        $all("[data-if-desc]").forEach(function (e) { e.hidden = !m.description; });
        var o = api.options();
        $all("[data-opt]").forEach(function (e) { e.checked = !!o[e.getAttribute("data-opt")]; });
        $all("[data-bind-path]").forEach(function (e) { e.value = api.path(); });
        document.title = "Install " + m.name;
      }
      fill();

      function show(id) {
        idx = Math.max(0, pages.indexOf(id)); document.body.setAttribute("data-page", id);
        for (var k in pageEls) pageEls[k].hidden = (k !== id);
        var foot = cfg.footer && cfg.footer[id];
        if (foot) $all("[data-btn]").forEach(function (b) {
          var role = b.getAttribute("data-btn"), f = foot[role];
          if (!f) { b.hidden = true; return; }
          b.hidden = false; b.disabled = false;
          var label = typeof f === "string" ? f : f.label;
          if (label) b.textContent = label;
          if (f.disabled) b.disabled = true;
          b.setAttribute("data-go", (f && f.go) || (role === "next" ? "next" : role));
        });
        if (id === "progress") { t0 = Date.now(); clearInterval(elapsedTimer); elapsedTimer = setInterval(tick, 1000); tick(); }
        if (id === "done" || id === "error") clearInterval(elapsedTimer);
        if (cfg.onPage) cfg.onPage(id);
        var f0 = pageEls[id] && pageEls[id].querySelector("[data-autofocus]"); if (f0) try { f0.focus(); } catch (e) { /* ignore */ }
      }
      function tick() { var s = Math.floor((Date.now() - t0) / 1000); $all("[data-elapsed]").forEach(function (e) { e.textContent = mmss(s); }); }
      function go(a) {
        var cur = pages[idx];
        if (a === "next") { var n = cfg.skip && cfg.skip(cur, 1); show(n || pages[Math.min(idx + 1, pages.length - 1)]); }
        else if (a === "back") { var p = cfg.skip && cfg.skip(cur, -1); show(p || pages[Math.max(idx - 1, 0)]); }
        else if (a === "install") { var r = commitPath(); if (!r) return; show("progress"); api.install(); }
        else if (a === "retry") { show("progress"); api.retry(); }
        else if (a === "cancel") api.cancel();
        else if (a === "finish") api.finish();
        else if (a === "browse") toggleFolders();
        else if (a.indexOf("page:") === 0) show(a.slice(5));
      }
      function commitPath() {
        var inp = document.querySelector("[data-bind-path]");
        if (inp && inp.value && inp.value !== api.path()) {
          var r = api.setPath(inp.value);
          if (r && r.ok === false) { $all("[data-path-error]").forEach(function (e) { e.textContent = r.error || "Invalid location"; e.hidden = false; }); return false; }
        }
        $all("[data-path-error]").forEach(function (e) { e.hidden = true; });
        return true;
      }
      function toggleFolders() {
        $all("[data-folders]").forEach(function (box) {
          if (!box.hidden) { box.hidden = true; return; }
          box.innerHTML = "";
          api.folders().slice(0, 4).forEach(function (f) {
            var b = document.createElement("button"); b.type = "button"; b.className = "folder"; b.setAttribute("data-target", f.target);
            var a = document.createElement("span"); a.textContent = f.name; var s = document.createElement("small"); s.textContent = f.path; b.appendChild(a); b.appendChild(s); box.appendChild(b);
          });
          box.hidden = false;
        });
      }
      document.addEventListener("click", function (e) {
        var f = e.target.closest && e.target.closest("[data-target]");
        if (f) { var r = api.setPath(f.getAttribute("data-target")); fill(); $all("[data-folders]").forEach(function (b) { b.hidden = true; }); return; }
        var t = e.target.closest && e.target.closest("[data-go]");
        if (t && !t.disabled) { e.preventDefault(); go(t.getAttribute("data-go")); }
      });
      document.addEventListener("change", function (e) {
        var o = e.target.getAttribute && e.target.getAttribute("data-opt");
        if (o) { var cur = api.options(); cur[o] = e.target.checked; api.setOptions(cur); }
        if (e.target.matches && e.target.matches("[data-express]")) { if (cfg.onExpress) cfg.onExpress(e.target.value); }
      });
      api.on(function (s) {
        var pct = Math.round(s.progress * 100);
        $all("[data-progress]").forEach(function (e) { e.style.setProperty("--p", pct + "%"); e.setAttribute("aria-valuenow", pct); e.setAttribute("role", "progressbar"); });
        $all("[data-percent]").forEach(function (e) { e.textContent = pct + "%"; });
        $all("[data-label]").forEach(function (e) { e.textContent = s.label || ""; });
        if (cfg.onProgress) cfg.onProgress(s.progress, s);
        if (s.phase === "done" && pages[idx] !== "done") { $all("[data-fill]").forEach(function () {}); show("done"); }
        if (s.phase === "error") { $all("[data-fill-error]").forEach(function (e) { e.textContent = s.error || "Installation failed"; }); show("error"); }
      });
      show(pages[0]);
      return { show: show, fill: fill };
    }
  };
})();

var TITLES = {
  location: ["Select Destination Location", "Where should the application be installed?"],
  tasks: ["Select Additional Tasks", "Which additional tasks should be performed?"],
  ready: ["Ready to Install", "Setup is now ready to begin installing the application on your computer."],
  progress: ["Installing", "Please wait while Setup installs the application on your computer."],
  error: ["Installation failed", "Setup could not complete."]
};
function memo() {
  var o = BB.options(), m = BB.manifest(), L = [];
  L.push("Destination location:", "      " + BB.path(), "");
  L.push("Start Menu folder:", "      " + (o.addToStart ? m.name : "(not added)"), "");
  L.push("Additional tasks:");
  L.push("      Pin to the taskbar: " + (o.pinToTaskbar ? "Yes" : "No"));
  L.push("      Desktop shortcut: " + (o.createDesktopShortcut ? "Yes" : "No"));
  var p = m.permissions || [];
  L.push("", "Permissions requested:");
  if (!p.length) L.push("      None"); else p.slice(0, 4).forEach(function (c) { L.push("      " + BB.capLabel(c)); }); if (p.length > 4) L.push("      +" + (p.length - 4) + " more");
  document.getElementById("memo").textContent = L.join("\n");
}
BBFlow.start({
  pages: ["welcome", "location", "tasks", "ready", "progress", "done", "error"],
  footer: {
    welcome: { next: "Next >", cancel: "Cancel" },
    location: { back: "< Back", next: "Next >", cancel: "Cancel" },
    tasks: { back: "< Back", next: "Next >", cancel: "Cancel" },
    ready: { back: "< Back", next: { label: "Install", go: "install" }, cancel: "Cancel" },
    progress: { cancel: { label: "Cancel", disabled: true } },
    done: { next: { label: "Finish", go: "finish" } },
    error: { next: { label: "Retry", go: "retry" }, cancel: "Close" }
  },
  onPage: function (id) {
    var t = TITLES[id]; if (t) { document.querySelector("[data-title]").textContent = t[0]; document.querySelector("[data-sub]").textContent = t[1]; }
    if (id === "ready") memo();
    document.querySelectorAll(".ib").forEach(function (b) { b.classList.remove("def"); });
    var d = document.querySelector('[data-btn="next"]:not([hidden])'); if (d) d.classList.add("def");
  }
});

/* Bluebird: scale the whole installer down (never up) when the window is smaller than its design size,
   e.g. a phone narrower than the dialog. Nothing scrolls, so this keeps every page and button reachable. */
(function () {
  var d = (window.__BRAND || {}).size;
  if (!d || !d.width || !d.height) return;
  var b = document.body;
  function fit() {
    var s = Math.min(innerWidth / d.width, innerHeight / d.height);
    if (!isFinite(s) || s >= 0.995) { b.style.cssText = ""; return; }
    s = Math.max(s, 0.4);
    var left = Math.max(0, (innerWidth - d.width * s) / 2), top = Math.max(0, (innerHeight - d.height * s) / 2);
    b.style.cssText = "position:absolute;right:auto;bottom:auto;left:" + left + "px;top:" + top + "px;width:" + d.width +
      "px;height:" + d.height + "px;transform:scale(" + s + ");transform-origin:0 0";
  }
  addEventListener("resize", fit);
  fit();
})();
