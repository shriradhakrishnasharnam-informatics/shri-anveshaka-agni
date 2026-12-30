/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

(() => {
  "use strict";

  const REPO = "Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka-agni";
  const RELEASE_API = `https://api.github.com/repos/${REPO}/releases/latest`;
  const DB_NAME = "shriradhakrishna-anveshaka-agni-db";
  const DB_STORE = "workspace";

  let currentLang = localStorage.getItem("shri_agni_lang") || "en";
  let currentTheme = localStorage.getItem("shri_agni_theme") || "light";
  let isGrayscale = localStorage.getItem("shri_agni_gray") === "true";

  const t = (key) => (window.SHRI_I18N[currentLang] && window.SHRI_I18N[currentLang][key]) || window.SHRI_I18N.en[key] || key;

  function showToast(msg) {
    const el = document.getElementById("toast");
    if (!el) return;
    el.textContent = msg;
    el.classList.add("show");
    clearTimeout(showToast._timer);
    showToast._timer = setTimeout(() => el.classList.remove("show"), 2600);
  }

  // IndexedDB persistence for snippets, manifests, and settings backup
  function openDb() {
    return new Promise((resolve, reject) => {
      const req = indexedDB.open(DB_NAME, 1);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains(DB_STORE)) {
          db.createObjectStore(DB_STORE, { keyPath: "key" });
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  async function idbSet(key, value) {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(DB_STORE, "readwrite");
      tx.objectStore(DB_STORE).put({ key, value, updatedAt: Date.now() });
      tx.oncomplete = () => resolve(true);
      tx.onerror = () => reject(tx.error);
    });
  }

  async function idbGetAll() {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(DB_STORE, "readonly");
      const req = tx.objectStore(DB_STORE).getAll();
      req.onsuccess = () => resolve(req.result || []);
      req.onerror = () => reject(req.error);
    });
  }

  function applyTheme() {
    document.documentElement.setAttribute("data-theme", currentTheme);
    document.documentElement.setAttribute("data-grayscale", isGrayscale ? "true" : "false");
    const themeBtn = document.getElementById("themeToggle");
    if (themeBtn) themeBtn.textContent = currentTheme === "dark" ? t("toggleLight") : t("toggleDark");
    const grayBtn = document.getElementById("grayToggle");
    if (grayBtn) grayBtn.classList.toggle("btn-accent", isGrayscale);
  }

  function updateClockDate() {
    const el = document.getElementById("localizedDate");
    if (!el) return;
    try {
      const fmt = new Intl.DateTimeFormat(t("dateLocale"), {
        weekday: "long",
        year: "numeric",
        month: "long",
        day: "numeric"
      });
      el.textContent = fmt.format(new Date());
    } catch (_) {
      el.textContent = new Date().toDateString();
    }
  }

  function applyLanguage(lang) {
    currentLang = ["en", "hi", "sa"].includes(lang) ? lang : "en";
    localStorage.setItem("shri_agni_lang", currentLang);
    document.documentElement.lang = currentLang;

    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.getAttribute("data-i18n");
      el.textContent = t(key);
    });
    document.querySelectorAll("[data-lang-btn]").forEach((btn) => {
      btn.classList.toggle("active", btn.getAttribute("data-lang-btn") === currentLang);
    });
    applyTheme();
    updateClockDate();
  }

  // Live GitHub Releases API card with clean offline fallback
  async function loadLatestRelease() {
    const statusEl = document.getElementById("releaseStatus");
    const apkBtn = document.getElementById("latestApkBtn");
    const sumsEl = document.getElementById("checksumsBox");
    if (!statusEl) return;

    statusEl.textContent = t("releaseLoading");
    try {
      const res = await fetch(RELEASE_API, { headers: { Accept: "application/vnd.github+json" } });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = await res.json();
      const assets = Array.isArray(data.assets) ? data.assets : [];
      const arm64 = assets.find((a) => /arm64-v8a.*\.apk$/i.test(a.name)) || assets.find((a) => /\.apk$/i.test(a.name));
      const sums = assets.find((a) => /^SHA256SUMS\.txt$/i.test(a.name));

      statusEl.innerHTML = `<strong>${t("releaseTag")}:</strong> ${escapeHtml(data.tag_name || "latest")} · ${new Date(data.published_at || Date.now()).toLocaleDateString(t("dateLocale"))}`;
      if (arm64 && apkBtn) {
        apkBtn.href = arm64.browser_download_url;
        apkBtn.textContent = `${t("btnDownloadLatest")} (${arm64.name})`;
      }
      if (sums && sumsEl) {
        try {
          const sRes = await fetch(sums.browser_download_url);
          if (sRes.ok) {
            sumsEl.textContent = await sRes.text();
            sumsEl.hidden = false;
          }
        } catch (_) {
          sumsEl.textContent = sums.browser_download_url;
          sumsEl.hidden = false;
        }
      }
    } catch (_) {
      statusEl.textContent = t("releaseOffline");
      if (sumsEl) sumsEl.hidden = true;
    }
  }

  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  }

  // Tool 1: Live HTML / CSS / JS Playground
  function runPlayground() {
    const html = document.getElementById("pgHtml").value;
    const css = document.getElementById("pgCss").value;
    const js = document.getElementById("pgJs").value;
    const frame = document.getElementById("pgPreview");
    const doc = `<!DOCTYPE html><html><head><meta charset="utf-8"><style>${css}</style></head><body>${html}<script>
      const _post = (lvl, args) => parent.postMessage({ source: 'shri-pg', level: lvl, text: args.map(a => { try { return typeof a === 'object' ? JSON.stringify(a) : String(a); } catch(_) { return String(a); } }).join(' ') }, '*');
      ['log','warn','error','info'].forEach(l => { const o = console[l]; console[l] = (...a) => { _post(l, a); o.apply(console, a); }; });
      window.addEventListener('error', e => _post('error', [e.message]));
      try { ${js} } catch (e) { _post('error', [e.message]); }
    <\/script></body></html>`;
    frame.srcdoc = doc;
  }

  window.addEventListener("message", (ev) => {
    if (ev.data && ev.data.source === "shri-pg") {
      const box = document.getElementById("pgConsole");
      if (!box) return;
      const line = `[${ev.data.level.toUpperCase()}] ${ev.data.text}\n`;
      box.textContent += line;
    }
  });

  // Tool 2: Firefox / GeckoView manifest.json Validator
  const SENSITIVE_PERMS = {
    "<all_urls>": { level: "danger", note: "Full access to read and modify data on all websites." },
    "webRequestBlocking": { level: "danger", note: "Can intercept, block, or redirect all network requests." },
    "nativeMessaging": { level: "danger", note: "Communicates with native host applications." },
    "cookies": { level: "warn", note: "Reads and modifies browser cookies across permitted hosts." },
    "webRequest": { level: "warn", note: "Observes network requests across permitted hosts." },
    "history": { level: "warn", note: "Reads and modifies browsing history." },
    "tabs": { level: "warn", note: "Reads URLs and titles of open tabs." },
    "clipboardRead": { level: "warn", note: "Reads clipboard contents." },
    "geolocation": { level: "warn", note: "Accesses device location." }
  };

  function validateManifest() {
    const out = document.getElementById("mvOutput");
    let obj;
    try {
      obj = JSON.parse(document.getElementById("mvInput").value);
    } catch (e) {
      out.innerHTML = `<div class="badge danger">JSON Parse Error</div><div class="mono-box">${escapeHtml(e.message)}</div>`;
      return;
    }
    const issues = [];
    const ok = [];
    const mv = obj.manifest_version;
    if (mv === 2 || mv === 3) ok.push(`Manifest Version: MV${mv}`);
    else issues.push({ lvl: "danger", msg: "manifest_version must be 2 or 3." });
    if (!obj.name) issues.push({ lvl: "danger", msg: "Missing required 'name'." });
    else ok.push(`Name: ${obj.name}`);
    if (!obj.version) issues.push({ lvl: "danger", msg: "Missing required 'version'." });

    const gecko = obj.browser_specific_settings && obj.browser_specific_settings.gecko;
    if (gecko && gecko.id) {
      ok.push(`Gecko ID: ${gecko.id}`);
    } else {
      issues.push({ lvl: "warn", msg: "Recommended: add browser_specific_settings.gecko.id for Firefox / GeckoView signing & persistence." });
    }
    const geckoAndroid = obj.browser_specific_settings && obj.browser_specific_settings.gecko_android;
    if (geckoAndroid) {
      ok.push(`GeckoView Android min_version: ${geckoAndroid.strict_min_version || "declared"}`);
    } else {
      issues.push({ lvl: "warn", msg: "Optional: add browser_specific_settings.gecko_android.strict_min_version for explicit mobile compatibility." });
    }

    if (mv === 3 && obj.background && obj.background.service_worker && !obj.background.scripts) {
      issues.push({ lvl: "warn", msg: "Firefox / GeckoView prefers background.scripts (event pages) alongside service_worker for MV3 compatibility." });
    }

    const perms = []
      .concat(Array.isArray(obj.permissions) ? obj.permissions : [])
      .concat(Array.isArray(obj.host_permissions) ? obj.host_permissions : []);
    const permRows = perms.map((p) => {
      const meta = SENSITIVE_PERMS[p] || (p.includes("://") && p.includes("*") ? { level: "danger", note: "Broad host origin pattern." } : { level: "ok", note: "Standard extension permission." });
      return `<tr><td><code>${escapeHtml(p)}</code></td><td><span class="badge ${meta.level}">${meta.level.toUpperCase()}</span></td><td>${escapeHtml(meta.note)}</td></tr>`;
    }).join("");

    out.innerHTML = `
      <div class="badge-row">${ok.map((x) => `<span class="badge ok">✓ ${escapeHtml(x)}</span>`).join("")}</div>
      ${issues.map((i) => `<div style="margin:6px 0"><span class="badge ${i.lvl}">${i.lvl.toUpperCase()}</span> ${escapeHtml(i.msg)}</div>`).join("")}
      ${perms.length ? `<div class="table-wrap" style="margin-top:10px"><table><thead><tr><th>Permission</th><th>Risk</th><th>Audit Note</th></tr></thead><tbody>${permRows}</tbody></table></div>` : ""}
    `;
  }

  // Tool 3: URL Parser / Encoder / Decoder
  function parseUrlTool() {
    const val = document.getElementById("urlInput").value.trim();
    const out = document.getElementById("urlOutput");
    try {
      const u = new URL(val);
      const params = Array.from(u.searchParams.entries()).map(([k, v]) => `  ${k} = ${v}`).join("\n") || "  (none)";
      out.textContent = [
        `protocol: ${u.protocol}`,
        `host:     ${u.host}`,
        `origin:   ${u.origin}`,
        `pathname: ${u.pathname}`,
        `hash:     ${u.hash || "(none)"}`,
        `query:\n${params}`
      ].join("\n");
    } catch (e) {
      out.textContent = `Invalid URL: ${e.message}`;
    }
  }

  // Tool 4: Base64 / JWT Decoder
  function b64UrlDecode(str) {
    const norm = str.replace(/-/g, "+").replace(/_/g, "/").padEnd(Math.ceil(str.length / 4) * 4, "=");
    return decodeURIComponent(escape(atob(norm)));
  }

  function decodeJwt() {
    const token = document.getElementById("jwtInput").value.trim();
    const out = document.getElementById("jwtOutput");
    const parts = token.split(".");
    if (parts.length < 2) {
      out.textContent = "Not a valid JWT (expected header.payload[.signature]).";
      return;
    }
    try {
      const header = JSON.parse(b64UrlDecode(parts[0]));
      const payload = JSON.parse(b64UrlDecode(parts[1]));
      const expNote = payload.exp ? `\n\nExpiry: ${new Date(payload.exp * 1000).toISOString()} (${payload.exp * 1000 < Date.now() ? "EXPIRED" : "VALID"})` : "";
      out.textContent = `HEADER:\n${JSON.stringify(header, null, 2)}\n\nPAYLOAD:\n${JSON.stringify(payload, null, 2)}${expNote}`;
    } catch (e) {
      out.textContent = `Decode error: ${e.message}`;
    }
  }

  // Tool 5: Regex Live Tester
  function runRegex() {
    const pat = document.getElementById("rxPattern").value;
    const flags = document.getElementById("rxFlags").value;
    const text = document.getElementById("rxText").value;
    const preview = document.getElementById("rxPreview");
    const list = document.getElementById("rxList");
    if (!pat) {
      preview.innerHTML = escapeHtml(text);
      list.textContent = "—";
      return;
    }
    try {
      const safeFlags = flags.includes("g") ? flags : flags + "g";
      const re = new RegExp(pat, safeFlags);
      const matches = [];
      const highlighted = escapeHtml(text).replace(new RegExp(pat, safeFlags), (m) => {
        matches.push(m);
        return `<mark class="highlight">${m}</mark>`;
      });
      preview.innerHTML = highlighted;
      list.textContent = `${matches.length} match(es): ${matches.join(" | ") || "(none)"}`;
    } catch (e) {
      list.textContent = `Regex error: ${e.message}`;
    }
  }

  // Tool 6: Security Headers Reference
  const SECURITY_HEADERS = [
    ["Content-Security-Policy", "Restricts script, style, image, frame, and connect origins to mitigate XSS and data injection.", "default-src 'self'; object-src 'none';"],
    ["Strict-Transport-Security", "Forces HTTPS connections and protects against protocol downgrade attacks.", "max-age=63072000; includeSubDomains; preload"],
    ["X-Content-Type-Options", "Stops browsers from MIME-sniffing responses away from declared Content-Type.", "nosniff"],
    ["Referrer-Policy", "Controls how much referrer information is sent across origins.", "strict-origin-when-cross-origin"],
    ["Permissions-Policy", "Explicitly restricts Camera, Mic, Geolocation, and USB access.", "camera=(), microphone=(), geolocation=()"],
    ["Cross-Origin-Opener-Policy", "Isolates browsing context group to block cross-window attacks.", "same-origin"],
    ["Cross-Origin-Embedder-Policy", "Requires cross-origin resources to opt into CORP/CORS loading.", "require-corp"],
    ["X-Frame-Options", "Prevents clickjacking via unauthorized iframe embedding.", "DENY"]
  ];

  function renderHeadersTable() {
    const body = document.getElementById("headersBody");
    if (!body) return;
    body.innerHTML = SECURITY_HEADERS.map(([h, desc, ex]) =>
      `<tr><td><code>${escapeHtml(h)}</code></td><td>${escapeHtml(desc)}</td><td><code>${escapeHtml(ex)}</code></td></tr>`
    ).join("");
  }

  // Tool 7: Local Privacy / Fingerprint Self-Check
  function runPrivacyProbe() {
    const out = document.getElementById("privOutput");
    const items = [
      ["User-Agent", navigator.userAgent],
      ["Platform", navigator.platform || "N/A"],
      ["Languages", (navigator.languages || [navigator.language]).join(", ")],
      ["Timezone", Intl.DateTimeFormat().resolvedOptions().timeZone || "N/A"],
      ["Screen", `${screen.width}×${screen.height} @ ${window.devicePixelRatio || 1}x`],
      ["Hardware Concurrency", String(navigator.hardwareConcurrency || "Hidden")],
      ["Device Memory (GB)", String(navigator.deviceMemory || "Hidden (GeckoView safe default)")],
      ["Do Not Track", String(navigator.doNotTrack || "unspecified")],
      ["Cookies Enabled", String(navigator.cookieEnabled)],
      ["LocalStorage Available", (() => { try { return "yes"; } catch (_) { return "no"; } })()],
      ["IndexedDB Available", String(Boolean(window.indexedDB))],
      ["ServiceWorker Support", String("serviceWorker" in navigator)]
    ];
    out.innerHTML = items.map(([k, v]) => `<tr><th>${escapeHtml(k)}</th><td><code>${escapeHtml(v)}</code></td></tr>`).join("");
  }

  // Wire up UI on load
  document.addEventListener("DOMContentLoaded", async () => {
    // Language switcher
    document.querySelectorAll("[data-lang-btn]").forEach((btn) => {
      btn.addEventListener("click", () => applyLanguage(btn.getAttribute("data-lang-btn")));
    });

    // Theme & Grayscale
    document.getElementById("themeToggle").addEventListener("click", () => {
      currentTheme = currentTheme === "dark" ? "light" : "dark";
      localStorage.setItem("shri_agni_theme", currentTheme);
      applyTheme();
    });
    document.getElementById("grayToggle").addEventListener("click", () => {
      isGrayscale = !isGrayscale;
      localStorage.setItem("shri_agni_gray", String(isGrayscale));
      applyTheme();
    });

    // Tabs
    document.querySelectorAll("[data-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const target = btn.getAttribute("data-tab");
        document.querySelectorAll("[data-tab]").forEach((b) => b.classList.toggle("active", b === btn));
        document.querySelectorAll("[data-panel]").forEach((p) => p.classList.toggle("active", p.getAttribute("data-panel") === target));
      });
    });

    // Export / Import IndexedDB JSON Backup
    document.getElementById("exportBackupBtn").addEventListener("click", async () => {
      const records = await idbGetAll();
      const payload = {
        app: "Shriradhakrishna Anveshaka Agni Companion PWA",
        exportedAt: new Date().toISOString(),
        preferences: { lang: currentLang, theme: currentTheme, grayscale: isGrayscale },
        records
      };
      const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "shriradhakrishna-anveshaka-agni-toolkit-backup.json";
      a.click();
      URL.revokeObjectURL(url);
      showToast(t("toastExported"));
    });

    document.getElementById("importBackupInput").addEventListener("change", async (ev) => {
      const file = ev.target.files && ev.target.files[0];
      if (!file) return;
      try {
        const data = JSON.parse(await file.text());
        if (data.preferences) {
          if (data.preferences.lang) currentLang = data.preferences.lang;
          if (data.preferences.theme) currentTheme = data.preferences.theme;
          if (typeof data.preferences.grayscale === "boolean") isGrayscale = data.preferences.grayscale;
          applyLanguage(currentLang);
        }
        if (Array.isArray(data.records)) {
          for (const rec of data.records) {
            if (rec && rec.key) await idbSet(rec.key, rec.value);
          }
        }
        showToast(t("toastImported"));
      } catch (_) {
        showToast(t("toastInvalidJson"));
      }
      ev.target.value = "";
    });

    // Playground bindings
    document.getElementById("pgRunBtn").addEventListener("click", runPlayground);
    document.getElementById("pgClearBtn").addEventListener("click", () => { document.getElementById("pgConsole").textContent = ""; });
    document.getElementById("pgSaveBtn").addEventListener("click", async () => {
      await idbSet("playground", {
        html: document.getElementById("pgHtml").value,
        css: document.getElementById("pgCss").value,
        js: document.getElementById("pgJs").value
      });
      showToast(t("toastSaved"));
    });

    // Manifest validator bindings
    document.getElementById("mvValidateBtn").addEventListener("click", validateManifest);
    document.getElementById("mvSaveBtn").addEventListener("click", async () => {
      await idbSet("manifest", document.getElementById("mvInput").value);
      showToast(t("toastSaved"));
    });
    document.getElementById("mvMv2Btn").addEventListener("click", () => {
      document.getElementById("mvInput").value = JSON.stringify({
        manifest_version: 2,
        name: "Shriradhakrishna Sample Extension",
        version: "1.0.0",
        browser_specific_settings: {
          gecko: { id: "sample@shriradhakrishnasharnam.in", strict_min_version: "115.0" },
          gecko_android: { strict_min_version: "120.0" }
        },
        permissions: ["tabs", "storage", "webRequest", "<all_urls>"],
        background: { scripts: ["background.js"], persistent: false }
      }, null, 2);
      validateManifest();
    });
    document.getElementById("mvMv3Btn").addEventListener("click", () => {
      document.getElementById("mvInput").value = JSON.stringify({
        manifest_version: 3,
        name: "Shriradhakrishna Sample MV3 Extension",
        version: "1.0.0",
        browser_specific_settings: {
          gecko: { id: "sample-mv3@shriradhakrishnasharnam.in", strict_min_version: "128.0" },
          gecko_android: { strict_min_version: "128.0" }
        },
        permissions: ["storage", "activeTab"],
        host_permissions: ["https://example.org/*"],
        background: { scripts: ["background.js"] }
      }, null, 2);
      validateManifest();
    });

    // URL tool bindings
    document.getElementById("urlParseBtn").addEventListener("click", parseUrlTool);
    document.getElementById("urlEncodeBtn").addEventListener("click", () => {
      document.getElementById("urlOutput").textContent = encodeURIComponent(document.getElementById("urlInput").value);
    });
    document.getElementById("urlDecodeBtn").addEventListener("click", () => {
      try {
        document.getElementById("urlOutput").textContent = decodeURIComponent(document.getElementById("urlInput").value);
      } catch (e) {
        document.getElementById("urlOutput").textContent = e.message;
      }
    });

    // JWT / Base64 bindings
    document.getElementById("jwtDecodeBtn").addEventListener("click", decodeJwt);
    document.getElementById("b64EncBtn").addEventListener("click", () => {
      try {
        document.getElementById("jwtOutput").textContent = btoa(unescape(encodeURIComponent(document.getElementById("jwtInput").value)));
      } catch (e) {
        document.getElementById("jwtOutput").textContent = e.message;
      }
    });
    document.getElementById("b64DecBtn").addEventListener("click", () => {
      try {
        document.getElementById("jwtOutput").textContent = b64UrlDecode(document.getElementById("jwtInput").value.trim());
      } catch (e) {
        document.getElementById("jwtOutput").textContent = e.message;
      }
    });

    // Regex bindings
    ["rxPattern", "rxFlags", "rxText"].forEach((id) => document.getElementById(id).addEventListener("input", runRegex));

    // Privacy probe & release refresh
    document.getElementById("privRunBtn").addEventListener("click", runPrivacyProbe);
    document.getElementById("refreshReleaseBtn").addEventListener("click", loadLatestRelease);

    // Restore saved snippets from IndexedDB
    try {
      const records = await idbGetAll();
      const pg = records.find((r) => r.key === "playground");
      if (pg && pg.value) {
        document.getElementById("pgHtml").value = pg.value.html || "";
        document.getElementById("pgCss").value = pg.value.css || "";
        document.getElementById("pgJs").value = pg.value.js || "";
      }
      const mv = records.find((r) => r.key === "manifest");
      if (mv && mv.value) document.getElementById("mvInput").value = mv.value;
    } catch (_) {}

    applyLanguage(currentLang);
    renderHeadersTable();
    validateManifest();
    runPlayground();
    runRegex();
    runPrivacyProbe();
    loadLatestRelease();

    // Register offline Service Worker
    if ("serviceWorker" in navigator) {
      navigator.serviceWorker.register("./sw.js").catch(() => {});
    }
  });
})();
