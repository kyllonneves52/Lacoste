const {sql}=require('../../db');const {json,body,normalizePaymentProvider}=require('../../common');
function ok(req){return String(req.headers['x-bot-token']||'')===String(process.env.LACOSTE_BOT_TOKEN||'')}
module.exports=async(req,res)=>{
  if(!ok(req))return json(res,403,{ok:false,message:'Bot não autorizado.'});
  try{
    if(req.method==='GET'){
      const g=String(req.query.groupId||'').trim();
      const q=await sql`SELECT * FROM payment_verification_configs WHERE group_id=${g} LIMIT 1`;
      return json(res,200,{ok:true,config:q.rows[0]||{group_id:g,mode:'off',verification_enabled:0}});
    }
    if(req.method!=='POST')return json(res,405,{ok:false});
    const b=await body(req);
    const g=String(b.groupId||'').trim();
    const m=normalizePaymentProvider(b.mode||b.provider||'off');
    if(!g.endsWith('@g.us'))return json(res,400,{ok:false,message:'groupId inválido.'});
    const en = (m!=='off' && b.enabled!==false) ? 1 : 0;
    const v=String(b.verificationDeviceId||'').trim()||null;
    if(v && !((await sql`SELECT id FROM verification_devices WHERE id=${v} LIMIT 1`).rows[0]))
      return json(res,404,{ok:false,message:'Dispositivo LC Verification não encontrado.'});
    await sql`INSERT INTO payment_verification_configs(group_id,mode,verification_enabled,verification_device_id,updated_at) VALUES(${g},${m},${en},${v},NOW()) ON CONFLICT(group_id) DO UPDATE SET mode=EXCLUDED.mode,verification_enabled=EXCLUDED.verification_enabled,verification_device_id=EXCLUDED.verification_device_id,updated_at=NOW()`;
    return json(res,200,{ok:true,groupId:g,mode:m,verificationEnabled:!!en,verificationDeviceId:v});
  }catch(e){console.error(e);return json(res,500,{ok:false,message:e.message})}
};
