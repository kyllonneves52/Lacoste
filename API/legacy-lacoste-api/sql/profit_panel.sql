-- LC Verification / Lacoste Auto: tabela financeira partilhada
CREATE TABLE IF NOT EXISTS profit_packages (
  mb INTEGER PRIMARY KEY,
  profit_mt REAL NOT NULL DEFAULT 0,
  updated_at TEXT
);
CREATE TABLE IF NOT EXISTS profit_entries (
  id TEXT PRIMARY KEY,
  order_id TEXT NOT NULL UNIQUE,
  group_id TEXT,
  package_mb INTEGER NOT NULL,
  profit_mt REAL NOT NULL,
  amount_mt REAL DEFAULT 0,
  reference TEXT,
  created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_profit_entries_created ON profit_entries(created_at);
CREATE INDEX IF NOT EXISTS idx_profit_entries_group ON profit_entries(group_id,created_at);
