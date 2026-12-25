export type PaymentStatus = "pending" | "paid" | "expired" | "failed";

export interface Payment {
  id: string;
  orderId: string;
  amount: number;
  currency: "IDR";
  status: PaymentStatus;
  mode: "sandbox";
  qrPayload: string;
  createdAt: string;
  updatedAt: string;
  expiresAt: string;
}
