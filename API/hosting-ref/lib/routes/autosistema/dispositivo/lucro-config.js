const { sql } = require('../../../db');
const { json, body } = require('../../../common');

/**
 * Guarda margem de lucro por pacote (MB → MT) para o dispositivo.
 * SQL 100% compatível com Turso/SQLite (sem TIMESTAMPTZ / EXCLUDED maiúsculo).
 */
module.exports = async (req, res) => {
  try {
    const aid = String(req.headers['x-android-id'] || '');
    const tok = String(req.headers['x-app-token'] || '');
    if (!aid || !tok) {
      return json(res, 403, { ok: false, message: 'Android ID e token são obrigatórios.' });
    }

    const d = (await sql`SELECT * FROM devices WHERE android_id=${aid} LIMIT 1`).rows[0];
    if (!d || !d.token || tok !== d.token || d.status !== 'active') {
      return json(res, 403, { ok: false, message: 'Dispositivo não autorizado.' });
    }

    const b = await body(req);
    const mb = parseInt(String(b.mb || b.quantity_mb || '0').replace(/\D/g, ''), 10);
    const mt = parseFloat(String(b.mt || b.lucro_mt || '0').replace(',', '.'));

    if (!mb || mb < 1) return json(res, 400, { ok: false, message: 'MB inválido' });
    if (isNaN(mt) || mt < 0) return json(res, 400, { ok: false, message: 'Lucro MT inválido' });

    // Tabela SQLite-friendly
    await sql`
      CREATE TABLE IF NOT EXISTS profit_margins (
        android_id TEXT NOT NULL,
        quantity_mb INTEGER NOT NULL,
        lucro_mt REAL NOT NULL DEFAULT 0,
        updated_at TIMESTAMPTZ DEFAULT NOW(),
        PRIMARY KEY (android_id, quantity_mb)
      )
    `;

    await sql`
      INSERT INTO profit_margins (android_id, quantity_mb, lucro_mt, updated_at)
      VALUES (${aid}, ${mb}, ${mt}, NOW())
      ON CONFLICT (android_id, quantity_mb)
      DO UPDATE SET lucro_mt = excluded.lucro_mt, updated_at = NOW()
    `;

    return json(res, 200, {
      ok: true,
      mb,
      mt,
      message: `Margem guardada: ${mb} MB → ${mt} MT de lucro`
    });
  } catch (e) {
    console.error('lucro-config error', e);
    return json(res, 500, { ok: false, message: e.message || String(e) });
  }
};
