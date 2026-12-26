const {sql}=require('../../db');
const {json,body}=require('../../common');

module.exports=async(req,res)=>{
  if(req.method!=='POST')return json(res,405,{ok:false,message:'Método não permitido.'});
  try{
    const b=await body(req);
    const deviceId=String(b.deviceId||b.androidId||req.headers['x-verification-device']||'').trim();
    const tok=String(b.token||req.headers['x-app-token']||req.headers['x-verification-token']||'').trim();
    if(!deviceId||!tok)return json(res,403,{ok:false,message:'ID e token do LC Verification são obrigatórios.'});

    const vd=(await sql`
      SELECT id, mb_android_id FROM verification_devices
      WHERE (id=${deviceId} OR device_id=${deviceId}) AND token=${tok}
      LIMIT 1
    `).rows[0];
    if(!vd)return json(res,403,{ok:false,message:'Dispositivo LC Verification não autorizado.'});

    const previousMb=String(vd.mb_android_id||'').trim();

    // Remove ligação no dispositivo de verificação
    await sql`
      UPDATE verification_devices
      SET mb_android_id=NULL, updated_at=NOW(), last_seen=NOW()
      WHERE id=${vd.id}
    `;

    // Remove este verificador das configs dos grupos que o usavam
    if(previousMb){
      await sql`
        UPDATE payment_verification_configs
        SET verification_device_id=NULL, updated_at=NOW()
        WHERE verification_device_id=${vd.id}
      `;
    }

    return json(res,200,{
      ok:true,
      verificationDeviceId:vd.id,
      previousMbAndroidId:previousMb||null,
      message:'Associação removida no sistema. O app deixa de verificar pagamentos deste mainMB até voltares a associar.'
    });
  }catch(e){
    console.error(e);
    return json(res,500,{ok:false,message:e.message});
  }
};
