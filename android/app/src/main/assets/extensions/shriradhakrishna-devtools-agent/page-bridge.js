/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

(() => {
  "use strict";

  const root = typeof globalThis !== "undefined" ? globalThis : window;
  if (root.__SRK_CDP_BRIDGE_V2__) return;
  root.__SRK_CDP_BRIDGE_V2__ = true;

  const pendingIncoming = [];
  let cdpBound = false;

  // Bounded remote object handle registry for Runtime.getProperties
  const MAX_OBJECTS = 256;
  let nextObjId = 1;
  const objRegistry = new Map();
  let lastInspectedNode = null;

  function emitCdpOut(msgObjOrStr) {
    try {
      const text = typeof msgObjOrStr === "string" ? msgObjOrStr : JSON.stringify(msgObjOrStr);
      root.postMessage({ __agniCdpOut: true, payload: text }, "*");
    } catch (_) {}
  }

  function registerObject(val) {
    if (objRegistry.size >= MAX_OBJECTS) {
      const oldestKey = objRegistry.keys().next().value;
      if (oldestKey !== undefined) objRegistry.delete(oldestKey);
    }
    const id = `srk-obj-${nextObjId++}`;
    objRegistry.set(id, val);
    return id;
  }

  function isDomNode(val) {
    return typeof Node !== "undefined" && val instanceof Node;
  }

  function describeNode(node) {
    if (!node) return "node";
    if (node.nodeType === 1) {
      const tag = String(node.tagName || "div").toLowerCase();
      const id = node.id ? `#${node.id}` : "";
      const cls =
        typeof node.className === "string" && node.className.trim()
          ? "." + node.className.trim().split(/\s+/).slice(0, 3).join(".")
          : "";
      return `<${tag}${id}${cls}>`;
    }
    return node.nodeName || "[Node]";
  }

  function buildPreview(val, seen = new WeakSet(), depth = 0) {
    if (val === null || val === undefined || typeof val !== "object") {
      return undefined;
    }
    if (seen.has(val)) {
      return { type: "object", description: "[Circular]", overflow: false, properties: [] };
    }
    seen.add(val);
    const isArr = Array.isArray(val);
    const props = [];
    let overflow = false;
    try {
      const keys = Object.keys(val);
      const limit = Math.min(keys.length, 10);
      if (keys.length > 10) overflow = true;
      for (let i = 0; i < limit; i++) {
        const k = keys[i];
        let pv;
        try {
          pv = val[k];
        } catch (_) {
          props.push({ name: k, type: "string", value: "[Unreadable]" });
          continue;
        }
        const t = typeof pv;
        if (pv === null) {
          props.push({ name: k, type: "object", subtype: "null", value: "null" });
        } else if (t === "undefined") {
          props.push({ name: k, type: "undefined", value: "undefined" });
        } else if (t === "string") {
          props.push({ name: k, type: "string", value: pv.length > 60 ? pv.slice(0, 57) + "…" : pv });
        } else if (t === "number" || t === "boolean" || t === "bigint") {
          props.push({ name: k, type: t, value: String(pv) });
        } else if (t === "function") {
          props.push({ name: k, type: "function", value: `ƒ ${pv.name || "anonymous"}()` });
        } else if (isDomNode(pv)) {
          props.push({ name: k, type: "object", subtype: "node", value: describeNode(pv) });
        } else if (depth >= 1) {
          props.push({ name: k, type: "object", value: Array.isArray(pv) ? `Array(${pv.length})` : "{…}" });
        } else if (seen.has(pv)) {
          props.push({ name: k, type: "object", value: "[Circular]" });
        } else {
          props.push({
            name: k,
            type: "object",
            subtype: Array.isArray(pv) ? "array" : undefined,
            value: Array.isArray(pv) ? `Array(${pv.length})` : "{…}"
          });
        }
      }
    } catch (_) {
      overflow = true;
    }
    return {
      type: "object",
      subtype: isArr ? "array" : isDomNode(val) ? "node" : undefined,
      description: isArr
        ? `Array(${val.length})`
        : isDomNode(val)
          ? describeNode(val)
          : val.constructor && val.constructor.name
            ? val.constructor.name
            : "Object",
      overflow,
      properties: props
    };
  }

  function toRemoteObject(val, generatePreview = true, byValue = false) {
    if (val === undefined) {
      return { type: "undefined" };
    }
    if (val === null) {
      return { type: "object", subtype: "null", value: null };
    }
    const t = typeof val;
    if (t === "string" || t === "boolean") {
      return { type: t, value: val };
    }
    if (t === "number") {
      if (Number.isNaN(val)) return { type: "number", unserializableValue: "NaN", description: "NaN" };
      if (!Number.isFinite(val)) {
        const s = val > 0 ? "Infinity" : "-Infinity";
        return { type: "number", unserializableValue: s, description: s };
      }
      if (Object.is(val, -0)) return { type: "number", unserializableValue: "-0", description: "-0" };
      return { type: "number", value: val, description: String(val) };
    }
    if (t === "bigint") {
      return { type: "bigint", unserializableValue: `${val}n`, description: `${val}n` };
    }
    if (t === "symbol") {
      return { type: "symbol", description: val.toString() };
    }
    if (t === "function") {
      return {
        type: "function",
        className: "Function",
        description: `ƒ ${val.name || "anonymous"}()`,
        objectId: byValue ? undefined : registerObject(val)
      };
    }

    if (byValue) {
      const seen = new WeakSet();
      const safeClone = (v, depth = 0) => {
        if (v === null || typeof v !== "object") return v;
        if (depth > 4 || seen.has(v)) return "[Circular]";
        seen.add(v);
        if (Array.isArray(v)) return v.slice(0, 100).map((x) => safeClone(x, depth + 1));
        const out = {};
        for (const k of Object.keys(v).slice(0, 100)) {
          try {
            out[k] = safeClone(v[k], depth + 1);
          } catch (_) {
            out[k] = "[Unreadable]";
          }
        }
        return out;
      };
      return { type: "object", value: safeClone(val) };
    }

    const obj = {
      type: "object",
      objectId: registerObject(val)
    };
    if (val instanceof Error) {
      obj.subtype = "error";
      obj.className = val.name || "Error";
      obj.description = cleanStack(val.stack || `${val.name}: ${val.message}`);
    } else if (Array.isArray(val)) {
      obj.subtype = "array";
      obj.className = "Array";
      obj.description = `Array(${val.length})`;
    } else if (val instanceof RegExp) {
      obj.subtype = "regexp";
      obj.className = "RegExp";
      obj.description = val.toString();
    } else if (val instanceof Date) {
      obj.subtype = "date";
      obj.className = "Date";
      obj.description = Number.isNaN(val.getTime()) ? "Invalid Date" : val.toString();
    } else if (val instanceof Promise) {
      obj.subtype = "promise";
      obj.className = "Promise";
      obj.description = "Promise";
    } else if (val instanceof Map) {
      obj.subtype = "map";
      obj.className = "Map";
      obj.description = `Map(${val.size})`;
    } else if (val instanceof Set) {
      obj.subtype = "set";
      obj.className = "Set";
      obj.description = `Set(${val.size})`;
    } else if (isDomNode(val)) {
      obj.subtype = "node";
      obj.className = val.constructor ? val.constructor.name : "Node";
      obj.description = describeNode(val);
    } else {
      obj.className = val.constructor && val.constructor.name ? val.constructor.name : "Object";
      obj.description = obj.className;
    }
    if (generatePreview && !(val instanceof Error)) {
      const preview = buildPreview(val);
      if (preview) obj.preview = preview;
    }
    return obj;
  }

  function cleanStack(stackText) {
    if (!stackText) return "";
    return String(stackText)
      .split("\n")
      .filter((line) => !/moz-extension:\/\/.*?(chobitsu|page-bridge)\.js/i.test(line))
      .join("\n")
      .trim();
  }

  function formatException(err, msgId) {
    const isErr = err instanceof Error || (err && typeof err === "object" && ("message" in err || "name" in err));
    const name = isErr && err.name ? String(err.name) : "Error";
    const message = isErr && err.message ? String(err.message) : String(err);
    const stack = isErr && err.stack ? cleanStack(err.stack) : `${name}: ${message}`;
    const desc = stack || `${name}: ${message}`;
    return {
      id: msgId,
      result: {
        result: {
          type: "object",
          subtype: "error",
          className: name,
          description: desc
        },
        exceptionDetails: {
          exceptionId: msgId || 1,
          text: `Uncaught ${name}: ${message}`,
          lineNumber: 0,
          columnNumber: 0,
          exception: {
            type: "object",
            subtype: "error",
            className: name,
            description: desc
          }
        }
      }
    };
  }

  const HELP_TEXT =
    "Shriradhakrishna DevTools Console Helpers:\n" +
    "  $(selector)     — document.querySelector(selector)\n" +
    "  $$(selector)    — Array.from(document.querySelectorAll(selector))\n" +
    "  $0              — Last inspected / selected DOM element\n" +
    "  $x(xpath)       — Evaluate XPath expression to node array\n" +
    "  keys(obj)       — Object.keys(obj)\n" +
    "  values(obj)     — Object.values(obj)\n" +
    "  copy(val)       — Copy string/JSON representation to clipboard\n" +
    "  dir(obj)        — Log structured object view\n" +
    "  table(data)     — Log tabular data\n" +
    "  clear()         — Clear console output\n" +
    "  help()          — Show this reference";

  function buildConsoleHelpers() {
    const doc = root.document;
    return {
      get $0() {
        return lastInspectedNode || root.__SRK_LAST_SELECTED_NODE__ || null;
      },
      $(sel, ctx) {
        return (ctx || doc).querySelector(sel);
      },
      $$(sel, ctx) {
        return Array.from((ctx || doc).querySelectorAll(sel));
      },
      $x(xpath, ctx) {
        if (!doc || typeof doc.evaluate !== "function") return [];
        const res = doc.evaluate(xpath, ctx || doc, null, 7, null);
        const out = [];
        for (let i = 0; i < res.snapshotLength; i++) out.push(res.snapshotItem(i));
        return out;
      },
      keys(obj) {
        return Object.keys(obj || {});
      },
      values(obj) {
        return Object.values(obj || {});
      },
      copy(val) {
        let str;
        if (typeof val === "string") {
          str = val;
        } else {
          try {
            const seen = new WeakSet();
            str = JSON.stringify(
              val,
              (_, v) => {
                if (v && typeof v === "object") {
                  if (seen.has(v)) return "[Circular]";
                  seen.add(v);
                }
                return v;
              },
              2
            );
          } catch (_) {
            str = String(val);
          }
        }
        try {
          if (root.navigator && root.navigator.clipboard && root.navigator.clipboard.writeText) {
            root.navigator.clipboard.writeText(str).catch(() => {});
          }
        } catch (_) {}
        return str;
      },
      dir(obj) {
        if (root.console && typeof root.console.dir === "function") root.console.dir(obj);
        return obj;
      },
      table(data) {
        if (root.console && typeof root.console.table === "function") root.console.table(data);
        return undefined;
      },
      clear() {
        emitCdpOut({ method: "Console.messagesCleared", params: {} });
        return undefined;
      },
      help() {
        return HELP_TEXT;
      }
    };
  }

  function looksLikeObjectLiteral(expr) {
    const t = expr.trim();
    if (!(t.startsWith("{") && t.endsWith("}"))) return false;
    // Heuristic: statements contain `;`, `var `, `let `, `const `, `return `, `if(`, `for(`
    return !/(;\s*|\b(?:var|let|const|return|throw|if|for|while|function)\b)/.test(t);
  }

  function runMainWorldEval(rawExpr, includeCommandLineAPI) {
    const trimmed = String(rawExpr == null ? "" : rawExpr).trim();
    if (!trimmed) return undefined;
    if (trimmed === "help" || trimmed === "help()") return HELP_TEXT;
    if (trimmed === "clear()") {
      emitCdpOut({ method: "Console.messagesCleared", params: {} });
      return undefined;
    }

    const helpers = includeCommandLineAPI !== false ? buildConsoleHelpers() : null;
    const saved = {};
    const names = helpers ? Object.keys(helpers) : [];
    if (helpers) {
      for (const name of names) {
        if (Object.prototype.hasOwnProperty.call(root, name)) {
          saved[name] = { had: true, desc: Object.getOwnPropertyDescriptor(root, name) };
        } else {
          saved[name] = { had: false };
        }
        try {
          Object.defineProperty(root, name, {
            configurable: true,
            get: () => helpers[name]
          });
        } catch (_) {}
      }
    }

    try {
      const indirectEval = (0, eval);
      if (looksLikeObjectLiteral(trimmed)) {
        return indirectEval(`(${trimmed})`);
      }
      try {
        return indirectEval(trimmed);
      } catch (firstErr) {
        // Retry wrapped in parens for expression forms like `a = 1, b = 2` or `{a:1}` with semicolons
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
          return indirectEval(`(${trimmed})`);
        }
        throw firstErr;
      }
    } finally {
      if (helpers) {
        for (const name of names) {
          try {
            if (saved[name].had && saved[name].desc) {
              Object.defineProperty(root, name, saved[name].desc);
            } else {
              delete root[name];
            }
          } catch (_) {}
        }
      }
    }
  }

  function handleRuntimeEvaluate(msg) {
    const params = msg.params || {};
    const expr = params.expression;
    const generatePreview = Boolean(params.generatePreview !== false);
    const byValue = Boolean(params.returnByValue);
    const awaitPromise = Boolean(params.awaitPromise);
    const includeApi = params.includeCommandLineAPI !== false;

    try {
      const value = runMainWorldEval(expr, includeApi);
      if (awaitPromise && value && typeof value.then === "function") {
        Promise.resolve(value).then(
          (resolved) => {
            emitCdpOut({
              id: msg.id,
              result: { result: toRemoteObject(resolved, generatePreview, byValue) }
            });
          },
          (reason) => {
            emitCdpOut(formatException(reason, msg.id));
          }
        );
        return;
      }
      emitCdpOut({
        id: msg.id,
        result: { result: toRemoteObject(value, generatePreview, byValue) }
      });
    } catch (err) {
      emitCdpOut(formatException(err, msg.id));
    }
  }

  function handleRuntimeGetProperties(msg) {
    const params = msg.params || {};
    const objId = params.objectId;
    const ownOnly = Boolean(params.ownProperties);
    const target = objRegistry.get(objId);
    if (target === undefined || target === null) {
      emitCdpOut({ id: msg.id, result: { result: [], internalProperties: [] } });
      return;
    }

    const result = [];
    const seenKeys = new Set();
    let proto = target;
    let depth = 0;
    const maxDepth = ownOnly ? 1 : 2;
    while (proto && depth < maxDepth) {
      let names = [];
      try {
        names = Object.getOwnPropertyNames(proto);
      } catch (_) {}
      for (const name of names) {
        if (seenKeys.has(name)) continue;
        seenKeys.add(name);
        if (result.length >= 120) break;
        try {
          const desc = Object.getOwnPropertyDescriptor(proto, name);
          if (!desc) continue;
          const entry = {
            name,
            configurable: Boolean(desc.configurable),
            enumerable: Boolean(desc.enumerable),
            isOwn: depth === 0
          };
          if ("value" in desc) {
            entry.writable = Boolean(desc.writable);
            entry.value = toRemoteObject(desc.value, false, false);
          } else {
            if (desc.get) entry.get = toRemoteObject(desc.get, false, false);
            if (desc.set) entry.set = toRemoteObject(desc.set, false, false);
            // Safely evaluate own getter only for lightweight scalars/nodes
            if (depth === 0 && typeof desc.get === "function") {
              try {
                entry.value = toRemoteObject(desc.get.call(target), false, false);
              } catch (_) {}
            }
          }
          result.push(entry);
        } catch (_) {}
      }
      proto = Object.getPrototypeOf(proto);
      depth++;
    }
    emitCdpOut({ id: msg.id, result: { result } });
  }

  function interceptCdpMessage(rawPayload) {
    let parsed;
    try {
      parsed = typeof rawPayload === "string" ? JSON.parse(rawPayload) : rawPayload;
    } catch (_) {
      return false;
    }
    if (!parsed || typeof parsed !== "object" || !parsed.method) return false;

    if (parsed.method === "Runtime.evaluate") {
      handleRuntimeEvaluate(parsed);
      return true;
    }
    if (parsed.method === "Runtime.getProperties") {
      handleRuntimeGetProperties(parsed);
      return true;
    }
    return false;
  }

  function dispatchCdpMessage(rawPayload) {
    if (!rawPayload) return;
    // Always intercept Runtime.evaluate & Runtime.getProperties BEFORE chobitsu!
    if (interceptCdpMessage(rawPayload)) return;

    if (!cdpBound || !root.chobitsu) {
      if (pendingIncoming.length < 200) {
        pendingIncoming.push(rawPayload);
      }
      return;
    }
    try {
      root.chobitsu.sendRawMessage(
        typeof rawPayload === "string" ? rawPayload : JSON.stringify(rawPayload)
      );
    } catch (err) {
      try {
        const parsed = typeof rawPayload === "string" ? JSON.parse(rawPayload) : rawPayload;
        if (parsed && parsed.id != null) {
          emitCdpOut(formatException(err, parsed.id));
        }
      } catch (_) {}
    }
  }

  // Expose internal helper for unit tests in Node (no side effects in browsers)
  root.__SRK_PAGE_BRIDGE_TEST__ = {
    dispatchCdpMessage,
    runMainWorldEval,
    toRemoteObject,
    cleanStack,
    setLastNode: (n) => { lastInspectedNode = n; }
  };

  if (typeof root.addEventListener === "function") {
    root.addEventListener("message", (event) => {
      if (event.source !== root || !event.data || typeof event.data !== "object") return;
      if (event.data.__agniCdpIn) {
        dispatchCdpMessage(event.data.payload);
      }
    });
  }

  function bindChobitsu(attemptsLeft) {
    if (!root.chobitsu) {
      if (attemptsLeft > 0) {
        setTimeout(() => bindChobitsu(attemptsLeft - 1), 40);
      }
      return;
    }
    if (cdpBound) return;
    cdpBound = true;

    root.chobitsu.setOnMessage((message) => {
      emitCdpOut(message);
    });

    root.postMessage({ __agniCdpReady: true, url: root.location ? root.location.href : "" }, "*");

    while (pendingIncoming.length > 0) {
      dispatchCdpMessage(pendingIncoming.shift());
    }
  }

  if (typeof root.location !== "undefined") {
    bindChobitsu(125);
  }
})();
