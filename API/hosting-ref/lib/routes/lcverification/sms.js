const {sql}=require('../../db');
const {json,body,detectIncomingPaymentProvider,extractIncomingPaymentId,extractIncomingPaymentAmount,normalizePaymentProvider,normalizePaymentId}=require('../../common');
const {notifyDevice}=require('../../push');
const crypto=require('crypto');

module.exports=async(req,res)=>{
  if(req.method!=='POST')return json(res,405,{ok:false,message:'Método não permitido.'});
  try{
    const b=await body(req);
    const did=String(req.headers['x-verification-device']||b.deviceId||'').trim();
    const tok=String(req.headers['x-verification-token']||req.headers['x-app-token']||b.token||'').trim();
    if(!did || !tok) return json(res,403,{ok:false,message:'ID e token do LC Verification são obrigatórios.'});
    const vd=(await sql`
      SELECT id,mb_android_id FROM verification_devices
      WHERE (id=${did} OR device_id=${did}) AND token=${tok}
      AND status='active' LIMIT 1
    `).rows[0];
    if(!vd)return json(res,403,{ok:false,message:'Dispositivo LC Verification não autorizado.'});

    const text=String(b.text||b.sms||'').trim();
    const provider=normalizePaymentProvider(b.provider||detectIncomingPaymentProvider(text));
    const pid=String(b.paymentId||extractIncomingPaymentId(text)||'').trim();
    const amount=b.amount==null?extractIncomingPaymentAmount(text):Number(b.amount);

    if(!pid||provider==='off'||!Number.isFinite(amount)||amount<=0){
      return json(res,400,{ok:false,message:'SMS de RECEBIMENTO inválido. Precisa de ID e valor de dinheiro recebido (não de envio).'});
    }
    const sender=String(b.sender||'').trim();
    const prior=(await sql`SELECT pv.id,pv.order_id,o.parent_order_id,o.device_android_id,o.status AS order_status
      FROM payment_verifications pv
      JOIN orders o ON o.id=pv.order_id
      WHERE pv.status='verified' AND pv.sms_text=${text} AND pv.sms_sender=${sender}
        AND pv.verification_device_id=${vd.id} LIMIT 1`).rows[0];
    if(prior){
      const rootId=String(prior.parent_order_id||prior.order_id);
      const all=(await sql`SELECT COUNT(*) AS total,
          SUM(CASE WHEN pv.status='verified' THEN 1 ELSE 0 END) AS verified
        FROM payment_verifications pv
        JOIN orders o ON o.id=pv.order_id
        WHERE o.id=${rootId} OR o.parent_order_id=${rootId}`).rows[0]||{};
      let push={sent:false,reason:'Pedido ainda não tem todas as verificações confirmadas.'};
      if(Number(all.total||0)>0 && Number(all.total||0)===Number(all.verified||0)
          && !['completed','failed','cancelled','canceled'].includes(String(prior.order_status||'').toLowerCase())){
        const mbAndroidId=prior.device_android_id||vd.mb_android_id;
        const device=(await sql`SELECT fcm_token FROM devices WHERE android_id=${mbAndroidId} LIMIT 1`).rows[0];
        // Repetir o FCM recupera uma entrega que falhou. A app protege o pedido
        // pelo ID e não deve iniciar uma segunda transferência.
        push=await notifyDevice(device?.fcm_token,{type:'NEW_ORDER',pedidoId:rootId,androidId:mbAndroidId,paymentVerified:'true'});
      }
      return json(res,200,{ok:true,status:'verified',duplicate:true,pedidoId:rootId,pushEnviado:!!push.sent,message:'Este SMS já foi processado; estado do pedido confirmado novamente.'});
    }

    const inboxId='IN-'+crypto.createHash('sha256').update(vd.id+'|'+sender+'|'+text).digest('hex').slice(0,40);

    // Expira apenas verificações pertencentes a este dispositivo (ou ao dispositivo MB
    // que ele está autorizado a servir). Um SMS de um aparelho nunca deve alterar
    // pedidos pendentes de outros aparelhos/grupos.
    await sql`UPDATE payment_verifications
      SET status='expired',failure_reason='Nenhum SMS válido recebido dentro de 10 minutos.',updated_at=NOW()
      WHERE status='pending' AND expires_at <= NOW()
        AND (verification_device_id=${vd.id} OR order_id IN (
          SELECT id FROM orders WHERE device_android_id=${vd.mb_android_id}
        ))`;
    await sql`UPDATE orders o SET status='failed',fail_reason='Pagamento não verificado dentro de 10 minutos.'
      WHERE o.status='waiting_verification'
        AND EXISTS (SELECT 1 FROM payment_verifications pv WHERE pv.order_id=o.id
          AND pv.status='expired' AND (pv.verification_device_id=${vd.id}
            OR pv.verification_device_id IS NULL OR o.device_android_id=${vd.mb_android_id}))`;

    const q=await sql`
      SELECT pv.*,o.device_android_id,o.payment_id,o.bot_group_id,o.id AS order_id,o.parent_order_id,o.total_parts
      FROM payment_verifications pv
      JOIN orders o ON o.id=pv.order_id
      WHERE pv.status='pending'
        AND pv.expires_at::timestamptz > NOW()
        AND UPPER(REGEXP_REPLACE(COALESCE(pv.expected_payment_id,''),'[.\\s-]','','g'))=UPPER(REGEXP_REPLACE(${pid},'[.\\s-]','','g'))
        AND (pv.verification_device_id=${vd.id} OR pv.verification_device_id IS NULL
             OR o.device_android_id=${vd.mb_android_id})
      ORDER BY pv.created_at ASC
      LIMIT 50
    `;

    const matches=q.rows.filter(x=>{
      const mode=normalizePaymentProvider(x.expected_provider);
      const okProv=(mode==='todos'||mode==='all'||mode===provider || !mode);
      const expAmt=Number(x.expected_amount);
      // tolerância 1 MT para arredondamentos SMS vs comprovativo
      const okVal=!Number.isFinite(expAmt)||expAmt<=0||Math.abs(expAmt-amount)<=1.01;
      return okProv&&okVal;
    });

    const roots = [...new Set(matches.map(x => String(x.parent_order_id || x.order_id)))];
    if(matches.length && roots.length > 1){
      // A mesma referência/valor apareceu em pedidos independentes. Não liberar
      // nenhum deles automaticamente: guardar para auditoria/associação segura.
      await sql`INSERT INTO verification_inbox
        (id,payment_id,amount_mt,provider,sms_text,sms_sender,verification_device_id,received_at,expires_at)
        VALUES(${inboxId},${pid},${amount},${provider},${text},${sender},${vd.id},NOW(),NOW()+INTERVAL '10 minutes') ON CONFLICT(id) DO NOTHING`;
      return json(res,200,{ok:true,matched:false,stored:true,ambiguous:true,message:'Referência encontrada em mais de um pedido. Nenhum pedido foi liberado automaticamente; requer conferência.',paymentId:pid,amount,provider});
    }

    if(!matches.length){
      // O SMS pode chegar antes do comprovativo/pedido. Não o descartamos:
      // guardamos temporariamente para casar quando o pedido for criado.
      await sql`INSERT INTO verification_inbox
        (id,payment_id,amount_mt,provider,sms_text,sms_sender,verification_device_id,received_at,expires_at)
        VALUES(${inboxId},${pid},${amount},${provider},${text},${sender},${vd.id},NOW(),NOW()+INTERVAL '10 minutes') ON CONFLICT(id) DO NOTHING`;
      return json(res,200,{ok:true,matched:false,stored:true,message:'Recebimento guardado temporariamente; será associado quando o pedido com o mesmo ID e valor for criado.',paymentId:pid,amount,provider});
    }

    const uRows=[];
    for(const match of matches){
      const u=await sql`
        UPDATE payment_verifications
        SET status='verified',provider=${provider},sms_text=${text},sms_sender=${sender},
            received_at=NOW(),verification_device_id=${vd.id},verified_at=NOW(),updated_at=NOW()
        WHERE id=${match.id} AND status='pending'
        RETURNING id,order_id
      `;
      if(u.rows[0]) uRows.push(u.rows[0]);
    }

    for(const row of uRows){
      await sql`UPDATE orders SET status='pending',source='lc_verification' WHERE id=${row.order_id} AND status='waiting_verification'`;
    }

    const parent=matches[0];
    const rootOrderId=String(parent.parent_order_id || parent.order_id);
    const androidId=parent.device_android_id||vd.mb_android_id;
    const expectedParts=Math.max(1,Number(parent.total_parts||1));
    const groupCount=(await sql`SELECT COUNT(*) AS n FROM orders WHERE id=${rootOrderId} OR parent_order_id=${rootOrderId}`).rows[0];
    const allPartsRegistered=Number(groupCount?.n||0)>=expectedParts;
    if(!allPartsRegistered){
      return json(res,200,{ok:true,status:'verified',awaitingParts:true,pedidoId:rootOrderId,provider,paymentId:pid,amount,partesLiberadas:uRows.length,message:'Pagamento validado. Aguardando o registo das restantes partes do mesmo pedido antes de libertar a transferência.'});
    }
    const dev=(await sql`SELECT fcm_token FROM devices WHERE android_id=${androidId} LIMIT 1`).rows[0];
    const push=await notifyDevice(dev?.fcm_token,{
      type:'NEW_ORDER',
      pedidoId:rootOrderId,
      androidId,
      paymentVerified:'true'
    });

    return json(res,200,{
      ok:true,
      status:'verified',
      pedidoId:rootOrderId,
      verificationId:matches[0].id,
      provider,
      paymentId:pid,
      amount,
      partesLiberadas:uRows.length,
      pushEnviado:push.sent
    });
  }catch(e){
    console.error(e);
    return json(res,500,{ok:false,message:e.message});
  }
};
