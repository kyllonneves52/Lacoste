const { sql } = require('../../../db');
const { json, body } = require('../../../common');
const { recordManyOrderEvents } = require('../../../orderLifecycle');
const { recordOrderDiagnostic } = require('../../../orderDiagnostics');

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
    const motivo = String(b.motivo || b.reason || 'Erro').slice(0, 500);
    if (!pedidoId) return json(res, 400, { ok: false, message: 'pedidoId obrigatório' });

    // Não falhar se já completed
    const cur = (
      await sql`
        SELECT status FROM orders
        WHERE device_android_id = ${aid} AND id = ${pedidoId}
        LIMIT 1
      `
    ).rows[0];
    if (cur && cur.status === 'completed') {
      return json(res, 200, { ok: true, atualizado: false, message: 'Pedido já concluído; não marcado como falha.' });
    }

    const q = await sql`
      UPDATE orders
      SET status = 'failed', fail_reason = ${motivo}
      WHERE device_android_id = ${aid}
        AND status IN ('pending', 'processing', 'queued', 'running')
        AND (id = ${pedidoId} OR parent_order_id = ${pedidoId})
      RETURNING id
    `;

    await recordManyOrderEvents(q.rows.map(r => r.id), {
      parentOrderId: pedidoId, eventType: 'order_failed',
      toStatus: 'failed', actor: 'android_device', source: 'transfer_app',
      detail: { reason: motivo }
    });

    // Gera feedback persistente também para falhas, apenas quando todas as
    // partes do pedido principal já chegaram a um estado terminal.
    const parentRows = (await sql`
      SELECT id,type,number,quantity_mb,value_mt,bot_group_id,status,fail_reason
      FROM orders WHERE id=${pedidoId} OR parent_order_id=${pedidoId}
      ORDER BY part_number ASC
    `).rows;
    const terminal = new Set(['completed','failed','cancelled','canceled']);
    if (parentRows.length && parentRows.every(r => terminal.has(String(r.status || '').toLowerCase()))) {
      const first = parentRows[0];
      const payload = {
        pedidoId,
        status: parentRows.every(r => r.status === 'completed') ? 'completed' : 'failed',
        tipo: first.type || 'megas',
        numero: first.number || '',
        quantidadeMB: parentRows.reduce((n,r) => n + Number(r.quantity_mb || 0), 0),
        valorMT: Number(first.value_mt || 0),
        groupId: first.bot_group_id || '',
        motivo: parentRows.find(r => r.fail_reason)?.fail_reason || motivo
      };
      if (payload.groupId) {
        await sql`INSERT INTO order_feedback_outbox(order_id,group_id,payload)
          VALUES(${pedidoId},${payload.groupId},${JSON.stringify(payload)}::jsonb)
          ON CONFLICT(order_id) DO NOTHING`;
      }
    }
    return json(res, 200, { ok: true, atualizado: q.rows.length > 0, ids: q.rows.map((r) => r.id) });
  } catch (e) {
    const failedId = diagnosticOrderId;
    if (failedId) await recordOrderDiagnostic({ orderId: failedId, stage: 'device_failure_report', code: 'ORDER_FAILURE_API_ERROR', message: e.message, source: 'transfer_app', actor: 'android_device' });
    return json(res, 500, { ok: false, message: e.message });
  }
};
