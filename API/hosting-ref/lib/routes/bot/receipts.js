"use strict";
const crypto = require('crypto');
const { sql } = require('../../db');
const { json, body } = require('../../common');
function norm(v) { return String(v || '').trim().toUpperCase().replace(/[\s.-]+/g, ''); }
function auth(req) {
  const expected = String(process.env.LACOSTE_BOT_TOKEN || '');
  const supplied = String(req.headers['x-bot-token'] || '');
  return !!expected && supplied.length === expected.length && crypto.timingSafeEqual(Buffer.from(supplied), Buffer.from(expected));
}
module.exports = async (req, res) => {
  if (!auth(req)) return json(res, 403, { ok:false, message:'Bot não autorizado.' });
  if (req.method !== 'POST') return json(res, 405, { ok:false, message:'Método não permitido.' });
  try {
    const b = await body(req);
    const groupId = String(b.groupId || '').trim();
    const senderId = String(b.senderId || '').trim();
    const id = String(b.id || '').trim();
    if (!groupId || !senderId || !id) return json(res, 400, {ok:false,message:'id, groupId e senderId são obrigatórios.'});
    const reference = String(b.reference || '').slice(0,200);
    const normalized = norm(reference);
    if (b.action === 'update') {
      const u = await sql`UPDATE receipt_records SET reference=${reference},normalized_reference=${normalized||null},amount_mt=${Number.isFinite(Number(b.amountMT))?Number(b.amountMT):null},provider=${String(b.provider||'unknown')},status=${String(b.status||'captured')},stage=${String(b.stage||'receipt_parsed')},error_code=${b.errorCode||null},error_message=${b.errorMessage||null},updated_at=NOW() WHERE id=${id} RETURNING id,status,stage`;
      if (!u.rowCount) return json(res,404,{ok:false,message:'Comprovativo não encontrado.'});
      return json(res,200,{ok:true,receipt:u.rows[0]});
    }
    const q = await sql`
      INSERT INTO receipt_records(id,group_id,sender_id,message_id,reference,normalized_reference,amount_mt,provider,body,status,stage,metadata)
      VALUES(${id},${groupId},${senderId},${String(b.messageId||'')},${reference},${normalized||null},${Number.isFinite(Number(b.amountMT))?Number(b.amountMT):null},${String(b.provider||'unknown')},${String(b.body||'').slice(0,12000)},'received','receipt_received',${JSON.stringify(b.metadata||{})}::jsonb)
      ON CONFLICT DO NOTHING RETURNING id
    `;
    if (!q.rowCount) {
      const existing = (await sql`SELECT id,status,stage FROM receipt_records WHERE id=${id} OR (group_id=${groupId} AND message_id=${String(b.messageId||'') } AND message_id IS NOT NULL AND message_id<>'') ORDER BY received_at DESC LIMIT 1`).rows[0];
      return json(res, 200, {ok:true,duplicate:true,receipt:existing||{id}});
    }
    return json(res, 200, {ok:true,duplicate:false,receiptId:id});
  } catch (e) {
    console.error('[BOT RECEIPT REGISTER]',e);
    return json(res,500,{ok:false,message:e.message});
  }
};
