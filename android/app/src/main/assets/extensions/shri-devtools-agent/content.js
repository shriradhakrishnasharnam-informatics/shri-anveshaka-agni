/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

(() => {
  "use strict";

  if (window.__SHRI_DEVTOOLS_AGENT_INSTALLED__) return;
  window.__SHRI_DEVTOOLS_AGENT_INSTALLED__ = true;

  let nextNodeId = 1;
  let nextObjectId = 1;
  const nodeToId = new WeakMap();
  const idToNode = new Map();
  const remoteObjects = new Map();
  let overlayEl = null;
  let overlayLabelEl = null;
  let inspectMode = "none";
  let runtimeEnabled = false;
  let domEnabled = false;

  function emitEvent(method, params) {
    try {
      browser.runtime.sendMessage({
        type: "cdp_content_event",
        tabUrl: location.href,
        method,
        params: params || {}
      });
    } catch (_) {}
  }

  function getOrAssignNodeId(node) {
    if (!node) return 0;
    if (nodeToId.has(node)) return nodeToId.get(node);
    const id = nextNodeId++;
    nodeToId.set(node, id);
    idToNode.set(id, node);
    return id;
  }

  function attributesToArray(el) {
    const arr = [];
    if (!el || !el.attributes) return arr;
    for (let i = 0; i < el.attributes.length; i++) {
      const a = el.attributes[i];
      arr.push(a.name, a.value);
    }
    return arr;
  }

  function serializeNode(node, depth = 2) {
    if (!node) return null;
    const nodeId = getOrAssignNodeId(node);
    const out = {
      nodeId,
      backendNodeId: nodeId,
      nodeType: node.nodeType,
      nodeName: node.nodeName || "",
      localName: node.localName || "",
      nodeValue: node.nodeValue || ""
    };
    if (node.nodeType === Node.ELEMENT_NODE) {
      out.attributes = attributesToArray(node);
      out.childNodeCount = node.childNodes ? node.childNodes.length : 0;
    } else if (node.nodeType === Node.DOCUMENT_NODE) {
      out.documentURL = location.href;
      out.baseURL = document.baseURI;
      out.xmlVersion = document.xmlVersion || "1.0";
      out.childNodeCount = node.childNodes ? node.childNodes.length : 0;
    }
    if (depth > 0 && node.childNodes && node.childNodes.length > 0 && node.nodeName !== "SCRIPT") {
      const children = [];
      const limit = Math.min(node.childNodes.length, 200);
      for (let i = 0; i < limit; i++) {
        const c = node.childNodes[i];
        if (c.nodeType === Node.TEXT_NODE && !c.nodeValue.trim()) continue;
        children.push(serializeNode(c, depth - 1));
      }
      out.children = children;
      out.childNodeCount = children.length;
    }
    return out;
  }

  function toRemoteObject(value) {
    const type = typeof value;
    if (value === null) return { type: "object", subtype: "null", value: null, description: "null" };
    if (type === "undefined") return { type: "undefined" };
    if (type === "string" || type === "number" || type === "boolean") {
      return { type, value, description: String(value) };
    }
    if (type === "bigint") {
      return { type: "bigint", unserializableValue: String(value) + "n", description: String(value) + "n" };
    }
    const objectId = "shri-obj-" + nextObjectId++;
    remoteObjects.set(objectId, value);
    let description = "";
    try {
      description = Array.isArray(value)
        ? `Array(${value.length})`
        : value instanceof Error
          ? value.stack || value.message || String(value)
          : value.constructor && value.constructor.name
            ? value.constructor.name
            : "Object";
    } catch (_) {
      description = "Object";
    }
    return {
      type,
      subtype: Array.isArray(value) ? "array" : value instanceof Error ? "error" : value instanceof Node ? "node" : undefined,
      className: value.constructor ? value.constructor.name : "Object",
      description,
      objectId
    };
  }

  // Console & Runtime exception interception (CSP-proof content-script scope)
  ["log", "info", "warn", "error", "debug"].forEach((level) => {
    const original = console[level];
    if (typeof original !== "function") return;
    console[level] = function (...args) {
      try {
        emitEvent("Runtime.consoleAPICalled", {
          type: level === "warn" ? "warning" : level,
          args: args.map((a) => toRemoteObject(a)),
          executionContextId: 1,
          timestamp: Date.now()
        });
      } catch (_) {}
      return original.apply(this, args);
    };
  });

  window.addEventListener("error", (ev) => {
    emitEvent("Runtime.exceptionThrown", {
      timestamp: Date.now(),
      exceptionDetails: {
        exceptionId: nextObjectId++,
        text: ev.message || "Uncaught Error",
        lineNumber: ev.lineno || 0,
        columnNumber: ev.colno || 0,
        url: ev.filename || location.href,
        exception: toRemoteObject(ev.error || ev.message)
      }
    });
  });

  window.addEventListener("unhandledrejection", (ev) => {
    emitEvent("Runtime.exceptionThrown", {
      timestamp: Date.now(),
      exceptionDetails: {
        exceptionId: nextObjectId++,
        text: "Uncaught (in promise)",
        lineNumber: 0,
        columnNumber: 0,
        url: location.href,
        exception: toRemoteObject(ev.reason)
      }
    });
  });

  // Live element box-model highlight overlay
  function ensureOverlay() {
    if (overlayEl && overlayEl.isConnected) return;
    const root = document.documentElement || document.body;
    if (!root) return;
    overlayEl = document.createElement("div");
    overlayEl.id = "__shri_devtools_overlay__";
    overlayEl.style.cssText = [
      "position:fixed",
      "pointer-events:none",
      "z-index:2147483647",
      "border:2px solid #D84315",
      "background:rgba(255,143,0,0.22)",
      "box-sizing:border-box",
      "display:none",
      "transition:all 60ms linear"
    ].join(";");
    overlayLabelEl = document.createElement("div");
    overlayLabelEl.style.cssText = [
      "position:absolute",
      "top:-22px",
      "left:0",
      "background:#1E1412",
      "color:#FFD54F",
      "font:600 11px/1.3 monospace",
      "padding:2px 6px",
      "border-radius:3px",
      "white-space:nowrap"
    ].join(";");
    overlayEl.appendChild(overlayLabelEl);
    root.appendChild(overlayEl);
  }

  function highlightElement(el) {
    if (!el || el.nodeType !== Node.ELEMENT_NODE) return;
    ensureOverlay();
    if (!overlayEl) return;
    const rect = el.getBoundingClientRect();
    overlayEl.style.display = "block";
    overlayEl.style.left = `${rect.left}px`;
    overlayEl.style.top = `${rect.top}px`;
    overlayEl.style.width = `${rect.width}px`;
    overlayEl.style.height = `${rect.height}px`;
    const tag = el.tagName.toLowerCase();
    const idPart = el.id ? `#${el.id}` : "";
    const clsPart = typeof el.className === "string" && el.className.trim()
      ? "." + el.className.trim().split(/\s+/).slice(0, 2).join(".")
      : "";
    overlayLabelEl.textContent = `${tag}${idPart}${clsPart} | ${Math.round(rect.width)}×${Math.round(rect.height)}`;
    overlayLabelEl.style.top = rect.top > 24 ? "-22px" : `${rect.height + 2}px`;
  }

  function hideHighlight() {
    if (overlayEl) overlayEl.style.display = "none";
  }

  function handleInspectClick(ev) {
    if (inspectMode !== "searchForNode") return;
    ev.preventDefault();
    ev.stopPropagation();
    const el = ev.target;
    if (el && el !== overlayEl) {
      const nodeId = getOrAssignNodeId(el);
      highlightElement(el);
      emitEvent("Overlay.inspectNodeRequested", { backendNodeId: nodeId });
    }
    inspectMode = "none";
    document.removeEventListener("click", handleInspectClick, true);
    document.removeEventListener("mousemove", handleInspectMove, true);
  }

  function handleInspectMove(ev) {
    if (inspectMode !== "searchForNode") return;
    const el = document.elementFromPoint(ev.clientX, ev.clientY);
    if (el && el !== overlayEl) highlightElement(el);
  }

  // Accessibility: Grayscale High-Contrast & Reader Mode CSS injection
  const GRAYSCALE_STYLE_ID = "__shri_grayscale_style__";
  const READER_STYLE_ID = "__shri_reader_style__";

  function setGrayscale(enabled) {
    let style = document.getElementById(GRAYSCALE_STYLE_ID);
    if (enabled) {
      if (!style) {
        style = document.createElement("style");
        style.id = GRAYSCALE_STYLE_ID;
        style.textContent = "html { filter: grayscale(100%) contrast(1.18) !important; }";
        (document.head || document.documentElement).appendChild(style);
      }
    } else if (style) {
      style.remove();
    }
  }

  function setReaderMode(enabled) {
    let style = document.getElementById(READER_STYLE_ID);
    if (enabled) {
      if (!style) {
        style = document.createElement("style");
        style.id = READER_STYLE_ID;
        style.textContent = `
          body {
            max-width: 74ch !important;
            margin: 0 auto !important;
            padding: 28px 20px 64px !important;
            font-family: 'Noto Serif Devanagari', Georgia, serif !important;
            font-size: 1.08rem !important;
            line-height: 1.82 !important;
            background: #FFFBF2 !important;
            color: #1F1714 !important;
          }
          nav, aside, footer, header .ads, [role="banner"] nav, .ad, .ads, .sidebar {
            display: none !important;
          }
          img, video, svg { max-width: 100% !important; height: auto !important; }
          a { color: #B71C1C !important; text-decoration: underline !important; }
        `;
        (document.head || document.documentElement).appendChild(style);
      }
    } else if (style) {
      style.remove();
    }
  }

  function getBoxModelFor(el) {
    const r = el.getBoundingClientRect();
    const cs = getComputedStyle(el);
    const px = (v) => parseFloat(v) || 0;
    const pT = px(cs.paddingTop), pR = px(cs.paddingRight), pB = px(cs.paddingBottom), pL = px(cs.paddingLeft);
    const bT = px(cs.borderTopWidth), bR = px(cs.borderRightWidth), bB = px(cs.borderBottomWidth), bL = px(cs.borderLeftWidth);
    const mT = px(cs.marginTop), mR = px(cs.marginRight), mB = px(cs.marginBottom), mL = px(cs.marginLeft);
    const quad = (l, t, right, b) => [l, t, right, t, right, b, l, b];
    return {
      model: {
        content: quad(r.left + bL + pL, r.top + bT + pT, r.right - bR - pR, r.bottom - bB - pB),
        padding: quad(r.left + bL, r.top + bT, r.right - bR, r.bottom - bB),
        border: quad(r.left, r.top, r.right, r.bottom),
        margin: quad(r.left - mL, r.top - mT, r.right + mR, r.bottom + mB),
        width: Math.round(r.width),
        height: Math.round(r.height)
      }
    };
  }

  function getStorageEntries(storage) {
    const entries = [];
    try {
      for (let i = 0; i < storage.length; i++) {
        const k = storage.key(i);
        entries.push([k, storage.getItem(k) || ""]);
      }
    } catch (_) {}
    return entries;
  }

  function handleCdpCommand(method, params = {}) {
    switch (method) {
      case "Runtime.enable":
        runtimeEnabled = true;
        emitEvent("Runtime.executionContextCreated", {
          context: { id: 1, origin: location.origin, name: "page" }
        });
        return {};
      case "Runtime.evaluate": {
        try {
          const val = (0, eval)(String(params.expression || ""));
          return { result: toRemoteObject(val) };
        } catch (err) {
          return {
            result: toRemoteObject(err),
            exceptionDetails: {
              exceptionId: nextObjectId++,
              text: err && err.message ? err.message : String(err),
              lineNumber: 0,
              columnNumber: 0,
              exception: toRemoteObject(err)
            }
          };
        }
      }
      case "Runtime.getProperties": {
        const target = remoteObjects.get(params.objectId);
        if (!target || (typeof target !== "object" && typeof target !== "function")) {
          return { result: [] };
        }
        const names = Object.getOwnPropertyNames(target).slice(0, 100);
        return {
          result: names.map((name) => {
            try {
              return { name, value: toRemoteObject(target[name]), writable: true, configurable: true, enumerable: true };
            } catch (e) {
              return { name, value: { type: "undefined" }, writable: false, configurable: false, enumerable: false };
            }
          })
        };
      }
      case "DOM.enable":
        domEnabled = true;
        return {};
      case "DOM.getDocument":
        return { root: serializeNode(document, typeof params.depth === "number" ? params.depth : 2) };
      case "DOM.requestChildNodes": {
        const node = idToNode.get(params.nodeId);
        if (node) {
          emitEvent("DOM.setChildNodes", {
            parentId: params.nodeId,
            nodes: Array.from(node.childNodes || []).slice(0, 200).map((c) => serializeNode(c, 1))
          });
        }
        return {};
      }
      case "DOM.querySelector": {
        const root = idToNode.get(params.nodeId) || document;
        const found = root.querySelector ? root.querySelector(params.selector) : null;
        return { nodeId: found ? getOrAssignNodeId(found) : 0 };
      }
      case "DOM.querySelectorAll": {
        const root = idToNode.get(params.nodeId) || document;
        const list = root.querySelectorAll ? Array.from(root.querySelectorAll(params.selector)) : [];
        return { nodeIds: list.slice(0, 250).map((n) => getOrAssignNodeId(n)) };
      }
      case "DOM.getOuterHTML": {
        const node = idToNode.get(params.nodeId) || document.documentElement;
        return { outerHTML: node ? (node.outerHTML || node.nodeValue || "") : "" };
      }
      case "DOM.setOuterHTML": {
        const node = idToNode.get(params.nodeId);
        if (node && typeof params.outerHTML === "string") node.outerHTML = params.outerHTML;
        return {};
      }
      case "DOM.setAttributeValue": {
        const el = idToNode.get(params.nodeId);
        if (el && el.setAttribute) el.setAttribute(params.name, params.value);
        return {};
      }
      case "DOM.removeAttribute": {
        const el = idToNode.get(params.nodeId);
        if (el && el.removeAttribute) el.removeAttribute(params.name);
        return {};
      }
      case "DOM.removeNode": {
        const node = idToNode.get(params.nodeId);
        if (node && node.parentNode) node.parentNode.removeChild(node);
        return {};
      }
      case "DOM.getBoxModel": {
        const el = idToNode.get(params.nodeId || params.backendNodeId);
        return el && el.nodeType === Node.ELEMENT_NODE ? getBoxModelFor(el) : { model: {} };
      }
      case "DOM.getNodeForLocation": {
        const el = document.elementFromPoint(params.x || 0, params.y || 0);
        const nodeId = el ? getOrAssignNodeId(el) : 0;
        return { backendNodeId: nodeId, frameId: "0", nodeId };
      }
      case "CSS.enable":
        return {};
      case "CSS.getComputedStyleForNode": {
        const el = idToNode.get(params.nodeId);
        if (!el || el.nodeType !== Node.ELEMENT_NODE) return { computedStyle: [] };
        const cs = getComputedStyle(el);
        const computedStyle = [];
        for (let i = 0; i < cs.length; i++) {
          const name = cs[i];
          computedStyle.push({ name, value: cs.getPropertyValue(name) });
        }
        return { computedStyle };
      }
      case "CSS.getInlineStylesForNode": {
        const el = idToNode.get(params.nodeId);
        const cssText = el && el.style ? el.style.cssText : "";
        return { inlineStyle: { cssText, cssProperties: [] } };
      }
      case "CSS.getMatchedStylesForNode": {
        const el = idToNode.get(params.nodeId);
        const cssText = el && el.style ? el.style.cssText : "";
        return { inlineStyle: { cssText, cssProperties: [] }, matchedCSSRules: [] };
      }
      case "CSS.setStyleTexts": {
        const edits = Array.isArray(params.edits) ? params.edits : [];
        return { styles: edits.map((e) => ({ cssText: e.text || "", cssProperties: [] })) };
      }
      case "Overlay.enable":
        return {};
      case "Overlay.highlightNode": {
        const el = idToNode.get(params.nodeId || params.backendNodeId);
        if (el) highlightElement(el);
        return {};
      }
      case "Overlay.hideHighlight":
        hideHighlight();
        return {};
      case "Overlay.setInspectMode": {
        inspectMode = params.mode || "none";
        if (inspectMode === "searchForNode") {
          document.addEventListener("click", handleInspectClick, true);
          document.addEventListener("mousemove", handleInspectMove, true);
        } else {
          document.removeEventListener("click", handleInspectClick, true);
          document.removeEventListener("mousemove", handleInspectMove, true);
          hideHighlight();
        }
        return {};
      }
      case "Page.enable":
        return {};
      case "Page.getFrameTree":
        return {
          frameTree: {
            frame: {
              id: "0",
              loaderId: "shri-loader-0",
              url: location.href,
              securityOrigin: location.origin,
              mimeType: document.contentType || "text/html"
            },
            resources: []
          }
        };
      case "Page.getResourceTree":
        return {
          frameTree: {
            frame: {
              id: "0",
              loaderId: "shri-loader-0",
              url: location.href,
              securityOrigin: location.origin,
              mimeType: document.contentType || "text/html"
            },
            resources: []
          }
        };
      case "Page.reload":
        location.reload();
        return {};
      case "Page.navigate":
        if (params.url) location.href = params.url;
        return { frameId: "0", loaderId: "shri-loader-0" };
      case "DOMStorage.enable":
        return {};
      case "DOMStorage.getDOMStorageItems": {
        const isLocal = params.storageId && params.storageId.isLocalStorage;
        return { entries: getStorageEntries(isLocal ? localStorage : sessionStorage) };
      }
      case "DOMStorage.setDOMStorageItem": {
        const storage = params.storageId && params.storageId.isLocalStorage ? localStorage : sessionStorage;
        storage.setItem(params.key, params.value);
        return {};
      }
      case "DOMStorage.removeDOMStorageItem": {
        const storage = params.storageId && params.storageId.isLocalStorage ? localStorage : sessionStorage;
        storage.removeItem(params.key);
        return {};
      }
      case "DOMStorage.clear": {
        const storage = params.storageId && params.storageId.isLocalStorage ? localStorage : sessionStorage;
        storage.clear();
        return {};
      }
      case "Shri.setGrayscale":
        setGrayscale(Boolean(params.enabled));
        return { enabled: Boolean(params.enabled) };
      case "Shri.setReaderMode":
        setReaderMode(Boolean(params.enabled));
        return { enabled: Boolean(params.enabled) };
      default:
        return {};
    }
  }

  browser.runtime.onMessage.addListener((msg) => {
    if (!msg || typeof msg !== "object") return undefined;
    if (msg.type === "cdp_content_command") {
      try {
        const result = handleCdpCommand(msg.method, msg.params || {});
        return Promise.resolve({ result });
      } catch (err) {
        return Promise.resolve({ error: err && err.message ? err.message : String(err) });
      }
    }
    if (msg.type === "shri_browser_action") {
      if (msg.action === "grayscale") setGrayscale(msg.enabled);
      if (msg.action === "reader") setReaderMode(msg.enabled);
      if (msg.action === "extract_blob" && msg.value) {
        return fetch(String(msg.value))
          .then((res) => {
            if (!res.ok) throw new Error("HTTP " + res.status);
            return res.blob();
          })
          .then((blob) => new Promise((resolve, reject) => {
            if (blob.size > 20 * 1024 * 1024) {
              reject(new Error("Blob exceeds 20 MB limit"));
              return;
            }
            const reader = new FileReader();
            reader.onloadend = () => resolve({ ok: true, dataUrl: String(reader.result || ""), mimeType: blob.type || "" });
            reader.onerror = () => reject(new Error("Blob read failed"));
            reader.readAsDataURL(blob);
          }))
          .catch((err) => ({ ok: false, error: err && err.message ? err.message : "Blob blocked" }));
      }
      return Promise.resolve({ ok: true });
    }
    return undefined;
  });

  // Notify native bridge if DOM is ready
  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", () => {
      if (runtimeEnabled) emitEvent("Page.domContentEventFired", { timestamp: performance.now() / 1000 });
      if (domEnabled) emitEvent("DOM.documentUpdated", {});
    });
  }
})();
