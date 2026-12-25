const { sql } = require('../../../db');
const { json, body } = require('../../../common');

module.exports = async (req, res) => {
  try {
    const b = await body(req);
    const numero = String(b.numero || '').replace(/\D/g, '');
    const androidId = String(b.androidId || '').trim();
    const codigoBusca = String(b.codigo || '').trim().toUpperCase();

    let row = null;
    try {
      if (codigoBusca) {
        const q = await sql`
          SELECT * FROM pairing_codes
          WHERE codigo = ${codigoBusca}
            AND used = false
            AND created_at > NOW() - INTERVAL '15 minutes'
          LIMIT 1
        `;
        row = q.rows[0] || null;
      } else if (androidId) {
        const q = await sql`
          SELECT * FROM pairing_codes
          WHERE android_id = ${androidId}
            AND used = false
            AND created_at > NOW() - INTERVAL '15 minutes'
          ORDER BY created_at DESC
          LIMIT 1
        `;
        row = q.rows[0] || null;
      }
    } catch (e) {
      // tabela pode não existir
    }

    if (row) {
      return json(res, 200, {
        disponivel: true,
        ok: true,
        codigo: row.codigo,
        androidId: row.android_id,
        numero: row.numero || numero || '',
        sessao: row.sessao || '',
        message: 'Código disponível'
      });
    }

    return json(res, 200, {
      disponivel: false,
      ok: true,
      message: 'Ainda sem código. Peça novamente no app ou use .conectarbot no grupo.'
    });
  } catch (e) {
    return json(res, 500, { ok: false, message: e.message });
  }
};
