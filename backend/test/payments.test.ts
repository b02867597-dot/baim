import { test } from "node:test";
import assert from "node:assert/strict";
import { createPayment, getPayment, settlePayment, TTL_MS } from "../src/payments";

test("nominal tidak valid ditolak", () => {
  for (const bad of [999, 100_000_001, 1000.5, "1000", undefined]) {
    assert.throws(() => createPayment(bad), /INVALID_AMOUNT/);
  }
});

test("idempotency key tidak menggandakan order", () => {
  const a = createPayment(5000, "kunci-0001");
  const b = createPayment(5000, "kunci-0001");
  assert.equal(a.payment.id, b.payment.id);
  assert.equal(b.created, false);
  assert.throws(() => createPayment(6000, "kunci-0001"), /IDEMPOTENCY_KEY_REUSED/);
});

test("settle hanya sekali", () => {
  const { payment } = createPayment(5000);
  assert.equal(settlePayment(payment.id).status, "paid");
  assert.throws(() => settlePayment(payment.id), /INVALID_STATE/);
});

test("kedaluwarsa setelah 15 menit", () => {
  const { payment } = createPayment(5000, undefined, 0);
  assert.equal(getPayment(payment.id, TTL_MS - 1).status, "pending");
  assert.equal(getPayment(payment.id, TTL_MS).status, "expired");
  assert.throws(() => settlePayment(payment.id, TTL_MS), /INVALID_STATE/);
});
