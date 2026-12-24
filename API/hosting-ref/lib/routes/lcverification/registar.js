const crypto=require('crypto');
const {sql}=require('../../db');
const {json,body,id}=require('../../common');

module.exports=async(req,res)=>{
  if(req.method!=='POST')return json(res,405,{ok:false});
  try{
    const b=await body(req);
    const androidId=String(b.androidId||b.deviceId||'').trim();
    const fcm=String(b.fcmToken||'')||null;
    const token=String(req.headers['x-app-token']||b.token||'').trim();
    if(!androidId)return json(res,400,{ok:false,message:'androidId obrigatório.'});

    let old=(await sql`SELECT * FROM verification_devices WHERE device_id=${androidId} OR id=${androidId} LIMIT 1`).rows[0];
    const did=old?.id||id('LCV');
    // Reutiliza o token já guardado no sistema para o app recuperar após limpar cache
    const tok=old?.token||token||crypto.randomBytes(32).toString('hex');

    if(old){
      await sql`
        UPDATE verification_devices
        SET fcm_token=COALESCE(${fcm},fcm_token),
            status='active',
            last_seen=NOW(),
            updated_at=NOW(),
            token=COALESCE(${tok},token)
        WHERE id=${old.id}
      `;
    }else{
      await sql`
        INSERT INTO verification_devices(id,platform,device_id,token,fcm_token,status,last_seen,updated_at)
        VALUES(${did},'android',${androidId},${tok},${fcm},'active',NOW(),NOW())
      `;
    }

    const row=(await sql`
      SELECT id, device_id, token, mb_android_id, status, fcm_token
      FROM verification_devices
      WHERE id=${did} OR device_id=${androidId}
      LIMIT 1
    `).rows[0];

    const mbAndroidId=String(row?.mb_android_id||'').trim();
    let gruposAssociados=[];
    if(mbAndroidId){
      gruposAssociados=(await sql`
        SELECT group_id FROM bot_group_devices WHERE android_id=${mbAndroidId} AND active=1
      `).rows.map(x=>x.group_id);
    }

    return json(res,200,{
      ok:true,
      deviceId:row?.id||did,
      verificationDeviceId:row?.id||did,
      verificationToken:row?.token||tok,
      status:row?.status||'active',
      // Dados persistidos no sistema — o app restaura localmente após limpar cache
      mbAndroidId,
      linked:!!mbAndroidId,
      gruposAssociados,
      message: mbAndroidId
        ? 'Dispositivo activo e associado ao mainMB no sistema.'
        : 'Dispositivo registado. Falta associar o Android ID do mainMB.'
    });
  }catch(e){
    console.error(e);
    return json(res,500,{ok:false,message:e.message});
  }
};
