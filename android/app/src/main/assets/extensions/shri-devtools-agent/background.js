/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

(() => {
  "use strict";

  const NATIVE_APP = "shri_devtools";
  let nativePort = null;
  let activeTabUrl = "";
  let activeTabId = -1;
  const requestStartTimes = new Map();
  const requestHeadersMap = new Map();

  function connectNative() {
    try {
      nativePort = browser.runtime.connectNative(NATIVE_APP);
      nativePort.onMessage.addListener(handleNativeMessage);
      nativePort.onDisconnect.addListener(() => {
        nativePort = null;
        setTimeout(connectNative, 1500);
      });
      sendToNative({ type: "agent_ready", version: "1.0.0" });
    } catch (err) {
      nativePort = null;
      setTimeout(connectNative, 2000);
    }
  }

  function sendToNative(payload) {
    if (!nativePort) return;
    try {
      nativePort.postMessage(payload);
    } catch (err) {
      // Ignore transient disconnect
    }
  }

  function headersArrayToObject(headers) {
    const out = {};
    if (!Array.isArray(headers)) return out;
    for (const h of headers) {
      if (h && h.name) {
        out[h.name] = h.value != null ? String(h.value) : "";
      }
    }
    return out;
  }

  function mapResourceType(geckoType) {
    switch (geckoType) {
      case "main_frame":
      case "sub_frame":
        return "Document";
      case "stylesheet":
        return "Stylesheet";
      case "script":
        return "Script";
      case "image":
      case "imageset":
        return "Image";
      case "font":
        return "Font";
      case "xmlhttprequest":
        return "XHR";
      case "fetch":
        return "Fetch";
      case "media":
        return "Media";
      case "websocket":
        return "WebSocket";
      default:
        return "Other";
    }
  }

  function emitCdpEvent(tabUrl, method, params) {
    sendToNative({
      type: "cdp_event",
      tabUrl: tabUrl || activeTabUrl,
      method,
      params: params || {}
    });
  }

  function emitCdpResponse(channelId, id, result, error) {
    const msg = {
      type: "cdp_response",
      channelId,
      id
    };
    if (error) {
      msg.error = typeof error === "string" ? { code: -32000, message: error } : error;
    } else {
      msg.result = result != null ? result : {};
    }
    sendToNative(msg);
  }

  // Track active tab metadata for accurate Network & Cookie scoping
  if (browser.tabs) {
    browser.tabs.onActivated.addListener(async (info) => {
      activeTabId = info.tabId;
      try {
        const tab = await browser.tabs.get(info.tabId);
        if (tab && tab.url) activeTabUrl = tab.url;
      } catch (_) {}
    });
    browser.tabs.onUpdated.addListener((tabId, changeInfo, tab) => {
      if (tab && tab.active && changeInfo.url) {
        activeTabId = tabId;
        activeTabUrl = changeInfo.url;
      }
    });
  }

  // Engine-level WebRequest hooks -> authentic CDP Network events
  if (browser.webRequest) {
    const filter = { urls: ["<all_urls>"] };

    browser.webRequest.onBeforeRequest.addListener((details) => {
      const nowSec = Date.now() / 1000;
      const mono = performance.now() / 1000;
      requestStartTimes.set(details.requestId, { nowSec, mono, url: details.url, type: details.type });
      const docUrl = details.documentUrl || details.originUrl || details.url;
      if (details.type === "main_frame") {
        activeTabUrl = details.url;
        if (details.tabId >= 0) activeTabId = details.tabId;
      }
      emitCdpEvent(docUrl, "Network.requestWillBeSent", {
        requestId: String(details.requestId),
        loaderId: "shri-loader-" + String(details.frameId || 0),
        documentURL: docUrl,
        request: {
          url: details.url,
          method: details.method || "GET",
          headers: {},
          initialPriority: "High",
          referrerPolicy: "strict-origin-when-cross-origin"
        },
        timestamp: mono,
        wallTime: nowSec,
        initiator: {
          type: details.type === "main_frame" ? "other" : "parser",
          url: details.originUrl || docUrl
        },
        type: mapResourceType(details.type),
        frameId: String(details.frameId || 0)
      });
    }, filter);

    browser.webRequest.onSendHeaders.addListener((details) => {
      const hdrs = headersArrayToObject(details.requestHeaders);
      requestHeadersMap.set(details.requestId, hdrs);
      emitCdpEvent(details.documentUrl || details.url, "Network.requestWillBeSentExtraInfo", {
        requestId: String(details.requestId),
        associatedCookies: [],
        headers: hdrs
      });
    }, filter, ["requestHeaders"]);

    browser.webRequest.onHeadersReceived.addListener((details) => {
      const hdrs = headersArrayToObject(details.responseHeaders);
      const contentType = hdrs["content-type"] || hdrs["Content-Type"] || "text/plain";
      const mimeType = contentType.split(";")[0].trim();
      const timing = requestStartTimes.get(details.requestId);
      emitCdpEvent(details.documentUrl || details.url, "Network.responseReceived", {
        requestId: String(details.requestId),
        loaderId: "shri-loader-" + String(details.frameId || 0),
        timestamp: performance.now() / 1000,
        type: mapResourceType(details.type),
        response: {
          url: details.url,
          status: details.statusCode || 200,
          statusText: details.statusLine || "",
          headers: hdrs,
          mimeType,
          requestHeaders: requestHeadersMap.get(details.requestId) || {},
          fromDiskCache: Boolean(details.fromCache),
          fromServiceWorker: false,
          encodedDataLength: Number(hdrs["content-length"] || hdrs["Content-Length"] || 0),
          timing: timing ? { requestTime: timing.mono } : undefined
        },
        frameId: String(details.frameId || 0)
      });
    }, filter, ["responseHeaders"]);

    browser.webRequest.onCompleted.addListener((details) => {
      const hdrs = headersArrayToObject(details.responseHeaders);
      emitCdpEvent(details.documentUrl || details.url, "Network.loadingFinished", {
        requestId: String(details.requestId),
        timestamp: performance.now() / 1000,
        encodedDataLength: Number(hdrs["content-length"] || hdrs["Content-Length"] || 0)
      });
      requestStartTimes.delete(details.requestId);
      requestHeadersMap.delete(details.requestId);
    }, filter, ["responseHeaders"]);

    browser.webRequest.onErrorOccurred.addListener((details) => {
      emitCdpEvent(details.documentUrl || details.url, "Network.loadingFailed", {
        requestId: String(details.requestId),
        timestamp: performance.now() / 1000,
        type: mapResourceType(details.type),
        errorText: details.error || "net::ERR_FAILED",
        canceled: details.error === "NS_BINDING_ABORTED"
      });
      requestStartTimes.delete(details.requestId);
      requestHeadersMap.delete(details.requestId);
    }, filter);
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
          const hostMatch = tabs.find((t) => t.url && t.url.includes(host));
          if (hostMatch) return hostMatch;
        } catch (_) {}
      }
      const active = tabs.find((t) => t.active);
      return active || tabs[0] || null;
    } catch (_) {
      return null;
    }
  }

  function formatCookieForCdp(c) {
    return {
      name: c.name,
      value: c.value,
      domain: c.domain,
      path: c.path || "/",
      expires: c.expirationDate != null ? c.expirationDate : -1,
      size: (c.name || "").length + (c.value || "").length,
      httpOnly: Boolean(c.httpOnly),
      secure: Boolean(c.secure),
      session: Boolean(c.session),
      sameSite: c.sameSite === "strict" ? "Strict" : c.sameSite === "lax" ? "Lax" : "None"
    };
  }

  async function handleBackgroundCdp(method, params, targetUrl) {
    if (method === "Network.enable" || method === "Network.disable" || method === "Network.setCacheDisabled") {
      return {};
    }
    if (method === "Network.getCookies" || method === "Network.getAllCookies") {
      if (!browser.cookies) return { cookies: [] };
      const urls = (params && Array.isArray(params.urls) && params.urls.length)
        ? params.urls
        : (targetUrl ? [targetUrl] : []);
      const seen = new Map();
      if (method === "Network.getAllCookies" || urls.length === 0) {
        const all = await browser.cookies.getAll({});
        for (const c of all) seen.set(`${c.domain}|${c.path}|${c.name}`, formatCookieForCdp(c));
      } else {
        for (const u of urls) {
          try {
            const list = await browser.cookies.getAll({ url: u });
            for (const c of list) seen.set(`${c.domain}|${c.path}|${c.name}`, formatCookieForCdp(c));
          } catch (_) {}
        }
      }
      return { cookies: Array.from(seen.values()) };
    }
    if (method === "Network.setCookie") {
      if (!browser.cookies || !params || !params.name) return { success: false };
      const url = params.url || targetUrl || (`https://${(params.domain || "").replace(/^\./, "")}${params.path || "/"}`);
      try {
        const res = await browser.cookies.set({
          url,
          name: params.name,
          value: params.value || "",
          domain: params.domain,
          path: params.path || "/",
          secure: Boolean(params.secure),
          httpOnly: Boolean(params.httpOnly),
          expirationDate: params.expires && params.expires > 0 ? params.expires : undefined
        });
        return { success: Boolean(res) };
      } catch (_) {
        return { success: false };
      }
    }
    if (method === "Network.deleteCookies") {
      if (!browser.cookies || !params || !params.name) return {};
      const url = params.url || targetUrl || (`https://${(params.domain || "").replace(/^\./, "")}${params.path || "/"}`);
      try {
        await browser.cookies.remove({ url, name: params.name });
      } catch (_) {}
      return {};
    }
    if (method === "Network.clearBrowserCookies") {
      if (!browser.cookies) return {};
      const all = await browser.cookies.getAll({});
      for (const c of all) {
        const proto = c.secure ? "https://" : "http://";
        const host = (c.domain || "").replace(/^\./, "");
        try {
          await browser.cookies.remove({ url: proto + host + (c.path || "/"), name: c.name });
        } catch (_) {}
      }
      return {};
    }
    return null;
  }

  async function handleNativeMessage(message) {
    if (!message || typeof message !== "object") return;

    if (message.type === "cdp_command") {
      const { channelId, id, method, params, tabUrl } = message;
      try {
        const bgResult = await handleBackgroundCdp(method, params || {}, tabUrl || activeTabUrl);
        if (bgResult !== null) {
          emitCdpResponse(channelId, id, bgResult, null);
          return;
        }
        const targetTab = await resolveTargetTab(tabUrl || activeTabUrl);
        if (!targetTab || targetTab.id == null) {
          emitCdpResponse(channelId, id, {}, null);
          return;
        }
        const response = await browser.tabs.sendMessage(targetTab.id, {
          type: "cdp_content_command",
          id,
          method,
          params: params || {}
        });
        if (response && response.error) {
          emitCdpResponse(channelId, id, null, response.error);
        } else {
          emitCdpResponse(channelId, id, response ? response.result : {}, null);
        }
      } catch (err) {
        emitCdpResponse(channelId, id, {}, null);
      }
    } else if (message.type === "extract_blob") {
      const targetTab = await resolveTargetTab(message.tabUrl || activeTabUrl);
      if (!targetTab || targetTab.id == null) {
        sendToNative({ type: "blob_data", requestId: message.requestId, ok: false, error: "No active tab" });
        return;
      }
      try {
        const res = await browser.tabs.sendMessage(targetTab.id, {
          type: "shri_browser_action",
          action: "extract_blob",
          value: message.blobUrl
        });
        sendToNative({
          type: "blob_data",
          requestId: message.requestId,
          ok: Boolean(res && res.ok),
          dataUrl: res ? res.dataUrl : "",
          mimeType: res ? res.mimeType : "",
          error: res ? res.error : "Extraction unavailable"
        });
      } catch (err) {
        sendToNative({
          type: "blob_data",
          requestId: message.requestId,
          ok: false,
          error: err && err.message ? err.message : "Cross-origin restricted"
        });
      }
    } else if (message.type === "browser_action") {
      const targetTab = await resolveTargetTab(message.tabUrl || activeTabUrl);
      if (targetTab && targetTab.id != null) {
        try {
          await browser.tabs.sendMessage(targetTab.id, {
            type: "shri_browser_action",
            action: message.action,
            enabled: Boolean(message.enabled),
            value: message.value
          });
        } catch (_) {}
      }
    }
  }

  // Forward console, runtime, DOM, and overlay events from content scripts
  browser.runtime.onMessage.addListener((msg, sender) => {
    if (!msg || typeof msg !== "object") return;
    if (msg.type === "cdp_content_event") {
      const senderUrl = (sender && sender.tab && sender.tab.url) || msg.tabUrl || activeTabUrl;
      emitCdpEvent(senderUrl, msg.method, msg.params || {});
    }
  });

  connectNative();
})();
