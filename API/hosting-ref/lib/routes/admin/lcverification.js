const crypto=require('crypto');
const {sql}=require('../../db');
const {json,adminOk,body,id,normalizePaymentProvider}=require('../../common');

module.exports=async(req,res)=>{
  if(!adminOk(req))return json(res,403,{ok:false,message:'Não autorizado.'});
  try{
    if(req.method==='GET'){
      const d=await sql`SELECT id,platform,device_id,status,license_key,last_seen,fcm_token IS NOT NULL AS fcm_configurado,apns_token IS NOT NULL AS apns_configurado FROM verification_devices ORDER BY last_seen DESC`;
      const c=await sql`SELECT * FROM payment_verification_configs ORDER BY updated_at DESC`;
      return json(res,200,{ok:true,devices:d.rows,configs:c.rows});
    }
    if(req.method!=='POST')return json(res,405,{ok:false});
    const b=await body(req);
    const action=String(b.action||'').trim();

    if(action==='register'){
      const platform=String(b.platform||'android').toLowerCase();
      const deviceId=String(b.deviceId||'').trim();
      if(!deviceId||!['android','ios'].includes(platform))return json(res,400,{ok:false,message:'deviceId/platform inválidos.'});
      const old=(await sql`SELECT * FROM verification_devices WHERE platform=${platform} AND device_id=${deviceId} LIMIT 1`).rows[0];
      const did=old?.id||id('LCV');
      const tok=old?.token||crypto.randomBytes(32).toString('hex');
      const f=String(b.fcmToken||'')||null;
      if(old){
        await sql`
          UPDATE verification_devices
          SET token=${tok},
              fcm_token=COALESCE(${f},fcm_token),
              status='active',
              last_seen=NOW(),
              updated_at=NOW()
          WHERE id=${old.id}
        `;
      }else{
        await sql`
          INSERT INTO verification_devices(id,platform,device_id,token,fcm_token,status,last_seen,updated_at)
          VALUES(${did},${platform},${deviceId},${tok},${f},'active',NOW(),NOW())
        `;
      }
      return json(res,200,{ok:true,deviceId:did,platform,verificationToken:tok,status:'active'});
    }

    if(action==='config'){
      const g=String(b.groupId||'').trim();
      const m=normalizePaymentProvider(b.mode||'off');
      const v=String(b.verificationDeviceId||'').trim()||null;
      if(!g.endsWith('@g.us'))return json(res,400,{ok:false,message:'groupId inválido.'});
      if(v&&!((await sql`SELECT id FROM verification_devices WHERE id=${v} LIMIT 1`).rows[0]))
        return json(res,404,{ok:false,message:'Dispositivo LC Verification não encontrado.'});
      const en=m!=='off' ? 1 : 0;
      const existing=(await sql`SELECT group_id FROM payment_verification_configs WHERE group_id=${g} LIMIT 1`).rows[0];
      if(existing){
        await sql`
          UPDATE payment_verification_configs
          SET mode=${m},verification_enabled=${en},verification_device_id=${v},updated_at=NOW()
          WHERE group_id=${g}
        `;
      }else{
        await sql`
          INSERT INTO payment_verification_configs(group_id,mode,verification_enabled,verification_device_id,updated_at)
          VALUES(${g},${m},${en},${v},NOW())
        `;
      }
      return json(res,200,{ok:true,groupId:g,mode:m,verificationEnabled:en,verificationDeviceId:v});
    }

    return json(res,400,{ok:false,message:'Ação inválida.'});
  }catch(e){
    console.error(e);
    return json(res,500,{ok:false,message:e.message});
  }
};
