const { sql } = require('../../../db');
const { json, body } = require('../../../common');

module.exports = async (req, res) => {
  try {
    const b = await body(req);
    const numero = String(b.numero || '').replace(/\D/g, '');
    const androidId = String(b.androidId || req.headers['x-android-id'] || '').trim();

    if (!androidId) {
      return json(res, 400, { ok: false, message: 'androidId obrigatório' });
    }

    // Código curto legível
    const codigo = 'LC' + Math.random().toString(36).substring(2, 8).toUpperCase();
    const sessao = 'S' + Date.now().toString(36).toUpperCase();

    try {
      await sql`
        CREATE TABLE IF NOT EXISTS pairing_codes (
          codigo TEXT PRIMARY KEY,
          android_id TEXT NOT NULL,
          numero TEXT,
          sessao TEXT,
          created_at TIMESTAMPTZ DEFAULT NOW(),
          used BOOLEAN DEFAULT false
        )
      `;
      // Limpa códigos antigos deste dispositivo
      await sql`DELETE FROM pairing_codes WHERE android_id=${androidId} AND created_at < NOW() - INTERVAL '30 minutes'`;
      await sql`
        INSERT INTO pairing_codes (codigo, android_id, numero, sessao)
        VALUES (${codigo}, ${androidId}, ${numero || null}, ${sessao})
        ON CONFLICT (codigo) DO UPDATE SET android_id=EXCLUDED.android_id, numero=EXCLUDED.numero, sessao=EXCLUDED.sessao, created_at=NOW(), used=false
      `;
    } catch (e) {
      console.error('pairing table error', e.message);
      // Continua mesmo se a tabela falhar — devolve o código na mesma
    }

    return json(res, 200, {
      ok: true,
      codigo,
      numero: numero || '',
      sessao,
      androidId,
      message: 'Código gerado. No grupo do bot use: .conectarbot ' + codigo
    });
  } catch (e) {
    return json(res, 500, { ok: false, message: e.message });
  }
};
