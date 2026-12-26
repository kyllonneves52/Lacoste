"use strict";
const crypto = require('crypto');
const { sql } = require('../../db');
const { json, body } = require('../../common');
function auth(req) {
  const expected=String(process.env.LACOSTE_BOT_TOKEN||''); const supplied=String(req.headers['x-bot-token']||'');
  return !!expected && supplied.length===expected.length && crypto.timingSafeEqual(Buffer.from(supplied),Buffer.from(expected));
}
module.exports=async(req,res)=>{
  if(!auth(req)) return json(res,403,{ok:false,message:'Bot não autorizado.'});
  if(req.method!=='POST') return json(res,405,{ok:false,message:'Método não permitido.'});
  try {
    const b=await body(req); const id=String(b.orderId||b.id||'').trim(); const groupId=String(b.groupId||'').trim();
    if(!id||!groupId) return json(res,400,{ok:false,message:'orderId e groupId são obrigatórios.'});
    const q=await sql`INSERT INTO sales_ledger(id,order_id,group_id,buyer_id,phone,sale_type,quantity,value_mt,payment_reference,status,feedback_status,source,metadata)
      VALUES(${String(b.id||id)},${id},${groupId},${String(b.buyerId||'')},${String(b.phone||'')},${String(b.type||'megas')},${Number(b.quantity)||0},${Number(b.valueMT)||0},${String(b.paymentReference||'')},${String(b.status||'registered')},${String(b.feedbackStatus||'pending')},${String(b.source||'bot')},${JSON.stringify(b.metadata||{})}::jsonb)
      ON CONFLICT DO NOTHING RETURNING id,order_id,status,feedback_status`;
    if (q.rowCount) return json(res,200,{ok:true,duplicate:false,sale:q.rows[0]});
    const existing=(await sql`SELECT id,order_id,status,feedback_status FROM sales_ledger WHERE order_id=${id} LIMIT 1`).rows[0];
    if (existing) return json(res,200,{ok:true,duplicate:true,sale:existing});
    return json(res,409,{ok:false,message:'Conflito de identificador; venda não foi alterada.'});
  } catch(e) { console.error('[BOT SALES LEDGER]',e); return json(res,500,{ok:false,message:e.message}); }
};
