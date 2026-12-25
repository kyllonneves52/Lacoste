const { sql } = require('../../../db');
const { json } = require('../../../common');

/**
 * Lista pedidos do dispositivo para o app (WebView).
 * - Inclui pending, processing, completed, failed, cancelled
 * - Mostra os mais recentes (últimos 80) + todos os pending activos
 * - Dados detalhados: número, MB, valor, datas, source (manual/bot), motivo de falha
 */
module.exports = async (req, res) => {
  try {
    const aid = String(req.headers['x-android-id'] || '');
    const appToken = String(req.headers['x-app-token'] || '');

    const d = (await sql`SELECT * FROM devices WHERE android_id=${aid} LIMIT 1`).rows[0];
    if (
      !d ||
      !appToken ||
      appToken !== d.token ||
      d.status !== 'active' ||
      (d.license_expires_at && new Date(d.license_expires_at) <= new Date())
    ) {
      return json(res, 403, { ok: false, message: 'Dispositivo não autorizado.' });
    }

    // 1) Todos os pending / processing deste dispositivo (para a fila)
    const pendingQ = await sql`
      SELECT
        o.id,
        o.type,
        o.number,
        o.quantity_mb,
        o.value_mt,
        o.payment_id,
        o.payment_date,
        o.payment_time,
        o.test_mode,
        o.status,
        o.source,
        o.created_at,
        o.completed_at,
        o.fail_reason,
        o.cancelled_at,
        o.parent_order_id,
        o.part_number,
        o.total_parts,
        pv.status AS verification_status
      FROM orders o
      LEFT JOIN payment_verifications pv ON pv.order_id = o.id
      WHERE o.device_android_id = ${aid}
        AND o.status IN ('pending', 'processing', 'queued', 'running')
        AND (pv.status IS NULL OR pv.status = 'verified')
      ORDER BY o.created_at ASC
      LIMIT 30
    `;

    // 2) Histórico recente (concluídos / falhados / cancelados) — últimos 60
    const histQ = await sql`
      SELECT
        o.id,
        o.type,
        o.number,
        o.quantity_mb,
        o.value_mt,
        o.payment_id,
        o.payment_date,
        o.payment_time,
        o.test_mode,
        o.status,
        o.source,
        o.created_at,
        o.completed_at,
        o.fail_reason,
        o.cancelled_at,
        o.parent_order_id,
        o.part_number,
        o.total_parts,
        pv.status AS verification_status
      FROM orders o
      LEFT JOIN payment_verifications pv ON pv.order_id = o.id
      WHERE o.device_android_id = ${aid}
        AND o.status NOT IN ('pending', 'processing', 'queued', 'running')
      ORDER BY COALESCE(o.completed_at, o.cancelled_at, o.created_at) DESC
      LIMIT 60
    `;

    const mapRow = (o) => {
      const st = String(o.status || 'pending').toLowerCase();
      let estado = st;
      if (st === 'completed' || st === 'done' || st === 'ok') estado = 'concluido';
      else if (st === 'failed' || st === 'fail' || st === 'error') estado = 'falhou';
      else if (st === 'cancelled' || st === 'canceled') estado = 'cancelado';
      else if (st === 'processing' || st === 'running' || st === 'queued') estado = 'andamento';
      else if (st === 'pending') estado = 'pendente';

      const created = o.created_at ? String(o.created_at) : '';
      const completed = o.completed_at ? String(o.completed_at) : '';
      const cancelled = o.cancelled_at ? String(o.cancelled_at) : '';

      return {
        pedidoId: o.id,
        id: o.id,
        tipo: o.type || 'megas',
        numero: o.number || '',
        number: o.number || '',
        quantidadeMB: o.quantity_mb != null ? Number(o.quantity_mb) : null,
        mb: o.quantity_mb != null ? Number(o.quantity_mb) : null,
        quantity_mb: o.quantity_mb != null ? Number(o.quantity_mb) : null,
        valorMT: o.value_mt != null ? Number(o.value_mt) : null,
        value_mt: o.value_mt != null ? Number(o.value_mt) : null,
        paymentId: o.payment_id || null,
        paymentDate: o.payment_date || null,
        paymentTime: o.payment_time || null,
        testMode: !!(o.test_mode === true || o.test_mode === 1 || o.test_mode === '1'),
        status: o.status,
        estado,
        source: o.source || null,
        origem: o.source || (o.test_mode ? 'teste' : 'bot'),
        createdAt: created,
        quando: created ? created.slice(0, 16).replace('T', ' ') : '',
        completedAt: completed,
        cancelledAt: cancelled,
        failReason: o.fail_reason || null,
        motivo: o.fail_reason || null,
        parentOrderId: o.parent_order_id || null,
        partNumber: o.part_number != null ? Number(o.part_number) : null,
        totalParts: o.total_parts != null ? Number(o.total_parts) : null,
        // Fluxo original:
        // - Sem linha de verificação (sms off / manual) → true
        // - Com verificação → só true se verified
        paymentVerified:
          !o.verification_status
          || o.verification_status === 'verified',
        verificationStatus: o.verification_status || null
      };
    };

    const pending = (pendingQ.rows || []).map(mapRow);
    const historico = (histQ.rows || []).map(mapRow);

    // Junta: pending primeiro, depois histórico (sem duplicar ids)
    const seen = new Set();
    const pedidos = [];
    for (const p of pending) {
      if (!seen.has(p.pedidoId)) {
        seen.add(p.pedidoId);
        pedidos.push(p);
      }
    }
    for (const p of historico) {
      if (!seen.has(p.pedidoId)) {
        seen.add(p.pedidoId);
        pedidos.push(p);
      }
    }

    const contagem = {
      pendente: pending.filter((p) => p.estado === 'pendente').length,
      andamento: pending.filter((p) => p.estado === 'andamento').length,
      concluido: historico.filter((p) => p.estado === 'concluido').length,
      falhou: historico.filter((p) => p.estado === 'falhou').length,
      cancelado: historico.filter((p) => p.estado === 'cancelado').length,
      total: pedidos.length
    };

    return json(res, 200, {
      ok: true,
      pedidos,
      contagem,
      message: `${contagem.pendente} pendente(s), ${contagem.andamento} em andamento, ${contagem.concluido} concluído(s) recentes`
    });
  } catch (e) {
    console.error('pedidos/dispositivo error', e);
    return json(res, 500, { ok: false, message: e.message || String(e) });
  }
};
