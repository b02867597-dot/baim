import express, { Request, Response, NextFunction } from "express";
import { createPayment, getPayment, listPayments, settlePayment, PaymentError } from "./payments";

const app = express();
const port = Number(process.env.PORT ?? 8080);
// Belum ada autentikasi, jadi default hanya menerima koneksi dari komputer sendiri.
const host = process.env.HOST ?? "127.0.0.1";
const isProduction = process.env.NODE_ENV === "production";
const demoSettlementEnabled =
  !isProduction && process.env.ENABLE_DEMO_SETTLEMENT === "true";

app.disable("x-powered-by");
app.use(express.json({ limit: "32kb" }));

app.use((_req: Request, res: Response, next: NextFunction) => {
  res.setHeader("X-Content-Type-Options", "nosniff");
  res.setHeader("Cache-Control", "no-store");
  next();
});

app.get("/health", (_req, res) => {
  res.json({ ok: true, service: "by-im-pay-api", mode: "sandbox" });
});

app.post("/api/payments", (req: Request, res: Response) => {
  const { payment, created } = createPayment(req.body?.amount, req.get("Idempotency-Key"));
  res.status(created ? 201 : 200).json({
    payment,
    notice: "SIMULASI SAJA — bukan QRIS dan tidak dapat menerima uang."
  });
});

app.get("/api/payments", (_req, res) => {
  res.json({ payments: listPayments() });
});

app.get("/api/payments/:id", (req, res) => {
  res.json({ payment: getPayment(req.params.id) });
});

// Hanya untuk demo lokal. Bukan webhook provider dan tidak boleh aktif di production.
app.post("/api/dev/payments/:id/settle", (req, res) => {
  if (!demoSettlementEnabled) {
    res.status(404).json({ error: "NOT_FOUND" });
    return;
  }
  res.json({
    payment: settlePayment(req.params.id),
    notice: "STATUS PAID INI HANYA SIMULASI LOKAL. Tidak ada uang yang berpindah."
  });
});

app.use((_req, res) => res.status(404).json({ error: "ROUTE_NOT_FOUND" }));

app.use((err: Error, _req: Request, res: Response, _next: NextFunction) => {
  if (err instanceof PaymentError) {
    res.status(err.status).json({ error: err.code });
    return;
  }
  if ((err as { type?: string }).type === "entity.parse.failed") {
    res.status(400).json({ error: "INVALID_JSON" });
    return;
  }
  // Do not expose stack traces or secrets to clients.
  console.error("Request error:", err.message);
  res.status(500).json({ error: "INTERNAL_SERVER_ERROR" });
});

app.listen(port, host, () => {
  console.log(`BY IM Pay sandbox API listening on port ${port}`);
  console.log(`Demo settlement enabled: ${demoSettlementEnabled}`);
});
