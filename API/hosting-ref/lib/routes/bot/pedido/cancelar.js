'use strict';

const { sql } = require('../../../db');
const { json, body } = require('../../../common');
const { recordManyOrderEvents } = require('../../../orderLifecycle');

module.exports = async (req, res) => {
  if (String(req.headers['x-bot-token'] || '') !== String(process.env.LACOSTE_BOT_TOKEN || '')) {
    return json(res, 403, { ok: false, message: 'Bot não autorizado.' });
  }
  if (req.method !== 'POST') return json(res, 405, { ok: false, message: 'Método não permitido.' });

  try {
    const b = await body(req);
    const pedidoId = String(b.pedidoId || '').trim();
    const groupId = String(b.groupId || '').trim();
    if (!pedidoId || !groupId) return json(res, 400, { ok: false, message: 'pedidoId e groupId são obrigatórios.' });

    // Cancela apenas partes que ainda não entraram em execução.
    // processing/running nunca são cancelados aqui, pois o USSD pode já ter sido enviado.
    const q = await sql`
      UPDATE orders
      SET status = 'cancelled', cancelled_at = NOW(), fail_reason = 'Cancelado pelo administrador'
      WHERE (id = ${pedidoId} OR parent_order_id = ${pedidoId})
        AND bot_group_id = ${groupId}
        AND status IN ('pending', 'queued', 'waiting_verification')
      RETURNING id
    `;

    await recordManyOrderEvents(q.rows.map(r => r.id), {
      parentOrderId: pedidoId, eventType: 'order_cancelled',
      toStatus: 'cancelled', actor: 'bot_admin', source: 'whatsapp_command'
    });

    const inFlight = await sql`
      SELECT COUNT(*)::int AS total
      FROM orders
      WHERE (id = ${pedidoId} OR parent_order_id = ${pedidoId})
        AND bot_group_id = ${groupId}
        AND status IN ('processing', 'running')
    `;

    const cancelados = q.rows.length;
    const emExecucao = Number(inFlight.rows[0]?.total || 0);
    return json(res, 200, {
      ok: true,
      cancelados,
      emExecucao,
      message: cancelados
        ? (emExecucao ? 'Partes pendentes canceladas; há partes em execução que não foram interrompidas.' : 'Pedido cancelado nas partes ainda não iniciadas.')
        : (emExecucao ? 'O pedido já tem partes em execução; não foram interrompidas.' : 'Nenhuma parte pendente para cancelar.')
    });
  } catch (e) {
    console.error('BOT CANCELAR PEDIDO:', e);
    return json(res, 500, { ok: false, message: 'Não foi possível cancelar o pedido.' });
  }
};
