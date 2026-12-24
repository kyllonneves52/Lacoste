const { sql } = require('../../db');
const { json, adminOk } = require('../../common');

module.exports = async (req, res) => {
  if (!adminOk(req)) return json(res, 403, { ok: false, message: 'Não autorizado' });
  try {
    const orderId = String((req.query && (req.query.orderId || req.query.pedidoId)) || '').trim();
    const limitRaw = Number((req.query && req.query.limit) || 100);
    const limit = Math.max(1, Math.min(300, Number.isFinite(limitRaw) ? Math.trunc(limitRaw) : 100));
    const rows = orderId
      ? await sql`SELECT * FROM order_diagnostics WHERE order_id=${orderId} OR parent_order_id=${orderId} ORDER BY created_at DESC LIMIT ${limit}`
      : await sql`SELECT * FROM order_diagnostics ORDER BY created_at DESC LIMIT ${limit}`;
    return json(res, 200, { ok: true, diagnostics: rows.rows });
  } catch (e) {
    console.error('[ADMIN DIAGNOSTICS]', e.message);
    return json(res, 500, { ok: false, message: 'Não foi possível consultar os diagnósticos.' });
  }
};
