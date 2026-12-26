const { sql } = require('../../../db');
const { json, body } = require('../../../common');

function botOk(req) {
  return String(req.headers['x-bot-token'] || '') === String(process.env.LACOSTE_BOT_TOKEN || '');
}

module.exports = async (req, res) => {
  if (!botOk(req)) return json(res, 403, { ok: false, message: 'Bot não autorizado.' });
  try {
    const b = await body(req);
    const codigo = String(b.codigo || '').trim().toUpperCase();
    if (!codigo) return json(res, 400, { ok: false, message: 'codigo obrigatório' });

    let row = null;
    try {
      const q = await sql`
        SELECT * FROM pairing_codes
        WHERE codigo = ${codigo}
          AND used = false
          AND created_at > NOW() - INTERVAL '30 minutes'
        LIMIT 1
      `;
      row = q.rows[0] || null;
      if (row) {
        await sql`UPDATE pairing_codes SET used = true WHERE codigo = ${codigo}`;
      }
    } catch (e) {
      return json(res, 500, { ok: false, message: e.message });
    }

    if (!row) {
      return json(res, 404, { ok: false, message: 'Código inválido ou expirado.' });
    }

    return json(res, 200, {
      ok: true,
      codigo: row.codigo,
      androidId: row.android_id,
      numero: row.numero || '',
      sessao: row.sessao || ''
    });
  } catch (e) {
    return json(res, 500, { ok: false, message: e.message });
  }
};
