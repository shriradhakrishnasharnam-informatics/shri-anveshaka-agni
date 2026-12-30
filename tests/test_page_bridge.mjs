/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import vm from "node:vm";

const bridgePath = path.resolve(
  path.dirname(new URL(import.meta.url).pathname),
  "../android/app/src/main/assets/extensions/shriradhakrishna-devtools-agent/page-bridge.js"
);
const code = fs.readFileSync(bridgePath, "utf8");

const emitted = [];
const sandboxConsoleLogs = [];

const sandbox = {
  console: {
    log: (...args) => { sandboxConsoleLogs.push(args.join(" ")); },
    dir: () => {},
    table: () => {}
  },
  document: {
    title: "Shriradhakrishna Test Page",
    querySelector: (sel) => (sel === "a" ? { tagName: "A", id: "first" } : null),
    querySelectorAll: (sel) => (sel === "a" ? [{ id: "a1" }, { id: "a2" }, { id: "a3" }] : [])
  },
  location: { href: "https://example.org/test" },
  postMessage: (msg) => {
    if (msg && msg.__agniCdpOut) {
      const parsed = typeof msg.payload === "string" ? JSON.parse(msg.payload) : msg.payload;
      emitted.push(parsed);
    }
  },
  chobitsu: {
    setOnMessage: () => {},
    sendRawMessage: () => {}
  },
  setTimeout,
  clearTimeout,
  Promise,
  Object,
  Array,
  JSON,
  Error,
  WeakSet,
  Map
};
sandbox.globalThis = sandbox;
sandbox.window = sandbox;
sandbox.self = sandbox;

vm.createContext(sandbox);
vm.runInContext(code, sandbox);

const bridge = sandbox.__SRK_PAGE_BRIDGE_TEST__;
assert.ok(bridge, "Expected __SRK_PAGE_BRIDGE_TEST__ export");

async function evalExpr(id, expression, opts = {}) {
  emitted.length = 0;
  bridge.dispatchCdpMessage({
    id,
    method: "Runtime.evaluate",
    params: { expression, ...opts }
  });
  // Allow async awaitPromise ticks to flush
  await new Promise((r) => setTimeout(r, 15));
  const reply = emitted.find((m) => m.id === id);
  assert.ok(reply, `Expected CDP reply for id=${id} (${expression})`);
  return reply;
}

const tests = [];
async function check(name, fn) {
  await fn();
  tests.push(name);
}

await check("help()", async () => {
  const r = await evalExpr(1, "help()");
  assert.equal(r.result.result.type, "string");
  assert.match(r.result.result.value, /Shriradhakrishna DevTools/);
});

await check("1+1", async () => {
  const r = await evalExpr(2, "1+1");
  assert.equal(r.result.result.type, "number");
  assert.equal(r.result.result.value, 2);
});

await check("document.title", async () => {
  const r = await evalExpr(3, "document.title");
  assert.equal(r.result.result.value, "Shriradhakrishna Test Page");
});

await check("location.href", async () => {
  const r = await evalExpr(4, "location.href");
  assert.equal(r.result.result.value, "https://example.org/test");
});

await check('console.log("Jai Shriradhakrishna")', async () => {
  const r = await evalExpr(5, 'console.log("Jai Shriradhakrishna")');
  assert.equal(r.result.result.type, "undefined");
  assert.deepEqual(sandboxConsoleLogs, ["Jai Shriradhakrishna"]);
});

await check("({a:1,b:[2,3]}) and bare {a:1,b:[2,3]}", async () => {
  const r1 = await evalExpr(6, "({a:1,b:[2,3]})", { returnByValue: true });
  assert.deepEqual(r1.result.result.value, { a: 1, b: [2, 3] });
  const r2 = await evalExpr(7, "{a:1,b:[2,3]}", { returnByValue: true });
  assert.deepEqual(r2.result.result.value, { a: 1, b: [2, 3] });
});

await check('document.querySelectorAll("a").length', async () => {
  const r = await evalExpr(8, 'document.querySelectorAll("a").length');
  assert.equal(r.result.result.value, 3);
});

await check('Promise.resolve("ok") with awaitPromise', async () => {
  const r = await evalExpr(9, 'Promise.resolve("ok")', { awaitPromise: true });
  assert.equal(r.result.result.value, "ok");
});

await check("nonExistentVar throws ReferenceError cleanly", async () => {
  const r = await evalExpr(10, "nonExistentVar");
  assert.ok(r.result.exceptionDetails, "Expected exceptionDetails");
  assert.equal(r.result.exceptionDetails.exception.className, "ReferenceError");
});

await check("circular object does not crash serialization + getProperties", async () => {
  const r = await evalExpr(11, "const c = { label: 'radha' }; c.self = c; c;");
  const oid = r.result.result.objectId;
  assert.ok(oid, "Expected objectId handle for circular object");
  emitted.length = 0;
  bridge.dispatchCdpMessage({
    id: 12,
    method: "Runtime.getProperties",
    params: { objectId: oid, ownProperties: true }
  });
  const propReply = emitted.find((m) => m.id === 12);
  assert.ok(propReply, "Expected Runtime.getProperties reply");
  assert.ok(Array.isArray(propReply.result.result));
  assert.ok(propReply.result.result.some((p) => p.name === "label"));
});

await check("cleanStack strips internal moz-extension bridge frames", async () => {
  const dirty = [
    "ReferenceError: x is not defined",
    "    at <anonymous>:1:1",
    "    at eval (moz-extension://abc/chobitsu.js:99:12)",
    "    at run (moz-extension://abc/page-bridge.js:210:5)",
    "    at userFn (https://example.org/app.js:42:7)"
  ].join("\n");
  const cleaned = bridge.cleanStack(dirty);
  assert.ok(!cleaned.includes("chobitsu.js"));
  assert.ok(!cleaned.includes("page-bridge.js"));
  assert.ok(cleaned.includes("example.org/app.js"));
});

console.log(`PASS: ${tests.length}/${tests.length} page-bridge tests succeeded.`);
for (const name of tests) console.log(`  ✓ ${name}`);
