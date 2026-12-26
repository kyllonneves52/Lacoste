CREATE TABLE IF NOT EXISTS execution_logs (
  id BIGSERIAL PRIMARY KEY,
  order_id UUID REFERENCES orders(id) ON DELETE CASCADE,
  device_id TEXT REFERENCES devices(id) ON DELETE SET NULL,
  source TEXT NOT NULL,
  stage TEXT NOT NULL,
  level TEXT NOT NULL DEFAULT 'info' CHECK (level IN ('debug','info','warning','error')),
  message TEXT NOT NULL,
  detail JSONB NOT NULL DEFAULT '{}'::jsonb,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS execution_logs_order_created_idx ON execution_logs(order_id, created_at DESC);
CREATE INDEX IF NOT EXISTS execution_logs_device_created_idx ON execution_logs(device_id, created_at DESC);
CREATE INDEX IF NOT EXISTS execution_logs_stage_created_idx ON execution_logs(stage, created_at DESC);
