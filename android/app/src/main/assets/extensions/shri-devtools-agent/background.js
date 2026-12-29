/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam & Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

(() => {
  "use strict";

  const NATIVE_APP = "agni_devtools";
  let nativePort = null;
  let activeTabUrl = "";
  let activeTabId = -1;

  // Network ring buffer (last 300 requests per tab so opening DevTools shows prior traffic)
  const MAX_NETWORK_ENTRIES = 300;
  const MAX_BODY_BYTES = 512 * 1024;
  const networkByTab = new Map();
  const pendingRequests = new Map();
  let networkPreserveLog = false;
  let networkDisableCache = false;

  // Proxy routing config pushed from native Kotlin (OFF by default!)
  let proxyConfig = {
    enabled: false,
    type: "socks", // "socks" | "socks4" | "http" | "https"
    host: "",
    port: 0,
    username: "",
    password: "",
    proxyDns: true,
    siteRules: {} // hostname -> "always_on" | "bypass" | "follow_global"
  };

  function connectNative() {
    try {
      nativePort = browser.runtime.connectNative(NATIVE_APP);
      nativePort.onMessage.addListener(handleNativeMessage);
      nativePort.onDisconnect.addListener(() => {
        nativePort = null;
        setTimeout(connectNative, 1200);
      });
      sendToNative({
        type: "agent_ready",
        payload: {
          version: "2.1.0",
          hasCdpBridge: true,
          hasProxyApi: Boolean(browser.proxy && browser.proxy.onRequest),
          hasTabsSetZoom: Boolean(browser.tabs && typeof browser.tabs.setZoom === "function"),
          hasFilterResponseData: Boolean(browser.webRequest && typeof browser.webRequest.filterResponseData === "function")
        }
      });
    } catch (_) {
      nativePort = null;
      setTimeout(connectNative, 1800);
    }
  }

  function sendToNative(message) {
    if (!nativePort) return;
    try {
      nativePort.postMessage(message);
    } catch (_) {}
  }

  function replyNative(id, tabId, type, payload) {
    sendToNative({ id: id || "", tabId: tabId || "", type, payload: payload || {} });
  }

  // ---------- Proxy Routing (browser.proxy.onRequest) ----------
  function isLocalOrBypassedHost(host) {
    if (!host) return true;
    const h = host.toLowerCase();
    return (
      h === "localhost" ||
      h === "127.0.0.1" ||
      h === "::1" ||
      h === "[::1]" ||
      h.endsWith(".local")
    );
  }

  function ruleForHost(host) {
    if (!host || !proxyConfig.siteRules) return "follow_global";
    const h = host.toLowerCase();
    if (proxyConfig.siteRules[h]) return proxyConfig.siteRules[h];
    const parts = h.split(".");
    for (let i = 1; i < parts.length - 1; i++) {
      const parent = parts.slice(i).join(".");
      if (proxyConfig.siteRules[parent]) return proxyConfig.siteRules[parent];
    }
    return "follow_global";
  }

  if (browser.proxy && browser.proxy.onRequest) {
    browser.proxy.onRequest.addListener(
      (details) => {
        if (!proxyConfig.host || !proxyConfig.port) {
          return { type: "direct" };
        }
        let host = "";
        try {
          host = new URL(details.url).hostname;
        } catch (_) {
          return { type: "direct" };
        }
        if (isLocalOrBypassedHost(host)) {
          return { type: "direct" };
        }
        const rule = ruleForHost(host);
        if (rule === "bypass") return { type: "direct" };
        const shouldProxy = rule === "always_on" || proxyConfig.enabled;
        if (!shouldProxy) return { type: "direct" };

        const pType = proxyConfig.type || "socks";
        const result = {
          type: pType,
          host: proxyConfig.host,
          port: Number(proxyConfig.port)
        };
        if (pType === "socks" || pType === "socks4") {
          result.proxyDNS = Boolean(proxyConfig.proxyDns !== false);
        }
        return result;
      },
      { urls: ["<all_urls>"] }
    );
  }

  if (browser.webRequest && browser.webRequest.onAuthRequired) {
    browser.webRequest.onAuthRequired.addListener(
      (details) => {
        if (details.isProxy && proxyConfig.enabled && proxyConfig.username) {
          return {
            authCredentials: {
              username: proxyConfig.username,
              password: proxyConfig.password || ""
            }
          };
        }
        return {};
      },
      { urls: ["<all_urls>"] },
      ["blocking"]
    );
  }

  // ---------- Network Recording ----------
  function getTabKey(details) {
    return typeof details.tabId === "number" && details.tabId >= 0 ? String(details.tabId) : "global";
  }

  function getBucket(tabKey) {
    let arr = networkByTab.get(tabKey);
    if (!arr) {
      arr = [];
      networkByTab.set(tabKey, arr);
    }
    return arr;
  }

  function headersToObject(headers) {
    const out = {};
    if (!Array.isArray(headers)) return out;
    for (const h of headers) {
      if (h && h.name) out[h.name] = h.value != null ? String(h.value) : "";
    }
    return out;
  }

  function mapShortType(t) {
    switch (t) {
      case "main_frame":
      case "sub_frame":
        return "doc";
      case "xmlhttprequest":
      case "fetch":
        return "fetch/xhr";
      case "script":
        return "js";
      case "stylesheet":
        return "css";
      case "image":
      case "imageset":
        return "img";
      case "font":
        return "font";
      default:
        return "other";
    }
  }

  function shouldCaptureBody(mime) {
    const m = (mime || "").toLowerCase();
    return (
      m.startsWith("text/") ||
      m.includes("json") ||
      m.includes("javascript") ||
      m.includes("xml") ||
      m.includes("x-www-form-urlencoded")
    );
  }

  function pushNetworkUpdate(tabKey, entry) {
    const bucket = getBucket(tabKey);
    const idx = bucket.findIndex((e) => e.requestId === entry.requestId);
    if (idx >= 0) bucket[idx] = entry;
    else {
      bucket.push(entry);
      if (bucket.length > MAX_NETWORK_ENTRIES) bucket.shift();
    }
    sendToNative({
      type: "network_event",
      tabId: tabKey,
      payload: {
        requestId: entry.requestId,
        method: entry.method,
        url: entry.url,
        host: entry.host,
        path: entry.path,
        type: entry.type,
        status: entry.status,
        mimeType: entry.mimeType,
        size: entry.size,
        durationMs: entry.durationMs,
        error: entry.error || "",
        startedAt: entry.startedAt,
        hasBody: Boolean(entry.responseBody)
      }
    });
  }

  if (browser.webRequest) {
    const filter = { urls: ["<all_urls>"] };

    browser.webRequest.onBeforeRequest.addListener(
      (details) => {
        if (details.type === "main_frame" && !networkPreserveLog) {
          networkByTab.set(getTabKey(details), []);
          activeTabUrl = details.url;
          if (details.tabId >= 0) activeTabId = details.tabId;
        }
        let host = "";
        let path = details.url;
        try {
          const u = new URL(details.url);
          host = u.host;
          path = u.pathname + u.search;
        } catch (_) {}

        let payloadText = "";
        try {
          if (details.requestBody) {
            if (details.requestBody.formData) {
              payloadText = JSON.stringify(details.requestBody.formData, null, 2);
            } else if (details.requestBody.raw && details.requestBody.raw[0] && details.requestBody.raw[0].bytes) {
              payloadText = new TextDecoder("utf-8", { fatal: false }).decode(details.requestBody.raw[0].bytes).slice(0, 16384);
            }
          }
        } catch (_) {}

        const entry = {
          requestId: String(details.requestId),
          tabKey: getTabKey(details),
          method: details.method || "GET",
          url: details.url,
          host,
          path,
          type: mapShortType(details.type),
          status: 0,
          mimeType: "",
          size: 0,
          durationMs: 0,
          startedAt: Date.now(),
          startMono: performance.now(),
          requestHeaders: {},
          responseHeaders: {},
          requestPayload: payloadText,
          responseBody: "",
          error: ""
        };
        pendingRequests.set(details.requestId, entry);
        pushNetworkUpdate(entry.tabKey, entry);

        if (
          typeof browser.webRequest.filterResponseData === "function" &&
          ["main_frame", "sub_frame", "xmlhttprequest", "fetch", "script", "stylesheet"].includes(details.type)
        ) {
          try {
            const respFilter = browser.webRequest.filterResponseData(details.requestId);
            const chunks = [];
            let capturedLen = 0;
            respFilter.ondata = (event) => {
              respFilter.write(event.data);
              if (capturedLen < MAX_BODY_BYTES) {
                const copy = event.data.slice(0, MAX_BODY_BYTES - capturedLen);
                chunks.push(new Uint8Array(copy));
                capturedLen += copy.byteLength;
              }
            };
            respFilter.onstop = () => {
              try {
                if (shouldCaptureBody(entry.mimeType) && chunks.length > 0) {
                  const merged = new Uint8Array(capturedLen);
                  let offset = 0;
                  for (const c of chunks) {
                    merged.set(c, offset);
                    offset += c.byteLength;
                  }
                  entry.responseBody = new TextDecoder("utf-8", { fatal: false }).decode(merged);
                  if (entry.size === 0) entry.size = capturedLen;
                }
              } catch (_) {}
              respFilter.disconnect();
            };
            respFilter.onerror = () => {
              try { respFilter.disconnect(); } catch (_) {}
            };
          } catch (_) {}
        }
      },
      filter,
      ["requestBody", "blocking"]
    );

    browser.webRequest.onSendHeaders.addListener(
      (details) => {
        const entry = pendingRequests.get(details.requestId);
        if (!entry) return;
        entry.requestHeaders = headersToObject(details.requestHeaders);
        if (networkDisableCache) {
          entry.requestHeaders["Cache-Control"] = "no-cache";
        }
      },
      filter,
      ["requestHeaders"]
    );

    browser.webRequest.onBeforeSendHeaders.addListener(
      (details) => {
        if (!networkDisableCache) return {};
        const hdrs = (details.requestHeaders || []).filter(
          (h) => !["cache-control", "pragma"].includes((h.name || "").toLowerCase())
        );
        hdrs.push({ name: "Cache-Control", value: "no-cache, no-store, must-revalidate" });
        hdrs.push({ name: "Pragma", value: "no-cache" });
        return { requestHeaders: hdrs };
      },
      filter,
      ["blocking", "requestHeaders"]
    );

    browser.webRequest.onHeadersReceived.addListener(
      (details) => {
        const entry = pendingRequests.get(details.requestId);
        if (!entry) return;
        entry.status = details.statusCode || 0;
        entry.responseHeaders = headersToObject(details.responseHeaders);
        const ct = entry.responseHeaders["content-type"] || entry.responseHeaders["Content-Type"] || "";
        entry.mimeType = ct.split(";")[0].trim();
        const cl = Number(entry.responseHeaders["content-length"] || entry.responseHeaders["Content-Length"] || 0);
        if (cl > 0) entry.size = cl;
        pushNetworkUpdate(entry.tabKey, entry);
      },
      filter,
      ["responseHeaders"]
    );

    browser.webRequest.onCompleted.addListener(
      (details) => {
        const entry = pendingRequests.get(details.requestId);
        if (!entry) return;
        entry.status = details.statusCode || entry.status;
        entry.durationMs = Math.max(0, Math.round(performance.now() - entry.startMono));
        pushNetworkUpdate(entry.tabKey, entry);
        pendingRequests.delete(details.requestId);
      },
      filter
    );

    browser.webRequest.onErrorOccurred.addListener(
      (details) => {
        const entry = pendingRequests.get(details.requestId);
        if (!entry) return;
        entry.error = details.error || "ERR_FAILED";
        entry.durationMs = Math.max(0, Math.round(performance.now() - entry.startMono));
        pushNetworkUpdate(entry.tabKey, entry);
        pendingRequests.delete(details.requestId);
      },
      filter
    );
  }

  // Track active tab metadata
  if (browser.tabs) {
    browser.tabs.onActivated.addListener(async (info) => {
      activeTabId = info.tabId;
      try {
        const t = await browser.tabs.get(info.tabId);
        if (t && t.url) activeTabUrl = t.url;
      } catch (_) {}
    });
    browser.tabs.onUpdated.addListener((tabId, changeInfo, tab) => {
      if (tab && tab.active && changeInfo.url) {
        activeTabId = tabId;
        activeTabUrl = changeInfo.url;
      }
    });
  }

  async function resolveTargetTab(preferredUrl) {
    if (!browser.tabs) return null;
    try {
      const tabs = await browser.tabs.query({});
      if (preferredUrl) {
        const exact = tabs.find((t) => t.url === preferredUrl);
        if (exact) return exact;
        try {
          const host = new URL(preferredUrl).host;
          const byHost = tabs.find((t) => t.url && t.url.includes(host));
          if (byHost) return byHost;
        } catch (_) {}
      }
      return tabs.find((t) => t.active) || tabs[0] || null;
    } catch (_) {
      return null;
    }
  }

  function collectAllNetworkEntries(preferredTabKey) {
    if (preferredTabKey && networkByTab.has(preferredTabKey)) {
      return networkByTab.get(preferredTabKey) || [];
    }
    const merged = [];
    for (const arr of networkByTab.values()) {
      for (const e of arr) merged.push(e);
    }
    merged.sort((a, b) => a.startedAt - b.startedAt);
    return merged.slice(-MAX_NETWORK_ENTRIES);
  }

  async function handleCookies(op, payload) {
    if (!browser.cookies) return { ok: false, error: "Cookies API unavailable" };
    try {
      if (op === "list") {
        const target = payload.url ? { url: payload.url } : {};
        const list = await browser.cookies.getAll(target);
        return {
          ok: true,
          cookies: (list || []).map((c) => ({
            name: c.name,
            value: c.value,
            domain: c.domain,
            path: c.path || "/",
            secure: Boolean(c.secure),
            httpOnly: Boolean(c.httpOnly)
          }))
        };
      }
      if (op === "set") {
        await browser.cookies.set({
          url: payload.url,
          name: payload.name,
          value: payload.value || "",
          path: payload.path || "/"
        });
        return { ok: true };
      }
      if (op === "delete") {
        await browser.cookies.remove({ url: payload.url, name: payload.name });
        return { ok: true };
      }
    } catch (err) {
      return { ok: false, error: err && err.message ? err.message : String(err) };
    }
    return { ok: false, error: "Unknown cookie op" };
  }

  async function handleNativeMessage(message) {
    if (!message || typeof message !== "object") return;
    const { id, tabId, type, payload = {} } = message;

    // Fast path: forward Chrome DevTools Frontend CDP JSON directly to active tab's chobitsu
    if (type === "cdp_in") {
      const rawMsg = typeof payload === "string" ? payload : String(payload.message || "");
      const prefUrl = payload && typeof payload === "object" && payload.tabUrl ? payload.tabUrl : activeTabUrl;
      if (!rawMsg) return;
      const targetTab = await resolveTargetTab(prefUrl);
      if (targetTab && targetTab.id != null) {
        try {
          await browser.tabs.sendMessage(targetTab.id, {
            type: "agni_cdp_in",
            payload: rawMsg
          });
        } catch (_) {}
      }
      return;
    }

    if (type === "set_proxy_config") {
      proxyConfig = {
        enabled: Boolean(payload.enabled),
        type: payload.type || "socks",
        host: payload.host || "",
        port: Number(payload.port || 0),
        username: payload.username || "",
        password: payload.password || "",
        proxyDns: payload.proxyDns !== false,
        siteRules: payload.siteRules || {}
      };
      replyNative(id, tabId, "proxy_config_ack", { ok: true, enabled: proxyConfig.enabled });
      return;
    }

    if (type === "network_list") {
      const list = collectAllNetworkEntries(activeTabId >= 0 ? String(activeTabId) : null);
      replyNative(id, tabId, "network_list_result", {
        entries: list.map((e) => ({
          requestId: e.requestId,
          method: e.method,
          url: e.url,
          host: e.host,
          path: e.path,
          type: e.type,
          status: e.status,
          mimeType: e.mimeType,
          size: e.size,
          durationMs: e.durationMs,
          error: e.error || "",
          startedAt: e.startedAt,
          hasBody: Boolean(e.responseBody)
        }))
      });
      return;
    }

    if (type === "network_detail") {
      const reqId = String(payload.requestId || "");
      let found = null;
      for (const arr of networkByTab.values()) {
        const match = arr.find((e) => e.requestId === reqId);
        if (match) { found = match; break; }
      }
      replyNative(id, tabId, "network_detail_result", found ? {
        ok: true,
        requestId: found.requestId,
        method: found.method,
        url: found.url,
        status: found.status,
        mimeType: found.mimeType,
        size: found.size,
        durationMs: found.durationMs,
        requestHeaders: found.requestHeaders,
        responseHeaders: found.responseHeaders,
        requestPayload: found.requestPayload || "",
        responseBody: found.responseBody || "",
        error: found.error || ""
      } : { ok: false, error: "Request not found" });
      return;
    }

    if (type === "network_clear") {
      networkByTab.clear();
      pendingRequests.clear();
      replyNative(id, tabId, "network_clear_result", { ok: true });
      return;
    }

    if (type === "network_set_options") {
      if (typeof payload.preserveLog === "boolean") networkPreserveLog = payload.preserveLog;
      if (typeof payload.disableCache === "boolean") networkDisableCache = payload.disableCache;
      replyNative(id, tabId, "network_options_result", { ok: true, preserveLog: networkPreserveLog, disableCache: networkDisableCache });
      return;
    }

    if (type === "cookies_op") {
      const res = await handleCookies(payload.op, payload);
      replyNative(id, tabId, "cookies_result", res);
      return;
    }

    if (type === "set_zoom") {
      const factor = Number(payload.factor || 1);
      const tabUrl = payload.tabUrl || activeTabUrl;
      const targetTab = await resolveTargetTab(tabUrl);
      let usedNative = false;
      if (targetTab && browser.tabs && typeof browser.tabs.setZoom === "function") {
        try {
          await browser.tabs.setZoom(targetTab.id, factor);
          usedNative = true;
        } catch (_) {}
      }
      if (!usedNative && targetTab) {
        try {
          await browser.tabs.sendMessage(targetTab.id, {
            type: "agni_content_cmd",
            cmd: "set_zoom",
            payload: { factor, forceZoom: Boolean(payload.forceZoom) }
          });
        } catch (_) {}
      }
      replyNative(id, tabId, "set_zoom_result", { ok: true, factor, usedNative });
      return;
    }

    if (type === "self_test") {
      const targetTab = await resolveTargetTab(payload.tabUrl || activeTabUrl);
      const netCount = collectAllNetworkEntries(null).length;
      let evalOk = false;
      let evalVal = "";
      let domCount = 0;
      let contentOk = false;
      let cdpReady = false;
      if (targetTab) {
        try {
          const res = await browser.tabs.sendMessage(targetTab.id, {
            type: "agni_content_cmd",
            cmd: "self_test",
            payload: {}
          });
          if (res && res.ok) {
            contentOk = true;
            evalOk = Boolean(res.evalOk);
            evalVal = String(res.evalVal || "");
            domCount = Number(res.domCount || 0);
            cdpReady = Boolean(res.cdpReady);
          }
        } catch (err) {
          evalVal = err && err.message ? err.message : "content unreachable";
        }
      }
      replyNative(id, tabId, "self_test_result", {
        bgOk: true,
        contentOk,
        evalOk,
        evalVal,
        networkCount: netCount,
        domCount,
        cdpReady,
        hasProxyApi: Boolean(browser.proxy && browser.proxy.onRequest)
      });
      return;
    }

    // Forward all other commands to content script in active/matched tab
    const targetTab = await resolveTargetTab(payload.tabUrl || activeTabUrl);
    if (!targetTab || targetTab.id == null) {
      replyNative(id, tabId, `${type}_result`, {
        ok: false,
        error: "No accessible tab (privileged about: or extension pages cannot be inspected)"
      });
      return;
    }
    try {
      const res = await browser.tabs.sendMessage(targetTab.id, {
        type: "agni_content_cmd",
        cmd: type,
        payload
      });
      replyNative(id, tabId, `${type}_result`, res || { ok: false, error: "Empty response from page" });
    } catch (err) {
      replyNative(id, tabId, `${type}_result`, {
        ok: false,
        error: err && err.message ? err.message : "Page script unavailable on this URL"
      });
    }
  }

  // Forward content script events (CDP, console logs, picker selection, AMO theme installs)
  browser.runtime.onMessage.addListener((msg, sender) => {
    if (!msg || typeof msg !== "object") return undefined;
    if (msg.type === "cdp_out") {
      sendToNative({
        type: "cdp_out",
        tabId: sender && sender.tab ? String(sender.tab.id) : "",
        payload: { message: String(msg.payload || "") }
      });
      return undefined;
    }
    if (msg.type === "cdp_ready") {
      sendToNative({
        type: "cdp_ready",
        tabId: sender && sender.tab ? String(sender.tab.id) : "",
        payload: msg.payload || {}
      });
      return undefined;
    }
    if (msg.type === "install_amo_theme") {
      sendToNative({
        type: "install_amo_theme",
        payload: { xpiUrl: msg.xpiUrl, themeName: msg.themeName }
      });
      return undefined;
    }
    if (msg.type === "console_event" || msg.type === "picker_selected") {
      sendToNative({
        type: msg.type,
        tabId: sender && sender.tab ? String(sender.tab.id) : "",
        payload: msg.payload || {}
      });
    }
    return undefined;
  });

  connectNative();
})();
