/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

(() => {
  "use strict";

  if (window.__AGNI_AMO_DESKTOP__) return;
  window.__AGNI_AMO_DESKTOP__ = true;

  // 1. Spoof Navigator properties in page JS context so AMO serves Desktop Linux Firefox UI
  try {
    const pageWin = window.wrappedJSObject || window;
    const match = (navigator.userAgent || "").match(/Firefox\/(\d+)/);
    const major = match ? match[1] : "162";
    const desktopUa = `Mozilla/5.0 (X11; Linux x86_64; rv:${major}.0) Gecko/20100101 Firefox/${major}.0`;

    const defineGetter = (target, prop, value) => {
      try {
        Object.defineProperty(target, prop, {
          get: () => value,
          configurable: true
        });
      } catch (_) {}
    };

    if (pageWin && pageWin.Navigator && pageWin.Navigator.prototype) {
      defineGetter(pageWin.Navigator.prototype, "userAgent", desktopUa);
      defineGetter(pageWin.Navigator.prototype, "platform", "Linux x86_64");
      defineGetter(pageWin.Navigator.prototype, "appVersion", `5.0 (X11)`);
    }
    defineGetter(navigator, "userAgent", desktopUa);
    defineGetter(navigator, "platform", "Linux x86_64");
  } catch (_) {}

  // 2. Detect AMO addon pages and inject one-tap "Install Theme in Agni" button
  let lastSlug = "";
  let currentLang = "en";

  const LABELS = {
    en: {
      install: "Install Theme in Shriradhakrishna Anveshaka Agni",
      installing: "Installing theme…",
      hint: "Static browser theme (.xpi) detected"
    },
    hi: {
      install: "श्रीराधाकृष्ण अन्वेषक अग्नि में थीम इंस्टॉल करें",
      installing: "थीम इंस्टॉल हो रही है…",
      hint: "स्टैटिक ब्राउज़र थीम (.xpi) मिली"
    },
    sa: {
      install: "श्रीराधाकृष्ण-अन्वेषक-अग्नौ वर्णयोजनां संस्थापयतु",
      installing: "वर्णयोजना संस्थाप्यते…",
      hint: "स्थिरा ब्राउज़र-वर्णयोजना (.xpi) दृष्टा"
    }
  };

  function detectLang() {
    const htmlLang = (document.documentElement.lang || "").toLowerCase();
    if (htmlLang.startsWith("hi")) return "hi";
    if (htmlLang.startsWith("sa")) return "sa";
    return currentLang || "en";
  }

  function extractSlug() {
    const m = location.pathname.match(/\/addon\/([^/?#]+)/);
    return m ? m[1] : "";
  }

  async function maybeInjectThemeButton() {
    const slug = extractSlug();
    if (!slug || slug === lastSlug) return;
    lastSlug = slug;

    const old = document.getElementById("__agni_install_theme_bar__");
    if (old) old.remove();

    try {
      const resp = await fetch(`https://addons.mozilla.org/api/v5/addons/addon/${encodeURIComponent(slug)}/`);
      if (!resp.ok) return;
      const data = await resp.json();
      if (!data || data.type !== "statictheme") return;

      const xpiUrl = data.current_version && data.current_version.file && data.current_version.file.url;
      if (!xpiUrl) return;

      const themeName = (data.name && (data.name["en-US"] || Object.values(data.name)[0])) || slug;
      const labels = LABELS[detectLang()] || LABELS.en;

      const bar = document.createElement("div");
      bar.id = "__agni_install_theme_bar__";
      bar.style.cssText = [
        "position:relative",
        "z-index:2147483000",
        "margin:12px auto",
        "max-width:960px",
        "padding:12px 16px",
        "border-radius:14px",
        "background:linear-gradient(135deg,#241712,#3D1E13)",
        "border:1px solid #FFD54F88",
        "color:#FFF8E1",
        "display:flex",
        "flex-wrap:wrap",
        "gap:12px",
        "align-items:center",
        "justify-content:space-between",
        "font-family:system-ui,-apple-system,sans-serif",
        "box-shadow:0 6px 20px rgba(0,0,0,0.35)"
      ].join(";");

      const info = document.createElement("div");
      const titleEl = document.createElement("div");
      titleEl.textContent = `${themeName}`;
      titleEl.style.cssText = "font-weight:700;font-size:15px;color:#FFD54F;";
      const subEl = document.createElement("div");
      subEl.textContent = labels.hint;
      subEl.style.cssText = "font-size:12px;opacity:0.88;";
      info.appendChild(titleEl);
      info.appendChild(subEl);

      const btn = document.createElement("button");
      btn.type = "button";
      btn.textContent = labels.install;
      btn.style.cssText = [
        "background:linear-gradient(135deg,#FF8F00,#D84315)",
        "color:#FFFFFF",
        "border:none",
        "border-radius:10px",
        "padding:10px 18px",
        "font-weight:700",
        "font-size:14px",
        "cursor:pointer"
      ].join(";");

      btn.addEventListener("click", () => {
        btn.disabled = true;
        btn.textContent = labels.installing;
        try {
          browser.runtime.sendMessage({
            type: "install_amo_theme",
            xpiUrl,
            themeName
          });
        } catch (_) {}
        setTimeout(() => {
          btn.disabled = false;
          btn.textContent = labels.install;
        }, 4000);
      });

      bar.appendChild(info);
      bar.appendChild(btn);

      const mountTarget =
        document.querySelector(".Addon-header-wrapper") ||
        document.querySelector(".AddonTitle") ||
        document.querySelector("header") ||
        document.body;
      if (mountTarget && mountTarget.parentNode && mountTarget !== document.body) {
        mountTarget.parentNode.insertBefore(bar, mountTarget.nextSibling);
      } else if (document.body) {
        document.body.prepend(bar);
      }
    } catch (_) {}
  }

  // Listen for language hint from native host
  browser.runtime.onMessage.addListener((msg) => {
    if (msg && msg.type === "set_lang" && msg.lang) {
      currentLang = msg.lang;
    }
  });

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", () => {
      maybeInjectThemeButton();
    });
  } else {
    maybeInjectThemeButton();
  }

  // Handle SPA route transitions on AMO
  let lastHref = location.href;
  setInterval(() => {
    if (location.href !== lastHref) {
      lastHref = location.href;
      lastSlug = "";
      maybeInjectThemeButton();
    }
  }, 1200);
})();
