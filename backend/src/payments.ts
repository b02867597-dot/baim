import { randomUUID } from "node:crypto";
import { paymentStore } from "./store";
import type { Payment } from "./types";

// Aturan transaksi sandbox, terpisah dari HTTP agar mudah diuji.
export const TTL_MS = 15 * 60 * 1000;
const idempotencyKeys = new Map<string, string>(); // key -> payment id

export class PaymentError extends Error {
  constructor(public status: number, public code: string) {
    super(code);
  }
}

function refresh(payment: Payment, now: number): Payment {
  if (payment.status !== "pending" || now < Date.parse(payment.expiresAt)) return payment;
  return paymentStore.update({ ...payment, status: "expired", updatedAt: new Date(now).toISOString() });
}

export function getPayment(id: string, now = Date.now()): Payment {
  const payment = paymentStore.get(id);
  if (!payment) throw new PaymentError(404, "PAYMENT_NOT_FOUND");
  return refresh(payment, now);
}

export function listPayments(now = Date.now()): Payment[] {
  return paymentStore.list().map((p) => refresh(p, now));
}

export function createPayment(amount: unknown, key?: string, now = Date.now()) {
  if (typeof amount !== "number" || !Number.isSafeInteger(amount) || amount < 1000 || amount > 100_000_000) {
    throw new PaymentError(400, "INVALID_AMOUNT");
  }
  if (key !== undefined && (key.length < 8 || key.length > 100)) {
    throw new PaymentError(400, "INVALID_IDEMPOTENCY_KEY");
  }

  const existingId = key ? idempotencyKeys.get(key) : undefined;
  if (existingId) {
    const existing = getPayment(existingId, now);
    if (existing.amount !== amount) throw new PaymentError(409, "IDEMPOTENCY_KEY_REUSED");
    return { payment: existing, created: false };
  }

  const id = randomUUID();
  const orderId = `BYIM-${id}`;
  const createdAt = new Date(now).toISOString();
  const payment = paymentStore.create({
    id,
    orderId,
    amount,
    currency: "IDR",
    status: "pending",
    mode: "sandbox",
    qrPayload: `byimpay-demo://payment?order=${orderId}&amount=${amount}&mode=sandbox`,
    createdAt,
    updatedAt: createdAt,
    expiresAt: new Date(now + TTL_MS).toISOString()
  });
  if (key) idempotencyKeys.set(key, id);
  return { payment, created: true };
}

export function settlePayment(id: string, now = Date.now()): Payment {
  const payment = getPayment(id, now);
  if (payment.status !== "pending") throw new PaymentError(409, "INVALID_STATE");
  return paymentStore.update({ ...payment, status: "paid", updatedAt: new Date(now).toISOString() });
}
