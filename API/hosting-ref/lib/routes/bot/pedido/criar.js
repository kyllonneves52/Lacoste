const { sql } = require('../../../db');
const { json, body, id, idWithQueue } = require('../../../common');
const { notifyDevice } = require('../../../push');
const { recordOrderEvent } = require('../../../orderLifecycle');

const LIMITE = 10240;

module.exports = async (req, res) => {
  if (req.method !== 'POST') return json(res, 405, { ok: false, message: 'Método não permitido.' });
  try {
    if (String(req.headers['x-bot-token'] || '') !== String(process.env.LACOSTE_BOT_TOKEN || '')) {
      return json(res, 403, { ok: false, message: 'Bot não autorizado.' });
    }

    const b = await body(req);
    const numero = String(b.numero || '').replace(/\D/g, '');
    const tipo = String(b.tipo || 'megas').toLowerCase();
    const mb = Number(b.quantidadeMB || 0);
    const valorCredito = Number(b.valorMT || b.valorPagamento || 0);
    const groupId = String(b.groupId || '').trim();
    if (
      !/^8[4-7]\d{7}$/.test(numero) ||
      !groupId.endsWith('@g.us') ||
      !['megas', 'credito'].includes(tipo) ||
      (tipo === 'megas' && (!Number.isFinite(mb) || mb <= 0)) ||
      (tipo === 'credito' && (!Number.isFinite(valorCredito) || valorCredito <= 0))
    ) {
      return json(res, 400, { ok: false, message: 'Dados inválidos: tipo, número ou quantidade/valor.' });
    }

    const g = (await sql`
      SELECT g.android_id,d.status,d.license_expires_at,d.fcm_token
      FROM bot_group_devices g JOIN devices d ON d.android_id=g.android_id
      WHERE g.group_id=${groupId} AND g.active=1 LIMIT 1
    `).rows[0];
    if (!g) return json(res, 400, { ok: false, message: 'Este grupo não tem dispositivo associado.' });
    if (g.status !== 'active' || (g.license_expires_at && new Date(g.license_expires_at) <= new Date())) {
      return json(res, 400, { ok: false, message: 'Dispositivo inativo ou licença expirada.' });
    }

    const externalParent = String(b.parentOrderId || '').trim();
    const declaredTotal = Math.max(0, Math.floor(Number(b.totalParts || 0)));
    const declaredPart = Math.max(0, Math.floor(Number(b.partNumber || 0)));
    const groupedExternal = !!externalParent;
    if (groupedExternal && (declaredTotal < 2 || declaredPart < 1 || declaredPart > declaredTotal || tipo !== 'megas' || mb > LIMITE)) {
      return json(res, 400, { ok: false, message: 'Dados de agrupamento de partes inválidos.' });
    }
    // Posição na fila: quantos pedidos ainda à espera neste dispositivo + 1
    let queuePos = 1;
    try {
      const qpos = (await sql`
        SELECT COUNT(*)::int AS n FROM orders
        WHERE device_android_id=${g.android_id}
          AND status IN ('pending','queued','sent','received','processing','running','waiting_verification')
      `).rows[0];
      queuePos = Math.max(1, Number(qpos?.n || 0) + 1);
    } catch (_) {}
    const parent = externalParent || idWithQueue('PED', queuePos);
    const partes = tipo === 'megas' ? Math.ceil(mb / LIMITE) : 1;
    let restante = mb;
    const cfg = (await sql`SELECT mode,verification_enabled,verification_device_id FROM payment_verification_configs WHERE group_id=${groupId} LIMIT 1`).rows[0];
    const requestedVerification = b.smsVerificationActive === false ? false : (b.smsVerificationActive === true ? true : null);
    const verificar = String(b.modoPagamento || '').toLowerCase() !== 'manual' &&
      (requestedVerification === false ? false : requestedVerification === true ? true : !!cfg?.verification_enabled && ['voda','vodacom','mpesa','emola','movitel','todos','all'].includes(String(cfg.mode || '').toLowerCase()));
    const paymentRef = String(b.pagamentoId || b.paymentId || '').trim();
    const paymentAmount = Number(b.valorPagamento ?? b.valorMT ?? 0);
    if (verificar && (!paymentRef || !Number.isFinite(paymentAmount) || paymentAmount <= 0)) {
      return json(res, 400, { ok: false, message: 'Comprovativo sem referência/ID ou valor válido.' });
    }
    if (verificar && !cfg?.verification_device_id) {
      return json(res, 409, { ok: false, message: 'LC Verification está ativo, mas nenhum dispositivo de verificação foi associado ao grupo.' });
    }

    let verifier = null;
    if (verificar) {
      verifier = (await sql`SELECT id,status,fcm_token,apns_token FROM verification_devices WHERE id=${cfg.verification_device_id} LIMIT 1`).rows[0];
      if (!verifier || verifier.status !== 'active') {
        return json(res, 409, { ok: false, message: 'Dispositivo LC Verification não está ativo.' });
      }

      // A API também protege contra reutilização de uma referência já registada,
      // mesmo que o processo do bot tenha reiniciado ou esteja noutro host.
      const duplicate = (await sql`
        SELECT pv.id,pv.status,o.bot_group_id
        FROM payment_verifications pv JOIN orders o ON o.id=pv.order_id
        WHERE UPPER(REPLACE(COALESCE(pv.expected_payment_id,pv.reference,''),'.','')) = UPPER(REPLACE(${paymentRef},'.',''))
          AND pv.status IN ('pending','verified','expired','rejected')
          AND COALESCE(o.parent_order_id,o.id) <> ${parent}
        LIMIT 1
      `).rows[0];
      if (duplicate) {
        return json(res, 409, { ok: false, message: 'Esta referência de pagamento já está associada a outro pedido. Não foi criado um segundo envio.' });
      }
    }

    // Criar todas as partes primeiro; só depois casar um SMS que tenha chegado
    // antes do pedido. Assim, um comprovativo valida o pedido dividido inteiro.
    for (let i = 1; i <= partes; i++) {
      const q = tipo === 'megas' ? Math.min(restante, LIMITE) : 0;
      if (tipo === 'megas') restante -= q;
      const oid = groupedExternal ? `${parent}-P${declaredPart}` : (partes === 1 ? parent : `${parent}-P${i}`);
      await sql`
        INSERT INTO orders(id,type,number,quantity_mb,value_mt,payment_id,payment_date,payment_time,test_mode,status,device_android_id,bot_group_id,source,parent_order_id,part_number,total_parts)
        VALUES(${oid},${tipo === 'credito' ? 'credito' : 'megas'},${numero},${q},${tipo === 'credito' ? valorCredito : Number(b.valorPagamento || b.valorMT || 0) || null},${partes > 1 ? `${paymentRef}-P${i}` : paymentRef},${String(b.pagamentoDate || b.paymentDate || '')},${String(b.pagamentoTime || b.paymentTime || '')},${String(b.modoPagamento || '') === 'manual' ? 1 : 0},${verificar ? 'waiting_verification' : 'pending'},${g.android_id},${groupId},${String(b.origem || 'bot')},${groupedExternal ? parent : (partes > 1 ? parent : null)},${groupedExternal ? declaredPart : i},${groupedExternal ? declaredTotal : partes})
      `;
      await recordOrderEvent({
        orderId: oid,
        parentOrderId: groupedExternal ? parent : (partes > 1 ? parent : null),
        eventType: 'order_created',
        toStatus: verificar ? 'waiting_verification' : 'pending',
        actor: 'bot', source: String(b.origem || 'bot'),
        detail: { groupId, deviceAndroidId: g.android_id, type: tipo, number: numero, quantityMB: q, partNumber: groupedExternal ? declaredPart : i, totalParts: groupedExternal ? declaredTotal : partes },
        eventKey: `created:${oid}`
      });
      if (verificar) {
        const mode = String(cfg.mode || 'todos').toLowerCase();
        const expected = ['voda','vodacom','mpesa'].includes(mode) ? 'voda' : (['emola','movitel'].includes(mode) ? 'emola' : 'todos');
        await sql`
          INSERT INTO payment_verifications(id,order_id,group_id,reference,expected_provider,provider,operator,expected_payment_id,amount_mt,expected_amount,expected_date,expected_time,status,expires_at,verification_device_id)
          VALUES(${id('VER')},${oid},${groupId},${paymentRef},${expected},${expected},${expected},${paymentRef},${paymentAmount},${paymentAmount},${String(b.pagamentoDate || b.paymentDate || '')},${String(b.pagamentoTime || b.paymentTime || '')},'pending',NOW()+INTERVAL '10 minutes',${cfg.verification_device_id})
        `;
      }
    }

    const finalExternalPart = !groupedExternal || declaredPart === declaredTotal;
    if (verificar && finalExternalPart) {
      // Normaliza o mode para o mesmo valor que o LC Verification guarda (voda / emola / todos)
      const rawMode = String(cfg.mode || 'todos').toLowerCase();
      const mode = (rawMode === 'vodacom' || rawMode === 'mpesa') ? 'voda'
                 : (rawMode === 'movitel' ? 'emola' : rawMode);
      // Aceita match mesmo com variação de pontos no ID e pequena diferença de valor
      const inbox = (await sql`
        SELECT id,provider,sms_text,sms_sender,verification_device_id
        FROM verification_inbox
        WHERE matched_at IS NULL AND expires_at::timestamptz > NOW()
          AND UPPER(REPLACE(REPLACE(COALESCE(payment_id,''),'.',''),'-',''))=UPPER(REPLACE(REPLACE(${paymentRef},'.',''),'-',''))
          AND ABS(COALESCE(amount_mt,0)-${paymentAmount}) < 1
          AND (
            ${mode === 'todos' || mode === 'all'}
            OR provider = 'todos'
            OR provider = ${mode}
            OR (${mode === 'voda'} AND provider IN ('voda','vodacom','mpesa'))
            OR (${mode === 'emola'} AND provider IN ('emola','movitel'))
          )
          AND (verification_device_id=${cfg.verification_device_id} OR verification_device_id IS NULL)
        ORDER BY received_at ASC LIMIT 1
      `).rows[0];
      if (inbox) {
        await sql`
          UPDATE payment_verifications
          SET status='verified',provider=${inbox.provider},sms_text=${inbox.sms_text},sms_sender=${inbox.sms_sender},received_at=NOW(),verified_at=NOW(),updated_at=NOW()
          WHERE status='pending' AND order_id IN (SELECT id FROM orders WHERE id=${parent} OR parent_order_id=${parent})
        `;
        await sql`UPDATE orders SET status='pending',source='lc_verification' WHERE (id=${parent} OR parent_order_id=${parent}) AND status='waiting_verification'`;
        await sql`UPDATE verification_inbox SET matched_at=NOW() WHERE id=${inbox.id} AND matched_at IS NULL`;
        await recordOrderEvent({ orderId: parent, parentOrderId: groupedExternal ? parent : null, eventType: 'payment_verified', fromStatus: 'waiting_verification', toStatus: 'pending', actor: 'lc_verification', source: 'sms', detail: { inboxId: inbox.id, provider: inbox.provider }, eventKey: `payment-verified:${parent}:${inbox.id}` });
      }
    }

    let paymentVerified = false;
    // Se o inbox acabou de ser casado acima, garante que paymentVerified fica true
    // (evita qualquer race/consistência de leitura na query de contagem)
    if (verificar && finalExternalPart) {
      const justMatched = (await sql`
        SELECT COUNT(*) AS n FROM payment_verifications
        WHERE status='verified'
          AND order_id IN (SELECT id FROM orders WHERE id=${parent} OR parent_order_id=${parent})
      `).rows[0];
      if (Number(justMatched?.n || 0) > 0) {
        paymentVerified = true;
      }
    }
    if (verificar && finalExternalPart && groupedExternal) {
      const earlierVerified = (await sql`
        SELECT provider,sms_text,sms_sender,received_at,verification_device_id
        FROM payment_verifications
        WHERE status='verified' AND expected_payment_id=${paymentRef}
          AND order_id IN (SELECT id FROM orders WHERE id=${parent} OR parent_order_id=${parent})
        ORDER BY verified_at ASC LIMIT 1
      `).rows[0];
      if (earlierVerified) {
        await sql`UPDATE payment_verifications
          SET status='verified',provider=${earlierVerified.provider},sms_text=${earlierVerified.sms_text},sms_sender=${earlierVerified.sms_sender},received_at=COALESCE(received_at,${earlierVerified.received_at}),verified_at=COALESCE(verified_at,NOW()),updated_at=NOW()
          WHERE status='pending' AND order_id IN (SELECT id FROM orders WHERE id=${parent} OR parent_order_id=${parent})`;
        await sql`UPDATE orders SET status='pending',source='lc_verification' WHERE (id=${parent} OR parent_order_id=${parent}) AND status='waiting_verification'`;
      }
    }
    if (verificar && finalExternalPart) {
      const counts = (await sql`
        SELECT COUNT(*) AS total,
          SUM(CASE WHEN status='verified' THEN 1 ELSE 0 END) AS verified
        FROM payment_verifications
        WHERE order_id IN (SELECT id FROM orders WHERE id=${parent} OR parent_order_id=${parent})
      `).rows[0] || {};
      paymentVerified = Number(counts.total || 0) > 0 && Number(counts.verified || 0) === Number(counts.total || 0);
    }

    let push = { sent: false, reason: groupedExternal && !finalExternalPart ? 'A aguardar as restantes partes do mesmo pedido.' : 'Sem push nesta etapa.' };
    if (groupedExternal && !finalExternalPart) {
      // A última parte fará a verificação consolidada e enviará a notificação.
    } else if (verificar && paymentVerified) {
      push = await notifyDevice(g.fcm_token, { type: 'NEW_ORDER', pedidoId: parent, androidId: g.android_id, paymentVerified: 'true' });
    } else if (verificar) {
      push = await notifyDevice(verifier.fcm_token, {
        type: 'NEW_PAYMENT_VERIFICATION',
        pedidoId: parent,
        paymentId: paymentRef,
        valueMT: String(paymentAmount),
        paymentProvider: cfg.mode,
        deadline: new Date(Date.now() + 600000).toISOString()
      });
    } else {
      push = await notifyDevice(g.fcm_token, { type: 'NEW_ORDER', pedidoId: parent, androidId: g.android_id });
    }

    return json(res, 200, {
      ok: true,
      pedidoId: parent,
      status: verificar && !paymentVerified ? 'waiting_verification' : 'pending',
      partes: groupedExternal ? declaredTotal : partes,
      parteRecebida: groupedExternal ? declaredPart : null,
      aguardandoOutrasPartes: groupedExternal && !finalExternalPart,
      limiteMB: LIMITE,
      verificacaoSMS: verificar,
      pagamentoVerificado: paymentVerified,
      prazoVerificacaoSegundos: verificar && !paymentVerified ? 600 : 0,
      modoVerificacao: verificar ? cfg.mode : 'off',
      pushEnviado: push.sent,
      pushDetalhe: push.sent ? { messageId: push.messageId, attempts: push.attempts } : { reason: push.reason, message: push.message, retryable: push.retryable, invalidToken: push.invalidToken, attempts: push.attempts }
    });
  } catch (e) {
    console.error(e);
    return json(res, 500, { ok: false, message: e.message });
  }
};
