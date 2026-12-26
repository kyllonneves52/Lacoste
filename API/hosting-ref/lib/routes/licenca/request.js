const { sql, getPool } = require('../../db');
const { json, id, body } = require('../../common');

const MAX_DISPOSITIVOS_POR_ALUGUEL = 20;
/** Hard limit so the HTTP handler never hangs forever (app timeout is ~15s). */
const HANDLER_TIMEOUT_MS = 12000;

function withTimeout(promise, ms, label) {
  let timer;
  const timeout = new Promise((_, reject) => {
    timer = setTimeout(() => reject(new Error(`Timeout no servidor (${label}). Tente novamente.`)), ms);
  });
  return Promise.race([promise, timeout]).finally(() => clearTimeout(timer));
}

/**
 * Pedido de licença enviado pelo app Android (ActivationActivity).
 * Correção 2026-12-13: o endpoint pendurava sem resposta (timeout no telemóvel).
 * - timeout duro no handler
 * - statement_timeout no Postgres
 * - menos round-trips
 * - resposta sempre devolvida
 */
module.exports = async (req, res) => {
  if (req.method !== 'POST') {
    return json(res, 405, { ok: false, message: 'Método não permitido' });
  }

  try {
    await withTimeout(handleRequest(req, res), HANDLER_TIMEOUT_MS, 'licenca/request');
  } catch (e) {
    console.error('[licenca/request]', e && e.message ? e.message : e);
    // Só responde se ainda não tiver sido enviado
    if (!res.headersSent && !res.writableEnded) {
      return json(res, 504, {
        ok: false,
        message: e && e.message ? e.message : 'Servidor demorou demasiado. Tente novamente.'
      });
    }
  }
};

async function handleRequest(req, res) {
  const b = await body(req);
  const key = String(b.licenseKey || '').trim().toUpperCase();
  const aid = String(b.androidId || '').trim();
  const model = String(b.model || '').trim();
  const deviceRole =
    String(b.deviceRole || 'auto').toLowerCase() === 'verification' ? 'verification' : 'auto';

  if (!key || !aid) {
    return json(res, 400, { ok: false, message: 'Chave e Android ID são obrigatórios.' });
  }

  const pool = getPool();
  const client = await pool.connect();
  try {
    // Evita queries a pendurar indefinidamente no Postgres
    await client.query('SET LOCAL statement_timeout = 8000');
    await client.query('BEGIN');

    // Já aprovado e ainda válido?
    const existing = await client.query(
      `SELECT * FROM license_requests
       WHERE license_key = $1 AND android_id = $2
       ORDER BY requested_at DESC LIMIT 1`,
      [key, aid]
    );
    const current = existing.rows[0];
    if (
      current &&
      current.status === 'approved' &&
      current.expires_at &&
      new Date(current.expires_at) > new Date()
    ) {
      const slotQ = await client.query(
        `SELECT slot FROM devices WHERE license_key = $1 AND android_id = $2 LIMIT 1`,
        [key, aid]
      );
      await client.query('COMMIT');
      return json(res, 200, {
        ok: true,
        status: 'approved',
        requestId: current.id,
        expiresAt: current.expires_at,
        deviceToken: current.device_token,
        slot: slotQ.rows[0] ? slotQ.rows[0].slot : null
      });
    }

    // Contagens + device existente num só bloco
    const counts = await client.query(
      `SELECT
         (SELECT COUNT(*)::int FROM devices
           WHERE license_key = $1
             AND status = 'active'
             AND license_expires_at IS NOT NULL
             AND license_expires_at::timestamptz > NOW()) AS active_n,
         (SELECT COUNT(*)::int FROM license_requests
           WHERE license_key = $1 AND status = 'pending') AS pending_n,
         (SELECT android_id FROM devices
           WHERE license_key = $1 AND android_id = $2 LIMIT 1) AS already_id`,
      [key, aid]
    );
    const row = counts.rows[0] || {};
    const activeCount = Number(row.active_n) || 0;
    const pendingCount = Number(row.pending_n) || 0;
    const alreadyDevice = !!row.already_id;

    if (!alreadyDevice && activeCount + pendingCount >= MAX_DISPOSITIVOS_POR_ALUGUEL) {
      await client.query('ROLLBACK');
      return json(res, 409, {
        ok: false,
        message: `Este aluguel já atingiu o limite de ${MAX_DISPOSITIVOS_POR_ALUGUEL} dispositivos.`
      });
    }

    const rid = id('LIC');

    await client.query(
      `INSERT INTO license_requests (id, license_key, android_id, model, status, device_role)
       VALUES ($1, $2, $3, $4, 'pending', $5)`,
      [rid, key, aid, model, deviceRole]
    );

    // Re-pedido: limpar slot/token para não bater UNIQUE(license_key, slot)
    await client.query(
      `INSERT INTO devices (
         android_id, model, status, license_request_id, license_key,
         slot, token, device_token, license_expires_at
       ) VALUES ($1, $2, 'pending', $3, $4, NULL, NULL, NULL, NULL)
       ON CONFLICT (android_id) DO UPDATE SET
         model = EXCLUDED.model,
         status = 'pending',
         license_request_id = EXCLUDED.license_request_id,
         license_key = EXCLUDED.license_key,
         slot = NULL,
         token = NULL,
         device_token = NULL,
         license_expires_at = NULL`,
      [aid, model, rid, key]
    );

    // Próximo slot livre (só leitura; aprovação é que grava o slot)
    const slot = await nextSlot(client, key, aid);

    await client.query('COMMIT');
    return json(res, 200, {
      ok: true,
      status: 'pending',
      requestId: rid,
      slot,
      message: 'Pedido enviado para aprovação.'
    });
  } catch (e) {
    try {
      await client.query('ROLLBACK');
    } catch (_) {}
    console.error('[licenca/request] db', e);
    return json(res, 500, {
      ok: false,
      message: e && e.message ? e.message : 'Erro interno ao registar pedido.'
    });
  } finally {
    client.release();
  }
}

async function nextSlot(client, key, aid) {
  const own = await client.query(
    `SELECT slot FROM devices WHERE license_key = $1 AND android_id = $2 LIMIT 1`,
    [key, aid]
  );
  const q = await client.query(
    `SELECT slot FROM devices
     WHERE license_key = $1
       AND android_id <> $2
       AND slot IS NOT NULL
       AND status = 'active'
       AND (license_expires_at IS NULL OR license_expires_at::timestamptz > NOW())
     ORDER BY slot`,
    [key, aid]
  );
  const used = new Set(
    q.rows
      .map((r) => Number(r.slot))
      .filter((x) => Number.isInteger(x) && x >= 1 && x <= MAX_DISPOSITIVOS_POR_ALUGUEL)
  );
  const ownSlot = own.rows[0] ? Number(own.rows[0].slot) : null;
  if (
    Number.isInteger(ownSlot) &&
    ownSlot >= 1 &&
    ownSlot <= MAX_DISPOSITIVOS_POR_ALUGUEL &&
    !used.has(ownSlot)
  ) {
    return ownSlot;
  }
  for (let i = 1; i <= MAX_DISPOSITIVOS_POR_ALUGUEL; i++) {
    if (!used.has(i)) return i;
  }
  return null;
}
