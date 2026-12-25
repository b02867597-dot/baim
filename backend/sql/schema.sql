-- PostgreSQL starting schema. Apply migrations before using a database.
CREATE TYPE payment_status AS ENUM ('pending', 'paid', 'expired', 'failed');

CREATE TABLE payments (
  id UUID PRIMARY KEY,
  order_id VARCHAR(80) NOT NULL UNIQUE,
  provider_reference VARCHAR(120) UNIQUE,
  amount BIGINT NOT NULL CHECK (amount >= 1000),
  currency CHAR(3) NOT NULL DEFAULT 'IDR',
  status payment_status NOT NULL DEFAULT 'pending',
  provider VARCHAR(40),
  mode VARCHAR(12) NOT NULL CHECK (mode IN ('sandbox', 'production')),
  qr_payload TEXT,
  idempotency_key VARCHAR(100) UNIQUE,
  expires_at TIMESTAMPTZ NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX payments_created_at_idx ON payments (created_at DESC);
CREATE INDEX payments_status_idx ON payments (status);
