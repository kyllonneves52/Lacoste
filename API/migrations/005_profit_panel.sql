CREATE TABLE IF NOT EXISTS profit_packages (
  mb INTEGER PRIMARY KEY CHECK (mb > 0),
  profit_mt NUMERIC(14,2) NOT NULL CHECK (profit_mt >= 0),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS profit_entries (
  id TEXT PRIMARY KEY,
  order_id UUID NOT NULL UNIQUE REFERENCES orders(id) ON DELETE CASCADE,
  device_id TEXT REFERENCES devices(id) ON DELETE SET NULL,
  group_id TEXT,
  package_mb INTEGER NOT NULL,
  profit_mt NUMERIC(14,2) NOT NULL,
  amount_mt NUMERIC(14,2) NOT NULL DEFAULT 0,
  reference TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS profit_entries_device_created_idx ON profit_entries(device_id, created_at DESC);
