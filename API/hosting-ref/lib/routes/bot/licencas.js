const { sql } = require('../../db');
const { json, body } = require('../../common');
const core = require('../../licencaCore');

function botOk(req) {
  return String(req.headers['x-bot-token'] || '') === String(process.env.LACOSTE_BOT_TOKEN || '');
}

/**
 * Lista pedidos de licença (pending primeiro).
 */
module.exports.listar = async (req, res) => {
  if (!botOk(req)) return json(res, 403, { ok: false, message: 'Bot não autorizado.' });
  if (req.method !== 'POST') return json(res, 405, { ok: false, message: 'Método não permitido.' });
  try {
    const q = await sql`
      SELECT
        l.id, l.license_key, l.android_id, l.model, l.status, l.days,
        l.requested_at, l.approved_at, l.expires_at, l.rejection_reason,
        l.device_role,
        d.slot, d.status AS device_status, d.last_seen
      FROM license_requests l
      LEFT JOIN devices d ON d.android_id = l.android_id
      ORDER BY
        CASE WHEN l.status = 'pending' THEN 0 ELSE 1 END,
        l.requested_at DESC
      LIMIT 200
    `;
    return json(res, 200, { ok: true, licenses: q.rows });
  } catch (e) {
    console.error('bot/licencas listar', e);
    return json(res, 500, { ok: false, message: e.message });
  }
};

/**
 * Aprova pedido de licença (por ID do pedido OU Android ID, sem diferenciar maiúsculas).
 * Usa o mesmo núcleo do painel admin.
 */
module.exports.aprovar = async (req, res) => {
  if (!botOk(req)) return json(res, 403, { ok: false, message: 'Bot não autorizado.' });
  if (req.method !== 'POST') return json(res, 405, { ok: false, message: 'Método não permitido.' });
  try {
    const b = await body(req);
    const ref = String(b.requestId || b.id || b.androidId || '').trim();
    if (!ref) return json(res, 400, { ok: false, message: 'requestId obrigatório.' });
    const r = await core.aprovar(ref, b.days);
    const result = r?.body || {};
    if (r?.http >= 200 && r?.http < 300 && String(result.status || '').toLowerCase() === 'approved') {
      const androidId = String(result.androidId || result.android_id || ref).trim();
      const actorName = String(b.actorName || 'Desconhecido').slice(0, 160);
      const actorId = String(b.actorId || '').slice(0, 180);
      const actorLid = String(b.actorLid || '').slice(0, 180);
      const days = Number(result.days || b.days);
      const approvedAt = new Date();
      const expiresAt = result.expiresAt ? new Date(result.expiresAt) : (Number.isFinite(days) && days > 0 ? new Date(approvedAt.getTime() + days * 86400000) : null);
      try {
        await sql`
          INSERT INTO bot_rental_audit
            (license_request_id, android_id, actor_name, actor_jid, actor_lid, days, approved_at, expires_at, status)
          VALUES
            (${String(result.requestId || ref)}, ${androidId}, ${actorName}, ${actorId}, ${actorLid}, ${days}, ${approvedAt.toISOString()}, ${expiresAt ? expiresAt.toISOString() : null}, 'active')
        `;
      } catch (auditError) {
        // A aprovação já foi confirmada no núcleo; não devolver falso erro de aprovação.
        console.error('FALHA AO REGISTAR HISTÓRICO DE ALUGUER:', auditError);
      }
    }
    return json(res, r.http, r.body);
  } catch (e) {
    console.error('bot/licenca/aprovar error', e);
    return json(res, 500, { ok: false, message: e.message || String(e) });
  }
};

/**
 * Rejeita pedido de licença.
 */
module.exports.rejeitar = async (req, res) => {
  if (!botOk(req)) return json(res, 403, { ok: false, message: 'Bot não autorizado.' });
  if (req.method !== 'POST') return json(res, 405, { ok: false, message: 'Método não permitido.' });
  try {
    const b = await body(req);
    const ref = String(b.requestId || b.id || b.androidId || '').trim();
    if (!ref) return json(res, 400, { ok: false, message: 'requestId obrigatório.' });
    const r = await core.rejeitar(ref, b.reason);
    return json(res, r.http, r.body);
  } catch (e) {
    console.error('bot/licenca/rejeitar error', e);
    return json(res, 500, { ok: false, message: e.message });
  }
};
