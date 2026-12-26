const {sql}=require('../../db');
const {json,body}=require('../../common');

module.exports=async(req,res)=>{
  if(req.method!=='POST')return json(res,405,{ok:false});
  try{
    const b=await body(req);
    const id=String(req.headers['x-verification-device']||b.deviceId||'').trim();
    const tok=String(req.headers['x-verification-token']||b.token||'').trim();
    if(!id||!tok)return json(res,403,{ok:false,message:'Dispositivo LC Verification não autorizado.'});

    const d=(await sql`
      SELECT id, device_id, token, mb_android_id, status
      FROM verification_devices
      WHERE (id=${id} OR device_id=${id}) AND token=${tok}
      LIMIT 1
    `).rows[0];
    if(!d)return json(res,403,{ok:false,message:'Dispositivo LC Verification não autorizado.'});

    await sql`
      UPDATE verification_devices
      SET fcm_token=COALESCE(${String(b.fcmToken||'')||null},fcm_token),
          apns_token=COALESCE(${String(b.apnsToken||'')||null},apns_token),
          status='active',
          last_seen=NOW(),
          updated_at=NOW()
      WHERE id=${d.id}
    `;

    const mbAndroidId=String(d.mb_android_id||'').trim();
    return json(res,200,{
      ok:true,
      status:'active',
      verificationDeviceId:d.id,
      mbAndroidId,
      linked:!!mbAndroidId
    });
  }catch(e){
    return json(res,500,{ok:false,message:e.message});
  }
};
