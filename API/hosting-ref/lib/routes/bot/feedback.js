'use strict';
const crypto = require('crypto');
const { sql } = require('../../db');
const { json, body } = require('../../common');
function authorized(req) {
  const expected=String(process.env.LACOSTE_BOT_TOKEN||'');
  const supplied=String(req.headers['x-bot-token']||'');
  return !!expected && supplied.length===expected.length && crypto.timingSafeEqual(Buffer.from(supplied),Buffer.from(expected));
}
module.exports = async (req,res) => {
  if (!authorized(req)) return json(res,403,{ok:false,message:'Bot não autorizado.'});
  if (req.method !== 'POST') return json(res,405,{ok:false,message:'Método não permitido.'});
  try {
    const b=await body(req);
    if (b.action === 'claim') {
      const limit=Math.min(30,Math.max(1,Number(b.limit)||10));
      const q=await sql`WITH picked AS (
        SELECT id FROM order_feedback_outbox
        WHERE status IN ('pending','sending') AND available_at<=NOW()
          AND (locked_until IS NULL OR locked_until<NOW())
        ORDER BY created_at ASC FOR UPDATE SKIP LOCKED LIMIT ${limit}
      )
      UPDATE order_feedback_outbox o SET status='sending', attempts=o.attempts+1,
        locked_until=NOW()+INTERVAL '2 minutes', updated_at=NOW()
      FROM picked WHERE o.id=picked.id
      RETURNING o.id,o.order_id,o.group_id,o.payload,o.attempts`;
      return json(res,200,{ok:true,items:q.rows});
    }
    if (b.action === 'ack') {
      const id=Number(b.id);
      if (!Number.isSafeInteger(id)||id<=0) return json(res,400,{ok:false,message:'ID inválido.'});
      const q=await sql`UPDATE order_feedback_outbox SET status='sent',sent_at=NOW(),locked_until=NULL,last_error=NULL,updated_at=NOW()
        WHERE id=${id} AND status='sending' RETURNING order_id`;
      if (!q.rowCount) return json(res,409,{ok:false,message:'Feedback não está reservado ou já foi processado.'});
      await sql`UPDATE sales_ledger SET feedback_status='sent',status=CASE WHEN COALESCE(payload->>'status','completed')='failed' THEN 'failed' ELSE 'completed' END,updated_at=NOW() WHERE order_id=${q.rows[0].order_id}`;
      return json(res,200,{ok:true,sent:true,orderId:q.rows[0].order_id});
    }
    if (b.action === 'retry') {
      const id=Number(b.id); const reason=String(b.error||'Falha ao enviar feedback').slice(0,500);
      if (!Number.isSafeInteger(id)||id<=0) return json(res,400,{ok:false,message:'ID inválido.'});
      await sql`UPDATE order_feedback_outbox SET status='pending',locked_until=NULL,available_at=NOW()+LEAST(attempts,10)*INTERVAL '15 seconds',last_error=${reason},updated_at=NOW() WHERE id=${id} AND status='sending'`;
      return json(res,200,{ok:true,rescheduled:true});
    }
    return json(res,400,{ok:false,message:'Ação inválida.'});
  } catch(e) { console.error('[BOT FEEDBACK OUTBOX]',e); return json(res,500,{ok:false,message:e.message}); }
};
