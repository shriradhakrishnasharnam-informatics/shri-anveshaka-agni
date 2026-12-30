/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

(() => {
  "use strict";

  if (window.__AGNI_CONTENT_V2__) return;
  window.__AGNI_CONTENT_V2__ = true;

  const MAX_CONSOLE_BUFFER = 250;
  const consoleBuffer = [];
  const timers = new Map();
  const counters = new Map();

  let nextNodeId = 1;
  const nodeToId = new WeakMap();
  const idToNode = new Map();
  let selectedEl = null;

  let overlayEl = null;
  let overlayLabelEl = null;
  let inspectActive = false;

  const GRAYSCALE_STYLE_ID = "__agni_grayscale_style__";
  const ZOOM_STYLE_ID = "__agni_zoom_style__";

  function safeSendBg(msg) {
    try {
      browser.runtime.sendMessage(msg);
    } catch (_) {}
  }

  // ---------- Full Desktop Chrome DevTools (chobitsu) MAIN-World Bridge ----------
  let cdpPageReady = false;
  const cdpPendingToPage = [];

  function forwardCdpToPage(rawPayload) {
    if (!rawPayload) return;
    if (!cdpPageReady) {
      if (cdpPendingToPage.length < 200) cdpPendingToPage.push(rawPayload);
      return;
    }
    window.postMessage({ __agniCdpIn: true, payload: rawPayload }, "*");
  }

  function injectExtensionScript(file, onload) {
    const parent = document.head || document.documentElement;
    if (!parent) {
      document.addEventListener(
        "DOMContentLoaded",
        () => injectExtensionScript(file, onload),
        { once: true }
      );
      return;
    }
    const s = document.createElement("script");
    s.src = browser.runtime.getURL(file);
    s.async = false;
    s.onload = () => {
      s.remove();
      if (typeof onload === "function") onload();
    };
    s.onerror = () => s.remove();
    parent.appendChild(s);
  }

  function installChobitsuCdpBridge() {
    if (window !== window.top) return;
    if (location.protocol !== "http:" && location.protocol !== "https:") return;

    window.addEventListener("message", (event) => {
      if (event.source !== window || !event.data || typeof event.data !== "object") return;
      if (event.data.__agniCdpReady) {
        cdpPageReady = true;
        safeSendBg({ type: "cdp_ready", payload: { url: location.href } });
        while (cdpPendingToPage.length > 0) {
          window.postMessage({ __agniCdpIn: true, payload: cdpPendingToPage.shift() }, "*");
        }
      } else if (event.data.__agniCdpOut) {
        safeSendBg({ type: "cdp_out", payload: event.data.payload });
      }
    });

    // Inject chobitsu.js first, then page-bridge.js once chobitsu is loaded
    injectExtensionScript("chobitsu.js", () => {
      injectExtensionScript("page-bridge.js");
    });
  }

  installChobitsuCdpBridge();

  function formatValue(val, depth = 0) {
    if (val === null) return "null";
    if (val === undefined) return "undefined";
    const t = typeof val;
    if (t === "string") return depth > 0 ? JSON.stringify(val) : val;
    if (t === "number" || t === "boolean" || t === "bigint") return String(val);
    if (t === "symbol") return val.toString();
    if (t === "function") return `[Function: ${val.name || "anonymous"}]`;
    if (val instanceof Error) return val.stack || `${val.name}: ${val.message}`;
    if (val instanceof Node) {
      if (val.nodeType === Node.ELEMENT_NODE) {
        const tag = val.tagName.toLowerCase();
        const id = val.id ? `#${val.id}` : "";
        const cls =
          typeof val.className === "string" && val.className.trim()
            ? "." + val.className.trim().split(/\s+/).slice(0, 3).join(".")
            : "";
        return `<${tag}${id}${cls}>`;
      }
      return val.nodeName || "[Node]";
    }
    if (depth >= 2) return Array.isArray(val) ? `Array(${val.length})` : "[Object]";
    try {
      if (Array.isArray(val)) {
        const items = val.slice(0, 20).map((x) => formatValue(x, depth + 1));
        return `[${items.join(", ")}${val.length > 20 ? `, …+${val.length - 20}` : ""}]`;
      }
      const keys = Object.keys(val).slice(0, 20);
      const pairs = keys.map((k) => {
        try {
          return `${k}: ${formatValue(val[k], depth + 1)}`;
        } catch (_) {
          return `${k}: [Unreadable]`;
        }
      });
      return `{${pairs.join(", ")}${Object.keys(val).length > 20 ? ", …" : ""}}`;
    } catch (_) {
      return Object.prototype.toString.call(val);
    }
  }

  function pushConsole(level, text) {
    const entry = { level, text, timestamp: Date.now(), url: location.href };
    consoleBuffer.push(entry);
    if (consoleBuffer.length > MAX_CONSOLE_BUFFER) consoleBuffer.shift();
    safeSendBg({ type: "console_event", payload: entry });
  }

  // Hook console.* methods at document_start so early page logs are never missed
  ["log", "info", "warn", "error", "debug", "dir", "table"].forEach((level) => {
    const orig = console[level];
    if (typeof orig !== "function") return;
    console[level] = function (...args) {
      try {
        const mapped = level === "warn" ? "warn" : level === "error" ? "error" : level === "info" ? "info" : level === "debug" ? "debug" : "log";
        const text = args.map((a) => formatValue(a, 0)).join(" ");
        pushConsole(mapped, level === "table" ? `[table] ${text}` : text);
      } catch (_) {}
      return orig.apply(this, args);
    };
  });

  const origAssert = console.assert;
  if (typeof origAssert === "function") {
    console.assert = function (cond, ...args) {
      if (!cond) pushConsole("error", "Assertion failed: " + args.map((a) => formatValue(a)).join(" "));
      return origAssert.apply(this, [cond, ...args]);
    };
  }
  const origCount = console.count;
  if (typeof origCount === "function") {
    console.count = function (label = "default") {
      const n = (counters.get(label) || 0) + 1;
      counters.set(label, n);
      pushConsole("log", `${label}: ${n}`);
      return origCount.apply(this, [label]);
    };
  }
  const origTime = console.time;
  if (typeof origTime === "function") {
    console.time = function (label = "default") {
      timers.set(label, performance.now());
      return origTime.apply(this, [label]);
    };
  }
  const origTimeEnd = console.timeEnd;
  if (typeof origTimeEnd === "function") {
    console.timeEnd = function (label = "default") {
      const start = timers.get(label);
      if (start != null) {
        timers.delete(label);
        pushConsole("log", `${label}: ${(performance.now() - start).toFixed(2)} ms`);
      }
      return origTimeEnd.apply(this, [label]);
    };
  }
  const origClear = console.clear;
  if (typeof origClear === "function") {
    console.clear = function () {
      consoleBuffer.length = 0;
      safeSendBg({ type: "console_event", payload: { level: "clear", text: "", timestamp: Date.now() } });
      return origClear.apply(this);
    };
  }

  window.addEventListener("error", (ev) => {
    const loc = ev.filename ? ` (${ev.filename}:${ev.lineno || 0}:${ev.colno || 0})` : "";
    pushConsole("error", `${ev.message || "Uncaught Error"}${loc}`);
  });
  window.addEventListener("unhandledrejection", (ev) => {
    pushConsole("error", `Uncaught (in promise) ${formatValue(ev.reason)}`);
  });

  // ---------- Live JS REPL ----------
  function evaluateExpression(rawExpr) {
    const expr = String(rawExpr || "").trim();
    if (!expr) return { ok: true, value: "undefined", isError: false };
    if (expr === "help" || expr === "help()") {
      return {
        ok: true,
        isError: false,
        value:
          "Shriradhakrishna DevTools Console helpers:\n" +
          "  $0          — Selected element from Elements tab\n" +
          "  $(sel)      — document.querySelector(sel)\n" +
          "  $$(sel)     — Array of document.querySelectorAll(sel)\n" +
          "  keys(obj)   — Object.keys(obj)\n" +
          "  values(obj) — Object.values(obj)\n" +
          "  copy(val)   — Copy value to clipboard\n" +
          "  inspect(el) — Select & highlight element\n" +
          "  clear()     — Clear console output"
      };
    }
    if (expr === "clear()") {
      consoleBuffer.length = 0;
      return { ok: true, value: "", clearConsole: true, isError: false };
    }

    const pageWin = window.wrappedJSObject || window;
    const $0 = selectedEl ? selectedEl.wrappedJSObject || selectedEl : null;
    const $ = (s) => (pageWin.document || document).querySelector(s);
    const $$ = (s) => Array.from((pageWin.document || document).querySelectorAll(s));
    const keys = (o) => Object.keys(o || {});
    const values = (o) => Object.values(o || {});
    const copy = (v) => {
      try {
        navigator.clipboard && navigator.clipboard.writeText(formatValue(v));
      } catch (_) {}
      return "Copied";
    };
    const inspect = (el) => {
      if (el && el.nodeType === 1) {
        selectedEl = el;
        highlightElement(el);
        safeSendBg({ type: "picker_selected", payload: { nodeId: getNodeId(el) } });
        return formatValue(el);
      }
      return "Not an element";
    };

    try {
      let result;
      try {
        const runner = new Function(
          "$0", "$", "$$", "keys", "values", "copy", "inspect",
          `with (this) { return (${expr}); }`
        );
        result = runner.call(pageWin, $0, $, $$, keys, values, copy, inspect);
      } catch (syntaxErr) {
        if (window.wrappedJSObject && typeof pageWin.eval === "function") {
          result = pageWin.eval(expr);
        } else {
          const stmtRunner = new Function(
            "$0", "$", "$$", "keys", "values", "copy", "inspect",
            `with (this) { ${expr} }`
          );
          result = stmtRunner.call(pageWin, $0, $, $$, keys, values, copy, inspect);
        }
      }
      return { ok: true, isError: false, value: formatValue(result) };
    } catch (err) {
      return {
        ok: true,
        isError: true,
        value: err && err.stack ? `${err.name}: ${err.message}\n${err.stack}` : String(err)
      };
    }
  }

  // ---------- DOM Inspector & Box-Model Picker ----------
  function getNodeId(node) {
    if (!node) return 0;
    if (nodeToId.has(node)) return nodeToId.get(node);
    const id = nextNodeId++;
    nodeToId.set(node, id);
    idToNode.set(id, node);
    return id;
  }

  function serializeDomNode(node, depth = 2) {
    if (!node) return null;
    const nodeId = getNodeId(node);
    if (node.nodeType === Node.TEXT_NODE) {
      const txt = (node.nodeValue || "").trim();
      if (!txt) return null;
      return { nodeId, nodeType: 3, tag: "#text", text: txt.slice(0, 120), childCount: 0, children: [] };
    }
    if (node.nodeType === Node.COMMENT_NODE) {
      return { nodeId, nodeType: 8, tag: "<!--comment-->", text: (node.nodeValue || "").slice(0, 80), childCount: 0, children: [] };
    }
    if (node.nodeType !== Node.ELEMENT_NODE && node.nodeType !== Node.DOCUMENT_NODE) return null;

    const attrs = [];
    if (node.attributes) {
      for (let i = 0; i < Math.min(node.attributes.length, 30); i++) {
        const a = node.attributes[i];
        attrs.push({ name: a.name, value: a.value });
      }
    }
    const rawChildren = Array.from(node.childNodes || []).filter(
      (c) => c.nodeType !== Node.TEXT_NODE || (c.nodeValue || "").trim().length > 0
    );
    const children = [];
    if (depth > 0 && node.nodeName !== "SCRIPT") {
      for (const c of rawChildren.slice(0, 120)) {
        const s = serializeDomNode(c, depth - 1);
        if (s) children.push(s);
      }
    }
    return {
      nodeId,
      nodeType: node.nodeType,
      tag: node.nodeType === Node.DOCUMENT_NODE ? "#document" : node.tagName.toLowerCase(),
      idAttr: node.id || "",
      classAttr: typeof node.className === "string" ? node.className.trim() : "",
      attrs,
      childCount: rawChildren.length,
      children
    };
  }

  function ensureOverlay() {
    if (overlayEl && overlayEl.isConnected) return;
    const root = document.documentElement || document.body;
    if (!root) return;
    overlayEl = document.createElement("div");
    overlayEl.id = "__agni_picker_overlay__";
    overlayEl.style.cssText =
      "position:fixed;pointer-events:none;z-index:2147483647;border:2px solid #F2C45A;" +
      "background:rgba(217,83,30,0.22);box-sizing:border-box;display:none;";
    overlayLabelEl = document.createElement("div");
    overlayLabelEl.style.cssText =
      "position:absolute;top:-24px;left:0;background:#240A18;color:#FFF6D5;" +
      "font:600 11px/1.3 monospace;padding:2px 6px;border-radius:4px;white-space:nowrap;";
    overlayEl.appendChild(overlayLabelEl);
    root.appendChild(overlayEl);
  }

  function highlightElement(el) {
    if (!el || el.nodeType !== Node.ELEMENT_NODE) return;
    ensureOverlay();
    if (!overlayEl) return;
    const r = el.getBoundingClientRect();
    overlayEl.style.display = "block";
    overlayEl.style.left = `${r.left}px`;
    overlayEl.style.top = `${r.top}px`;
    overlayEl.style.width = `${r.width}px`;
    overlayEl.style.height = `${r.height}px`;
    const tag = el.tagName.toLowerCase();
    const idPart = el.id ? `#${el.id}` : "";
    const clsPart =
      typeof el.className === "string" && el.className.trim()
        ? "." + el.className.trim().split(/\s+/).slice(0, 2).join(".")
        : "";
    overlayLabelEl.textContent = `${tag}${idPart}${clsPart} • ${Math.round(r.width)}×${Math.round(r.height)}`;
    overlayLabelEl.style.top = r.top > 26 ? "-24px" : `${r.height + 2}px`;
  }

  function hideOverlay() {
    if (overlayEl) overlayEl.style.display = "none";
  }

  function onPickerTouch(ev) {
    if (!inspectActive) return;
    ev.preventDefault();
    ev.stopPropagation();
    const el = ev.target;
    if (el && el !== overlayEl && el.nodeType === Node.ELEMENT_NODE) {
      selectedEl = el;
      highlightElement(el);
      const id = getNodeId(el);
      stopPicker();
      safeSendBg({ type: "picker_selected", payload: { nodeId: id, tag: el.tagName.toLowerCase() } });
    }
  }

  function startPicker() {
    inspectActive = true;
    document.addEventListener("click", onPickerTouch, true);
    ensureOverlay();
  }

  function stopPicker() {
    inspectActive = false;
    document.removeEventListener("click", onPickerTouch, true);
  }

  function getStylesForNode(nodeId) {
    const el = idToNode.get(Number(nodeId)) || selectedEl || document.documentElement;
    if (!el || el.nodeType !== Node.ELEMENT_NODE) return { ok: false, error: "Element not found" };
    selectedEl = el;
    const inlineCss = el.style ? el.style.cssText : "";
    const matched = [];
    let skippedCrossOrigin = 0;
    try {
      for (const sheet of Array.from(document.styleSheets || [])) {
        let rules;
        try {
          rules = sheet.cssRules;
        } catch (_) {
          skippedCrossOrigin++;
          continue;
        }
        for (const rule of Array.from(rules || [])) {
          if (rule.selectorText) {
            try {
              if (el.matches(rule.selectorText)) {
                matched.push({ selector: rule.selectorText, cssText: rule.style ? rule.style.cssText : "" });
              }
            } catch (_) {}
          }
          if (matched.length >= 40) break;
        }
      }
    } catch (_) {}

    const cs = getComputedStyle(el);
    const computed = [];
    for (let i = 0; i < cs.length; i++) {
      const prop = cs[i];
      const val = cs.getPropertyValue(prop);
      if (val) computed.push({ name: prop, value: val });
    }
    return {
      ok: true,
      nodeId: getNodeId(el),
      tag: el.tagName.toLowerCase(),
      selector: buildCssSelector(el),
      xpath: buildXPath(el),
      outerHTML: (el.outerHTML || "").slice(0, 8000),
      textContent: (el.textContent || "").slice(0, 2000),
      inlineCss,
      matched,
      skippedCrossOrigin,
      computed: computed.slice(0, 220)
    };
  }

  function buildCssSelector(el) {
    if (el.id) return `#${el.id}`;
    const parts = [];
    let cur = el;
    while (cur && cur.nodeType === 1 && parts.length < 5) {
      let part = cur.tagName.toLowerCase();
      if (cur.id) { parts.unshift(`#${cur.id}`); break; }
      if (typeof cur.className === "string" && cur.className.trim()) {
        part += "." + cur.className.trim().split(/\s+/).slice(0, 2).join(".");
      }
      parts.unshift(part);
      cur = cur.parentElement;
    }
    return parts.join(" > ");
  }

  function buildXPath(el) {
    if (el.id) return `//*[@id="${el.id}"]`;
    const parts = [];
    let cur = el;
    while (cur && cur.nodeType === 1 && parts.length < 6) {
      let idx = 1;
      let sib = cur.previousElementSibling;
      while (sib) { if (sib.tagName === cur.tagName) idx++; sib = sib.previousElementSibling; }
      parts.unshift(`${cur.tagName.toLowerCase()}[${idx}]`);
      cur = cur.parentElement;
    }
    return "/" + parts.join("/");
  }

  // ---------- Sources ----------
  function listSources() {
    const items = [];
    items.push({ kind: "html", title: "Document (outerHTML)", url: location.href, origin: location.origin, inline: true });
    Array.from(document.querySelectorAll("script")).forEach((s, i) => {
      if (s.src) {
        let origin = location.origin;
        try { origin = new URL(s.src).origin; } catch (_) {}
        items.push({ kind: "js", title: s.src.split("/").pop() || `script-${i}.js`, url: s.src, origin, inline: false });
      } else if ((s.textContent || "").trim()) {
        items.push({ kind: "js", title: `inline-script-${i + 1}.js`, url: `inline://script/${i}`, origin: location.origin, inline: true, idx: i });
      }
    });
    Array.from(document.querySelectorAll('link[rel="stylesheet"]')).forEach((l, i) => {
      if (l.href) {
        let origin = location.origin;
        try { origin = new URL(l.href).origin; } catch (_) {}
        items.push({ kind: "css", title: l.href.split("/").pop() || `style-${i}.css`, url: l.href, origin, inline: false });
      }
    });
    Array.from(document.querySelectorAll("style")).forEach((st, i) => {
      if ((st.textContent || "").trim()) {
        items.push({ kind: "css", title: `inline-style-${i + 1}.css`, url: `inline://style/${i}`, origin: location.origin, inline: true, idx: i });
      }
    });
    return { ok: true, items: items.slice(0, 120) };
  }

  async function readSourceContent(payload) {
    const url = String(payload.url || "");
    if (url === location.href || payload.kind === "html") {
      return { ok: true, content: (document.documentElement.outerHTML || "").slice(0, 200000) };
    }
    if (url.startsWith("inline://script/")) {
      const idx = Number(url.split("/").pop());
      const scripts = Array.from(document.querySelectorAll("script")).filter((s) => !s.src && (s.textContent || "").trim());
      return { ok: true, content: (scripts[idx] ? scripts[idx].textContent : "").slice(0, 200000) };
    }
    if (url.startsWith("inline://style/")) {
      const idx = Number(url.split("/").pop());
      const styles = Array.from(document.querySelectorAll("style")).filter((s) => (s.textContent || "").trim());
      return { ok: true, content: (styles[idx] ? styles[idx].textContent : "").slice(0, 200000) };
    }
    try {
      const resp = await fetch(url);
      if (!resp.ok) return { ok: false, error: `HTTP ${resp.status}` };
      const text = await resp.text();
      return { ok: true, content: text.slice(0, 200000) };
    } catch (err) {
      return { ok: false, error: err && err.message ? err.message : "CORS or network error" };
    }
  }

  // ---------- Zoom, Grayscale, Offline Reader Mode ----------
  function applyZoom(factor, forceZoom) {
    const clamped = Math.max(0.5, Math.min(3.0, Number(factor) || 1.0));
    try {
      document.documentElement.style.zoom = String(clamped);
      let st = document.getElementById(ZOOM_STYLE_ID);
      if (clamped !== 1.0 && getComputedStyle(document.documentElement).zoom === "1") {
        if (!st) {
          st = document.createElement("style");
          st.id = ZOOM_STYLE_ID;
          (document.head || document.documentElement).appendChild(st);
        }
        st.textContent = `body { transform: scale(${clamped}); transform-origin: 0 0; width: ${100 / clamped}% !important; }`;
      } else if (st) {
        st.remove();
      }
      if (forceZoom) {
        const vp = document.querySelector('meta[name="viewport"]');
        if (vp) {
          vp.setAttribute("content", "width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes");
        }
      }
    } catch (_) {}
  }

  function applyGrayscale(enabled, eInkMode = false) {
    let style = document.getElementById(GRAYSCALE_STYLE_ID);
    if (enabled) {
      if (!style) {
        style = document.createElement("style");
        style.id = GRAYSCALE_STYLE_ID;
        (document.head || document.documentElement).appendChild(style);
      }
      style.textContent = eInkMode
        ? "html { filter: grayscale(100%) contrast(1.42) brightness(1.04) !important; background: #FFFFFF !important; }"
        : "html { filter: grayscale(100%) contrast(1.25) !important; }";
    } else if (style) {
      style.remove();
    }
  }

  function sanitizeArticleHtml(rawHtml) {
    const doc = new DOMParser().parseFromString(rawHtml || "", "text/html");
    doc.querySelectorAll("script, iframe, object, embed, style, link, noscript").forEach((el) => el.remove());
    doc.querySelectorAll("*").forEach((el) => {
      for (const attr of Array.from(el.attributes || [])) {
        const n = attr.name.toLowerCase();
        const v = (attr.value || "").trim().toLowerCase();
        if (n.startsWith("on") || ((n === "href" || n === "src") && v.startsWith("javascript:"))) {
          el.removeAttribute(attr.name);
        }
      }
    });
    return doc.body ? doc.body.innerHTML : "";
  }

  function extractReaderArticle() {
    if (typeof Readability !== "function") {
      return { ok: false, error: "Readability engine unavailable" };
    }
    try {
      const clone = document.cloneNode(true);
      const article = new Readability(clone).parse();
      if (!article || !article.content || (article.textContent || "").trim().length < 180) {
        return { ok: false, error: "This page does not look like an article." };
      }
      const words = (article.textContent || "").trim().split(/\s+/).length;
      const mins = Math.max(1, Math.round(words / 200));
      return {
        ok: true,
        title: article.title || document.title || "Article",
        byline: article.byline || "",
        siteName: article.siteName || location.hostname,
        excerpt: article.excerpt || "",
        readingTimeMinutes: mins,
        contentHtml: sanitizeArticleHtml(article.content),
        textContent: (article.textContent || "").trim()
      };
    } catch (err) {
      return { ok: false, error: err && err.message ? err.message : "Could not parse article" };
    }
  }

  // ---------- Storage ----------
  async function getStorageAll() {
    const readStore = (s) => {
      const out = [];
      try {
        for (let i = 0; i < s.length; i++) {
          const k = s.key(i);
          out.push({ key: k, value: s.getItem(k) || "" });
        }
      } catch (_) {}
      return out;
    };
    let idbNames = [];
    try {
      if (indexedDB && typeof indexedDB.databases === "function") {
        const dbs = await indexedDB.databases();
        idbNames = (dbs || []).map((d) => d.name || "(unnamed)");
      }
    } catch (_) {}
    let cacheNames = [];
    try {
      if (window.caches && typeof caches.keys === "function") {
        cacheNames = await caches.keys();
      }
    } catch (_) {}
    return {
      ok: true,
      url: location.href,
      localStorage: readStore(localStorage),
      sessionStorage: readStore(sessionStorage),
      indexedDB: idbNames,
      caches: cacheNames
    };
  }

  // ---------- Command Router ----------
  browser.runtime.onMessage.addListener((msg) => {
    if (!msg || typeof msg !== "object") return undefined;

    // Fast path for Chrome DevTools Frontend CDP commands (with strict-CSP fallback!)
    if (msg.type === "agni_cdp_in") {
      if (!cdpPageReady) {
        try {
          const parsed = typeof msg.payload === "string" ? JSON.parse(msg.payload) : msg.payload;
          if (parsed && parsed.method === "Runtime.evaluate") {
            const evalRes = evaluateExpression((parsed.params && parsed.params.expression) || "");
            if (evalRes.clearConsole) {
              safeSendBg({ type: "cdp_out", payload: JSON.stringify({ method: "Console.messagesCleared", params: {} }) });
            }
            const reply = evalRes.isError
              ? {
                  id: parsed.id,
                  result: {
                    result: { type: "object", subtype: "error", className: "Error", description: String(evalRes.value || "") },
                    exceptionDetails: { exceptionId: parsed.id || 1, text: String(evalRes.value || "Error"), lineNumber: 0, columnNumber: 0 }
                  }
                }
              : {
                  id: parsed.id,
                  result: { result: { type: "string", value: String(evalRes.value), description: String(evalRes.value) } }
                };
            safeSendBg({ type: "cdp_out", payload: JSON.stringify(reply) });
            return Promise.resolve({ ok: true, fallback: true });
          }
        } catch (_) {}
      }
      forwardCdpToPage(msg.payload);
      return Promise.resolve({ ok: true });
    }

    if (msg.type !== "agni_content_cmd") return undefined;
    const { cmd, payload = {} } = msg;
    switch (cmd) {
      case "eval":
        return Promise.resolve(evaluateExpression(payload.expression));
      case "console_history":
        return Promise.resolve({ ok: true, entries: consoleBuffer.slice() });
      case "dom_tree":
        return Promise.resolve({ ok: true, root: serializeDomNode(document.documentElement || document, 2) });
      case "dom_children": {
        const n = idToNode.get(Number(payload.nodeId));
        if (!n) return Promise.resolve({ ok: false, children: [] });
        const kids = Array.from(n.childNodes || [])
          .map((c) => serializeDomNode(c, 1))
          .filter(Boolean);
        return Promise.resolve({ ok: true, children: kids });
      }
      case "dom_inspect_start":
        startPicker();
        return Promise.resolve({ ok: true });
      case "dom_inspect_stop":
        stopPicker();
        hideOverlay();
        return Promise.resolve({ ok: true });
      case "dom_styles":
        return Promise.resolve(getStylesForNode(payload.nodeId));
      case "dom_edit_style": {
        const el = idToNode.get(Number(payload.nodeId)) || selectedEl;
        if (el && el.style) el.style.cssText = String(payload.cssText || "");
        return Promise.resolve({ ok: Boolean(el) });
      }
      case "dom_edit_attr": {
        const el = idToNode.get(Number(payload.nodeId)) || selectedEl;
        if (el && el.setAttribute && payload.name) el.setAttribute(payload.name, String(payload.value || ""));
        return Promise.resolve({ ok: Boolean(el) });
      }
      case "dom_edit_text": {
        const el = idToNode.get(Number(payload.nodeId)) || selectedEl;
        if (el) el.textContent = String(payload.text || "");
        return Promise.resolve({ ok: Boolean(el) });
      }
      case "dom_delete_node": {
        const el = idToNode.get(Number(payload.nodeId)) || selectedEl;
        if (el && el.parentNode) {
          el.parentNode.removeChild(el);
          if (selectedEl === el) selectedEl = null;
          hideOverlay();
        }
        return Promise.resolve({ ok: Boolean(el) });
      }
      case "sources_list":
        return Promise.resolve(listSources());
      case "sources_read":
        return readSourceContent(payload);
      case "storage_get":
        return getStorageAll();
      case "storage_set": {
        try {
          const s = payload.scope === "session" ? sessionStorage : localStorage;
          s.setItem(String(payload.key || ""), String(payload.value || ""));
          return Promise.resolve({ ok: true });
        } catch (err) {
          return Promise.resolve({ ok: false, error: err.message });
        }
      }
      case "storage_delete": {
        try {
          const s = payload.scope === "session" ? sessionStorage : localStorage;
          s.removeItem(String(payload.key || ""));
          return Promise.resolve({ ok: true });
        } catch (err) {
          return Promise.resolve({ ok: false, error: err.message });
        }
      }
      case "storage_clear": {
        try {
          const s = payload.scope === "session" ? sessionStorage : localStorage;
          s.clear();
          return Promise.resolve({ ok: true });
        } catch (err) {
          return Promise.resolve({ ok: false, error: err.message });
        }
      }
      case "set_zoom":
        applyZoom(payload.factor, payload.forceZoom);
        return Promise.resolve({ ok: true });
      case "set_grayscale":
        applyGrayscale(Boolean(payload.enabled), Boolean(payload.eInkMode));
        return Promise.resolve({ ok: true });
      case "extract_reader":
        return Promise.resolve(extractReaderArticle());
      case "extract_blob":
        if (!payload.blobUrl) return Promise.resolve({ ok: false, error: "Empty blob URL" });
        return fetch(String(payload.blobUrl))
          .then((r) => {
            if (!r.ok) throw new Error(`HTTP ${r.status}`);
            return r.blob();
          })
          .then((blob) => new Promise((resolve, reject) => {
            if (blob.size > 20 * 1024 * 1024) { reject(new Error("Blob exceeds 20 MB limit")); return; }
            const reader = new FileReader();
            reader.onloadend = () => resolve({ ok: true, dataUrl: String(reader.result || ""), mimeType: blob.type || "" });
            reader.onerror = () => reject(new Error("Blob read failed"));
            reader.readAsDataURL(blob);
          }))
          .catch((err) => ({ ok: false, error: err && err.message ? err.message : "Blob blocked" }));
      case "self_test": {
        const res = evaluateExpression("2+2");
        const domCount = document.querySelectorAll("*").length;
        return Promise.resolve({
          ok: true,
          evalOk: res.ok && !res.isError && res.value === "4",
          evalVal: res.value,
          domCount,
          cdpReady: cdpPageReady
        });
      }
      default:
        return Promise.resolve({ ok: false, error: `Unknown command: ${cmd}` });
    }
  });
})();
