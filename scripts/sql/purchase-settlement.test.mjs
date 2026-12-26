import assert from "node:assert/strict";
import { test } from "node:test";
import { settlePurchase } from "../../supabase/functions/verify-play-purchase/settlement.ts";

function steps(overrides = {}) {
  const calls = [];
  const wrap = (name, fn) => async (...args) => {
    calls.push(name);
    return fn(...args);
  };
  return {
    calls,
    lookup: wrap("lookup", overrides.lookup ?? (async () => ({ purchaseState: 0, consumptionState: 0 }))),
    credit: wrap("credit", overrides.credit ?? (async () => ({ status: "verified", wallet: { crystals: 50 } }))),
    consume: wrap("consume", overrides.consume ?? (async () => {})),
  };
}

test("credits before consuming", async () => {
  const s = steps();
  const result = await settlePurchase(s);
  assert.deepEqual(s.calls, ["lookup", "credit", "consume"]);
  assert.deepEqual(result, { completed: true, status: "verified", wallet: { crystals: 50 }, consumed: true });
});

test("a failed credit leaves the purchase unconsumed", async () => {
  const s = steps({ credit: async () => { throw new Error("database is down"); } });
  await assert.rejects(settlePurchase(s), /database is down/);
  assert.deepEqual(s.calls, ["lookup", "credit"]);
});

test("a failed consume still returns the credited wallet", async () => {
  const s = steps({ consume: async () => { throw new Error("google is down"); } });
  const result = await settlePurchase(s);
  assert.equal(result.completed, true);
  assert.equal(result.consumed, false);
  assert.deepEqual(result.wallet, { crystals: 50 });
});

test("a repeated report finishes a consume that failed earlier", async () => {
  const s = steps({ credit: async () => ({ status: "already_verified", wallet: { crystals: 50 } }) });
  const result = await settlePurchase(s);
  assert.equal(result.status, "already_verified");
  assert.deepEqual(s.calls, ["lookup", "credit", "consume"]);
});

test("an already consumed purchase is not consumed again", async () => {
  const s = steps({ lookup: async () => ({ purchaseState: 0, consumptionState: 1 }) });
  assert.equal((await settlePurchase(s)).consumed, true);
  assert.deepEqual(s.calls, ["lookup", "credit"]);
});

test("pending and cancelled purchases are not credited", async () => {
  for (const purchaseState of [1, 2, undefined]) {
    const s = steps({ lookup: async () => ({ purchaseState }) });
    assert.deepEqual(await settlePurchase(s), { completed: false, purchaseState: purchaseState ?? null });
    assert.deepEqual(s.calls, ["lookup"]);
  }
});
