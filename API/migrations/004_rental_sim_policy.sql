-- Compatibilidade de aluguer/associação baseada no sistema original do Lacoste.zip.
ALTER TABLE devices ADD COLUMN IF NOT EXISTS license_key TEXT;
ALTER TABLE devices ADD COLUMN IF NOT EXISTS license_expires_at TIMESTAMPTZ;
ALTER TABLE devices ADD COLUMN IF NOT EXISTS license_request_id TEXT;
ALTER TABLE devices ADD COLUMN IF NOT EXISTS slot INTEGER;
ALTER TABLE devices ADD COLUMN IF NOT EXISTS device_role TEXT NOT NULL DEFAULT 'transfer';
ALTER TABLE devices ADD COLUMN IF NOT EXISTS device_token TEXT;
CREATE TABLE IF NOT EXISTS license_requests (
  id TEXT PRIMARY KEY,
  license_key TEXT NOT NULL,
  android_id TEXT NOT NULL,
  model TEXT,
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending','approved','rejected','expired')),
  days INTEGER,
  requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  approved_at TIMESTAMPTZ,
  expires_at TIMESTAMPTZ,
  device_token TEXT,
  rejection_reason TEXT,
  device_role TEXT NOT NULL DEFAULT 'auto',
  group_id TEXT,
  mode TEXT,
  verification_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  package_name TEXT,
  version_code TEXT,
  version_name TEXT,
  manufacturer TEXT,
  app_type TEXT,
  platform TEXT
);
CREATE INDEX IF NOT EXISTS license_requests_status_idx ON license_requests(status,requested_at DESC);
CREATE INDEX IF NOT EXISTS license_requests_android_idx ON license_requests(android_id,requested_at DESC);
CREATE INDEX IF NOT EXISTS devices_license_idx ON devices(license_key,status,slot);

-- Telemetria de SIM usada pelo modo automático; o agente só escolhe quando há dados atuais.
CREATE TABLE IF NOT EXISTS device_sims (
  device_id TEXT NOT NULL REFERENCES devices(id) ON DELETE CASCADE,
  slot INTEGER NOT NULL CHECK (slot IN (1,2)),
  subscription_id INTEGER,
  carrier TEXT,
  available BOOLEAN NOT NULL DEFAULT TRUE,
  balance_mb INTEGER,
  daily_remaining INTEGER,
  failure_count INTEGER NOT NULL DEFAULT 0,
  success_count INTEGER NOT NULL DEFAULT 0,
  last_result TEXT,
  reported_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY(device_id,slot)
);
