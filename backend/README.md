# BY IM Pay Backend — v1.1 Sandbox

## Status
This is a **development sandbox backend**, not a live QRIS processor. It uses in-memory storage and a demo QR payload. It cannot receive, route, settle, or transfer real money.

## Requirements
- Node.js 20+
- npm

## Run locally
```bash
cp .env.example .env
npm install
npm test
npm run dev
```
API defaults to `http://localhost:8080`.

## Endpoints
- `GET /health` — health check.
- `POST /api/payments` — create a sandbox order. JSON: `{"amount":10000}`. Optional `Idempotency-Key` header (8-100 chars) prevents duplicate orders. Orders expire after 15 minutes.
- `GET /api/payments` — list local demo payments.
- `GET /api/payments/:id` — get payment state.
- `POST /api/dev/payments/:id/settle` — local-only fake settlement, enabled only when `NODE_ENV` is not production and `ENABLE_DEMO_SETTLEMENT=true`.

The `settle` route is not a provider webhook and must never be exposed in production.

## Production integration is not implemented
Before real QRIS:
1. Merchant must be approved by a licensed payment provider/acquirer.
2. Select the provider and confirm its current merchant onboarding requirements.
3. Implement provider-specific QRIS creation on the backend only.
4. Verify provider webhook signatures using the provider's current official documentation.
5. Query/verify transaction status server-side and make updates idempotent.
6. Replace in-memory storage with PostgreSQL and migrations.
7. Add authentication, authorization, audit logs, rate limits, monitoring, and secret management.
8. Run provider sandbox tests and obtain production approval.

Never put provider Server Key/Secret Key, PIN, OTP, or wallet credentials in the Android app.
