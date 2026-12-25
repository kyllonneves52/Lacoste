const {sql}=require('../../../db');const {json,body}=require('../../../common');
module.exports=async(req,res)=>{try{
 const aid=String(req.headers['x-android-id']||'');const tok=String(req.headers['x-app-token']||'');
 const d=(await sql`SELECT * FROM devices WHERE android_id=${aid} LIMIT 1`).rows[0];
 if(!d||tok!==d.token||d.status!=='active'||(d.license_expires_at&&new Date(d.license_expires_at)<=new Date()))return json(res,403,{ok:false,message:'Não autorizado'});
 const b=await body(req);
 const q=await sql`UPDATE orders SET status='completed',completed_at=NOW() WHERE id=${String(b.pedidoId)} AND status='pending' AND device_android_id=${aid} RETURNING id`;
 let profitRecorded = false;
 if(q.rows[0]) {
   try {
     const order=(await sql`SELECT id,bot_group_id,quantity_mb,value_mt,payment_id,completed_at FROM orders WHERE id=${String(b.pedidoId)} LIMIT 1`).rows[0];
     if(order && Number(order.quantity_mb)>0) {
       const pack=(await sql`SELECT profit_mt FROM profit_packages WHERE mb=${Number(order.quantity_mb)} LIMIT 1`).rows[0];
       if(pack && Number(pack.profit_mt)>0) {
         const profitId='profit_'+String(order.id);
         await sql`INSERT INTO profit_entries(id,order_id,group_id,package_mb,profit_mt,amount_mt,reference,created_at) VALUES(${profitId},${String(order.id)},${order.bot_group_id||''},${Number(order.quantity_mb)},${Number(pack.profit_mt)},${Number(order.value_mt||0)},${String(order.payment_id||'')},COALESCE(${order.completed_at},datetime('now'))) ON CONFLICT(order_id) DO NOTHING`;
         profitRecorded = true;
       }
     }
   } catch (financeError) {
     console.error('TRANSFER COMPLETED; FINANCE ENTRY FAILED:', financeError);
   }
 }
 return json(res,200,{ok:!!q.rows[0],profitRecorded});
}catch(e){return json(res,500,{ok:false,message:e.message})}};
