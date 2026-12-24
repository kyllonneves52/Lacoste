const {sql}=require('../../db');const {json,adminOk,body}=require('../../common');
module.exports=async(req,res)=>{
  if(!adminOk(req))return json(res,403,{ok:false});
  try{
    if(req.method==='GET'){
      const q=await sql`SELECT * FROM authorized_users ORDER BY id DESC`;
      return json(res,200,{ok:true,users:q.rows});
    }
    const b=await body(req);
    const n=String(b.whatsappNumber||'').replace(/\D/g,'');
    if(!n)return json(res,400,{ok:false,message:'Número obrigatório'});
    const activeVal = (b.active===false || b.active===0 || b.active==='0') ? 0 : 1;
    await sql`INSERT INTO authorized_users(whatsapp_number,name,active) VALUES(${n},${String(b.name||'')},${activeVal}) ON CONFLICT(whatsapp_number) DO UPDATE SET name=${String(b.name||'')},active=${activeVal}`;
    return json(res,200,{ok:true});
  }catch(e){return json(res,500,{ok:false,message:e.message})}
};
