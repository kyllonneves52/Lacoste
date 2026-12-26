const { sql } = require('../../db');
const { json } = require('../../common');
function botOk(req) { return String(req.headers['x-bot-token'] || '') === String(process.env.LACOSTE_BOT_TOKEN || ''); }
module.exports = async (req, res) => {
  if (!botOk(req)) return json(res, 403, { ok: false, message: 'Bot não autorizado.' });
  if (req.method !== 'POST') return json(res, 405, { ok: false, message: 'Método não permitido.' });
  try {
    const q = await sql`SELECT android_id, actor_name, actor_jid, days, approved_at, expires_at,
      CASE WHEN expires_at IS NOT NULL AND expires_at <= NOW() THEN 'expired' ELSE 'active' END AS status
      FROM bot_rental_audit ORDER BY approved_at DESC LIMIT 50`;
    return json(res, 200, { ok: true, rentals: q.rows });
  } catch (e) { return json(res, 500, { ok: false, message: e.message }); }
};
