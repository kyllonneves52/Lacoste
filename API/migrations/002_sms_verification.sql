-- Integração SMS/LC Verification para PostgreSQL central do LACOSTE AUTO.
ALTER TABLE orders DROP CONSTRAINT IF EXISTS orders_status_check;
ALTER TABLE orders ADD CONSTRAINT orders_status_check CHECK (status IN ('created','payment_pending','waiting_verification','paid','queued','sent','received','running','completed','failed','uncertain','cancelled'));
ALTER TABLE orders ADD COLUMN IF NOT EXISTS payment_id TEXT;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS type TEXT;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS number TEXT;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS quantity_mb INTEGER;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS value_mt NUMERIC(14,2);
ALTER TABLE orders ADD COLUMN IF NOT EXISTS source TEXT;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS device_android_id TEXT;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS bot_group_id TEXT;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS parent_order_id UUID REFERENCES orders(id) ON DELETE CASCADE;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS part_number INTEGER NOT NULL DEFAULT 1;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS total_parts INTEGER NOT NULL DEFAULT 1;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS fail_reason TEXT;
CREATE INDEX IF NOT EXISTS orders_payment_id_idx ON orders(payment_id);
CREATE INDEX IF NOT EXISTS orders_sms_device_idx ON orders(device_android_id,status);
CREATE INDEX IF NOT EXISTS orders_parent_idx ON orders(parent_order_id);

ALTER TABLE devices ADD COLUMN IF NOT EXISTS fcm_token TEXT;
CREATE TABLE IF NOT EXISTS verification_devices (
  id TEXT PRIMARY KEY, device_id TEXT NOT NULL UNIQUE, token TEXT NOT NULL UNIQUE,
  fcm_token TEXT, mb_android_id TEXT, status TEXT NOT NULL DEFAULT 'pending',
  last_seen TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS payment_verification_configs (
  group_id TEXT PRIMARY KEY, mode TEXT NOT NULL DEFAULT 'off',
  verification_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  verification_device_id TEXT REFERENCES verification_devices(id), updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS payment_verifications (
  id TEXT PRIMARY KEY, order_id UUID NOT NULL UNIQUE REFERENCES orders(id) ON DELETE CASCADE,
  group_id TEXT, reference TEXT NOT NULL, expected_provider TEXT NOT NULL DEFAULT 'todos',
  provider TEXT, expected_payment_id TEXT NOT NULL, amount_mt NUMERIC(14,2) NOT NULL,
  expected_amount NUMERIC(14,2) NOT NULL, sms_text TEXT, sms_sender TEXT,
  received_at TIMESTAMPTZ, expires_at TIMESTAMPTZ NOT NULL,
  verification_device_id TEXT REFERENCES verification_devices(id), status TEXT NOT NULL DEFAULT 'pending',
  failure_reason TEXT, verified_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS payment_verifications_match_idx ON payment_verifications(status,expected_payment_id,expires_at);
CREATE TABLE IF NOT EXISTS verification_inbox (
  id TEXT PRIMARY KEY, payment_id TEXT NOT NULL, amount_mt NUMERIC(14,2) NOT NULL,
  provider TEXT NOT NULL, sms_text TEXT NOT NULL, sms_sender TEXT,
  verification_device_id TEXT REFERENCES verification_devices(id), event_id TEXT UNIQUE,
  received_at TIMESTAMPTZ NOT NULL DEFAULT now(), expires_at TIMESTAMPTZ NOT NULL,
  matched_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS verification_inbox_match_idx ON verification_inbox(payment_id,amount_mt,expires_at) WHERE matched_at IS NULL;
