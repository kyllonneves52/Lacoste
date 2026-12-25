const { query } = require('./db');

async function exec(sql) { await query(sql); return true; }

async function column(table, name, definition) {
  return exec(`ALTER TABLE ${table} ADD COLUMN IF NOT EXISTS ${name} ${definition}`);
}

async function runMigrations() {
  const tables = [
    `CREATE TABLE IF NOT EXISTS license_requests (id TEXT PRIMARY KEY)`,
    `CREATE TABLE IF NOT EXISTS devices (android_id TEXT PRIMARY KEY)`,
    `CREATE TABLE IF NOT EXISTS verification_devices (id TEXT PRIMARY KEY)`,
    `CREATE TABLE IF NOT EXISTS payment_verification_configs (group_id TEXT PRIMARY KEY)`,
    `CREATE TABLE IF NOT EXISTS payment_verifications (id TEXT PRIMARY KEY)`,
    `CREATE TABLE IF NOT EXISTS orders (id TEXT PRIMARY KEY)`,
    `CREATE TABLE IF NOT EXISTS bot_group_devices (group_id TEXT PRIMARY KEY)`,
    `CREATE TABLE IF NOT EXISTS verification_inbox (id TEXT PRIMARY KEY)`,
    `CREATE TABLE IF NOT EXISTS authorized_users (id BIGSERIAL PRIMARY KEY)`
  ];
  for (const q of tables) await exec(q);

  await exec(`CREATE TABLE IF NOT EXISTS order_events (
    id BIGSERIAL PRIMARY KEY,
    order_id TEXT NOT NULL,
    parent_order_id TEXT,
    event_type TEXT NOT NULL,
    from_status TEXT,
    to_status TEXT,
    actor TEXT NOT NULL DEFAULT 'system',
    source TEXT,
    detail JSONB,
    event_key TEXT UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
  )`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_order_events_order_created ON order_events(order_id,created_at)`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_order_events_parent_created ON order_events(parent_order_id,created_at)`);

  await exec(`CREATE TABLE IF NOT EXISTS order_diagnostics (
    id BIGSERIAL PRIMARY KEY, order_id TEXT NOT NULL, parent_order_id TEXT,
    stage TEXT NOT NULL, code TEXT NOT NULL, severity TEXT NOT NULL DEFAULT 'error',
    message TEXT NOT NULL DEFAULT '', source TEXT NOT NULL DEFAULT 'api', actor TEXT NOT NULL DEFAULT 'system',
    context JSONB, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
  )`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_order_diagnostics_order_created ON order_diagnostics(order_id,created_at DESC)`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_order_diagnostics_parent_created ON order_diagnostics(parent_order_id,created_at DESC)`);

  await exec(`CREATE TABLE IF NOT EXISTS order_recovery_jobs (
    id BIGSERIAL PRIMARY KEY, order_id TEXT NOT NULL, parent_order_id TEXT,
    reason TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'open', source TEXT NOT NULL DEFAULT 'system',
    resolution TEXT, resolved_by TEXT, resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
  )`);
  await exec(`CREATE UNIQUE INDEX IF NOT EXISTS idx_order_recovery_open_order ON order_recovery_jobs(order_id) WHERE status='open'`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_order_recovery_status_created ON order_recovery_jobs(status,created_at DESC)`);

  // Columns used by the current API. Existing columns are harmlessly skipped.
  const cols = [
    ['license_requests','license_key','TEXT'],['license_requests','android_id','TEXT'],['license_requests','model','TEXT'],
    ['license_requests','status',"TEXT DEFAULT 'pending'"],['license_requests','days','INTEGER'],['license_requests','requested_at','TIMESTAMPTZ'],
    ['license_requests','approved_at','TIMESTAMPTZ'],['license_requests','expires_at','TIMESTAMPTZ'],['license_requests','device_token','TEXT'],
    ['license_requests','rejection_reason','TEXT'],['license_requests','device_role',"TEXT DEFAULT 'auto'"],['license_requests','group_id','TEXT'],
    ['license_requests','mode','TEXT'],['license_requests','verification_enabled','INTEGER DEFAULT 0'],['license_requests','lc_code','TEXT'],
    ['license_requests','package_name','TEXT'],['license_requests','version_code','TEXT'],['license_requests','version_name','TEXT'],
    ['license_requests','manufacturer','TEXT'],['license_requests','app_type','TEXT'],['license_requests','token','TEXT'],['license_requests','platform','TEXT'],
    ['devices','device_id','TEXT'],['devices','model','TEXT'],['devices','status',"TEXT DEFAULT 'pending'"],['devices','license_request_id','TEXT'],
    ['devices','license_key','TEXT'],['devices','token','TEXT'],['devices','device_token','TEXT'],['devices','license_expires_at','TIMESTAMPTZ'],
    ['devices','last_seen','TIMESTAMPTZ'],['devices','sim_active','INTEGER DEFAULT 1'],['devices','communication_active','INTEGER DEFAULT 1'],['devices','slot','INTEGER'],
    ['devices','fcm_token','TEXT'],['devices','fcm_updated_at','TIMESTAMPTZ'],['devices','mode','TEXT'],['devices','verification_enabled','INTEGER DEFAULT 0'],['devices','device_role',"TEXT DEFAULT 'transfer'"],
    ['verification_devices','device_id','TEXT'],['verification_devices','android_id','TEXT'],['verification_devices','license_key','TEXT'],['verification_devices','token','TEXT'],
    ['verification_devices','device_token','TEXT'],['verification_devices','platform',"TEXT DEFAULT 'android'"],['verification_devices','app_version','TEXT'],['verification_devices','os_version','TEXT'],
    ['verification_devices','brand','TEXT'],['verification_devices','manufacturer','TEXT'],['verification_devices','package_name','TEXT'],['verification_devices','version_code','TEXT'],
    ['verification_devices','version_name','TEXT'],['verification_devices','model','TEXT'],['verification_devices','status',"TEXT DEFAULT 'pending'"],['verification_devices','fcm_token','TEXT'],
    ['verification_devices','apns_token','TEXT'],['verification_devices','last_seen','TIMESTAMPTZ'],['verification_devices','created_at','TIMESTAMPTZ'],['verification_devices','updated_at','TIMESTAMPTZ'],
    ['verification_devices','mb_android_id','TEXT'],
    ['payment_verification_configs','group_id','TEXT'],['payment_verification_configs','mode',"TEXT DEFAULT 'todos'"],['payment_verification_configs','verification_enabled','INTEGER DEFAULT 0'],
    ['payment_verification_configs','verification_device_id','TEXT'],['payment_verification_configs','config','TEXT'],['payment_verification_configs','created_at','TIMESTAMPTZ'],['payment_verification_configs','updated_at','TIMESTAMPTZ'],
    ['payment_verification_configs','enabled','INTEGER DEFAULT 1'],['payment_verification_configs','reference_prefix','TEXT'],['payment_verification_configs','expected_amount','REAL'],
    ['payment_verifications','order_id','TEXT'],['payment_verifications','group_id','TEXT'],['payment_verifications','reference','TEXT DEFAULT \'\'' ],
    ['payment_verifications','expected_provider',"TEXT DEFAULT 'todos'"],['payment_verifications','provider','TEXT'],['payment_verifications','operator',"TEXT DEFAULT 'todos'"],
    ['payment_verifications','expected_payment_id','TEXT'],['payment_verifications','amount_mt','REAL DEFAULT 0'],['payment_verifications','expected_amount','REAL'],
    ['payment_verifications','expected_date','TEXT'],['payment_verifications','expected_time','TEXT'],['payment_verifications','status',"TEXT DEFAULT 'pending'"],['payment_verifications','expires_at','TIMESTAMPTZ'],
    ['payment_verifications','verification_device_id','TEXT'],['payment_verifications','sms_text','TEXT'],['payment_verifications','sms_sender','TEXT'],['payment_verifications','received_at','TIMESTAMPTZ'],
    ['payment_verifications','verified_at','TIMESTAMPTZ'],['payment_verifications','created_at','TIMESTAMPTZ'],['payment_verifications','updated_at','TIMESTAMPTZ'],['payment_verifications','failure_reason','TEXT'],
    ['orders','type','TEXT'],['orders','number','TEXT'],['orders','quantity_mb','INTEGER'],['orders','value_mt','REAL'],['orders','payment_id','TEXT'],['orders','payment_date','TEXT'],['orders','payment_time','TEXT'],
    ['orders','test_mode','INTEGER DEFAULT 0'],['orders','status',"TEXT DEFAULT 'pending'"],['orders','device_android_id','TEXT'],['orders','device_id','TEXT'],['orders','bot_group_id','TEXT'],['orders','created_at','TIMESTAMPTZ'],['orders','completed_at','TIMESTAMPTZ'],
    ['orders','fail_reason','TEXT'],['orders','source','TEXT'],['orders','parent_order_id','TEXT'],['orders','part_number','INTEGER'],['orders','total_parts','INTEGER'],['orders','cancelled_at','TIMESTAMPTZ'],['orders','mode','TEXT'],['orders','verification_enabled','INTEGER DEFAULT 0'],
    ['bot_group_devices','android_id','TEXT'],['bot_group_devices','device_id','TEXT'],['bot_group_devices','active','INTEGER DEFAULT 1'],['bot_group_devices','mode','TEXT'],['bot_group_devices','verification_enabled','INTEGER DEFAULT 0'],['bot_group_devices','created_at','TIMESTAMPTZ'],['bot_group_devices','updated_at','TIMESTAMPTZ'],
    ['authorized_users','whatsapp_number','TEXT'],['authorized_users','name','TEXT'],['authorized_users','active','INTEGER DEFAULT 1'],
    ['verification_inbox','payment_id','TEXT'],['verification_inbox','amount_mt','REAL'],['verification_inbox','provider','TEXT'],['verification_inbox','sms_text','TEXT'],['verification_inbox','sms_sender','TEXT'],['verification_inbox','verification_device_id','TEXT'],['verification_inbox','received_at','TIMESTAMPTZ'],['verification_inbox','expires_at','TIMESTAMPTZ'],['verification_inbox','matched_at','TIMESTAMPTZ']
  ];
  for (const [t,c,d] of cols) await column(t,c,d);

  // PostgreSQL indexes and constraints.
  // Garante índice parcial (só quando slot IS NOT NULL) — evita conflito com vários devices pending (slot NULL)
  await exec(`DROP INDEX IF EXISTS idx_devices_license_slot`);
  await exec(`CREATE UNIQUE INDEX IF NOT EXISTS idx_devices_license_slot ON devices(license_key, slot) WHERE slot IS NOT NULL`);

  // UNIQUE em group_id é obrigatório para ON CONFLICT(group_id) no associar.js
  // (tabelas criadas com PK em "id" antigas não têm constraint em group_id)
  await exec(`DROP INDEX IF EXISTS idx_payment_configs_group`);
  await exec(`CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_configs_group ON payment_verification_configs(group_id)`);

  const indexes = [
    `CREATE UNIQUE INDEX IF NOT EXISTS idx_verification_devices_platform_device ON verification_devices(platform,device_id)`,
    `CREATE INDEX IF NOT EXISTS idx_verification_devices_android_id ON verification_devices(android_id)`,
    `CREATE INDEX IF NOT EXISTS idx_verification_devices_mb_android_id ON verification_devices(mb_android_id)`,
    `CREATE INDEX IF NOT EXISTS idx_devices_device_id ON devices(device_id)`,
    `CREATE INDEX IF NOT EXISTS idx_devices_license ON devices(license_key)`,
    `CREATE INDEX IF NOT EXISTS idx_devices_fcm ON devices(fcm_token)`,
    `CREATE INDEX IF NOT EXISTS idx_license_requests_key ON license_requests(license_key)`,
    `CREATE INDEX IF NOT EXISTS idx_license_requests_android ON license_requests(android_id)`,
    `CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_verifications_order ON payment_verifications(order_id)`,
    `CREATE INDEX IF NOT EXISTS idx_payment_verifications_status ON payment_verifications(status,expires_at)`,
    `CREATE INDEX IF NOT EXISTS idx_orders_device_status ON orders(device_android_id,status)`,
    `CREATE INDEX IF NOT EXISTS idx_orders_group_status ON orders(bot_group_id,status)`,
    `CREATE INDEX IF NOT EXISTS idx_orders_parent ON orders(parent_order_id)`,
    `CREATE INDEX IF NOT EXISTS idx_bot_group_devices_android ON bot_group_devices(android_id)`,
    `CREATE UNIQUE INDEX IF NOT EXISTS idx_authorized_users_whatsapp ON authorized_users(whatsapp_number)`,
    `CREATE INDEX IF NOT EXISTS idx_verification_inbox_lookup ON verification_inbox(payment_id,amount_mt,provider,received_at)`,
    `CREATE INDEX IF NOT EXISTS idx_verification_inbox_expiry ON verification_inbox(expires_at)`
  ];
  for (const q of indexes) await exec(q);

  await exec(`CREATE TABLE IF NOT EXISTS profit_margins (android_id TEXT NOT NULL, quantity_mb INTEGER NOT NULL, lucro_mt DOUBLE PRECISION NOT NULL DEFAULT 0, updated_at TIMESTAMPTZ DEFAULT NOW(), PRIMARY KEY(android_id, quantity_mb))`);
  await exec(`CREATE TABLE IF NOT EXISTS pairing_codes (codigo TEXT PRIMARY KEY, android_id TEXT NOT NULL, numero TEXT, sessao TEXT, created_at TIMESTAMPTZ DEFAULT NOW(), used BOOLEAN DEFAULT FALSE)`);
  await exec(`CREATE TABLE IF NOT EXISTS bot_rental_audit (id BIGSERIAL PRIMARY KEY, license_request_id TEXT, android_id TEXT NOT NULL, actor_name TEXT NOT NULL DEFAULT 'Desconhecido', actor_jid TEXT NOT NULL DEFAULT '', actor_lid TEXT NOT NULL DEFAULT '', days INTEGER NOT NULL, approved_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), expires_at TIMESTAMPTZ, status TEXT NOT NULL DEFAULT 'active')`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_bot_rental_audit_approved ON bot_rental_audit(approved_at DESC)`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_bot_rental_audit_expiry ON bot_rental_audit(expires_at, status)`);

  // Convert legacy TEXT date columns to TIMESTAMPTZ (safe, idempotent).
  // Fixes "operator does not exist: text > timestamp with time zone".
  const dateColsToConvert = [
    ['license_requests', 'requested_at'],
    ['license_requests', 'approved_at'],
    ['license_requests', 'expires_at'],
    ['devices', 'license_expires_at'],
    ['devices', 'last_seen'],
    ['devices', 'fcm_updated_at'],
    ['verification_devices', 'last_seen'],
    ['verification_devices', 'created_at'],
    ['verification_devices', 'updated_at'],
    ['payment_verification_configs', 'created_at'],
    ['payment_verification_configs', 'updated_at'],
    ['payment_verifications', 'expires_at'],
    ['payment_verifications', 'received_at'],
    ['payment_verifications', 'verified_at'],
    ['payment_verifications', 'created_at'],
    ['payment_verifications', 'updated_at'],
    ['orders', 'created_at'],
    ['orders', 'completed_at'],
    ['orders', 'cancelled_at'],
    ['bot_group_devices', 'created_at'],
    ['bot_group_devices', 'updated_at'],
    ['verification_inbox', 'received_at'],
    ['verification_inbox', 'expires_at'],
    ['verification_inbox', 'matched_at']
  ];
  for (const [table, col] of dateColsToConvert) {
    await exec(`
      DO $$ BEGIN
        IF EXISTS (
          SELECT 1 FROM information_schema.columns
          WHERE table_schema = 'public' AND table_name = '${table}' AND column_name = '${col}' AND data_type = 'text'
        ) THEN
          ALTER TABLE ${table} ALTER COLUMN ${col} TYPE TIMESTAMPTZ USING (
            CASE
              WHEN ${col} IS NULL OR btrim(${col}) = '' THEN NULL
              ELSE ${col}::timestamptz
            END
          );
        END IF;
      END $$;
    `);
  }

  // Etapa J: registos comerciais centrais no PostgreSQL.
  await exec(`CREATE TABLE IF NOT EXISTS receipt_records (
    id TEXT PRIMARY KEY, group_id TEXT NOT NULL, sender_id TEXT NOT NULL,
    message_id TEXT, reference TEXT, normalized_reference TEXT,
    amount_mt NUMERIC(14,2), provider TEXT NOT NULL DEFAULT 'unknown',
    body TEXT NOT NULL DEFAULT '', status TEXT NOT NULL DEFAULT 'received',
    stage TEXT NOT NULL DEFAULT 'receipt_received', error_code TEXT, error_message TEXT,
    received_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb
  )`);
  await exec(`CREATE UNIQUE INDEX IF NOT EXISTS idx_receipt_message_group ON receipt_records(group_id,message_id) WHERE message_id IS NOT NULL AND message_id<>''`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_receipt_reference_group ON receipt_records(group_id,normalized_reference)`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_receipt_status_received ON receipt_records(status,received_at DESC)`);

  await exec(`CREATE TABLE IF NOT EXISTS sales_ledger (
    id TEXT PRIMARY KEY, order_id TEXT NOT NULL UNIQUE, group_id TEXT NOT NULL,
    buyer_id TEXT, phone TEXT, sale_type TEXT NOT NULL, quantity NUMERIC(14,2) NOT NULL DEFAULT 0,
    value_mt NUMERIC(14,2) NOT NULL DEFAULT 0, payment_reference TEXT,
    status TEXT NOT NULL DEFAULT 'registered', feedback_status TEXT NOT NULL DEFAULT 'pending',
    source TEXT NOT NULL DEFAULT 'bot', created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), metadata JSONB NOT NULL DEFAULT '{}'::jsonb
  )`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_sales_group_created ON sales_ledger(group_id,created_at DESC)`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_sales_status_created ON sales_ledger(status,created_at DESC)`);

  // Outbox durável: feedbacks concluídos sobrevivem a reinícios/offline do bot.
  await exec(`CREATE TABLE IF NOT EXISTS order_feedback_outbox (
    id BIGSERIAL PRIMARY KEY, order_id TEXT NOT NULL UNIQUE, group_id TEXT NOT NULL,
    payload JSONB NOT NULL DEFAULT '{}'::jsonb, status TEXT NOT NULL DEFAULT 'pending',
    attempts INTEGER NOT NULL DEFAULT 0, available_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    locked_until TIMESTAMPTZ, sent_at TIMESTAMPTZ, last_error TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
  )`);
  await exec(`CREATE INDEX IF NOT EXISTS idx_order_feedback_outbox_ready ON order_feedback_outbox(status,available_at,locked_until)`);

  await exec(`CREATE TABLE IF NOT EXISTS data_migration_log (
    id BIGSERIAL PRIMARY KEY, migration_key TEXT NOT NULL UNIQUE, source TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'pending', records_seen INTEGER NOT NULL DEFAULT 0,
    records_imported INTEGER NOT NULL DEFAULT 0, error_message TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), completed_at TIMESTAMPTZ
  )`);

  return {ok:true, database:'postgresql'};
}

module.exports={runMigrations};
