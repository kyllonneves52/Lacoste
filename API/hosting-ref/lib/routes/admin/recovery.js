'use strict';
const { json, adminOk, body } = require('../../common');
const { scanStaleOrders, listRecoveryJobs, resolveRecoveryJob } = require('../../orderRecovery');

module.exports = async (req, res) => {
  if (!adminOk(req)) return json(res, 403, { ok: false, message: 'Não autorizado' });
  try {
    if (req.method === 'GET') {
      // A read also performs a bounded scan so stale executions enter the review queue.
      const scan = await scanStaleOrders({ minutes: req.query?.minutes || 5, limit: 100 });
      const jobs = await listRecoveryJobs({ orderId: req.query?.orderId || req.query?.pedidoId || '', limit: req.query?.limit || 100 });
      return json(res, 200, { ok: true, scan, recoveryJobs: jobs, safety: 'Nenhuma transferência é repetida automaticamente.' });
    }
    if (req.method !== 'POST') return json(res, 405, { ok: false, message: 'Método não permitido.' });
    const b = await body(req);
    if (b.action === 'scan') {
      const scan = await scanStaleOrders({ minutes: b.minutes || 5, limit: b.limit || 100 });
      return json(res, 200, { ok: true, scan });
    }
    if (!b.jobId || !b.action) return json(res, 400, { ok: false, message: 'jobId e action são obrigatórios.' });
    if (b.action === 'confirm_not_sent' && b.confirm !== true) {
      return json(res, 400, { ok: false, message: 'Para devolver à fila, envie confirm=true somente depois de confirmar que a transferência não foi enviada.' });
    }
    const result = await resolveRecoveryJob({ jobId: b.jobId, action: b.action, actor: 'admin' });
    return json(res, result.status || 200, result);
  } catch (e) {
    console.error('[ADMIN RECOVERY]', e.message);
    return json(res, 500, { ok: false, message: 'Não foi possível processar a recuperação.' });
  }
};
