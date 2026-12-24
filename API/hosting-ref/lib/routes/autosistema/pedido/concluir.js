const { sql } = require('../../../db');
const { json, body } = require('../../../common');
const { recordManyOrderEvents } = require('../../../orderLifecycle');
const { recordOrderDiagnostic } = require('../../../orderDiagnostics');

/**
 * Marca pedido como concluído (idempotente).
 * - Já completed → ok, sem reabrir
 * - Completa raiz + todas as partes pending
 * - Nunca toca cancelled/failed
 */
module.exports = async (req, res) => {
  let diagnosticOrderId = '';
  try {
    const aid = String(req.headers['x-android-id'] || '').trim();
    const tok = String(req.headers['x-app-token'] || '').trim();
    if (!aid || !tok) return json(res, 403, { ok: false, message: 'Não autorizado' });

    const d = (await sql`SELECT * FROM devices WHERE android_id=${aid} LIMIT 1`).rows[0];
    if (
      !d ||
      tok !== d.token ||
      d.status !== 'active' ||
      (d.license_expires_at && new Date(d.license_expires_at) <= new Date())
    ) {
      return json(res, 403, { ok: false, message: 'Não autorizado' });
    }

    const b = await body(req);
    const pedidoId = String(b.pedidoId || b.id || '').trim();
    diagnosticOrderId = pedidoId;
    if (!pedidoId) return json(res, 400, { ok: false, message: 'pedidoId obrigatório' });

    const existing = (
      await sql`
        SELECT id, status FROM orders
        WHERE device_android_id = ${aid}
          AND (id = ${pedidoId} OR parent_order_id = ${pedidoId})
      `
    ).rows;

    if (!existing.length) {
      return json(res, 404, { ok: false, message: 'Pedido não encontrado neste dispositivo.' });
    }

    if (existing.every((r) => r.status === 'completed')) {
      return json(res, 200, {
        ok: true,
        alreadyCompleted: true,
        pedidoId,
        message: 'Pedido já estava concluído.'
      });
    }

    if (existing.some((r) => r.status === 'cancelled' || r.status === 'canceled')) {
      return json(res, 409, { ok: false, message: 'Pedido cancelado; não pode ser concluído.' });
    }

    const q = await sql`
      UPDATE orders
      SET status = 'completed', completed_at = NOW()
      WHERE device_android_id = ${aid}
        AND status IN ('pending', 'processing', 'queued', 'running')
        AND (id = ${pedidoId} OR parent_order_id = ${pedidoId})
      RETURNING id
    `;

    await recordManyOrderEvents(q.rows.map(r => r.id), {
      parentOrderId: pedidoId, eventType: 'order_completed',
      fromStatus: null, toStatus: 'completed', actor: 'android_device', source: 'transfer_app',
      eventKey: null
    });

    // Só cria o feedback quando TODAS as partes do pedido principal estiverem concluídas.
    const parentRows = (await sql`SELECT id,type,number,quantity_mb,value_mt,bot_group_id,status FROM orders WHERE id=${pedidoId} OR parent_order_id=${pedidoId} ORDER BY part_number ASC`).rows;
    if (parentRows.length && parentRows.every(r => r.status === 'completed')) {
      const first=parentRows[0];
      const payload={
        pedidoId,
        tipo:first.type || 'megas',
        numero:first.number || '',
        quantidadeMB:parentRows.reduce((n,r)=>n+Number(r.quantity_mb||0),0),
        valorMT:Number(first.value_mt||0),
        groupId:first.bot_group_id || ''
      };
      if (payload.groupId) {
        await sql`INSERT INTO order_feedback_outbox(order_id,group_id,payload)
          VALUES(${pedidoId},${payload.groupId},${JSON.stringify(payload)}::jsonb)
          ON CONFLICT(order_id) DO NOTHING`;
      }
    }

    return json(res, 200, {
      ok: true,
      completed: q.rows.length,
      pedidoId,
      ids: q.rows.map((r) => r.id),
      alreadyCompleted: q.rows.length === 0
    });
  } catch (e) {
    const failedId = diagnosticOrderId;
    if (failedId) await recordOrderDiagnostic({ orderId: failedId, stage: 'device_completion', code: 'ORDER_COMPLETION_API_ERROR', message: e.message, source: 'transfer_app', actor: 'android_device' });
    console.error('concluir error', e);
    return json(res, 500, { ok: false, message: e.message });
  }
};
