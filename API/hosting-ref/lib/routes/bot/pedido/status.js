const { sql } = require('../../../db');
const { json, body } = require('../../../common');
const { aggregateOrder } = require('../../../orderLifecycle');
const { latestOrderDiagnostic } = require('../../../orderDiagnostics');

module.exports = async (req, res) => {
  if (String(req.headers['x-bot-token'] || '') !== String(process.env.LACOSTE_BOT_TOKEN || '')) {
    return json(res, 403, { ok: false, message: 'Bot não autorizado.' });
  }
  if (req.method !== 'POST') {
    return json(res, 405, { ok: false, message: 'Método não permitido.' });
  }

  try {
    const b = await body(req);
    const pedidoId = String(b.pedidoId || '');
    const groupId = String(b.groupId || '');
    if (!pedidoId) return json(res, 400, { ok: false, message: 'pedidoId obrigatório.' });

    await sql`UPDATE payment_verifications SET status='expired',failure_reason='Nenhum SMS válido recebido dentro de 10 minutos.',updated_at=NOW() WHERE status='pending' AND expires_at::timestamptz <= NOW()`;
    await sql`UPDATE orders SET status='failed',fail_reason='Pagamento não verificado dentro de 10 minutos. O SMS de recebimento com o mesmo ID não chegou a tempo.' WHERE status='waiting_verification' AND id IN (SELECT order_id FROM payment_verifications WHERE status='expired')`;

    const q = await sql`
      SELECT *
      FROM orders
      WHERE
        (id = ${pedidoId} OR parent_order_id = ${pedidoId})
        AND bot_group_id = ${groupId}
      ORDER BY part_number ASC
    `;

    if (!q.rows.length) {
      return json(res, 404, { ok: false, message: 'Pedido não encontrado.' });
    }

    const rows = q.rows;
    const aggregate = aggregateOrder(rows);
    const total = aggregate.totalParts;
    const done = aggregate.completedParts;
    const failed = rows.find(x => x.status === 'failed');
    const cancelled = rows.find(x => x.status === 'cancelled');
    const waiting = rows.find(x => x.status === 'waiting_verification');
    const status = aggregate.status;

    const o = rows[0];
    const quantidadeMB = rows.reduce((totalMB, x) => totalMB + Number(x.quantity_mb || 0), 0);
    const verificationRows = (await sql`
      SELECT status,expected_provider,expected_payment_id,amount_mt,expires_at,received_at,verified_at,sms_sender,failure_reason
      FROM payment_verifications WHERE order_id IN (SELECT id FROM orders WHERE id=${pedidoId} OR parent_order_id=${pedidoId})
      ORDER BY created_at ASC
    `).rows;
    const verification = verificationRows.length ? {
      enabled: true,
      status: verificationRows.every(x => x.status === 'verified') ? 'verified' : (verificationRows.some(x => x.status === 'expired') ? 'expired' : 'pending'),
      provider: verificationRows[0].expected_provider,
      paymentId: verificationRows[0].expected_payment_id,
      amount: Number(verificationRows[0].amount_mt || 0),
      expiresAt: verificationRows[0].expires_at,
      receivedAt: verificationRows.find(x => x.received_at)?.received_at || null,
      verifiedAt: verificationRows.find(x => x.verified_at)?.verified_at || null,
      partsVerified: verificationRows.filter(x => x.status === 'verified').length,
      partsTotal: verificationRows.length,
      failureReason: verificationRows.find(x => x.failure_reason)?.failure_reason || null
    } : { enabled: false, status: 'off' };
    let motivo = '';
    if (failed) motivo = failed.fail_reason || 'Pedido não concluído.';
    else if (cancelled) motivo = 'Pedido cancelado.';
    else if (waiting) motivo = 'Aguardando SMS oficial de recebimento. Prazo máximo: 10 minutos.';

    const diagnostico = await latestOrderDiagnostic(pedidoId);

    const events = (await sql`
      SELECT event_type,from_status,to_status,actor,source,detail,created_at
      FROM order_events
      WHERE order_id IN (SELECT id FROM orders WHERE id=${pedidoId} OR parent_order_id=${pedidoId})
         OR parent_order_id=${pedidoId}
      ORDER BY created_at ASC
      LIMIT 100
    `).rows;

    return json(res, 200, {
      ok: true,
      pedido: {
        pedidoId,
        tipo: o.type,
        numero: o.number,
        quantidadeMB,
        valorMT: o.value_mt,
        status,
        motivo,
        erro: motivo,
        partesTotal: total,
        partesConcluidas: done,
        partesFalhadas: aggregate.failedParts,
        partesCanceladas: aggregate.cancelledParts,
        partesAguardandoVerificacao: aggregate.waitingParts,
        groupId: o.bot_group_id,
        createdAt: o.created_at,
        verification,
        diagnostico: diagnostico ? { etapa: diagnostico.stage, codigo: diagnostico.code, gravidade: diagnostico.severity, mensagem: diagnostico.message, origem: diagnostico.source, atualizadoEm: diagnostico.created_at } : null,
        eventos: events
      }
    });
  } catch (e) {
    console.error('ERRO STATUS PEDIDO:', e);
    return json(res, 500, { ok: false, message: e.message });
  }
};
