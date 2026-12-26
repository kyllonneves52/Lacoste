const { json, adminOk, body } = require('../../common');
const core = require('../../licencaCore');

/** Rejeição pelo painel admin — usa o mesmo núcleo do bot. */
module.exports = async (req, res) => {
  if (req.method !== 'POST' || !adminOk(req)) {
    return json(res, 403, { ok: false, message: 'Não autorizado.' });
  }
  try {
    const b = await body(req);
    const ref = String(b.requestId || b.id || b.androidId || '').trim();
    if (!ref) return json(res, 400, { ok: false, message: 'requestId obrigatório.' });
    const r = await core.rejeitar(ref, b.reason || 'Rejeitado pelo administrador');
    return json(res, r.http, r.body);
  } catch (e) {
    console.error('licenca/reject', e);
    return json(res, 500, { ok: false, message: e.message });
  }
};
