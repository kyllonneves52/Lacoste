'use strict';

const { sql } = require('./db');
const { recordOrderEvent } = require('./orderLifecycle');
const { recordOrderDiagnostic } = require('./orderDiagnostics');

// A transfer in processing/running may already have reached the operator network.
// Recovery therefore creates a review task; it NEVER repeats USSD automatically.
async function scanStaleOrders({ minutes = 5, limit = 100 } = {}) {
  const age = Math.max(2, Math.min(1440, Number(minutes) || 5));
  const cap = Math.max(1, Math.min(300, Number(limit) || 100));
  const found = await sql`
    SELECT id, parent_order_id, status, device_android_id, bot_group_id, created_at
    FROM orders
    WHERE status IN ('processing','running')
      AND COALESCE(completed_at, created_at) < NOW() - (${age} * INTERVAL '1 minute')
    ORDER BY created_at ASC
    LIMIT ${cap}
  `;
  let created = 0;
  for (const row of found.rows) {
    const result = await sql`
      INSERT INTO order_recovery_jobs(order_id,parent_order_id,reason,status,source,created_at,updated_at)
      VALUES(${String(row.id)},${row.parent_order_id ? String(row.parent_order_id) : null},'TRANSFER_RESULT_UNKNOWN','open','stale_order_scan',NOW(),NOW())
      ON CONFLICT (order_id) WHERE status='open' DO NOTHING
      RETURNING id
    `;
    if (result.rows.length) {
      created++;
      await recordOrderEvent({
        orderId: row.id, parentOrderId: row.parent_order_id,
        eventType: 'recovery_review_created', fromStatus: row.status, toStatus: row.status,
        actor: 'recovery_service', source: 'stale_order_scan',
        detail: { reason: 'TRANSFER_RESULT_UNKNOWN' },
        eventKey: `recovery-review:${row.id}`
      });
      await recordOrderDiagnostic({
        orderId: row.id, parentOrderId: row.parent_order_id,
        stage: 'transfer_reconciliation', code: 'TRANSFER_RESULT_UNKNOWN', severity: 'warning',
        message: 'O pedido ficou em execução por demasiado tempo. É necessária reconciliação manual; nenhuma transferência foi repetida.',
        source: 'recovery_service', actor: 'system',
        context: { deviceId: row.device_android_id || '', source: 'stale_order_scan' }
      });
    }
  }
  return { scanned: found.rows.length, created };
}

async function listRecoveryJobs({ orderId = '', limit = 100 } = {}) {
  const cap = Math.max(1, Math.min(300, Number(limit) || 100));
  if (orderId) {
    return (await sql`
      SELECT r.*,o.status AS order_status,o.type,o.number,o.quantity_mb,o.value_mt,o.device_android_id,o.bot_group_id
      FROM order_recovery_jobs r LEFT JOIN orders o ON o.id=r.order_id
      WHERE r.order_id=${String(orderId)} OR r.parent_order_id=${String(orderId)}
      ORDER BY r.created_at DESC LIMIT ${cap}
    `).rows;
  }
  return (await sql`
    SELECT r.*,o.status AS order_status,o.type,o.number,o.quantity_mb,o.value_mt,o.device_android_id,o.bot_group_id
    FROM order_recovery_jobs r LEFT JOIN orders o ON o.id=r.order_id
    ORDER BY CASE WHEN r.status='open' THEN 0 ELSE 1 END,r.created_at DESC LIMIT ${cap}
  `).rows;
}

async function resolveRecoveryJob({ jobId, action, actor = 'admin' }) {
  const job = (await sql`SELECT * FROM order_recovery_jobs WHERE id=${Number(jobId)} AND status='open' LIMIT 1`).rows[0];
  if (!job) return { ok: false, status: 404, message: 'Tarefa de recuperação aberta não encontrada.' };

  if (action === 'confirm_not_sent') {
    // This is an explicit human assertion. Only the exact order row is requeued.
    const changed = await sql`
      UPDATE orders SET status='queued',fail_reason=NULL
      WHERE id=${job.order_id} AND status IN ('processing','running')
      RETURNING id,status
    `;
    if (!changed.rows.length) {
      return { ok: false, status: 409, message: 'O pedido já mudou de estado. Não foi alterado.' };
    }
    await sql`
      UPDATE order_recovery_jobs
      SET status='resolved',resolution='CONFIRMED_NOT_SENT',resolved_by=${String(actor).slice(0,100)},resolved_at=NOW(),updated_at=NOW()
      WHERE id=${job.id} AND status='open'
    `;
    await recordOrderEvent({ orderId: job.order_id, parentOrderId: job.parent_order_id,
      eventType: 'recovery_confirmed_not_sent', fromStatus: 'processing', toStatus: 'queued',
      actor, source: 'admin_recovery', detail: { recoveryJobId: job.id }, eventKey: `recovery-not-sent:${job.id}` });
    return { ok: true, status: 200, message: 'Pedido devolvido à fila. A confirmação de que nenhuma transferência foi enviada ficou registada.' };
  }

  if (action === 'mark_reviewed') {
    await sql`
      UPDATE order_recovery_jobs
      SET status='resolved',resolution='REVIEWED_NO_RETRY',resolved_by=${String(actor).slice(0,100)},resolved_at=NOW(),updated_at=NOW()
      WHERE id=${job.id} AND status='open'
    `;
    await recordOrderEvent({ orderId: job.order_id, parentOrderId: job.parent_order_id,
      eventType: 'recovery_reviewed', actor, source: 'admin_recovery',
      detail: { recoveryJobId: job.id }, eventKey: `recovery-reviewed:${job.id}` });
    return { ok: true, status: 200, message: 'Análise registada. O estado do pedido não foi alterado.' };
  }
  return { ok: false, status: 400, message: 'Ação inválida.' };
}

module.exports = { scanStaleOrders, listRecoveryJobs, resolveRecoveryJob };
