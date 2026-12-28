-- Índices para a fila/status do bot e pesquisas do app.
CREATE INDEX IF NOT EXISTS orders_status_created_idx
  ON orders(status, created_at DESC);
CREATE INDEX IF NOT EXISTS orders_group_status_created_idx
  ON orders(bot_group_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS orders_payload_group_status_created_idx
  ON orders((payload->>'groupId'), status, created_at DESC);
CREATE INDEX IF NOT EXISTS orders_device_status_created_idx
  ON orders(device_android_id, status, created_at ASC);
CREATE INDEX IF NOT EXISTS payment_verifications_order_status_idx
  ON payment_verifications(order_id, status, expires_at);
