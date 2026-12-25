import type { Payment } from "./types";

// Development-only in-memory store. Replace with PostgreSQL repository
// before deploying or handling real payment traffic.
const payments = new Map<string, Payment>();

export const paymentStore = {
  create(payment: Payment): Payment {
    payments.set(payment.id, payment);
    return payment;
  },
  get(id: string): Payment | undefined {
    return payments.get(id);
  },
  update(payment: Payment): Payment {
    payments.set(payment.id, payment);
    return payment;
  },
  list(): Payment[] {
    return [...payments.values()].sort((a, b) =>
      b.createdAt.localeCompare(a.createdAt)
    );
  }
};
