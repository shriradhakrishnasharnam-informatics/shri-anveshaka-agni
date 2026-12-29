/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam & Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

(() => {
  "use strict";

  if (window.__AGNI_CDP_BRIDGE__) return;
  window.__AGNI_CDP_BRIDGE__ = true;

  const pendingIncoming = [];
  let cdpBound = false;

  function dispatchToChobitsu(rawPayload) {
    if (!rawPayload) return;
    if (!cdpBound || !window.chobitsu) {
      if (pendingIncoming.length < 200) {
        pendingIncoming.push(rawPayload);
      }
      return;
    }
    try {
      window.chobitsu.sendRawMessage(
        typeof rawPayload === "string" ? rawPayload : JSON.stringify(rawPayload)
      );
    } catch (_) {}
  }

  window.addEventListener("message", (event) => {
    if (event.source !== window || !event.data || typeof event.data !== "object") return;
    if (event.data.__agniCdpIn) {
      dispatchToChobitsu(event.data.payload);
    }
  });

  function bindChobitsu(attemptsLeft) {
    if (!window.chobitsu) {
      if (attemptsLeft > 0) {
        setTimeout(() => bindChobitsu(attemptsLeft - 1), 40);
      }
      return;
    }
    if (cdpBound) return;
    cdpBound = true;

    window.chobitsu.setOnMessage((message) => {
      try {
        const text = typeof message === "string" ? message : JSON.stringify(message);
        window.postMessage({ __agniCdpOut: true, payload: text }, "*");
      } catch (_) {}
    });

    window.postMessage({ __agniCdpReady: true, url: location.href }, "*");

    while (pendingIncoming.length > 0) {
      dispatchToChobitsu(pendingIncoming.shift());
    }
  }

  bindChobitsu(125);
})();
