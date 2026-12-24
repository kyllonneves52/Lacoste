const {sql, query}=require('../db');
const {json,adminOk}=require('../common');

async function safeExec(q, params=[]) {
  try { await query(q, params); return true; } catch(e) { console.log('skip:', e.message.slice(0,100)); return false; }
}
async function safeTag(strings, ...values) {
  try { await sql(strings, ...values); return true; } catch(e) { console.log('skip:', e.message.slice(0,100)); return false; }
}

module.exports=async(req,res)=>{
  if(!adminOk(req)) return json(res,403,{ok:false,message:'Não autorizado.'});
  if(req.method!=='POST') return json(res,405,{ok:false,message:'Método não permitido.'});

  try {
    await safeExec(`CREATE TABLE IF NOT EXISTS license_requests (
      id TEXT PRIMARY KEY,
      license_key TEXT NOT NULL,
      android_id TEXT NOT NULL,
      model TEXT,
      status TEXT NOT NULL DEFAULT 'pending',
      days INTEGER,
      requested_at TEXT NOT NULL DEFAULT (datetime('now')),
      approved_at TEXT,
      expires_at TEXT,
      device_token TEXT,
      rejection_reason TEXT,
      device_role TEXT DEFAULT 'auto'
    )`);

    await safeExec(`CREATE INDEX IF NOT EXISTS idx_license_requests_key ON license_requests(license_key)`);
    await safeExec(`CREATE INDEX IF NOT EXISTS idx_license_requests_android ON license_requests(android_id)`);

    await safeExec(`CREATE TABLE IF NOT EXISTS devices (
      android_id TEXT PRIMARY KEY,
      model TEXT,
      status TEXT NOT NULL DEFAULT 'pending',
      license_request_id TEXT,
      license_key TEXT,
      token TEXT UNIQUE,
      license_expires_at TEXT,
      last_seen TEXT,
      sim_active INTEGER DEFAULT 1,
      communication_active INTEGER DEFAULT 1,
      slot INTEGER,
      fcm_token TEXT,
      fcm_updated_at TEXT
    )`);

    await safeExec(`CREATE TABLE IF NOT EXISTS orders (
      id TEXT PRIMARY KEY,
      type TEXT NOT NULL DEFAULT 'megas',
      number TEXT NOT NULL,
      quantity_mb INTEGER,
      value_mt REAL,
      payment_id TEXT,
      payment_date TEXT,
      payment_time TEXT,
      test_mode INTEGER DEFAULT 0,
      status TEXT NOT NULL DEFAULT 'pending',
      device_android_id TEXT,
      created_at TEXT NOT NULL DEFAULT (datetime('now')),
      completed_at TEXT,
      fail_reason TEXT,
      source TEXT,
      bot_group_id TEXT,
      parent_order_id TEXT,
      part_number INTEGER,
      total_parts INTEGER,
      cancelled_at TEXT
    )`);

    await safeExec(`CREATE TABLE IF NOT EXISTS authorized_users (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      whatsapp_number TEXT UNIQUE NOT NULL,
      name TEXT,
      active INTEGER DEFAULT 1
    )`);

    await safeExec(`CREATE TABLE IF NOT EXISTS bot_group_devices (
      group_id TEXT PRIMARY KEY,
      android_id TEXT NOT NULL,
      active INTEGER NOT NULL DEFAULT 1,
      created_at TEXT NOT NULL DEFAULT (datetime('now')),
      updated_at TEXT NOT NULL DEFAULT (datetime('now'))
    )`);

    await safeExec(`CREATE TABLE IF NOT EXISTS payment_verification_configs (
      group_id TEXT PRIMARY KEY,
      mode TEXT NOT NULL DEFAULT 'off',
      verification_enabled INTEGER NOT NULL DEFAULT 0,
      verification_device_id TEXT,
      updated_at TEXT NOT NULL DEFAULT (datetime('now'))
    )`);

    await safeExec(`CREATE TABLE IF NOT EXISTS verification_devices (
      id TEXT PRIMARY KEY,
      platform TEXT NOT NULL DEFAULT 'android',
      device_id TEXT NOT NULL,
      token TEXT UNIQUE NOT NULL,
      fcm_token TEXT,
      apns_token TEXT,
      status TEXT NOT NULL DEFAULT 'pending',
      license_key TEXT,
      last_seen TEXT,
      created_at TEXT NOT NULL DEFAULT (datetime('now')),
      updated_at TEXT NOT NULL DEFAULT (datetime('now')),
      mb_android_id TEXT
    )`);

    await safeExec(`CREATE TABLE IF NOT EXISTS payment_verifications (
      id TEXT PRIMARY KEY,
      order_id TEXT NOT NULL,
      group_id TEXT,
      reference TEXT DEFAULT '',
      amount_mt REAL DEFAULT 0,
      expected_provider TEXT NOT NULL DEFAULT 'todos',
      provider TEXT,
      expected_payment_id TEXT,
      expected_amount REAL,
      expected_date TEXT,
      expected_time TEXT,
      status TEXT NOT NULL DEFAULT 'pending',
      sms_text TEXT,
      sms_sender TEXT,
      received_at TEXT,
      expires_at TEXT NOT NULL,
      verification_device_id TEXT,
      failure_reason TEXT,
      verified_at TEXT,
      created_at TEXT NOT NULL DEFAULT (datetime('now')),
      updated_at TEXT NOT NULL DEFAULT (datetime('now')),
      operator TEXT DEFAULT 'todos'
    )`);

    await safeExec(`CREATE INDEX IF NOT EXISTS idx_orders_device_status ON orders(device_android_id,status)`);
    await safeExec(`CREATE INDEX IF NOT EXISTS idx_orders_group_status ON orders(bot_group_id,status)`);
    await safeExec(`CREATE INDEX IF NOT EXISTS idx_bot_group_devices_android ON bot_group_devices(android_id)`);
    await safeExec(`CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_verifications_order ON payment_verifications(order_id)`);
    await safeExec(`CREATE UNIQUE INDEX IF NOT EXISTS idx_verification_devices_platform_device ON verification_devices(platform,device_id)`);
    await safeExec(`CREATE INDEX IF NOT EXISTS idx_verification_devices_mb_android_id ON verification_devices(mb_android_id)`);

    return json(res,200,{ok:true,message:'Banco Turso criado com sucesso!'});
  } catch(e) {
    console.error(e);
    return json(res,500,{ok:false,message:e.message});
  }
};
