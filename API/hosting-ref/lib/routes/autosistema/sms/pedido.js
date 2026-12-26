'use strict';

const { sql } = require('../../../db');
const { json, body, id } = require('../../../common');
const { notifyDevice } = require('../../../push');

const LIMITE = 10240;

module.exports = async (req, res) => {
  if (req.method !== 'POST') {
    return json(res, 405, { ok: false, message: 'Método não permitido.' });
  }

  try {
    const aid = String(req.headers['x-android-id'] || '').trim();
    const tok = String(req.headers['x-app-token'] || '').trim();
    const device = (await sql`
      SELECT android_id, token, status, license_expires_at, fcm_token
      FROM devices WHERE android_id=${aid} LIMIT 1
    `).rows[0];

    if (!device || !aid || !tok || tok !== device.token || device.status !== 'active'
        || (device.license_expires_at && new Date(device.license_expires_at) <= new Date())) {
      return json(res, 403, { ok: false, message: 'Dispositivo Lacoste Auto não autorizado ou licença expirada.' });
    }

    const b = await body(req);
    const numero = String(b.numero || '').replace(/\D/g, '');
    const ref = String(b.pagamentoId || '').trim();
    const valor = Number(b.valorPagamento);
    const mb = Number(b.quantidadeMB);
    const sender = String(b.senderPhone || '').trim();
    const groupRequested = String(b.groupId || '').trim();

    if (!/^8[4-7]\d{7}$/.test(numero) || !ref || !Number.isFinite(valor) || valor <= 0
        || !Number.isFinite(mb) || mb <= 0 || !sender) {
      return json(res, 400, { ok: false, message: 'Número, referência, valor, pacote ou remetente inválido.' });
    }

    const duplicate = (await sql`
      SELECT id, status FROM orders
      WHERE UPPER(REPLACE(payment_id,'.',''))=UPPER(REPLACE(${ref},'.',''))
      LIMIT 1
    `).rows[0];
    if (duplicate) {
      return json(res, 409, {
        ok: false,
        message: 'Esta referência já foi submetida.',
        pedidoId: duplicate.id,
        status: duplicate.status
      });
    }

    let groups = (await sql`
      SELECT group_id, android_id FROM bot_group_devices
      WHERE android_id=${aid} AND active=1
    `).rows;
    if (groupRequested) groups = groups.filter(g => g.group_id === groupRequested);
    if (groups.length !== 1) {
      return json(res, 409, {
        ok: false,
        message: groups.length === 0
          ? 'Não existe grupo de vendas associado a este dispositivo. Associa o grupo no servidor e configura o mesmo ID no app.'
          : 'Este dispositivo tem vários grupos associados. Preenche o ID do grupo no app para escolher o correto.'
      });
    }

    const groupId = groups[0].group_id;
    const cfg = (await sql`
      SELECT mode, verification_enabled, verification_device_id
      FROM payment_verification_configs WHERE group_id=${groupId} LIMIT 1
    `).rows[0];
    const mode = String(cfg?.mode || 'off').toLowerCase();
    const verificationEnabled = !!cfg
      && (cfg.verification_enabled === true || Number(cfg.verification_enabled) === 1
        || String(cfg.verification_enabled).toLowerCase() === 'true')
      && ['voda', 'vodacom', 'mpesa', 'emola', 'movitel', 'todos', 'all'].includes(mode);

    let verificationDevice = null;
    if (verificationEnabled) {
      if (!cfg.verification_device_id) {
        return json(res, 409, { ok: false, message: 'A verificação SMS está ativa, mas não existe dispositivo LC Verification associado.' });
      }
      verificationDevice = (await sql`
        SELECT id, status, fcm_token FROM verification_devices
        WHERE id=${cfg.verification_device_id} LIMIT 1
      `).rows[0];
      if (!verificationDevice || verificationDevice.status !== 'active') {
        return json(res, 409, { ok: false, message: 'O dispositivo LC Verification não está ativo.' });
      }
    }

    const expectedProvider = ['voda', 'vodacom', 'mpesa'].includes(mode)
      ? 'voda'
      : (['emola', 'movitel'].includes(mode) ? 'emola' : 'todos');
    const parent = id('SMS');
    const parts = Math.ceil(mb / LIMITE);
    let remaining = mb;

    for (let i = 1; i <= parts; i++) {
      const quantity = Math.min(remaining, LIMITE);
      remaining -= quantity;
      const orderId = parts === 1 ? parent : `${parent}-P${i}`;

      await sql`
        INSERT INTO orders(
          id,type,number,quantity_mb,value_mt,payment_id,payment_date,payment_time,
          test_mode,status,device_android_id,bot_group_id,source,parent_order_id,part_number,total_parts
        ) VALUES(
          ${orderId},'megas',${numero},${quantity},${valor},${ref},'','',0,
          ${verificationEnabled ? 'waiting_verification' : 'pending'},${aid},${groupId},
          ${verificationEnabled ? 'sms' : 'sms_off'},${parts > 1 ? parent : null},${i},${parts}
        )
      `;

      if (verificationEnabled) {
        await sql`
          INSERT INTO payment_verifications(
            id,order_id,group_id,reference,expected_provider,provider,operator,
            expected_payment_id,amount_mt,expected_amount,expected_date,expected_time,
            status,expires_at,verification_device_id
          ) VALUES(
            ${id('VER')},${orderId},${groupId},${ref},${expectedProvider},${expectedProvider},
            ${expectedProvider},${ref},${valor},${valor},'','',
            'pending',NOW()+INTERVAL '10 minutes',${verificationDevice.id}
          )
        `;
      }
    }

    let pushResultado;
    let paymentMatched = false;
    if (!verificationEnabled) {
      // SMS OFF: não se tenta validar o pagamento neste dispositivo. O pedido
      // segue o fluxo normal de envio à internet, mantendo o FCM existente.
      pushResultado = await notifyDevice(device.fcm_token, {
        type: 'NEW_ORDER', pedidoId: parent, androidId: aid, paymentVerified: 'true'
      });
    } else {
      // Um SMS pode ter chegado antes da criação do pedido. Só é reutilizado
      // se pertencer ao dispositivo LC Verification associado a este grupo.
      const inbox = (await sql`
        SELECT id,provider,sms_text,sms_sender
        FROM verification_inbox
        WHERE matched_at IS NULL
          AND expires_at::timestamptz > NOW()
          AND UPPER(REPLACE(payment_id,'.',''))=UPPER(REPLACE(${ref},'.',''))
          AND ABS(COALESCE(amount_mt,0)-${valor})<0.05
          AND (${expectedProvider}='todos' OR provider='todos' OR provider=${expectedProvider})
          AND (verification_device_id=${verificationDevice.id} OR verification_device_id IS NULL)
        ORDER BY received_at ASC LIMIT 1
      `).rows[0];

      if (inbox) {
        paymentMatched = true;
        await sql`
          UPDATE payment_verifications
          SET status='verified',provider=${inbox.provider},sms_text=${inbox.sms_text},
              sms_sender=${inbox.sms_sender},received_at=NOW(),verified_at=NOW(),updated_at=NOW()
          WHERE order_id IN (SELECT id FROM orders WHERE id=${parent} OR parent_order_id=${parent})
            AND status='pending'
        `;
        await sql`
          UPDATE orders SET status='pending',source='lc_verification'
          WHERE (id=${parent} OR parent_order_id=${parent}) AND status='waiting_verification'
        `;
        await sql`UPDATE verification_inbox SET matched_at=NOW() WHERE id=${inbox.id} AND matched_at IS NULL`;
        pushResultado = await notifyDevice(device.fcm_token, {
          type: 'NEW_ORDER', pedidoId: parent, androidId: aid, paymentVerified: 'true'
        });
      } else {
        pushResultado = await notifyDevice(verificationDevice.fcm_token, {
          type: 'NEW_PAYMENT_VERIFICATION', pedidoId: parent, paymentId: ref,
          valueMT: String(valor), paymentProvider: mode,
          deadline: new Date(Date.now() + 600000).toISOString()
        });
      }
    }

    return json(res, 200, {
      ok: true,
      pedidoId: parent,
      status: verificationEnabled && !paymentMatched ? 'waiting_verification' : 'pending',
      partes: parts,
      verificationRequired: verificationEnabled,
      pushEnviado: !!pushResultado?.sent,
      pushDetalhe: pushResultado?.sent
        ? { messageId: pushResultado.messageId, attempts: pushResultado.attempts }
        : { reason: pushResultado?.reason, message: pushResultado?.message,
            retryable: pushResultado?.retryable, invalidToken: pushResultado?.invalidToken,
            attempts: pushResultado?.attempts },
      message: !verificationEnabled
        ? 'Verificação SMS desligada. Pedido encaminhado para o envio normal.'
        : (paymentMatched ? 'Pagamento validado. Pedido encaminhado para a fila.' : 'Pedido registado. A aguardar validação do pagamento pelo LC Verification.')
    });
  } catch (e) {
    console.error('SMS ORDER ERROR', e);
    return json(res, 500, { ok: false, message: e.message || 'Erro interno.' });
  }
};
