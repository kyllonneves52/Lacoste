const { sql } = require('../../db');
const { json, adminOk } = require('../../common');

module.exports = async (req, res) => {
  if (!adminOk(req)) return json(res, 403, { ok: false, message: 'Não autorizado.' });
  if (req.method !== 'GET') return json(res, 405, { ok: false, message: 'Método não permitido.' });
  try {
    await sql`UPDATE bot_rental_audit SET status = CASE WHEN expires_at IS NOT NULL AND expires_at <= NOW() THEN 'expired' ELSE 'active' END`;
    const stats = await sql`
      SELECT COUNT(*)::int AS total,
        COUNT(*) FILTER (WHERE expires_at IS NULL OR expires_at > NOW())::int AS active,
        COUNT(*) FILTER (WHERE expires_at IS NOT NULL AND expires_at <= NOW())::int AS expired
      FROM bot_rental_audit`;
    const rows = await sql`
      SELECT id, license_request_id, android_id, actor_name, actor_jid, actor_lid, days,
        approved_at, expires_at,
        CASE WHEN expires_at IS NOT NULL AND expires_at <= NOW() THEN 'expired' ELSE 'active' END AS status
      FROM bot_rental_audit ORDER BY approved_at DESC LIMIT 100`;
    return json(res, 200, { ok: true, stats: stats.rows[0] || { total: 0, active: 0, expired: 0 }, rentals: rows.rows });
  } catch (e) {
    console.error('ADMIN RENTALS ERROR:', e);
    return json(res, 500, { ok: false, message: e.message });
  }
};
