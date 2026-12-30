
/** ID comercial PED-DDMMAA-NNNNN (África/Maputo UTC+2) */
function pedId(){
  const now=new Date();
  const utc=now.getTime()+now.getTimezoneOffset()*60000;
  const moz=new Date(utc+2*3600000);
  const dd=String(moz.getDate()).padStart(2,'0');
  const mm=String(moz.getMonth()+1).padStart(2,'0');
  const aa=String(moz.getFullYear()).slice(-2);
  const nnnnn=String(Math.floor(Math.random()*90000)+10000);
  return `PED-${dd}${mm}${aa}-${nnnnn}`;
}
function pedIdWithQueue(position){
  const p=Math.max(1,Math.floor(Number(position)||1));
  return `${pedId()}-${p}`;
}
import 'dotenv/config';
import firebaseAdmin from 'firebase-admin';
import express from 'express';import cors from 'cors';import crypto from 'node:crypto';import {pool,migrate} from './db.js';import {canTransition} from './state.js';import {normProvider,parseReceipt,extractPayerNumber,matchesPayment} from './sms.js';
const app=express();app.use(cors());app.use(express.json({limit:'2mb'}));
let fcmReady=false;
function initFirebaseAdmin(){
  if(firebaseAdmin.apps.length){ fcmReady=true; return true; }
  try{
    const raw=process.env.FCM_SERVICE_ACCOUNT_JSON||process.env.FIREBASE_SERVICE_ACCOUNT_JSON;
    if(raw){
      const serviceAccount=typeof raw==='string'?JSON.parse(raw):raw;
      firebaseAdmin.initializeApp({credential:firebaseAdmin.credential.cert(serviceAccount)});
      fcmReady=true;
      console.log('FCM: initialized from SERVICE_ACCOUNT_JSON');
      return true;
    }
    const projectId=process.env.FIREBASE_PROJECT_ID||process.env.GCLOUD_PROJECT;
    const clientEmail=process.env.FIREBASE_CLIENT_EMAIL;
    let privateKey=process.env.FIREBASE_PRIVATE_KEY;
    if(projectId&&clientEmail&&privateKey){
      privateKey=String(privateKey).replace(/\\n/g,'\n');
      firebaseAdmin.initializeApp({
        credential:firebaseAdmin.credential.cert({projectId,clientEmail,privateKey})
      });
      fcmReady=true;
      console.log('FCM: initialized from FIREBASE_* env project='+projectId);
      return true;
    }
  }catch(e){
    console.error('FCM config invalid; polling remains available:',e.message);
  }
  fcmReady=false;
  return false;
}
initFirebaseAdmin();
console.log("[LACOSTE AUTO API] A registar rotas…");


/** Tempos de pipeline (ms) — logs [TEMPOS] */
const __tempoPipeline = new Map();
function tempoStart(orderId, stage) {
  if (!orderId) return;
  const k = String(orderId);
  const row = __tempoPipeline.get(k) || { t0: Date.now() };
  row[stage] = Date.now();
  if (!row.t0) row.t0 = Date.now();
  __tempoPipeline.set(k, row);
}
function tempoLog(orderId, extra={}) {
  const row = __tempoPipeline.get(String(orderId||''));
  if (!row) return;
  const t0 = row.t0 || Date.now();
  const ms = (a,b) => (a && b) ? (b-a) : (a ? (Date.now()-a) : null);
  const intencao = row.intencao ? (row.intencao - t0) : null;
  const match = (row.match && row.intencao) ? (row.match - row.intencao) : (row.match ? row.match - t0 : null);
  const fcm = (row.fcm && row.match) ? (row.fcm - row.match) : (row.fcm && row.intencao ? row.fcm - row.intencao : null);
  const ussd = (row.ussdEnd && row.ussdStart) ? (row.ussdEnd - row.ussdStart) : null;
  const total = Date.now() - t0;
  console.log(`[TEMPOS] order=${orderId} intencao=${intencao??'-'}ms match=${match??'-'}ms fcm=${fcm??'-'}ms ussd=${ussd??'-'}ms total=${total}ms`, extra);
}
async function notifyDevice(deviceId,data){
  if(!deviceId) return {sent:false,reason:'device_id_missing'};
  if(!fcmReady) initFirebaseAdmin();
  if(!fcmReady) return {sent:false,reason:'fcm_not_configured'};
  try{
    const q=await pool.query('SELECT fcm_token,id FROM devices WHERE lower(id)=lower($1)',[deviceId]);
    const token=q.rows[0]?.fcm_token; if(!token) return {sent:false,reason:'fcm_token_missing'}; if(/^test[_-]?fcm/i.test(String(token))||String(token).length<40){ try{await pool.query('UPDATE devices SET fcm_token=NULL WHERE lower(id)=lower($1)',[deviceId]);}catch(_){} return {sent:false,reason:'fcm_token_invalid_placeholder'}; }
    const payload={
      token:String(token),
      data:Object.fromEntries(Object.entries({...data,androidId:String(deviceId),ts:String(Date.now())}).map(([k,v])=>[String(k),String(v??'')])),
      android:{
        priority:'high',
        ttl:5*60*1000,
        // NÃO usar collapseKey fixo: dois pedidos seguidos esmagavam-se.
        // Chave única por pedido (ou sem collapse se não houver id).
        ...(String(data?.pedidoId||data?.orderId||'').trim()
          ? { collapseKey: 'ord_'+String(data.pedidoId||data.orderId).slice(0,48) }
          : {}),
      },
      fcmOptions:{ analyticsLabel: String(data?.type||'order') }
    };
    let lastErr;
    for(let attempt=1;attempt<=3;attempt++){
      try{
        const messageId=await firebaseAdmin.messaging().send(payload);
        try{ if(data?.pedidoId){ tempoStart(data.pedidoId,'fcm'); tempoLog(data.pedidoId,{fcmMessageId:messageId}); } }catch(_){}
        return {sent:true,messageId,attempts:attempt};
      }catch(e){
        lastErr=e;
        const code=String(e?.code||e?.errorInfo?.code||e?.message||'');
        console.error('FCM send failed',attempt,code);
        if(/registration-token-not-registered|invalid-registration-token/i.test(code)){
          await pool.query('UPDATE devices SET fcm_token=NULL WHERE lower(id)=lower($1)',[deviceId]).catch(()=>{});
          return {sent:false,reason:'invalid_fcm_token'};
        }
        if(attempt<3) await new Promise(r=>setTimeout(r,250*attempt));
      }
    }
    return {sent:false,reason:'fcm_send_failed',message:String(lastErr?.message||'')};
  }catch(e){
    console.error('FCM send failed:',e.message);
    return {sent:false,reason:'fcm_send_failed'};
  }
}

// Token partilhado com 03-BOT/src/sistemaVendas.js. Mantido diretamente no código,
// conforme a configuração solicitada; não depende de .env para autenticar o bot.
const BOT_TOKEN = String(process.env.LACOSTE_BOT_TOKEN || process.env.BOT_TOKEN || process.env.LACOSTE_API_TOKEN || "lacoste_bot_kyllon_2026_xyz_789");
const auth=(kind)=> (req,res,next)=>{const expected=kind==='BOT'?BOT_TOKEN:process.env[kind+'_TOKEN'];const bearer=req.headers.authorization===`Bearer ${expected}`;const botHeader=kind==='BOT'&&req.headers['x-bot-token']===expected;if(!expected||(!bearer&&!botHeader))return res.status(401).json({error:'unauthorized'});next()};
const admin=auth('ADMIN'),device=auth('DEVICE'),bot=auth('BOT');
const deviceScoped=async(req,res,next)=>{try{
  const id=String(req.headers['x-device-id']||req.headers['x-android-id']||req.params?.deviceId||req.body?.device_id||req.body?.deviceId||req.body?.androidId||req.query?.device_id||req.query?.androidId||'').trim();
  const authHeader=String(req.headers.authorization||'').trim();
  const bearer=authHeader.replace(/^Bearer\s+/i,'').trim();
  const token=String(bearer||req.headers['x-app-token']||req.body?.deviceToken||req.body?.device_token||'').trim();
  if(!id||!token)return res.status(401).json({ok:false,message:'Falta Android ID ou token do dispositivo.',authReason:!id?'android_id_missing':'device_token_missing'});
  const hash=crypto.createHash('sha256').update(token).digest('hex');
  const q=await pool.query(
    `SELECT d.id,d.license_key,d.license_expires_at,d.status,d.token_hash,d.device_token,
            (SELECT l.status FROM license_requests l WHERE l.android_id=d.id AND l.status='approved' AND (l.expires_at IS NULL OR l.expires_at>now()) ORDER BY l.expires_at DESC NULLS LAST, l.requested_at DESC LIMIT 1) AS rental_status,
            (SELECT l.device_token FROM license_requests l WHERE l.android_id=d.id AND l.status='approved' AND (l.expires_at IS NULL OR l.expires_at>now()) ORDER BY l.expires_at DESC NULLS LAST, l.requested_at DESC LIMIT 1) AS approved_device_token
     FROM devices d WHERE lower(d.id)=lower($1) AND d.status<>'revoked'`,
    [id]
  );
  if(!q.rowCount){
    console.warn(`[DEVICE_AUTH] denied path=${req.path} androidId=${id} reason=device_not_registered`);
    return res.status(403).json({ok:false,message:'Dispositivo não registado. Abre o app e associa de novo no bot.',authReason:'device_not_registered'});
  }
  const d=q.rows[0];
  // Compatibilidade entre as duas fontes legítimas do token emitido pelo bot:
  // token_hash (SHA-256), devices.device_token e license_requests.device_token.
  // Se o token em claro coincide com o token apresentado, repara o hash em vez de bloquear o aparelho.
  const tokenMatchesHash=String(d.token_hash||'')===hash;
  const tokenMatchesDevice=String(d.device_token||'')===token;
  const tokenMatchesApproved=String(d.approved_device_token||'')===token;
  if(!tokenMatchesHash&&!tokenMatchesDevice&&!tokenMatchesApproved){
    console.warn(`[DEVICE_AUTH] denied path=${req.path} androidId=${id} reason=token_mismatch hashPresent=${!!d.token_hash} deviceTokenPresent=${!!d.device_token} approvedTokenPresent=${!!d.approved_device_token}`);
    return res.status(403).json({ok:false,message:'Token do dispositivo não corresponde ao token emitido para este Android ID. Abre Ativação no app e valida novamente o token completo recebido no bot.',authReason:'device_token_mismatch'});
  }
  if(!tokenMatchesHash){
    await pool.query('UPDATE devices SET token_hash=$2::text,device_token=$3::text WHERE id=$1::text',[d.id,hash,token]);
    console.log(`[DEVICE_AUTH] repaired token hash androidId=${id} source=${tokenMatchesDevice?'devices.device_token':'license_requests.device_token'}`);
  }
  const licenseRoute=req.path.includes('/license/request')||req.path.includes('/license/status')||req.path.includes('/device/activate');
  if(!licenseRoute && d.license_expires_at && new Date(d.license_expires_at)<=new Date()){
    return res.status(403).json({ok:false,message:'Aluguer expirado. Pede nova associação no bot (.associardispositivo).'});
  }
  if(!licenseRoute && d.license_key && d.rental_status!=='approved' && d.license_expires_at && new Date(d.license_expires_at)>new Date()){
    // license_expires_at still valid on device row — allow
  } else if(!licenseRoute && d.license_key && !d.rental_status && d.license_expires_at && new Date(d.license_expires_at)<=new Date()){
    return res.status(403).json({ok:false,message:'Aluguer inativo ou expirado.'});
  }
  req.deviceId=id;
  // Capabilities do token (compat: role → caps)
  try{
    const meta=(typeof d.metadata==='string'?JSON.parse(d.metadata):d.metadata)||{};
    let caps=Array.isArray(meta.capabilities)?meta.capabilities.map(String):null;
    if(!caps || !caps.length){
      const role=String(d.device_role||'auto');
      if(role==='verification') caps=['sms'];
      else if(role==='transfer') caps=['transfer'];
      else caps=['sms','transfer']; // auto / full / legacy
    }
    // Token completo nunca cai para só transfer
    if(caps.includes('sms') && caps.includes('transfer')) {
      /* full */ 
    } else if(String(d.device_role||'')==='auto' && !caps.includes('sms')) {
      caps=['sms','transfer'];
    }
    req.capabilities=caps;
  }catch(_){req.capabilities=['sms','transfer'];}
  next();
}catch(e){console.error('device auth',e);res.status(500).json({ok:false,message:'Falha na autenticação do dispositivo.'})}};

function requireTransferCapability(req,res){
  const caps=req.capabilities||[];
  if(!caps.includes('transfer')){
    res.status(403).json({ok:false,message:'Token sem capability transfer — este celular não executa pedidos de MB.',authReason:'capability_transfer_required'});
    return false;
  }
  return true;
}
function requireSmsCapability(req,res){
  const caps=req.capabilities||[];
  if(caps.length && !caps.includes('sms')){
    res.status(403).json({ok:false,message:'Token sem capability sms — não pode enviar comprovativos SMS.',authReason:'capability_sms_required'});
    return false;
  }
  return true;
}
const legacyBot=(req,res,next)=>{const expected=BOT_TOKEN;if((req.headers.authorization!==`Bearer ${expected}`)&&(req.headers['x-bot-token']!==expected))return res.status(401).json({ok:false,message:'unauthorized'});next()};
const legacyAdmin=(req,res,next)=>{const expected=process.env.ADMIN_TOKEN;if(!expected||req.headers.authorization!==`Bearer ${expected}`)return res.status(401).json({ok:false,message:'unauthorized'});next()};
async function writeExecutionLog({orderId=null,deviceId=null,source='api',stage='UNKNOWN',level='info',message='',detail={}}={}){
  try{const safeDetail=detail&&typeof detail==='object'?{...detail}:{value:String(detail)};for(const k of Object.keys(safeDetail))if(/token|password|pin|secret|authorization/i.test(k))delete safeDetail[k];await pool.query('INSERT INTO execution_logs(order_id,device_id,source,stage,level,message,detail) VALUES($1,$2,$3,$4,$5,$6,$7)',[orderId||null,deviceId||null,String(source).slice(0,40),String(stage).slice(0,80),['debug','info','warning','error'].includes(level)?level:'info',String(message||stage).slice(0,500),safeDetail]);}catch(e){console.error('[TRACE] Não foi possível guardar evento:',e.message)}
}

async function setOrderStatus(id,status,source,detail={}){const q=await pool.query('SELECT status,device_id FROM orders WHERE id=$1',[id]);if(!q.rowCount||q.rows[0].status===status)return;const old=q.rows[0].status;const u=await pool.query('UPDATE orders SET status=$2,updated_at=now() WHERE id=$1 AND status=$3',[id,status,old]);if(u.rowCount){await pool.query('INSERT INTO order_events(order_id,old_status,new_status,source,detail) VALUES($1,$2,$3,$4,$5)',[id,old,status,source,detail]);await writeExecutionLog({orderId:id,deviceId:q.rows[0].device_id,source,stage:'ORDER_STATUS_CHANGED',level:['failed','uncertain'].includes(status)?'warning':'info',message:`Estado alterado de ${old} para ${status}.`,detail:{...detail,oldStatus:old,newStatus:status}});}}
let lastExpirePaymentsAt = 0;
let expirePaymentsInFlight = null;
const EXPIRE_PAYMENTS_INTERVAL_MS = 30000;
async function expirePayments(force=false){
  try{await reprocessWaitingPayments();}catch(_){}

  const now=Date.now();
  if(!force && now-lastExpirePaymentsAt<EXPIRE_PAYMENTS_INTERVAL_MS) return 0;
  if(expirePaymentsInFlight) return expirePaymentsInFlight;
  expirePaymentsInFlight=(async()=>{
    const q=await pool.query(`UPDATE payment_verifications SET status='expired',failure_reason='Pagamento não verificado dentro de 10 minutos.',updated_at=now() WHERE status='pending' AND expires_at<=now() RETURNING order_id`);
    for(const row of q.rows){
      const o=await pool.query("UPDATE orders SET status='failed',fail_reason='Pagamento não verificado dentro de 10 minutos.',updated_at=now() WHERE id=$1 AND status='waiting_verification' RETURNING id",[row.order_id]);
      if(o.rowCount){
        await pool.query("INSERT INTO order_events(order_id,old_status,new_status,source,detail) VALUES($1,'waiting_verification','failed','sms-timeout',$2)",[row.order_id,{reason:'verification_timeout'}]);
        await writeExecutionLog({orderId:row.order_id,source:'api',stage:'PAYMENT_VERIFICATION_EXPIRED',level:'error',message:'O prazo de 10 minutos terminou sem confirmação do pagamento.'});
      }
    }
    // SMS sem comprovante: não apagar de imediato (resolução manual até 30 min+).
    // Limpeza só de entradas com mais de 7 dias.
    await pool.query("DELETE FROM verification_inbox WHERE matched_at IS NULL AND expires_at<=now()-interval '7 days'");
    lastExpirePaymentsAt=Date.now();
    return q.rowCount;
  })();
  try{return await expirePaymentsInFlight;}finally{expirePaymentsInFlight=null;}
}
async function matchReceipt({reference,amount,provider,text,sender,smsDeviceId,payerNumber=''}) {
  const q = await pool.query(`SELECT pv.order_id,pv.expected_provider,pv.expected_payment_id,pv.expected_amount,o.device_id,o.id,o.customer_phone
    FROM payment_verifications pv JOIN orders o ON o.id=pv.order_id
    WHERE pv.status='pending' AND pv.expires_at>now()
      AND upper(regexp_replace(pv.expected_payment_id,'[.\\s-]','','g'))=upper(regexp_replace($1,'[.\\s-]','','g'))
      AND round(pv.expected_amount::numeric,2)=round($2::numeric,2)
      AND (pv.expected_provider='todos' OR pv.expected_provider=$3)
      AND (pv.sms_device_id=$4 OR pv.sms_device_id IS NULL)
    ORDER BY pv.created_at LIMIT 50`, [reference,amount,provider,smsDeviceId]);
  if (!q.rowCount) {
    // Mesmo ID com valor diferente → conflito, não confirma
    const conflict = await pool.query(
      `SELECT pv.order_id,pv.expected_amount,pv.expected_payment_id FROM payment_verifications pv
       WHERE pv.status='pending' AND pv.expires_at>now()
         AND upper(regexp_replace(pv.expected_payment_id,'[.\\s-]','','g'))=upper(regexp_replace($1,'[.\\s-]','','g'))
         AND round(pv.expected_amount::numeric,2)<>round($2::numeric,2)
       LIMIT 5`, [reference, amount]);
    if (conflict.rowCount) {
      for (const row of conflict.rows) {
        await pool.query(
          `UPDATE payment_verifications SET status='conflict', failure_reason=$2, updated_at=now()
           WHERE order_id=$1 AND status='pending'`,
          [row.order_id, `CONFLITO_VALOR: comprovante ${row.expected_amount}MT vs SMS ${amount}MT`]
        );
        await pool.query(
          `UPDATE orders SET status='failed', fail_reason=$2, updated_at=now()
           WHERE id=$1 AND status='waiting_verification'`,
          [row.order_id, `CONFLITO_VALOR: valor do SMS (${amount}MT) não coincide com o comprovante (${row.expected_amount}MT)`]
        );
      }
      return -1; // sinal de conflito
    }
    return 0;
  }
  let released = 0;
  for (const row of q.rows) {
    // Oferta: número do pagador no SMS pode diferir do WhatsApp — só ref+valor+provider
    if (!matchesPayment({reference:row.expected_payment_id,amount:row.expected_amount,provider:row.expected_provider,payerNumber:''},{reference,amount,provider,payerNumber:''})) {
      console.log('[MATCH] skip', {ref:reference, amount, order:row.order_id, reason:'ref_or_amount_or_provider'});
      continue;
    }
    console.log('[MATCH] hit', {ref:reference, amount, order:row.order_id, provider});
    try{ tempoStart(row.order_id,'match'); }catch(_){}
    const u = await pool.query(`UPDATE payment_verifications
      SET status='verified',provider=$2,sms_text=$3,sms_sender=$4,received_at=now(),verified_at=now()
      WHERE order_id=$1 AND status='pending' AND expires_at>now() RETURNING order_id`,
      [row.order_id,provider,text,sender||'']);
    if (u.rowCount) {
      released++;
      await setOrderStatus(row.order_id,'queued','sms-venda-auto',{reference,amount,provider});
      await notifyDevice(row.device_id,{type:'NEW_ORDER',pedidoId:row.order_id,paymentVerified:'true'});
    }
  }
  return released;
}

async function reprocessWaitingPayments(){
  try{
    const pending=await pool.query(`
      SELECT pv.order_id,pv.expected_payment_id,pv.expected_amount,pv.expected_provider,pv.sms_device_id,o.device_id,o.customer_phone
      FROM payment_verifications pv
      JOIN orders o ON o.id=pv.order_id
      WHERE pv.status='pending' AND pv.expires_at>now() AND o.status='waiting_verification'
      ORDER BY pv.created_at ASC LIMIT 50`);
    let n=0;
    for(const row of pending.rows){
      const ref=row.expected_payment_id;
      const val=Number(row.expected_amount);
      const prov=normProvider(row.expected_provider||'todos');
      const inbox=await pool.query(
        `SELECT id,provider,sms_text,sms_sender,payment_id,amount_mt FROM verification_inbox
         WHERE matched_at IS NULL AND expires_at>now()
           AND upper(regexp_replace(payment_id,'[.\\s-]','','g'))=upper(regexp_replace($1,'[.\\s-]','','g'))
           AND round(amount_mt::numeric,2)=round($2::numeric,2)
           AND (provider=$3 OR $3='todos' OR provider='todos')
           AND (sms_device_id=$4 OR sms_device_id IS NULL OR $4 IS NULL)
         ORDER BY received_at ASC LIMIT 5`,
        [ref,val,prov,row.sms_device_id]);
      const hit=inbox.rows.find(x=>matchesPayment(
        {reference:ref,amount:val,provider:prov,payerNumber:''},
        {reference:x.payment_id,amount:x.amount_mt,provider:x.provider,payerNumber:''}
      ));
      if(!hit){
        console.log('[MATCH] reprocess miss',{ref,val,order:row.order_id,candidates:inbox.rowCount});
        continue;
      }
      const u=await pool.query(
        `UPDATE payment_verifications SET status='verified',provider=$2,sms_text=$3,sms_sender=$4,received_at=now(),verified_at=now()
         WHERE order_id=$1 AND status='pending' RETURNING order_id`,
        [row.order_id,hit.provider,hit.sms_text,hit.sms_sender||'']);
      if(!u.rowCount) continue;
      await pool.query("UPDATE orders SET status='queued',source='sms-reprocess',updated_at=now() WHERE id=$1 AND status='waiting_verification'",[row.order_id]);
      await pool.query('UPDATE verification_inbox SET matched_at=now() WHERE id=$1 AND matched_at IS NULL',[hit.id]);
      await notifyDevice(row.device_id,{type:'NEW_ORDER',pedidoId:row.order_id,paymentVerified:'true'});
      console.log('[MATCH] reprocess hit',{ref,val,order:row.order_id});
      n++;
    }
    return n;
  }catch(e){ console.error('reprocessWaitingPayments',e); return 0; }
}

app.get('/health',async(_q,s)=>{try{await pool.query('SELECT 1');s.json({ok:true,database:'connected',fcmReady:!!fcmReady,project:process.env.FIREBASE_PROJECT_ID||null})}catch(e){s.status(503).json({ok:false,database:'error',message:e.message,fcmReady:!!fcmReady})}});
// Registo inicial público: cria apenas um dispositivo pendente, sem token operacional.
app.post('/v1/device/enroll',async(req,res)=>{const id=String(req.body?.device_id||'').trim();if(!/^[a-fA-F0-9-]{8,128}$/.test(id))return res.status(400).json({ok:false,message:'ID Android inválido'});try{const exists=await pool.query('SELECT id,status,license_expires_at FROM devices WHERE id=$1',[id]);if(exists.rowCount)return res.json({ok:true,device_id:id,registered:true,status:exists.rows[0].status,already_registered:true});const placeholder=crypto.randomBytes(32).toString('hex');await pool.query("INSERT INTO devices(id,name,token_hash,status,last_seen,metadata) VALUES($1,$2,$3,'pending',now(),$4) ON CONFLICT(id) DO NOTHING",[id,'LACOSTE AUTO '+id,crypto.createHash('sha256').update(placeholder).digest('hex'),{platform:'android',app:'LACOSTE AUTO'}]);res.status(201).json({ok:true,device_id:id,registered:true,status:'pending',message:'ID registado. Aguarda associação pelo gestor.'})}catch(e){console.error('device enroll',e);res.status(500).json({ok:false,message:'Falha ao registar dispositivo'})}});

// Activa o token gerado pelo bot: confere token+Android ID e marca dispositivo online.
app.post('/v1/device/activate',async(req,res)=>{
  try{
    const androidId=String(req.body?.androidId||req.body?.device_id||req.body?.deviceId||'').trim();
    const token=String(req.body?.token||req.body?.deviceToken||req.body?.device_token||'').trim();
    if(!androidId||androidId.length<8) return res.status(400).json({ok:false,message:'Android ID obrigatório.'});
    if(!token||token.length<16) return res.status(400).json({ok:false,message:'Token obrigatório. Copia o token completo do bot.'});
    const hash=crypto.createHash('sha256').update(token).digest('hex');
    const c=await pool.connect();
    try{
      await c.query('BEGIN');
      const d=await c.query('SELECT id,token_hash,license_expires_at,status,license_key FROM devices WHERE lower(id)=lower($1) FOR UPDATE',[androidId]);
      if(!d.rowCount){
        await c.query('ROLLBACK');
        return res.status(404).json({ok:false,message:'Dispositivo não encontrado. No grupo, faz .associardispositivo com este Android ID primeiro.'});
      }
      const row=d.rows[0];
      // Aceita se: hash actual, device_token em claro, ou token da última licença approved
      let okToken = row.token_hash === hash;
      if(!okToken){
        const plain = await c.query('SELECT device_token FROM devices WHERE id=$1',[row.id]);
        if(plain.rowCount && plain.rows[0].device_token && String(plain.rows[0].device_token)===token) okToken=true;
      }
      if(!okToken){
        const lr=await c.query("SELECT id,device_token,expires_at,status FROM license_requests WHERE android_id=$1 AND status='approved' ORDER BY requested_at DESC LIMIT 1",[row.id]);
        if(lr.rowCount && lr.rows[0].device_token && String(lr.rows[0].device_token)===token) okToken=true;
      }
      if(!okToken){
        await c.query('ROLLBACK');
        return res.status(403).json({ok:false,message:'Token inválido ou não ligado a este Android ID. Gera um token novo com .associardispositivo ANDROID_ID DIAS e cola o token completo.'});
      }
      // Sempre rebind: token novo invalida qualquer hash antigo
      await c.query('UPDATE devices SET token_hash=$2::text, device_token=$3::text WHERE id=$1::text',[row.id,hash,token]);
      // Validar grupo se enviado
      const groupIdReq=String(req.body?.groupId||req.body?.group_id||'').trim();
      if(groupIdReq){
        const gx=await c.query('SELECT group_id FROM group_devices WHERE device_id=$1 AND group_id=$2 LIMIT 1',[row.id,groupIdReq]);
        if(!gx.rowCount){
          // tentar bot_group_devices
          let okG=false;
          try{
            const gx2=await c.query('SELECT group_id FROM bot_group_devices WHERE android_id=$1 AND group_id=$2 AND COALESCE(active,1)=1 LIMIT 1',[row.id,groupIdReq]);
            okG=gx2.rowCount>0;
          }catch(_){}
          if(!okG){
            await c.query('ROLLBACK');
            return res.status(403).json({ok:false,message:'Token não pertence a este grupo, ou o dispositivo não está associado a este ID de grupo.'});
          }
        }
      }
      if(row.license_expires_at && new Date(row.license_expires_at)<=new Date()){
        await c.query('ROLLBACK');
        return res.status(403).json({ok:false,message:'Aluguer expirado. Pede nova associação no bot.'});
      }
      await c.query("UPDATE devices SET status='online',last_seen=now(),device_token=$2 WHERE id=$1",[row.id,token]);
      const g=await c.query('SELECT group_id FROM group_devices WHERE device_id=$1 LIMIT 1',[row.id]);
      await c.query('COMMIT');
      return res.json({
        ok:true,
        deviceId:row.id,
        androidId:row.id,
        status:'online',
        activated:true,
        groupId:g.rows[0]?.group_id||null,
        expiresAt:row.license_expires_at,
        message:'Dispositivo activado e ligado ao servidor.'
      });
    }catch(e){
      await c.query('ROLLBACK');
      throw e;
    }finally{c.release()}
  }catch(e){
    console.error('device activate',e);
    res.status(500).json({ok:false,message:'Falha ao activar dispositivo.'});
  }
});

app.post('/v1/orders',bot,async(req,res)=>{const {customer_phone,destination,package_code,amount,idempotency_key}=req.body;if(!customer_phone||!idempotency_key)return res.status(400).json({error:'customer_phone and idempotency_key required'});const id=crypto.randomUUID();try{const r=await pool.query(`INSERT INTO orders(id,customer_phone,destination,package_code,amount,status,idempotency_key,payload) VALUES($1,$2,$3,$4,$5,'created',$6,$7) ON CONFLICT(idempotency_key) DO NOTHING RETURNING *`,[id,customer_phone,destination||null,package_code||null,amount??null,idempotency_key,req.body]);if(!r.rowCount){const old=await pool.query('SELECT * FROM orders WHERE idempotency_key=$1',[idempotency_key]);return res.json({order:old.rows[0],duplicate:true})}await pool.query('INSERT INTO order_events(order_id,new_status,source) VALUES($1,$2,$3)',[id,'created','bot']);res.status(201).json({order:r.rows[0]})}catch(e){res.status(500).json({error:'order_create_failed'})}});
app.post('/v1/app/orders',deviceScoped,async(req,res)=>{const {customer_phone,destination,package_code,amount,idempotency_key}=req.body||{};if(!customer_phone||!destination||!package_code||!idempotency_key)return res.status(400).json({error:'missing_required_fields'});const id=crypto.randomUUID();try{const r=await pool.query(`INSERT INTO orders(id,customer_phone,destination,package_code,amount,status,idempotency_key,payload) VALUES($1,$2,$3,$4,$5,'created',$6,$7) ON CONFLICT(idempotency_key) DO NOTHING RETURNING *`,[id,String(customer_phone),String(destination),String(package_code),Number(amount)||null,idempotency_key,{...req.body,source:'android-app'}]);if(!r.rowCount){const old=await pool.query('SELECT * FROM orders WHERE idempotency_key=$1',[idempotency_key]);return res.json({order:old.rows[0],duplicate:true})}await pool.query("INSERT INTO order_events(order_id,new_status,source) VALUES($1,'created','android-app')",[id]);res.status(201).json({order:r.rows[0]})}catch(e){res.status(500).json({error:'order_create_failed'})}});
app.get('/v1/orders',admin,async(req,res)=>{const r=await pool.query('SELECT * FROM orders ORDER BY created_at DESC LIMIT 200');res.json({orders:r.rows})});
app.get('/v1/orders/:id', (req,res,next)=>{const t=req.headers.authorization; if(t===`Bearer ${process.env.ADMIN_TOKEN}`||t===`Bearer ${BOT_TOKEN}`||t===`Bearer ${process.env.DEVICE_TOKEN}`) return next(); return res.status(401).json({error:'unauthorized'})},async(req,res)=>{const r=await pool.query('SELECT * FROM orders WHERE id=$1',[req.params.id]);if(!r.rowCount)return res.sendStatus(404);res.json({order:r.rows[0]})});
app.post('/v1/orders/:id/status',admin,async(req,res)=>{const {status,source='system',result}=req.body;const c=await pool.connect();try{await c.query('BEGIN');const q=await c.query('SELECT * FROM orders WHERE id=$1 FOR UPDATE',[req.params.id]);if(!q.rowCount){await c.query('ROLLBACK');return res.sendStatus(404)}const old=q.rows[0];if(!canTransition(old.status,status)){await c.query('ROLLBACK');return res.status(409).json({error:'invalid_transition',from:old.status,to:status})}const u=await c.query('UPDATE orders SET status=$2,result=COALESCE($3,result),updated_at=now() WHERE id=$1 RETURNING *',[req.params.id,status,result||null]);await c.query('INSERT INTO order_events(order_id,old_status,new_status,source,detail) VALUES($1,$2,$3,$4,$5)',[req.params.id,old.status,status,source,result||{}]);await c.query('COMMIT');res.json({order:u.rows[0]})}catch(e){await c.query('ROLLBACK');res.status(500).json({error:'status_update_failed'})}finally{c.release()}});
app.post('/v1/devices/register',admin,async(req,res)=>{const {id,name,token_hash,metadata={}}=req.body;if(!id||!token_hash)return res.status(400).json({error:'id and token_hash required'});await pool.query(`INSERT INTO devices(id,name,token_hash,status,last_seen,metadata) VALUES($1,$2,$3,'online',now(),$4) ON CONFLICT(id) DO UPDATE SET name=EXCLUDED.name,token_hash=EXCLUDED.token_hash,status='online',last_seen=now(),metadata=EXCLUDED.metadata`,[id,name||id,token_hash,metadata]);res.json({ok:true})});
// Endpoints consumidos pela aplicação LACOSTE AUTO.
app.post('/v1/device/register',deviceScoped,async(req,res)=>{const {name,metadata={}}=req.body||{};const id=String(req.deviceId||'').trim();if(!id)return res.status(400).json({error:'device_id_required'});try{await pool.query(`UPDATE devices SET name=$2,status='online',last_seen=now(),metadata=COALESCE(metadata,'{}'::jsonb)||$3::jsonb,fcm_token=COALESCE(($3::jsonb)->>'fcmToken',fcm_token) WHERE id=$1`,[id,name||('VENDA AUTO '+id),metadata]);res.json({ok:true,device_id:id,registered:true,token_scope:'existing-device-token'})}catch(e){console.error('device register',e);res.status(500).json({error:'device_register_failed'})}});
// Contrato nativo do UssdRemoteAgent integrado no LACOSTE AUTO.
app.post('/devices/:deviceId/pull',deviceScoped,async(req,res)=>{
  const caps=req.capabilities||[];
  if(!caps.includes('transfer')) return res.status(403).json({ok:false,message:'Token sem capability transfer — este celular não puxa pedidos de MB.',authReason:'capability_transfer_required'});
  const deviceId=String(req.params.deviceId||req.deviceId||'').trim();
  if(!deviceId) return res.status(400).json({ok:false,message:'deviceId obrigatório'});
  // Aceita id com qualquer casing
  const reg=await pool.query('SELECT id FROM devices WHERE lower(id)=lower($1)',[deviceId]);
  if(!reg.rowCount) return res.status(403).json({ok:false,message:'device_not_registered'});
  const canonicalId=reg.rows[0].id;
  await pool.query("UPDATE devices SET status='online',last_seen=now() WHERE id=$1",[canonicalId]);
  // ready:true é o caminho normal; se o body vier vazio, assume ready (app antigo)
  const ready = req.body==null || req.body.ready===true || req.body.ready===undefined || req.body.ready==='true' || req.body.ready===1;
  if(!ready) return res.json({job:null,pendingJobId:''});
  const c=await pool.connect();
  try{
    await c.query('BEGIN');
    const q=await c.query(
      `SELECT o.*, gc.config AS group_config
       FROM orders o
       LEFT JOIN group_configs gc ON gc.group_id = o.bot_group_id
       WHERE o.status IN ('queued','pending','paid')
         AND (
           lower(COALESCE(o.device_id,''))=lower($1)
           OR lower(COALESCE(o.device_android_id,''))=lower($1)
         )
         AND (
           o.bot_group_id IS NULL
           OR EXISTS (
             SELECT 1 FROM group_devices gd
             WHERE gd.group_id=o.bot_group_id AND lower(gd.device_id)=lower($1)
           )
         )
       ORDER BY o.created_at ASC
       LIMIT 1
       FOR UPDATE OF o SKIP LOCKED`,
      [canonicalId]
    );
    if(!q.rowCount){ await c.query('COMMIT'); return res.json({job:null}); }
    const o=q.rows[0];
    let cfg=o.group_config||{};
    if(typeof cfg==='string'){ try{cfg=JSON.parse(cfg);}catch{cfg={};} }
    const payload=(typeof o.payload==='string'?JSON.parse(o.payload||'{}'):(o.payload||{}))||{};

    // ---- STOCK ----
    if(payload.stockAutomation===true || String(payload.tipo||o.type||'').toLowerCase()==='stock'){
      const repetitions=Number(payload.stockRepetitions||o.quantity_mb||0);
      const targetValue=String(payload.stockTarget||o.value_mt||'').trim();
      if(!Number.isInteger(repetitions)||repetitions<1||repetitions>100||!/^[0-9]{1,8}$/.test(targetValue)){
        await c.query('ROLLBACK');
        return res.status(422).json({ok:false,message:'Parâmetros .stock inválidos.'});
      }
      let sim=Number(payload.simPreference ?? cfg.simPreference ?? 1);
      if(![1,2].includes(sim)) sim=1;
      const u=await c.query("UPDATE orders SET status='sent',updated_at=now(),device_id=COALESCE(device_id,$2),device_android_id=COALESCE(device_android_id,$2) WHERE id=$1 AND status IN ('queued','pending','paid') RETURNING id",[o.id,canonicalId]);
      if(!u.rowCount){ await c.query('ROLLBACK'); return res.json({job:null}); }
      await c.query("INSERT INTO order_events(order_id,old_status,new_status,source,detail) VALUES($1,'queued','sent','native-stock-agent',$2)",[o.id,{deviceId:canonicalId,sim,repetitions,targetValue}]).catch(()=>{});
      await c.query('COMMIT');
      await writeExecutionLog({orderId:o.id,deviceId:canonicalId,source:'api',stage:'ANDROID_JOB_DELIVERED',message:'Pedido STOCK reservado pelo Android.',detail:{type:'stock',sim}});
      return res.json({job:{jobId:o.id,type:'stock',sim,repetitions,targetValue}});
    }

    // ---- MEGAS / CREDITO ----
    const tipo=String(o.type||payload.tipo||'megas').toLowerCase();
    let ussdCode=String(payload.ussdCode||cfg.ussdCode||cfg.transferUssdCode||'').trim();
    let steps=payload.steps||cfg.steps||[];
    if(typeof steps==='string'){ try{steps=JSON.parse(steps);}catch{steps=[];} }
    if(!Array.isArray(steps)) steps=[];

    // Defaults iguais ao MozUssdFacade.sendManualTransfer / sendCreditTransfer
    if(!ussdCode || !steps.length){
      if(tipo==='credito'||tipo==='saldo'){
        if(!ussdCode) ussdCode='*111#';
        if(!steps.length) steps=['11','4','{{valorMT}}','{{numero}}'];
      } else {
        if(!ussdCode) ussdCode='*162#';
        if(!steps.length) steps=['7','2','{{quantidadeMB}}','{{numero}}'];
      }
    }

    const numero=String(o.number||o.destination||payload.numero||'').replace(/\D/g,'');
    const mb=String(o.quantity_mb||payload.quantidadeMB||'');
    const valor=String(o.value_mt||payload.valorMT||payload.valorPagamento||'');

    steps=steps.map(x=>{
      const raw=typeof x==='string'?x:String(x&&x.input!=null?x.input:'');
      const input=raw
        .replaceAll('{{numero}}',numero)
        .replaceAll('{{quantidadeMB}}',mb)
        .replaceAll('{{valorMT}}',valor)
        .replaceAll('{{quantidade}}',mb);
      if(typeof x==='string') return input;
      const out={input};
      if(x&&x.expect) out.expect=String(x.expect);
      return out;
    });

    if(!ussdCode || !/^\*[0-9*#]+#$/.test(ussdCode) || !steps.length || steps.some(x=>!(typeof x==='string'?x:x.input||'').trim())){
      // Não deixar o pedido preso: marca failed com motivo claro
      await c.query("UPDATE orders SET status='failed',fail_reason=$2,updated_at=now() WHERE id=$1",[o.id,'USSD/passos inválidos no servidor']);
      await c.query('COMMIT');
      await writeExecutionLog({orderId:o.id,deviceId:canonicalId,source:'api',stage:'USSD_CONFIGURATION_INVALID',level:'error',message:'O pedido foi parado: código USSD ou passos não configurados corretamente.'});
      return res.json({job:null,pendingJobId:o.id,configurationRequired:true,message:'USSD/passos inválidos'});
    }

    // SIM: SEMPRE 1 ou 2. Nunca bloquear por falta de telemetria device_sims.
    let sim=Number(payload.simPreference ?? cfg.simPreference ?? 1);
    if(![1,2].includes(sim)) sim=1;

    const u=await c.query(
      "UPDATE orders SET status='sent',updated_at=now(),device_id=COALESCE(device_id,$2),device_android_id=COALESCE(device_android_id,$2) WHERE id=$1 AND status IN ('queued','pending','paid') RETURNING id",
      [o.id,canonicalId]
    );
    if(!u.rowCount){ await c.query('ROLLBACK'); return res.json({job:null}); }
    await c.query(
      "INSERT INTO order_events(order_id,old_status,new_status,source,detail) VALUES($1,'queued','sent','native-remote-agent',$2)",
      [o.id,{deviceId:canonicalId,sim,ussdCode,steps,numero,mb}]
    ).catch(()=>{});
    await c.query('COMMIT');
    await writeExecutionLog({orderId:o.id,deviceId:canonicalId,source:'api',stage:'ANDROID_JOB_DELIVERED',message:'Pedido reservado e entregue ao agente Android.',detail:{type:tipo,sim}});
    // Formato exacto que ClientesMbAgent espera
    return res.json({
      job:{
        jobId:o.id,
        type: tipo==='credito'||tipo==='saldo' ? 'credito' : 'megas',
        ussdCode,
        sim,
        steps,
        numero,
        valorMT: Number(valor)||0,
        quantidadeMB: Number(mb)||0
      }
    });
  }catch(e){
    try{await c.query('ROLLBACK');}catch(_){}
    console.error('remote pull',e);
    return res.status(500).json({ok:false,message:'remote_pull_failed:'+(e.message||e)});
  }finally{c.release()}
});
app.post('/devices/:deviceId/trace',deviceScoped,async(req,res)=>{const deviceId=String(req.deviceId||req.params.deviceId||'');const orderId=String(req.body?.orderId||req.body?.jobId||'').trim()||null;const stage=String(req.body?.stage||'ANDROID_EVENT').slice(0,80);if(orderId){const own=await pool.query("SELECT id FROM orders WHERE id=$1 AND (lower(COALESCE(device_id,''))=lower($2) OR lower(COALESCE(device_android_id,''))=lower($2))",[orderId,deviceId]);if(!own.rowCount)return res.status(404).json({ok:false,message:'order_not_assigned'});}await writeExecutionLog({orderId,deviceId,source:'android',stage,level:req.body?.level||'info',message:req.body?.message||stage,detail:req.body?.detail||{}});res.json({ok:true,stored:true});});
app.post('/devices/:deviceId/result',deviceScoped,async(req,res)=>{if(!requireTransferCapability(req,res))return;const deviceId=String(req.params.deviceId||''),jobId=String(req.body?.jobId||'');if(!jobId)return res.status(400).json({ok:false,message:'jobId obrigatório'});const q=await pool.query("SELECT * FROM orders WHERE id=$1 AND (lower(COALESCE(device_id,''))=lower($2) OR lower(COALESCE(device_android_id,''))=lower($2))",[jobId,deviceId]);if(!q.rowCount)return res.status(404).json({ok:false,message:'job_not_assigned'});const state=String(req.body?.state||'').toUpperCase();const terminal=['COMPLETED','SUCCESS','FAILED','UNKNOWN','CANCELLED'].includes(state);if(!terminal){await writeExecutionLog({orderId:jobId,deviceId,source:'android',stage:'ANDROID_PROGRESS',message:'O Android reportou progresso do pedido.',detail:{state:req.body?.state||'UNKNOWN',phase:req.body?.phase||null}});const st=String(req.body?.state||'').toUpperCase()==='RUNNING'?'running':null;if(st){await pool.query("UPDATE orders SET status=$2,result=$3,updated_at=now() WHERE id=$1 AND status IN ('sent','queued','received','pending')",[jobId,st,req.body]);}else{await pool.query('UPDATE orders SET result=$2,updated_at=now() WHERE id=$1',[jobId,req.body]);}return res.json({ok:true,accepted:true,terminal:false})}const map={COMPLETED:'completed',SUCCESS:'completed',FAILED:'failed',UNKNOWN:'uncertain',CANCELLED:'cancelled'};const status=map[state];const c=await pool.connect();try{await c.query('BEGIN');const current=await c.query('SELECT status FROM orders WHERE id=$1 FOR UPDATE',[jobId]);if(!current.rowCount){await c.query('ROLLBACK');return res.sendStatus(404)}if(current.rows[0].status==='uncertain'||current.rows[0].status==='completed'||current.rows[0].status==='failed'||current.rows[0].status==='cancelled'){await c.query('COMMIT');return res.json({ok:true,accepted:true,duplicate:true,status:current.rows[0].status})}const old=current.rows[0].status;await c.query('UPDATE orders SET status=$2,result=$3,fail_reason=$4,updated_at=now() WHERE id=$1',[jobId,status,req.body,status==='failed'||status==='uncertain'?String((req.body&&req.body.result&&(req.body.result.error||req.body.result.message))||req.body.error||req.body.message||state):null]);await c.query('INSERT INTO order_events(order_id,old_status,new_status,source,detail) VALUES($1,$2,$3,$4,$5)',[jobId,old,status,'native-remote-agent',req.body]);const simSlot=Number(req.body?.simSlot);if([1,2].includes(simSlot)){const col=status==='completed'?'success_count':'failure_count';await c.query(`UPDATE device_sims SET ${col}=${col}+1,last_result=$3,reported_at=now() WHERE device_id=$1 AND slot=$2`,[deviceId,simSlot,status]);}if(status==='completed'){const ord=await c.query('SELECT quantity_mb,value_mt,payment_id,bot_group_id,type FROM orders WHERE id=$1',[jobId]);const mb=Number(ord.rows[0]?.quantity_mb||0);if(ord.rows[0]?.type!=='stock'&&mb>0){const pack=await c.query('SELECT profit_mt FROM profit_packages WHERE mb=$1',[mb]);if(pack.rowCount&&Number(pack.rows[0].profit_mt)>0){await c.query(`INSERT INTO profit_entries(id,order_id,device_id,group_id,package_mb,profit_mt,amount_mt,reference) VALUES($1,$2,$3,$4,$5,$6,$7,$8) ON CONFLICT(order_id) DO NOTHING`,['profit_'+jobId,jobId,deviceId,ord.rows[0].bot_group_id||null,mb,pack.rows[0].profit_mt,ord.rows[0].value_mt||0,ord.rows[0].payment_id||null]);}}}await c.query('COMMIT');await writeExecutionLog({orderId:jobId,deviceId,source:'android',stage:status==='completed'?'TRANSFER_CONFIRMED':status==='failed'?'TRANSFER_FAILED':'TRANSFER_UNCERTAIN',level:status==='completed'?'info':status==='failed'?'error':'warning',message:status==='completed'?'Resultado final recebido e confirmado pela API.':`Resultado final recebido: ${status}.`,detail:{simSlot:req.body?.simSlot||null,result:req.body?.result||{},error:req.body?.error||null}});return res.json({ok:true,accepted:true,terminal:true,status})}catch(e){await c.query('ROLLBACK');return res.status(500).json({ok:false,message:'remote_result_failed'})}finally{c.release()}});
app.post('/v1/admin/groups/:groupId/automation',admin,async(req,res)=>{const {ussdCode,steps,simPreference}=req.body||{};const code=String(ussdCode||'').trim();if(!/^\*[0-9*#]+#$/.test(code)||!Array.isArray(steps)||!steps.length||steps.length>30)return res.status(400).json({ok:false,message:'Código USSD ou passos inválidos'});const clean=steps.map(x=>typeof x==='string'?x:{input:String(x?.input||''),...(x?.expect?{expect:String(x.expect)}:{})});if(clean.some(x=>typeof x==='string'?!x.trim():!x.input.trim()))return res.status(400).json({ok:false,message:'Cada passo precisa de input'});const sim=Number(simPreference||1);if(![0,1,2].includes(sim))return res.status(400).json({ok:false,message:'SIM deve ser automático, 1 ou 2'});await pool.query(`INSERT INTO group_configs(group_id,config) VALUES($1,$2) ON CONFLICT(group_id) DO UPDATE SET config=group_configs.config||EXCLUDED.config,updated_at=now()`,[req.params.groupId,{ussdCode:code,steps:clean,simPreference:sim}]);res.json({ok:true,group_id:req.params.groupId,ussdCode:code,steps:clean.length,simPreference:sim})});
app.post('/v1/device/sims/report',deviceScoped,async(req,res)=>{const id=String(req.body?.device_id||'');const sims=Array.isArray(req.body?.sims)?req.body.sims:[];if(!id||!sims.length)return res.status(400).json({ok:false,message:'device_id e sims obrigatórios'});const registered=await pool.query('SELECT id FROM devices WHERE id=$1',[id]);if(!registered.rowCount)return res.status(403).json({ok:false,message:'device_not_registered'});for(const sim of sims){const slot=Number(sim.slot),balance=sim.balance_mb==null?null:Number(sim.balance_mb),remaining=sim.daily_remaining==null?null:Number(sim.daily_remaining);if(![1,2].includes(slot)|| (balance!==null&&(!Number.isFinite(balance)||balance<0)) || (remaining!==null&&(!Number.isFinite(remaining)||remaining<0)))return res.status(400).json({ok:false,message:'SIM telemetry inválida'});await pool.query(`INSERT INTO device_sims(device_id,slot,subscription_id,carrier,available,balance_mb,daily_remaining,reported_at) VALUES($1,$2,$3,$4,$5,$6,$7,now()) ON CONFLICT(device_id,slot) DO UPDATE SET subscription_id=EXCLUDED.subscription_id,carrier=EXCLUDED.carrier,available=EXCLUDED.available,balance_mb=EXCLUDED.balance_mb,daily_remaining=EXCLUDED.daily_remaining,reported_at=now()`,[id,slot,sim.subscription_id||null,String(sim.carrier||''),sim.available!==false,balance,remaining]);}res.json({ok:true,reported:sims.length})});
app.post('/v1/device/license/request',deviceScoped,async(req,res)=>{const id=String(req.body?.device_id||'').trim(),key=String(req.body?.license_key||'').trim().toUpperCase(),model=String(req.body?.model||'').trim(),role=String(req.body?.device_role||'auto').toLowerCase()==='verification'?'verification':'auto';if(!id||!key)return res.status(400).json({ok:false,message:'device_id e license_key obrigatórios'});const exists=await pool.query('SELECT id FROM devices WHERE id=$1',[id]);if(!exists.rowCount)return res.status(403).json({ok:false,message:'Regista primeiro o dispositivo'});const active=await pool.query("SELECT * FROM license_requests WHERE license_key=$1 AND android_id=$2 AND status='approved' AND expires_at>now() ORDER BY requested_at DESC LIMIT 1",[key,id]);if(active.rowCount)return res.json({ok:true,status:'approved',requestId:active.rows[0].id,expiresAt:active.rows[0].expires_at,slot:(await pool.query('SELECT slot FROM devices WHERE id=$1',[id])).rows[0]?.slot||null});const prior=await pool.query("SELECT id,status FROM license_requests WHERE license_key=$1 AND android_id=$2 AND status='pending' ORDER BY requested_at DESC LIMIT 1",[key,id]);if(prior.rowCount)return res.json({ok:true,status:'pending',requestId:prior.rows[0].id,duplicate:true});const count=await pool.query("SELECT (SELECT count(*) FROM devices WHERE license_key=$1 AND status='active' AND license_expires_at>now())+(SELECT count(*) FROM license_requests WHERE license_key=$1 AND status='pending') AS n",[key]);if(Number(count.rows[0].n)>=20)return res.status(409).json({ok:false,message:'Este aluguer atingiu o limite de 20 dispositivos'});const rid='LIC-'+crypto.randomUUID();await pool.query("INSERT INTO license_requests(id,license_key,android_id,model,status,device_role) VALUES($1,$2,$3,$4,'pending',$5)",[rid,key,id,model,role]);await pool.query("UPDATE devices SET license_key=$2,license_request_id=$3,license_expires_at=NULL WHERE id=$1",[id,key,rid]);res.status(201).json({ok:true,status:'pending',requestId:rid,message:'Pedido de aluguer enviado para aprovação.'})});
app.get('/v1/device/license/status',deviceScoped,async(req,res)=>{const id=String(req.query.device_id||'');if(!id)return res.status(400).json({ok:false,message:'device_id obrigatório'});const q=await pool.query('SELECT id,license_key,status,days,requested_at,approved_at,expires_at,rejection_reason,device_role FROM license_requests WHERE android_id=$1 ORDER BY requested_at DESC LIMIT 1',[id]);if(!q.rowCount)return res.json({ok:true,status:'not_registered'});const r=q.rows[0];if(r.status==='approved'&&r.expires_at&&new Date(r.expires_at)<=new Date()){await pool.query("UPDATE license_requests SET status='expired' WHERE id=$1",[r.id]);return res.json({ok:true,status:'expired',requestId:r.id})}res.json({ok:true,license:r})});
app.post('/v1/device/logs',deviceScoped,async(req,res)=>{const deviceId=String(req.deviceId||'');const orderId=String(req.body?.orderId||'').trim();const limit=Math.max(1,Math.min(100,Number(req.body?.limit)||60));let order=null;if(orderId){const q=await pool.query("SELECT id,status,number,destination,quantity_mb,package_code,created_at,updated_at,fail_reason FROM orders WHERE id=$1 AND (lower(COALESCE(device_id,''))=lower($2) OR lower(COALESCE(device_android_id,''))=lower($2))",[orderId,deviceId]);if(!q.rowCount)return res.status(404).json({ok:false,message:'order_not_assigned'});order=q.rows[0];}const q=await pool.query('SELECT id,order_id,device_id,source,stage,level,message,detail,created_at FROM execution_logs WHERE device_id=$1 '+(orderId?'AND order_id=$2 ':'')+'ORDER BY created_at DESC LIMIT $'+(orderId?3:2),orderId?[deviceId,orderId,limit]:[deviceId,limit]);res.json({ok:true,order,logs:q.rows.reverse()});});
app.post('/v1/device/heartbeat',deviceScoped,async(req,res)=>{
  const id=String(req.body?.device_id||req.deviceId||'');
  if(!id)return res.status(400).json({error:'device_id_required'});
  const hasSms=Object.prototype.hasOwnProperty.call(req.body||{},'smsPermission');
  const hasBat=Object.prototype.hasOwnProperty.call(req.body||{},'batteryUnrestricted');
  let r;
  if(hasSms||hasBat){
    r=await pool.query(
      `UPDATE devices SET status='online',last_seen=now(),
         metadata=COALESCE(metadata,'{}'::jsonb)
           || CASE WHEN $2::boolean IS NULL THEN '{}'::jsonb ELSE jsonb_build_object('smsPermission',$2::boolean) END
           || CASE WHEN $3::boolean IS NULL THEN '{}'::jsonb ELSE jsonb_build_object('batteryUnrestricted',$3::boolean) END
           || CASE WHEN $4::text IS NULL THEN '{}'::jsonb ELSE jsonb_build_object('manufacturer',$4::text) END
           || CASE WHEN $5::text IS NULL THEN '{}'::jsonb ELSE jsonb_build_object('model',$5::text) END
       WHERE id=$1 RETURNING id,status,last_seen,metadata`,
      [id, hasSms?!!req.body.smsPermission:null, hasBat?!!req.body.batteryUnrestricted:null,
        req.body?.manufacturer?String(req.body.manufacturer).slice(0,64):null,
        req.body?.model?String(req.body.model).slice(0,64):null]
    );
  } else {
    r=await pool.query(`UPDATE devices SET status='online',last_seen=now() WHERE id=$1 RETURNING id,status,last_seen`,[id]);
  }
  if(!r.rowCount)return res.status(404).json({error:'device_not_registered'});
  res.json({ok:true,device:r.rows[0]});
});
app.post('/v1/device/fcm',async(req,res)=>{
  try{
    const id=String(req.body?.device_id||req.body?.androidId||req.body?.deviceId||req.headers['x-device-id']||req.headers['x-android-id']||'').trim();
    const fcmToken=String(req.body?.fcm_token||req.body?.fcmToken||'').trim();
    const deviceToken=String(req.headers.authorization||'').replace(/^Bearer /,'').trim()||String(req.headers['x-app-token']||req.body?.deviceToken||'').trim();
    if(!id||!fcmToken) return res.status(400).json({ok:false,message:'device_id e fcm_token obrigatórios'});
    // Rejeitar tokens de teste / placeholders (nunca são válidos no FCM real)
    if(/^test[_-]?fcm/i.test(fcmToken) || fcmToken.length < 80 || /placeholder|dummy|fake/i.test(fcmToken)){
      return res.status(400).json({ok:false,message:'fcm_token inválido (token de teste/placeholder). O app tem de registar o token real do Firebase Messaging.'});
    }
    if(deviceToken){
      const hash=crypto.createHash('sha256').update(deviceToken).digest('hex');
      const auth=await pool.query(`SELECT id FROM devices WHERE lower(id)=lower($1) AND token_hash=$2 AND status<>'revoked'`,[id,hash]);
      if(!auth.rowCount){
        // aceita se device_token em claro bater
        const plain=await pool.query(`SELECT id FROM devices WHERE lower(id)=lower($1) AND device_token=$2 AND status<>'revoked'`,[id,deviceToken]);
        if(!plain.rowCount) return res.status(403).json({ok:false,message:'Dispositivo não autorizado'});
      }
    }
    const r=await pool.query("UPDATE devices SET fcm_token=$2,last_seen=now(),status='online' WHERE lower(id)=lower($1) RETURNING id",[id,fcmToken]);
    if(!r.rowCount) return res.status(404).json({ok:false,message:'device_not_registered'});
    console.log('[FCM] token registado device='+id+' len='+fcmToken.length);
    res.json({ok:true,device_id:id,fcm_registered:true});
  }catch(e){ console.error('fcm register',e); res.status(500).json({ok:false,message:e.message}); }
});
app.get('/v1/device/profile',deviceScoped,async(req,res)=>{const id=String(req.query.device_id||'');if(!id)return res.status(400).json({error:'device_id_required'});const r=await pool.query('SELECT id,name,status,last_seen,metadata FROM devices WHERE id=$1',[id]);if(!r.rowCount)return res.status(404).json({error:'device_not_registered'});res.json({device:r.rows[0]})});
app.get('/v1/device/history/:phone',deviceScoped,async(req,res)=>{const r=await pool.query('SELECT id,package_code,amount,status,created_at,result FROM orders WHERE (customer_phone=$1 OR destination=$1) AND (device_id=$2 OR device_android_id=$2) ORDER BY created_at DESC LIMIT 100',[req.params.phone,req.deviceId]);res.json({orders:r.rows})});

app.get('/v1/device/receipts/:reference',deviceScoped,async(req,res)=>{
  // Compat: redireciona semanticamente para transactions
  const ref=String(req.params.reference||'').replace(/\s+/g,'').trim().toUpperCase();
  req.params.id = ref;
  return res.redirect(307, '/v1/device/transactions/' + encodeURIComponent(ref));
});

app.get('/v1/device/transactions/:id',deviceScoped,async(req,res)=>{
  try{
    await expirePayments();
    const raw=String(req.params.id||'').trim();
    const ref=raw.replace(/\s+/g,'').toUpperCase();
    if(!ref) return res.status(400).json({ok:false,message:'ID obrigatório'});
    const norm = (s)=>String(s||'').toUpperCase().replace(/[.\s-]/g,'');

    const inbox = await pool.query(
      `SELECT id,payment_id,amount_mt,provider,sms_sender,received_at,expires_at,matched_at,sms_device_id
       FROM verification_inbox
       WHERE upper(regexp_replace(payment_id,'[.\\s-]','','g'))=upper(regexp_replace($1,'[.\\s-]','','g'))
       ORDER BY received_at DESC LIMIT 1`, [ref]);

    const pv = await pool.query(
      `SELECT pv.expected_payment_id AS id,pv.expected_amount AS amount,pv.status,pv.provider,
              pv.sms_sender AS sender,pv.received_at,pv.verified_at,pv.created_at,pv.expires_at,
              pv.failure_reason,o.status AS order_status,o.id AS order_id
       FROM payment_verifications pv
       JOIN orders o ON o.id=pv.order_id
       WHERE upper(regexp_replace(pv.expected_payment_id,'[.\\s-]','','g'))=upper(regexp_replace($1,'[.\\s-]','','g'))
       ORDER BY pv.created_at DESC LIMIT 1`, [ref]);

    if(!inbox.rowCount && !pv.rowCount){
      return res.status(404).json({ok:false,message:'ID não encontrado em SMS nem em comprovantes.'});
    }

    const sms = inbox.rowCount ? inbox.rows[0] : null;
    const comp = pv.rowCount ? pv.rows[0] : null;
    const smsRecebido = !!sms;
    const comprovanteRecebido = !!comp;
    let estado = 'AGUARDANDO_COMPROVANTE';
    if (comp && String(comp.status)==='verified') estado = 'CONFIRMADO';
    else if (comp && String(comp.status)==='conflict') estado = 'CONFLITO_VALOR';
    else if (comp && String(comp.status)==='expired') estado = 'EXPIRADO';
    else if (comp && String(comp.status)==='verified') estado = 'CONFIRMADO';
    else if (comp && !sms) estado = 'AGUARDANDO_SMS';
    else if (sms && !comp) estado = 'AGUARDANDO_COMPROVANTE';
    else if (sms && comp && String(comp.status)==='pending') estado = 'AGUARDANDO_SMS'; // rare both pending

    // Já usado: verified order exists
    if (comp && (String(comp.status)==='verified' || String(comp.order_status)==='completed' || String(comp.order_status)==='queued')) {
      if (String(comp.status)==='verified') estado = 'CONFIRMADO';
    }
    const jaUsado = await pool.query(
      `SELECT 1 FROM payment_verifications WHERE status='verified'
         AND upper(regexp_replace(expected_payment_id,'[.\\s-]','','g'))=upper(regexp_replace($1,'[.\\s-]','','g'))
       LIMIT 1`, [ref]);
    if (jaUsado.rowCount && estado !== 'CONFIRMADO' && !sms) estado = 'JA_USADO';

    const expiraEm = (comp && comp.expires_at) ? comp.expires_at : (sms && sms.expires_at ? sms.expires_at : null);

    res.json({
      ok: true,
      id: ref,
      smsRecebido,
      comprovanteRecebido,
      valorSms: sms ? Number(sms.amount_mt) : null,
      valorComprovante: comp ? Number(comp.amount) : null,
      operadora: (sms && sms.provider) || (comp && comp.provider) || null,
      estado,
      expiraEm,
      orderStatus: comp ? comp.order_status : null,
      failureReason: comp ? comp.failure_reason : null,
      // compat com ecrã antigo
      receipt: comp ? {
        id: comp.id, amount: Number(comp.amount), sender: comp.sender||'',
        provider: comp.provider||'', status: estado, orderStatus: comp.order_status,
        date: comp.received_at||comp.created_at, verifiedAt: comp.verified_at
      } : null
    });
  }catch(e){
    console.error('transactions', e);
    res.status(500).json({ok:false,message:e.message});
  }
});

app.get('/v1/device/orders',deviceScoped,async(req,res)=>{if(!requireTransferCapability(req,res))return;const id=String(req.deviceId||'').trim();if(!id)return res.status(400).json({ok:false,error:'device_id_required'});const r=await pool.query("SELECT id,customer_phone,destination,package_code,amount,status,created_at,updated_at,number,quantity_mb,value_mt,source,fail_reason,payment_id,part_number,total_parts FROM orders WHERE (lower(COALESCE(device_id,''))=lower($1) OR lower(COALESCE(device_android_id,''))=lower($1) OR bot_group_id IN (SELECT group_id FROM group_devices WHERE lower(device_id)=lower($1))) ORDER BY created_at DESC LIMIT 100",[id]);res.json({ok:true,orders:r.rows})});
app.get('/v1/device/profits',deviceScoped,async(req,res)=>{try{const id=req.deviceId;
const packages=await pool.query('SELECT mb,profit_mt AS mt,updated_at FROM profit_packages ORDER BY mb');
const entries=await pool.query("SELECT package_mb AS mb,profit_mt AS v,created_at AS d,amount_mt,reference FROM profit_entries WHERE device_id=$1 AND created_at>=now()-interval '7 days' ORDER BY created_at",[id]);
const today=await pool.query("SELECT COALESCE(SUM(profit_mt),0) AS total FROM profit_entries WHERE device_id=$1 AND (created_at AT TIME ZONE 'Africa/Maputo')::date=(now() AT TIME ZONE 'Africa/Maputo')::date",[id]);
const orders=await pool.query("SELECT COUNT(*)::int AS count,COALESCE(SUM(value_mt),0) AS revenue,COALESCE(SUM(quantity_mb),0) AS mb_sold FROM orders WHERE (device_id=$1 OR device_android_id=$1) AND status='completed' AND (created_at AT TIME ZONE 'Africa/Maputo')::date=(now() AT TIME ZONE 'Africa/Maputo')::date",[id]);
const byStatus=await pool.query("SELECT status,COUNT(*)::int AS n FROM orders WHERE (device_id=$1 OR device_android_id=$1) AND (created_at AT TIME ZONE 'Africa/Maputo')::date=(now() AT TIME ZONE 'Africa/Maputo')::date GROUP BY status",[id]);
const days=await pool.query("SELECT to_char((created_at AT TIME ZONE 'Africa/Maputo')::date,'DD/MM') AS l,COALESCE(SUM(profit_mt),0) AS v FROM profit_entries WHERE device_id=$1 AND created_at>=now()-interval '7 days' GROUP BY (created_at AT TIME ZONE 'Africa/Maputo')::date ORDER BY (created_at AT TIME ZONE 'Africa/Maputo')::date",[id]);
const byPackage=await pool.query("SELECT package_mb AS mb,COUNT(*)::int AS n,COALESCE(SUM(profit_mt),0) AS lucro FROM profit_entries WHERE device_id=$1 AND (created_at AT TIME ZONE 'Africa/Maputo')::date=(now() AT TIME ZONE 'Africa/Maputo')::date GROUP BY package_mb ORDER BY package_mb",[id]);
const statusMap={}; for(const r of byStatus.rows) statusMap[r.status]=Number(r.n);
res.json({
  ok:true,
  today:Number(today.rows[0]?.total||0),
  lucroHoje:Number(today.rows[0]?.total||0),
  receitaHoje:Number(orders.rows[0]?.revenue||0),
  mbVendidosHoje:Number(orders.rows[0]?.mb_sold||0),
  pedidosHoje:{
    concluidos:Number(statusMap.completed||0),
    pendentes:Number(statusMap.pending||0)+Number(statusMap.queued||0)+Number(statusMap.sent||0)+Number(statusMap.received||0)+Number(statusMap.running||0)+Number(statusMap.waiting_verification||0),
    falhados:Number(statusMap.failed||0)+Number(statusMap.uncertain||0)+Number(statusMap.cancelled||0)
  },
  series:days.rows.map(x=>({l:x.l,v:Number(x.v)})),
  byPackage:byPackage.rows.map(x=>({mb:Number(x.mb),n:Number(x.n),lucro:Number(x.lucro)})),
  packages:packages.rows.map(x=>({mb:Number(x.mb),mt:Number(x.mt)})),
  entries:entries.rows,
  ordersToday:Number(orders.rows[0]?.count||0),
  revenueToday:Number(orders.rows[0]?.revenue||0)
});}catch(e){console.error('device profits',e);res.status(500).json({ok:false,message:'Não foi possível carregar lucros.'})}});
app.post('/v1/device/profit-config',deviceScoped,async(req,res)=>{const mb=Number(req.body?.mb),profitMt=Number(req.body?.profitMt);if(!Number.isInteger(mb)||mb<=0||!Number.isFinite(profitMt)||profitMt<0)return res.status(400).json({ok:false,message:'MB inteiro positivo e lucro não negativo são obrigatórios.'});try{await pool.query('INSERT INTO profit_packages(mb,profit_mt,updated_at) VALUES($1,$2,now()) ON CONFLICT(mb) DO UPDATE SET profit_mt=EXCLUDED.profit_mt,updated_at=now()',[mb,profitMt]);res.json({ok:true,mb,profitMt,message:'Margem guardada na API.'});}catch(e){console.error('profit config',e);res.status(500).json({ok:false,message:'Falha ao guardar margem.'})}});

// --- Novidades (sininho) + config expiração MB ---
app.post('/api/bot/novidades',async(req,res)=>{
  try{
    const token=String(req.headers['x-bot-token']||'');
    if(token && process.env.LACOSTE_BOT_TOKEN && token!==process.env.LACOSTE_BOT_TOKEN){
      return res.status(403).json({ok:false,message:'Bot não autorizado'});
    }
    const message=String(req.body?.message||'').trim();
    const id=String(req.body?.id||('NOV-'+Date.now()));
    if(!message) return res.status(400).json({ok:false,message:'message obrigatória'});
    await pool.query(`CREATE TABLE IF NOT EXISTS app_novidades (
      id TEXT PRIMARY KEY, message TEXT NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by TEXT
    )`);
    await pool.query('INSERT INTO app_novidades(id,message,created_by) VALUES($1,$2,$3) ON CONFLICT(id) DO NOTHING',[id,message,String(req.body?.by||'')]);
    const devices=await pool.query("SELECT id,fcm_token FROM devices WHERE status IN ('active','online') AND fcm_token IS NOT NULL");
    let sent=0, failed=0;
    for(const d of devices.rows){
      try{
        const r=await notifyDevice(d.id,{type:'NOVIDADE',id,message,title:'Lacoste Auto'});
        if(r&&r.sent) sent++; else failed++;
      }catch(_){ failed++; }
    }
    res.json({ok:true,id,sent,failed});
  }catch(e){ console.error('novidades',e); res.status(500).json({ok:false,message:e.message}); }
});
app.get('/v1/device/novidades',deviceScoped,async(req,res)=>{
  try{
    await pool.query(`CREATE TABLE IF NOT EXISTS app_novidades (
      id TEXT PRIMARY KEY, message TEXT NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by TEXT
    )`);
    const q=await pool.query('SELECT id,message,created_at FROM app_novidades ORDER BY created_at DESC LIMIT 50');
    res.json({ok:true,items:q.rows});
  }catch(e){ res.status(500).json({ok:false,message:e.message}); }
});
app.get('/v1/device/expiration-config',deviceScoped,async(req,res)=>{
  try{
    const id=req.deviceId;
    await pool.query(`CREATE TABLE IF NOT EXISTS device_expiration_config (
      device_id TEXT PRIMARY KEY, hour TEXT, destination TEXT, auto_send INTEGER DEFAULT 0, updated_at TIMESTAMPTZ DEFAULT now()
    )`);
    const q=await pool.query('SELECT hour,destination,auto_send FROM device_expiration_config WHERE device_id=$1',[id]);
    if(!q.rowCount) return res.json({ok:true,hour:'17:00',destination:'',autoSend:false});
    const r=q.rows[0];
    res.json({ok:true,hour:r.hour||'17:00',destination:r.destination||'',autoSend:!!r.auto_send});
  }catch(e){ res.status(500).json({ok:false,message:e.message}); }
});
app.post('/v1/device/expiration-config',deviceScoped,async(req,res)=>{
  try{
    const id=req.deviceId;
    const hour=String(req.body?.hour||'17:00').trim();
    const destination=String(req.body?.destination||'').trim();
    const autoSend=req.body?.autoSend===true||req.body?.autoSend===1||req.body?.auto_send===1;
    if(!/^\d{1,2}:\d{2}$/.test(hour)) return res.status(400).json({ok:false,message:'Hora inválida (use HH:MM)'});
    await pool.query(`CREATE TABLE IF NOT EXISTS device_expiration_config (
      device_id TEXT PRIMARY KEY, hour TEXT, destination TEXT, auto_send INTEGER DEFAULT 0, updated_at TIMESTAMPTZ DEFAULT now()
    )`);
    await pool.query(`INSERT INTO device_expiration_config(device_id,hour,destination,auto_send,updated_at)
      VALUES($1,$2,$3,$4,now()) ON CONFLICT(device_id) DO UPDATE SET hour=EXCLUDED.hour,destination=EXCLUDED.destination,auto_send=EXCLUDED.auto_send,updated_at=now()`,
      [id,hour,destination,autoSend?1:0]);
    res.json({ok:true,hour,destination,autoSend});
  }catch(e){ res.status(500).json({ok:false,message:e.message}); }
});

app.get('/v1/devices',admin,async(_q,s)=>{const r=await pool.query('SELECT id,name,status,last_seen,metadata,license_key,license_expires_at,slot FROM devices ORDER BY last_seen DESC NULLS LAST');s.json({devices:r.rows})});
app.get('/v1/tasks/next',deviceScoped,async(_req,res)=>{if(!requireTransferCapability(_req,res))return;res.status(410).json({error:'use_native_remote_agent',message:'Apenas o UssdRemoteAgent pode reservar tarefas.'});});
app.post('/v1/tasks/:id/result',deviceScoped,async(req,res)=>{if(!requireTransferCapability(req,res))return;const {status,result,device_id}=req.body;if(!device_id)return res.status(400).json({error:'device_id_required'});if(!['received','running','completed','failed','uncertain'].includes(status))return res.status(400).json({error:'invalid_result_status'});const c=await pool.connect();try{await c.query('BEGIN');const r=await c.query('SELECT * FROM orders WHERE id=$1 FOR UPDATE',[req.params.id]);if(!r.rowCount){await c.query('ROLLBACK');return res.sendStatus(404)}const old=r.rows[0];if(old.device_id!==device_id){await c.query('ROLLBACK');return res.status(403).json({error:'task_not_assigned_to_device'})}if(!canTransition(old.status,status)){await c.query('ROLLBACK');return res.status(409).json({error:'invalid_transition',from:old.status,to:status})}const u=await c.query('UPDATE orders SET status=$2,result=$3,updated_at=now() WHERE id=$1 RETURNING *',[req.params.id,status,result||{}]);await c.query('INSERT INTO order_events(order_id,old_status,new_status,source,detail) VALUES($1,$2,$3,$4,$5)',[req.params.id,old.status,status,'device',result||{}]);await c.query('COMMIT');res.json({order:u.rows[0]})}catch(e){await c.query('ROLLBACK');res.status(500).json({error:'result_failed'})}finally{c.release()}});
app.post('/v1/payments/record',bot,async(req,res)=>{const {order_id,reference,amount,proof={}}=req.body;if(!order_id||!reference||amount==null)return res.status(400).json({error:'missing_fields'});try{const r=await pool.query("INSERT INTO payments(order_id,reference,amount,status,proof) VALUES($1,$2,$3,'pending',$4) RETURNING *",[order_id,reference,amount,proof]);res.status(201).json({payment:r.rows[0],message:'Payment is pending verification; proof is not confirmation.'})}catch(e){if(e.code==='23505')return res.status(409).json({error:'duplicate_reference'});res.status(500).json({error:'payment_record_failed'})}});
app.post('/v1/payments/:id/confirm',admin,async(req,res)=>{const c=await pool.connect();try{await c.query('BEGIN');const p=await c.query("SELECT * FROM payments WHERE id=$1 FOR UPDATE",[req.params.id]);if(!p.rowCount){await c.query('ROLLBACK');return res.sendStatus(404)}if(p.rows[0].status!=='pending'){await c.query('ROLLBACK');return res.status(409).json({error:'payment_not_pending'})}const o=await c.query('SELECT * FROM orders WHERE id=$1 FOR UPDATE',[p.rows[0].order_id]);if(!o.rowCount){await c.query('ROLLBACK');return res.status(404).json({error:'order_not_found'})}await c.query("UPDATE payments SET status='confirmed' WHERE id=$1",[req.params.id]);if(canTransition(o.rows[0].status,'paid')){await c.query("UPDATE orders SET status='paid',updated_at=now() WHERE id=$1",[o.rows[0].id]);await c.query("INSERT INTO order_events(order_id,old_status,new_status,source,detail) VALUES($1,$2,'paid','admin-payment-confirmation',$3)",[o.rows[0].id,o.rows[0].status,{payment_id:p.rows[0].id,reference:p.rows[0].reference}])}await c.query('COMMIT');res.json({ok:true,payment_status:'confirmed',order_id:o.rows[0].id,order_status:canTransition(o.rows[0].status,'paid')?'paid':o.rows[0].status})}catch(e){await c.query('ROLLBACK');res.status(500).json({error:'payment_confirmation_failed'})}finally{c.release()}});
app.get('/v1/history/:phone',bot,async(req,res)=>{const r=await pool.query('SELECT id,package_code,amount,status,created_at,result FROM orders WHERE customer_phone=$1 ORDER BY created_at DESC LIMIT 100',[req.params.phone]);res.json({orders:r.rows})});
app.post('/v1/orders/:id/queue',admin,async(req,res)=>{const r=await pool.query("UPDATE orders SET status='queued',updated_at=now() WHERE id=$1 AND status='paid' RETURNING *",[req.params.id]);if(!r.rowCount)return res.status(409).json({error:'order_not_paid_or_missing'});res.json({order:r.rows[0]})});
app.get('/v1/admin/metrics',admin,async(_q,s)=>{const r=await pool.query('SELECT status,count(*)::int AS count FROM orders GROUP BY status');s.json({orders:r.rows})});

// Compatibilidade com o contrato usado pelo sistemaVendas.js original.
// Mantém os nomes/payloads comerciais e traduz para o modelo PostgreSQL.
const legacy = express.Router();
legacy.use(legacyBot);
legacy.post('/pedido/criar', async (req,res)=>{
  const b=req.body||{}; const isStock=String(b.tipo||'').toLowerCase()==='stock'||b.stockAutomation===true; const phone=String(b.remetente||b.numero||'stock').replace(/[^0-9+]/g,'')||'unknown';
  const dest=String(b.numero||'').replace(/[^0-9+]/g,''); if(!dest&&!isStock) return res.status(400).json({ok:false,message:'Número de destino inválido.'});
  const key=String(b.pagamentoId||crypto.randomUUID())+'-'+crypto.createHash('sha1').update(String(b.groupId||'')+'|'+dest+'|'+String(b.quantidadeMB||b.valorMT||0)).digest('hex').slice(0,12);
  try { const id=crypto.randomUUID();
    let posFila=1;
    try {
      const qn=await pool.query("SELECT count(*)::int AS c FROM orders WHERE status IN ('queued','pending','sent','running','waiting_verification')");
      posFila=Math.max(1,(qn.rows[0]?.c||0)+1);
    } catch(_){}
    const codigoPed=pedIdWithQueue(posFila);
    const amount=Number(b.valorPagamento||b.valorMT||0)||null;
    let status=['normal','manual'].includes(String(b.modoPagamento||'').toLowerCase())?'queued':'payment_pending';let deviceId=null;let simPref=Number(b.simPreference||1);const gd=await pool.query('SELECT device_id FROM group_devices WHERE group_id=$1',[String(b.groupId||'')]);if(gd.rowCount)deviceId=gd.rows[0].device_id;
    try{const gc=await pool.query("SELECT config->>'simPreference' AS sim FROM group_configs WHERE group_id=$1",[String(b.groupId||'')]);if(gc.rowCount&&gc.rows[0].sim){const s=Number(gc.rows[0].sim);if([1,2].includes(s))simPref=s;}}catch(_){}
    if(![1,2].includes(simPref))simPref=1;b.simPreference=simPref;
    // Pedidos que precisam do telefone exigem dispositivo associado ao grupo
    const needsDevice = status==='queued' || String(b.tipo||'').toLowerCase()==='stock' || b.stockAutomation===true;
    if(needsDevice && !deviceId){
      return res.status(409).json({ok:false,message:'Nenhum dispositivo associado a este grupo. Use .associardispositivo ANDROID_ID SIM (ex: .associardispositivo 087ad7a62e325d4c 1) depois de o app mostrar o Android ID.'});
    }

    if(b.smsVerificationActive===true){const cfg=await pool.query('SELECT verification_enabled,sms_device_id,mode FROM payment_verification_configs WHERE group_id=$1',[String(b.groupId||'')]);if(!cfg.rowCount||!cfg.rows[0].verification_enabled||!cfg.rows[0].sms_device_id||normProvider(cfg.rows[0].mode)==='off')return res.status(409).json({ok:false,message:'Verificação SMS ativa no grupo, mas falta associar um dispositivo SMS LACOSTE AUTO ativo. Pedido não foi liberado.'});status='waiting_verification';}
    const q=await pool.query(`INSERT INTO orders(id,customer_phone,destination,package_code,amount,status,idempotency_key,payload,number,quantity_mb,value_mt,payment_id,type,source,device_id,device_android_id,bot_group_id) VALUES($1,$2,$3,$4,$5,$6,$7,$8,$3,$9,$5,$10,$11,'whatsapp',$12,$12,$13) ON CONFLICT(idempotency_key) DO NOTHING RETURNING *`,[id,phone,dest,b.tipo==='credito'?'credito':String(b.quantidadeLabel||`${b.quantidadeMB||0}MB`),amount,status,key,{...b,legacy:true},Number(b.quantidadeMB)||0,b.pagamentoId||null,b.tipo||'megas',deviceId,String(b.groupId||'')]);
    let order=q.rows[0];if(!order){const old=await pool.query('SELECT * FROM orders WHERE idempotency_key=$1',[key]);order=old.rows[0];}
    if(q.rowCount){await pool.query('INSERT INTO order_events(order_id,new_status,source,detail) VALUES($1,$2,$3,$4)',[order.id,order.status,'legacy-bot',b]);await writeExecutionLog({orderId:order.id,deviceId,source:'bot',stage:'BOT_ORDER_CREATED',message:'O bot enviou o pedido e a API registou-o.',detail:{groupId:b.groupId||null,quantityMB:b.quantidadeMB||null,amount:amount||null,status:order.status}});if(status==='waiting_verification')await writeExecutionLog({orderId:order.id,source:'api',stage:'PAYMENT_WAITING_VERIFICATION',message:'Pedido retido até confirmação do pagamento por SMS.',level:'info'});let pushResult=null;if(order.status==='queued'&&deviceId){try{pushResult=await notifyDevice(deviceId,{type:'NEW_ORDER',pedidoId:order.id});console.log('[PUSH]',deviceId,pushResult);await writeExecutionLog({orderId:order.id,deviceId,source:'api',stage:'FCM_NOTIFICATION',level:pushResult?.sent?'info':'warning',message:pushResult?.sent?'Notificação FCM enviada; não representa confirmação de execução.':'FCM não enviou; polling continua disponível.',detail:{sent:!!pushResult?.sent,reason:pushResult?.reason||null}});}catch(e){pushResult={sent:false,reason:e.message};}}if(status==='waiting_verification'){const cfg=(await pool.query('SELECT sms_device_id,mode FROM payment_verification_configs WHERE group_id=$1',[String(b.groupId||'')])).rows[0];const ref=String(b.referenciaBase||b.pagamentoId||'').trim();const val=Number(b.valorPagamento||b.valorMT||0);if(!ref||!val){await pool.query('DELETE FROM orders WHERE id=$1',[order.id]);return res.status(400).json({ok:false,message:'Referência e valor são obrigatórios para verificação SMS.'});}await pool.query(`INSERT INTO payment_verifications(id,order_id,group_id,reference,expected_provider,expected_payment_id,amount_mt,expected_amount,expires_at,sms_device_id) VALUES($1,$2,$3,$4,$5,$4,$6,$6,now()+interval '10 minutes',$7)`,[crypto.randomUUID(),order.id,String(b.groupId||''),ref,normProvider(cfg.mode),val,cfg.sms_device_id]);const matched=await pool.query(`SELECT id,provider,sms_text,sms_sender FROM verification_inbox WHERE matched_at IS NULL AND expires_at>now() AND upper(regexp_replace(payment_id,'[.\\s-]','','g'))=upper(regexp_replace($1,'[.\\s-]','','g')) AND round(amount_mt::numeric,2)=round($2::numeric,2) AND (provider=$3 OR $3='todos') AND (sms_device_id=$4 OR sms_device_id IS NULL) ORDER BY received_at LIMIT 20`,[ref,val,normProvider(cfg.mode),cfg.sms_device_id]);const matchingSms=matched.rows.find(x=>matchesPayment({reference:ref,amount:val,provider:normProvider(cfg.mode),payerNumber:''},{reference:ref,amount:val,provider:x.provider,payerNumber:''}));
      if(matchingSms) console.log('[MATCH] pedido/criar inbox hit',{ref,val,order:order.id});
      else console.log('[MATCH] pedido/criar inbox miss',{ref,val,candidates:matched.rowCount});if(matchingSms){await pool.query(`UPDATE payment_verifications SET status='verified',provider=$2,sms_text=$3,sms_sender=$4,received_at=now(),verified_at=now() WHERE order_id=$1`,[order.id,matchingSms.provider,matchingSms.sms_text,matchingSms.sms_sender]);await pool.query("UPDATE orders SET status='queued',source='sms-venda-auto' WHERE id=$1",[order.id]);await pool.query('UPDATE verification_inbox SET matched_at=now() WHERE id=$1',[matchingSms.id]);order.status='queued';await writeExecutionLog({orderId:order.id,deviceId,source:'sms',stage:'PAYMENT_SMS_MATCHED',message:'SMS correspondente encontrado; pedido liberado para a fila.'});await notifyDevice(deviceId,{type:'NEW_ORDER',pedidoId:order.id,paymentVerified:'true'});}}}
    const payloadOut = order.payload || {};
    const mbOut = Number(order.quantity_mb || payloadOut.quantidadeMB || 0) || 0;
    const statusPt = {queued:'em fila',sent:'enviado ao telefone',received:'recebido',running:'em processamento',payment_pending:'à espera de pagamento',paid:'pago',completed:'concluído',failed:'falhou',cancelled:'cancelado',uncertain:'resultado incerto',waiting_verification:'à espera de SMS',pending:'em fila'};
    res.status(q.rowCount?201:200).json({
      ok:true,
      pedidoId:order.id,
      codigo: (order.payload&&order.payload.codigoPed)||codigoPed||order.id,
      order:{...order, quantidadeMB: mbOut, numero: order.destination || order.number, statusLabel: statusPt[order.status]||order.status},
      status:order.status,
      statusLabel: statusPt[order.status]||order.status,
      quantidadeMB: mbOut,
      numero: order.destination || order.number || '',
      duplicate:!q.rowCount,
      push: typeof pushResult!=='undefined'?pushResult:null
    });
  } catch(e){ console.error('pedido criar', e); res.status(500).json({ok:false,message:'Falha ao criar pedido: '+(e.message||'erro')})}
});
legacy.post('/pedido/status',async(req,res)=>{
  await expirePayments();
  const {pedidoId}=req.body||{};
  const q=await pool.query('SELECT * FROM orders WHERE id=$1',[pedidoId]);
  if(!q.rowCount)return res.status(404).json({ok:false,message:'Pedido não encontrado.'});
  const o=q.rows[0]; const payload=o.payload||{};
  const mb=Number(o.quantity_mb||payload.quantidadeMB||0)||0;
  const statusPt={queued:'em fila',sent:'enviado ao telefone',received:'recebido',running:'em processamento',payment_pending:'à espera de pagamento',paid:'pago',completed:'concluído',failed:'falhou',cancelled:'cancelado',uncertain:'resultado incerto',waiting_verification:'à espera de SMS'};
  const pedido={...o,pedidoId:o.id,numero:o.destination||o.number||'',quantidadeMB:mb,statusLabel:statusPt[o.status]||o.status};
  res.json({ok:true,pedido,status:o.status,statusLabel:statusPt[o.status]||o.status,pedidoId:o.id});
});
legacy.post('/pedidos/listar', async (req,res) => {
  try {
    const groupId = String(req.body?.groupId || '').trim();
    const filter = String(req.body?.status || 'todos').toLowerCase();
    const limit = Math.max(1, Math.min(100, Number(req.body?.limit) || 60));
    if (!groupId) return res.status(400).json({ ok:false, message:'groupId obrigatório' });
    const whereByFilter = {
      todos: '',
      pendentes: " AND status IN ('pending','pending_payment','payment_pending','waiting_verification','paid','queued')",
      andamento: " AND status IN ('sent','received','running','processing','in_progress')",
      concluidos: " AND status IN ('completed','success','done','concluido','concluído')",
      falhados: " AND status IN ('failed','error','uncertain')",
      cancelados: " AND status IN ('cancelled','canceled')"
    };
    if (!(filter in whereByFilter)) return res.status(400).json({ ok:false, message:'Filtro de pedidos inválido' });
    const q = await pool.query(
      `SELECT id,status,type,source,destination,number,package_code,quantity_mb,value_mt,amount,created_at,updated_at,fail_reason,payment_id
       FROM orders WHERE (bot_group_id=$1 OR payload->>'groupId'=$1) ${whereByFilter[filter]}
       ORDER BY created_at DESC LIMIT $2`, [groupId, limit]
    );
    const statusPt = { queued:'em fila',pending:'pendente',pending_payment:'à espera de pagamento',payment_pending:'à espera de pagamento',waiting_verification:'à espera de SMS',paid:'pago',sent:'enviado',received:'recebido',running:'em andamento',processing:'em andamento',completed:'concluído',success:'concluído',done:'concluído',failed:'falhou',error:'falhou',uncertain:'resultado incerto',cancelled:'cancelado',canceled:'cancelado' };
    res.json({ ok:true, filter, total:q.rows.length, pedidos:q.rows.map(o=>({ ...o, pedidoId:o.id, numero:o.destination||o.number||'', quantidadeMB:Number(o.quantity_mb||0), statusLabel:statusPt[o.status]||o.status, tipo:o.type||'megas' })) });
  } catch (e) { console.error('pedidos listar',e); res.status(500).json({ok:false,message:'Falha ao listar pedidos na API'}); }
});

legacy.post('/pedidos/fila',async(req,res)=>{
  const statusPt={queued:'em fila',sent:'enviado ao telefone',received:'recebido',running:'em processamento',payment_pending:'à espera de pagamento',paid:'pago',completed:'concluído',failed:'falhou',cancelled:'cancelado',uncertain:'resultado incerto',waiting_verification:'à espera de SMS'};
  const q=await pool.query("SELECT * FROM orders WHERE status IN ('paid','queued','sent','received','running','payment_pending','waiting_verification') AND ($1::text IS NULL OR payload->>'groupId'=$1 OR bot_group_id=$1) ORDER BY created_at DESC LIMIT 200",[req.body?.groupId||null]);
  res.json({ok:true,pedidos:q.rows.map(o=>{
    const payload=o.payload||{};
    const mb=Number(o.quantity_mb||payload.quantidadeMB||0)||0;
    return {
      ...o,
      pedidoId:o.id,
      numero:o.destination||o.number||payload.numero||'',
      quantidadeMB:mb,
      quantidadeLabel:o.package_code||payload.quantidadeLabel||(mb?mb+'MB':''),
      status:o.status,
      statusLabel:statusPt[o.status]||o.status,
      tipo:o.type||payload.tipo||'megas'
    };
  })});
});
legacy.post('/pedido/cancelar',async(req,res)=>{const {pedidoId}=req.body||{};const c=await pool.connect();try{await c.query('BEGIN');const q=await c.query('SELECT * FROM orders WHERE id=$1 FOR UPDATE',[pedidoId]);if(!q.rowCount){await c.query('ROLLBACK');return res.status(404).json({ok:false,message:'Pedido não encontrado.'})}if(!canTransition(q.rows[0].status,'cancelled')){await c.query('ROLLBACK');return res.status(409).json({ok:false,message:'Este pedido já não pode ser cancelado.'})}await c.query("UPDATE orders SET status='cancelled',updated_at=now() WHERE id=$1",[pedidoId]);await c.query("INSERT INTO order_events(order_id,old_status,new_status,source) VALUES($1,$2,'cancelled','legacy-bot')",[pedidoId,q.rows[0].status]);await c.query('COMMIT');await writeExecutionLog({orderId:pedidoId,deviceId:q.rows[0].device_id,source:'bot',stage:'ORDER_CANCELLED',message:'Pedido cancelado pelo bot.'});res.json({ok:true,message:'Pedido cancelado.'})}catch(e){await c.query('ROLLBACK');res.status(500).json({ok:false,message:'Falha ao cancelar.'})}finally{c.release()}});
legacy.post('/trace/event',async(req,res)=>{const orderId=String(req.body?.pedidoId||req.body?.orderId||'').trim();if(!orderId)return res.status(400).json({ok:false,message:'pedidoId obrigatório'});const order=await pool.query('SELECT id,bot_group_id FROM orders WHERE id=$1',[orderId]);if(!order.rowCount)return res.status(404).json({ok:false,message:'Pedido não encontrado.'});const groupId=String(req.body?.groupId||'');if(!groupId||order.rows[0].bot_group_id!==groupId)return res.status(403).json({ok:false,message:'Pedido não pertence a este grupo.'});await writeExecutionLog({orderId,source:'bot',stage:req.body?.stage||'BOT_EVENT',level:req.body?.level||'info',message:req.body?.message||'Evento recebido do bot.',detail:req.body?.detail||{}});res.json({ok:true,stored:true});});
legacy.post('/logs/consulta',async(req,res)=>{const pedidoId=String(req.body?.pedidoId||req.body?.orderId||'').trim(),groupId=String(req.body?.groupId||'').trim(),filter=String(req.body?.filter||'').toLowerCase(),limit=Math.max(1,Math.min(100,Number(req.body?.limit)||40));if(!groupId)return res.status(400).json({ok:false,message:'groupId obrigatório'});let order=null;if(pedidoId){const q=await pool.query('SELECT id,status,customer_phone,destination,number,package_code,quantity_mb,amount,value_mt,device_id,device_android_id,bot_group_id,created_at,updated_at,fail_reason,result FROM orders WHERE id=$1',[pedidoId]);if(!q.rowCount)return res.status(404).json({ok:false,message:'Pedido não encontrado.'});order=q.rows[0];if(order.bot_group_id!==groupId)return res.status(403).json({ok:false,message:'Pedido não pertence a este grupo.'});}let where='1=1';const params=[];if(order){params.push(order.id);where+=' AND l.order_id=$'+params.length;}else if(groupId){params.push(groupId);where+=' AND o.bot_group_id=$'+params.length;}if(filter==='erros')where+=" AND l.level IN ('error','warning')";if(filter==='ussd')where+=" AND (l.stage ILIKE '%USSD%' OR l.stage ILIKE '%TRANSFER%')";if(filter==='api')where+=" AND (l.source='api' OR l.stage ILIKE '%API%')";if(filter==='dispositivo')where+=' AND l.device_id IS NOT NULL';if(filter==='pendentes')where+=" AND o.status IN ('payment_pending','waiting_verification','paid','queued','sent','received','running','uncertain')";if(filter==='hoje')where+=' AND l.created_at::date=CURRENT_DATE';params.push(limit);const logs=await pool.query(`SELECT l.id,l.order_id,l.device_id,l.source,l.stage,l.level,l.message,l.detail,l.created_at FROM execution_logs l LEFT JOIN orders o ON o.id=l.order_id WHERE ${where} ORDER BY l.created_at DESC LIMIT $${params.length}`,params);let events=[];if(order){const e=await pool.query('SELECT old_status,new_status,source,detail,created_at FROM order_events WHERE order_id=$1 ORDER BY created_at ASC',[order.id]);events=e.rows;}res.json({ok:true,order,logs:logs.rows.reverse(),orderEvents:events});});
legacy.post('/grupo/config',async(req,res)=>{
  const {groupId,...config}=req.body||{};
  const gid=String(groupId||'').trim();
  if(!gid)return res.status(400).json({ok:false,message:'groupId obrigatório'});
  let client=null;
  let smsDeviceId=null;
  try{
    client=await pool.connect();
    await client.query('BEGIN');
    await client.query("SET LOCAL statement_timeout='8000ms'");
    await client.query("SET LOCAL lock_timeout='3000ms'");
    await client.query(
      `INSERT INTO group_configs(group_id,config) VALUES($1,$2::jsonb)
       ON CONFLICT(group_id) DO UPDATE SET config=group_configs.config||EXCLUDED.config,updated_at=now()`,
      [gid,JSON.stringify(config)]
    );
    if(config.smsVerificationActive!==undefined){
      const enabled=config.smsVerificationActive===true;
      const mode=normProvider(enabled?(config.smsProvider||'todos'):'off');
      if(enabled){
        const gd=await client.query('SELECT device_id FROM group_devices WHERE group_id=$1 LIMIT 1',[gid]);
        if(!gd.rowCount){
          await client.query('ROLLBACK');
          return res.status(409).json({ok:false,message:'Associe primeiro um dispositivo LACOSTE AUTO ao grupo.'});
        }
        const sd=await client.query("SELECT id FROM sms_devices WHERE mb_android_id=$1 AND status='active' ORDER BY last_seen DESC NULLS LAST LIMIT 1",[gd.rows[0].device_id]);
        if(sd.rowCount)smsDeviceId=sd.rows[0].id;
      }
      await client.query(
        `INSERT INTO payment_verification_configs(group_id,mode,verification_enabled,sms_device_id)
         VALUES($1,$2,$3,$4)
         ON CONFLICT(group_id) DO UPDATE SET mode=EXCLUDED.mode,verification_enabled=EXCLUDED.verification_enabled,
           sms_device_id=EXCLUDED.sms_device_id,updated_at=now()`,
        [gid,mode,enabled,smsDeviceId]
      );
    }
    await client.query('COMMIT');
    console.log(`[GROUP_CONFIG] saved group=${gid} smsField=${config.smsVerificationActive===undefined?'unchanged':String(config.smsVerificationActive)} smsBound=${!!smsDeviceId}`);
    return res.json({ok:true,smsDeviceBound:!!smsDeviceId,message:config.smsVerificationActive===true&&!smsDeviceId?'Verificação ativada; o token será associado automaticamente quando o SMS nativo deste LACOSTE AUTO for registado.':''});
  }catch(e){
    if(client){try{await client.query('ROLLBACK')}catch(_){}}
    console.error('[GROUP_CONFIG] failed group='+gid, e?.message||e);
    const timeout=/statement timeout|lock timeout|timeout/i.test(String(e?.message||''));
    return res.status(timeout?503:500).json({ok:false,message:timeout?'A base de dados demorou demasiado a gravar a configuração. Tenta novamente.':'Não foi possível gravar a configuração do grupo.',detail:String(e?.message||e).slice(0,240)});
  }finally{if(client)client.release()}
});
legacy.post('/grupo/dispositivo/associar',async(req,res)=>{
  const groupId=String(req.body?.groupId||'').trim();
  const androidId=String(req.body?.androidId||'').trim().toLowerCase();
  const onlyAssociate = req.body?.onlyAssociate === true || req.body?.onlyAssociate === 'true' || Number(req.body?.days) === 0;
  let days=Number(req.body?.days);
  let sim=req.body?.sim!=null?Number(req.body.sim):null;
  if(onlyAssociate){
    // Só associa ao grupo se o dispositivo já tiver dias ativos. Não gera token nem dias novos.
    if(!groupId||!androidId) return res.status(400).json({ok:false,message:'groupId e androidId são obrigatórios'});
    const client=await pool.connect();
    try{
      await client.query('BEGIN');
      const d=await client.query("SELECT id,status,license_expires_at,device_token,slot FROM devices WHERE lower(id)=lower($1) AND status<>'revoked' FOR UPDATE",[androidId]);
      if(!d.rowCount){
        await client.query('ROLLBACK');
        return res.status(404).json({ok:false,message:'Android ID não registado. Abre o app neste celular e regista-o primeiro.'});
      }
      const exp = d.rows[0].license_expires_at ? new Date(d.rows[0].license_expires_at) : null;
      if(!exp || exp.getTime() < Date.now()){
        await client.query('ROLLBACK');
        return res.status(409).json({ok:false,message:'Este Android ID não tem dias ativos. Usa .associardispositivo ANDROID_ID DIAS para dar dias e token.'});
      }
      const deviceId=String(d.rows[0].id);
      // group_devices NÃO tem coluna sim (schema: group_id, device_id, updated_at).
      // Preferência SIM fica em group_configs.config.simPreference.
      const simSlot = Number(d.rows[0].slot)||1;
      const simPref = [1,2].includes(simSlot) ? simSlot : 1;
      await client.query('DELETE FROM group_devices WHERE group_id=$1 OR device_id=$2',[groupId,deviceId]);
      await client.query(
        `INSERT INTO group_devices(group_id,device_id) VALUES($1,$2)
         ON CONFLICT(group_id) DO UPDATE SET device_id=EXCLUDED.device_id,updated_at=now()`,
        [groupId,deviceId]
      );
      await client.query(
        `INSERT INTO group_configs(group_id,config)
         VALUES($1, jsonb_build_object('simPreference', $2::int))
         ON CONFLICT(group_id) DO UPDATE SET
           config = COALESCE(group_configs.config,'{}'::jsonb) || jsonb_build_object('simPreference', $2::int),
           updated_at=now()`,
        [groupId, simPref]
      );
      // same device also becomes SMS verifier for this group
      const smsDeviceKey='SMS-'+deviceId;
      const tokenHash = d.rows[0].device_token ? crypto.createHash('sha256').update(String(d.rows[0].device_token)).digest('hex') : null;
      if(tokenHash){
        await client.query(`INSERT INTO sms_devices(id,device_id,token,mb_android_id,status,last_seen)
          VALUES($1,$2,$3,$2,'active',now())
          ON CONFLICT(id) DO UPDATE SET device_id=EXCLUDED.device_id,token=EXCLUDED.token,mb_android_id=EXCLUDED.mb_android_id,status='active',last_seen=now(),updated_at=now()`,
          [smsDeviceKey,deviceId,tokenHash]);
        await client.query(`INSERT INTO payment_verification_configs(group_id,mode,verification_enabled,sms_device_id)
          VALUES($1,'todos',FALSE,$2) ON CONFLICT(group_id) DO UPDATE SET sms_device_id=EXCLUDED.sms_device_id,updated_at=now()`,[groupId,smsDeviceKey]);
      }
      await client.query("UPDATE devices SET device_role='auto',status='active',last_seen=now(),metadata=COALESCE(metadata,'{}'::jsonb)||jsonb_build_object('capabilities', jsonb_build_array('sms','transfer')) WHERE id=$1",[deviceId]);
      await client.query('COMMIT');
      return res.json({
        ok:true,
        androidId:deviceId,
        groupId,
        onlyAssociate:true,
        expiresAt:exp.toISOString(),
        daysRemaining: Math.max(0, Math.ceil((exp.getTime()-Date.now())/86400000)),
        smsDeviceBound:true,
        message:'Dispositivo associado ao grupo (sem gerar token nem dias novos). Este celular assume transferência e verificação SMS.'
      });
    }catch(e){
      try{await client.query('ROLLBACK')}catch(_){}
      console.error('onlyAssociate',e);
      return res.status(500).json({ok:false,message:'Falha ao associar: '+(e.message||'erro')});
    }finally{client.release()}
  }
  if(!Number.isFinite(days)||days<1){
    if(sim==null && (days===1||days===2)){ sim=days; days=7; }
    else days=7;
  }
  days=Math.max(1,Math.min(3650,Math.floor(days)));
  if(sim!=null){ sim=Number(sim); if(![1,2].includes(sim)) sim=1; }
  else sim=1;
  if(!groupId||!androidId) return res.status(400).json({ok:false,message:'groupId e androidId são obrigatórios'});
  const client=await pool.connect();
  try{
    await client.query('BEGIN');
    let d=await client.query('SELECT id,status,slot FROM devices WHERE lower(id)=lower($1::text) FOR UPDATE',[androidId]);
    if(!d.rowCount){
      const placeholder=crypto.randomBytes(32).toString('hex');
      const hash0=crypto.createHash('sha256').update(placeholder).digest('hex');
      await client.query(
        `INSERT INTO devices(id,name,token_hash,status,last_seen,metadata)
         VALUES($1::text,$2::text,$3::text,'pending',now(),$4::jsonb) ON CONFLICT(id) DO NOTHING`,
        [androidId,'LACOSTE AUTO '+androidId,hash0,JSON.stringify({platform:'android',app:'LACOSTE AUTO',source:'bot-associar'})]
      );
      d=await client.query('SELECT id,status,slot FROM devices WHERE lower(id)=lower($1::text) FOR UPDATE',[androidId]);
      if(!d.rowCount){
        await client.query('ROLLBACK');
        return res.status(404).json({ok:false,message:'ID não registado. Peça ao cliente para abrir o app e copiar o ID.'});
      }
    }
    const deviceId=String(d.rows[0].id);
    const token=`${deviceId}-${crypto.randomBytes(24).toString('hex')}`;
    const hash=crypto.createHash('sha256').update(token).digest('hex');
    const expires=new Date(Date.now()+days*86400000);
    const licenseId='RENT-'+crypto.randomUUID();
    await client.query(
      `UPDATE license_requests SET status='expired',
        rejection_reason=COALESCE(rejection_reason,'substituido_por_nova_associacao')
       WHERE android_id=$1::text AND status IN ('approved','pending')`,
      [deviceId]
    );
    await client.query(
      `INSERT INTO license_requests(id,license_key,android_id,model,status,days,approved_at,expires_at,device_role,group_id,device_token)
       VALUES($1::text,$2::text,$3::text,'Android','approved',$4::int,now(),$5::timestamptz,'auto',$6::text,$7::text)`,
      [licenseId,'LACOSTE-GROUP-'+groupId,deviceId,days,expires,groupId,token]
    );
    await client.query(
      `UPDATE devices SET
         token_hash=$2::text,
         status='active',
         license_key=$3::text,
         license_expires_at=$4::timestamptz,
         license_request_id=$5::text,
         device_role='auto',
         slot=COALESCE(slot,1),
         device_token=$6::text,
         last_seen=now(),
         metadata=COALESCE(metadata,'{}'::jsonb)||jsonb_build_object('capabilities', jsonb_build_array('sms','transfer'))
       WHERE id=$1::text`,
      [deviceId,hash,'LACOSTE-GROUP-'+groupId,expires,licenseId,token]
    );
    await client.query(
      `INSERT INTO group_devices(group_id,device_id) VALUES($1::text,$2::text)
       ON CONFLICT(group_id) DO UPDATE SET device_id=EXCLUDED.device_id,updated_at=now()`,
      [groupId,deviceId]
    );
    // $3 era androidId dentro de jsonb_build_object sem cast → erro Postgres
    await client.query(
      `INSERT INTO group_configs(group_id,config)
       VALUES($1::text, jsonb_build_object('simPreference',$2::text,'androidId',$3::text))
       ON CONFLICT(group_id) DO UPDATE SET
         config=group_configs.config || jsonb_build_object('simPreference',$2::text,'androidId',$3::text),
         updated_at=now()`,
      [groupId,String(sim),deviceId]
    );
    const sd=await client.query(
      `SELECT id FROM sms_devices WHERE mb_android_id=$1::text AND status='active'
       ORDER BY last_seen DESC NULLS LAST LIMIT 1`,
      [deviceId]
    );
    await client.query(
      `UPDATE payment_verification_configs SET sms_device_id=$2::text,updated_at=now() WHERE group_id=$1::text`,
      [groupId, sd.rows[0]?.id || null]
    );
    // Associação normal também regista o mesmo Android ID como verificador SMS.
    // O token de ativação emitido para este dispositivo autentica igualmente /api/recibo.
    const sameDeviceSmsId='SMS-'+deviceId;
    await client.query(
      `INSERT INTO sms_devices(id,device_id,token,mb_android_id,status,last_seen)
       VALUES($1::text,$2::text,$3::text,$2::text,'active',now())
       ON CONFLICT(id) DO UPDATE SET device_id=EXCLUDED.device_id,token=EXCLUDED.token,
         mb_android_id=EXCLUDED.mb_android_id,status='active',last_seen=now(),updated_at=now()`,
      [sameDeviceSmsId,deviceId,hash]
    );
    await client.query(
      `UPDATE payment_verification_configs SET sms_device_id=$2::text,updated_at=now()
       WHERE group_id=$1::text AND verification_enabled=TRUE`,[groupId,sameDeviceSmsId]
    );
    await client.query('COMMIT');
    res.json({
      ok:true,
      androidId:deviceId,
      groupId,
      days,
      expiresAt:expires.toISOString(),
      deviceToken:token,
      slot:d.rows[0].slot||1,
      sim,
      smsDeviceBound:true,
      status:'pending_activation'
    });
  }catch(e){
    try{await client.query('ROLLBACK');}catch(_){}
    console.error('associate device',e);
    res.status(500).json({ok:false,message:'Falha ao associar dispositivo: '+(e.message||'erro')});
  }finally{client.release()}
});
legacy.post('/grupo/dispositivo/associarsms', async(req,res)=>{
  const groupId=String(req.body?.groupId||'').trim();
  const mbId=String(req.body?.mbAndroidId||'').trim().toLowerCase();
  const smsId=String(req.body?.smsAndroidId||'').trim().toLowerCase();
  let days=Number(req.body?.days);
  if(!Number.isFinite(days)||days<1) days=null;
  else days=Math.max(1,Math.min(3650,Math.floor(days)));
  if(!groupId||!mbId||!smsId) return res.status(400).json({ok:false,message:'Grupo, Android ID de MB e Android ID SMS são obrigatórios.'});
  const c=await pool.connect();
  try {
    await c.query('BEGIN');
    const mb=await c.query("SELECT id,status,device_token,license_expires_at FROM devices WHERE lower(id)=lower($1) AND status<>'revoked' FOR UPDATE",[mbId]);
    if(!mb.rowCount){await c.query('ROLLBACK');return res.status(404).json({ok:false,message:'Dispositivo transferidor (envio de MB) não está registado. Associa-o primeiro com .associardispositivo.'});}
    const sms=await c.query("SELECT id,status FROM devices WHERE lower(id)=lower($1) AND status<>'revoked' FOR UPDATE",[smsId]);
    if(!sms.rowCount){await c.query('ROLLBACK');return res.status(404).json({ok:false,message:'Dispositivo verificador (SMS) não está registado na API. Abre o app no celular verificador, conclui o registo e volta a executar .associarsms.'});}
    const group=await c.query('SELECT device_id FROM group_devices WHERE group_id=$1 FOR UPDATE',[groupId]);
    if(!group.rowCount||String(group.rows[0].device_id).toLowerCase()!==String(mb.rows[0].id).toLowerCase()){
      await c.query('ROLLBACK');return res.status(409).json({ok:false,message:'O Android ID transferidor não é o dispositivo de MB atualmente associado a este grupo. Usa primeiro .associardispositivo no transferidor.'});
    }
    if(String(sms.rows[0].id).toLowerCase()!==String(mb.rows[0].id).toLowerCase()){
      const otherGroup=await c.query('SELECT group_id FROM group_devices WHERE device_id=$1 AND group_id<>$2 LIMIT 1',[sms.rows[0].id,groupId]);
      if(otherGroup.rowCount){await c.query('ROLLBACK');return res.status(409).json({ok:false,message:'O dispositivo verificador está associado como transferidor a outro grupo. Desassocia-o desse grupo antes de o usar para SMS.'});}
    }
        // Determine expiry — uma só por aparelho (devices.license_expires_at).
    // Se o verificador já serve outros grupos, NÃO encurtar a expiração em silêncio:
    // usa max(actual, nova) e devolve aviso com os grupos afectados.
    let expires = mb.rows[0].license_expires_at ? new Date(mb.rows[0].license_expires_at) : null;
    const smsExisting = await c.query("SELECT license_expires_at FROM devices WHERE id=$1",[sms.rows[0].id]);
    const smsExpExisting = smsExisting.rows[0]?.license_expires_at ? new Date(smsExisting.rows[0].license_expires_at) : null;
    const otherGroupsQ = await c.query(
      `SELECT pvc.group_id FROM payment_verification_configs pvc
       WHERE pvc.sms_device_id=$1 AND pvc.group_id<>$2`,
      ['SMS-'+sms.rows[0].id, groupId]
    );
    const otherGroups = otherGroupsQ.rows.map(r => r.group_id);
    let expiryWarning = null;
    if(days){
      const requested = new Date(Date.now()+days*86400000);
      // Nunca reduzir expiração global sem aviso; usa o máximo
      const candidates = [requested];
      if (expires) candidates.push(expires);
      if (smsExpExisting) candidates.push(smsExpExisting);
      expires = new Date(Math.max(...candidates.map(d => d.getTime())));
      if (otherGroups.length) {
        expiryWarning = `Este verificador já serve ${otherGroups.length} outro(s) grupo(s). A expiração do aparelho fica *partilhada*: ${expires.toISOString()}. Grupos: ${otherGroups.join(', ')}.`;
      }
      await c.query("UPDATE devices SET license_expires_at=$2,status='active' WHERE id=$1",[mb.rows[0].id,expires]);
      await c.query("UPDATE license_requests SET expires_at=$2 WHERE android_id=$1 AND status='approved'",[mb.rows[0].id,expires]);
    }
    if(!expires || expires.getTime() < Date.now()){
      await c.query('ROLLBACK');return res.status(409).json({ok:false,message:'O dispositivo transferidor não tem dias ativos. Usa .associarsms ID_TRANSFER ID_SMS DIAS ou .associardispositivo primeiro.'});
    }
    // Generate transfer token (reuse existing if present and no new days, else new)
    let transferToken = String(mb.rows[0].device_token||'').trim();
    if(days || !transferToken){
      transferToken = `${mb.rows[0].id}-${crypto.randomBytes(24).toString('hex')}`;
      const th = crypto.createHash('sha256').update(transferToken).digest('hex');
      await c.query("UPDATE devices SET token_hash=$2,device_token=$3,status='active',device_role='transfer',license_expires_at=$4,last_seen=now(),metadata=COALESCE(metadata,'{}'::jsonb)||jsonb_build_object('capabilities', jsonb_build_array('transfer')) WHERE id=$1",[mb.rows[0].id,th,transferToken,expires]);
    } else {
      await c.query("UPDATE devices SET status='active',device_role='transfer',last_seen=now(),metadata=COALESCE(metadata,'{}'::jsonb)||jsonb_build_object('capabilities', jsonb_build_array('transfer')) WHERE id=$1",[mb.rows[0].id]);
    }
    // Generate dedicated SMS token
    const smsToken = `${sms.rows[0].id}-SMS-${crypto.randomBytes(24).toString('hex')}`;
    const smsHash = crypto.createHash('sha256').update(smsToken).digest('hex');
    await c.query("UPDATE devices SET token_hash=$2,device_token=$3,status='active',device_role='verification',license_expires_at=$4,last_seen=now(),metadata=COALESCE(metadata,'{}'::jsonb)||jsonb_build_object('capabilities', jsonb_build_array('sms')) WHERE id=$1",[sms.rows[0].id,smsHash,smsToken,expires]);
    const smsDeviceKey='SMS-'+sms.rows[0].id;
    await c.query(`INSERT INTO sms_devices(id,device_id,token,mb_android_id,status,last_seen)
      VALUES($1,$2,$3,$4,'active',now())
      ON CONFLICT(id) DO UPDATE SET device_id=EXCLUDED.device_id,token=EXCLUDED.token,
      mb_android_id=EXCLUDED.mb_android_id,status='active',last_seen=now(),updated_at=now()`,
      [smsDeviceKey,sms.rows[0].id,smsHash,mb.rows[0].id]);
    await c.query(`INSERT INTO payment_verification_configs(group_id,mode,verification_enabled,sms_device_id)
      VALUES($1,'todos',FALSE,$2) ON CONFLICT(group_id) DO UPDATE SET sms_device_id=EXCLUDED.sms_device_id,updated_at=now()`,[groupId,smsDeviceKey]);
    await c.query('COMMIT');
    return res.json({
      ok:true,
      groupId,
      mbAndroidId:mb.rows[0].id,
      smsAndroidId:sms.rows[0].id,
      smsDeviceId:smsDeviceKey,
      transferToken,
      smsToken,
      deviceToken:transferToken,
      expiresAt:expires.toISOString(),
      days: days || Math.max(1, Math.ceil((expires.getTime()-Date.now())/86400000)),
      message:'Associação MB/SMS atualizada. Tokens expiram juntos. O verificador só verifica SMS; o transferidor só envia MB.',
      warning:expiryWarning,
      otherGroups:otherGroups||[]
    });
  } catch(e) { try{await c.query('ROLLBACK')}catch(_){}; console.error('associarsms',e); return res.status(500).json({ok:false,message:'Falha ao associar os dispositivos: '+e.message}); }
  finally { c.release(); }
});

legacy.post('/grupo/dispositivo/associarsms/status',async(req,res)=>{
  const groupId=String(req.body?.groupId||'').trim();
  if(!groupId)return res.status(400).json({ok:false,message:'groupId obrigatório'});
  const q=await pool.query(`SELECT gd.device_id AS mb_android_id, sd.device_id AS sms_android_id, sd.id AS sms_device_id, sd.status AS sms_status
    FROM group_devices gd LEFT JOIN payment_verification_configs pvc ON pvc.group_id=gd.group_id
    LEFT JOIN sms_devices sd ON sd.id=pvc.sms_device_id WHERE gd.group_id=$1`,[groupId]);
  if(!q.rowCount)return res.json({ok:true,associated:false,message:'Nenhum dispositivo de MB associado.'});
  const r=q.rows[0];return res.json({ok:true,associated:!!r.sms_device_id,mbAndroidId:r.mb_android_id,smsAndroidId:r.sms_android_id||null,smsDeviceId:r.sms_device_id||null,smsStatus:r.sms_status||null});
});

legacy.post('/grupo/dispositivo/status',
async(req,res)=>{
  const groupId=String(req.body?.groupId||'').trim();
  if(!groupId) return res.status(400).json({ok:false,message:'groupId obrigatório'});
  const q=await pool.query(`
    SELECT gd.group_id, gd.device_id AS android_id, gd.device_id, d.name, d.status, d.slot,
           d.last_seen, d.license_expires_at, d.fcm_token,
           (d.fcm_token IS NOT NULL AND d.fcm_token<>'' AND d.fcm_token NOT LIKE 'test_fcm%' AND d.fcm_token NOT LIKE 'termux_test%') AS push_configurado,
           COALESCE((SELECT config->>'simPreference' FROM group_configs WHERE group_id=$1), '1') AS sim
    FROM group_devices gd
    JOIN devices d ON d.id=gd.device_id
    WHERE gd.group_id=$1
    LIMIT 1
  `,[groupId]);
  if(!q.rowCount){
    return res.json({ok:true,registado:false,associado:false,grupo:null,dispositivo:null});
  }
  const g=q.rows[0];
  // Compatível com sistemaVendas.js (registado/grupo) e clientes legados (associado/dispositivo)
  return res.json({
    ok:true,
    registado:true,
    associado:true,
    grupo:{
      group_id:g.group_id,
      android_id:g.android_id,
      device_id:g.device_id,
      name:g.name,
      status:g.status,
      slot:g.slot,
      last_seen:g.last_seen,
      license_expires_at:g.license_expires_at,
      push_configurado:!!g.push_configurado,
      sim:g.sim
    },
    dispositivo:g
  });
});
legacy.post('/grupo/dispositivo/remover',async(req,res)=>{
  const groupId=String(req.body?.groupId||'').trim();
  if(!groupId) return res.status(400).json({ok:false,message:'groupId obrigatório'});
  // Só remove aparelhos. NÃO apaga modo SMS (voda/mov/on) nem silêncio (group_configs).
  await pool.query('DELETE FROM group_devices WHERE group_id=$1',[groupId]);
  const cfg=(await pool.query('SELECT sms_device_id FROM payment_verification_configs WHERE group_id=$1',[groupId])).rows[0];
  // Desliga o aparelho verificador deste grupo, mas mantém mode e verification_enabled
  await pool.query('UPDATE payment_verification_configs SET sms_device_id=NULL,updated_at=now() WHERE group_id=$1',[groupId]);
  if(cfg?.sms_device_id){
    const others=await pool.query('SELECT group_id FROM payment_verification_configs WHERE sms_device_id=$1 AND group_id<>$2 LIMIT 1',[cfg.sms_device_id,groupId]);
    if(!others.rowCount){
      await pool.query("UPDATE sms_devices SET status='inactive',updated_at=now() WHERE id=$1",[cfg.sms_device_id]);
    }
  }
  res.json({ok:true,message:'Transferidor e verificador removidos deste grupo. Configuração SMS do grupo (modo/silêncio) mantida.'});
});


legacy.post('/pedido/liberar', async (req, res) => {
  const groupId = String(req.body?.groupId || '').trim();
  const pedidoId = String(req.body?.pedidoId || '').trim();
  if (!groupId || !pedidoId) return res.status(400).json({ ok: false, message: 'groupId e pedidoId obrigatórios' });
  try {
    await expirePayments();
    const q = await pool.query(
      `SELECT o.id, o.status, o.device_id, o.device_android_id, o.bot_group_id
       FROM orders o WHERE o.id::text=$1 AND (o.bot_group_id=$2 OR o.payload->>'groupId'=$2)
         AND o.status='waiting_verification'`,
      [pedidoId, groupId]
    );
    if (!q.rowCount) {
      return res.status(404).json({ ok: false, message: 'Pedido não encontrado em waiting_verification neste grupo (já libertado, expirado ou ID errado).' });
    }
    const order = q.rows[0];
    await pool.query("UPDATE orders SET status='queued', updated_at=now() WHERE id=$1", [order.id]);
    await pool.query(
      "UPDATE payment_verifications SET status='verified', verified_at=now(), failure_reason=NULL, updated_at=now() WHERE order_id=$1 AND status='pending'",
      [order.id]
    );
    await pool.query(
      "INSERT INTO order_events(order_id,old_status,new_status,source,detail) VALUES($1,'waiting_verification','queued','manual-liberar',$2)",
      [order.id, JSON.stringify({ by: 'admin', groupId })]
    );
    const deviceId = order.device_id || order.device_android_id;
    if (deviceId) {
      try { await notifyDevice(deviceId, { type: 'NEW_ORDER', pedidoId: order.id, paymentVerified: 'manual' }); } catch (_) {}
    }
    res.json({ ok: true, pedidoId: order.id, status: 'queued' });
  } catch (e) {
    console.error('liberar', e);
    res.status(500).json({ ok: false, message: e.message });
  }
});

legacy.post('/cliente/plano', async (req, res) => {
  const phone = String(req.body?.phone || '').replace(/\D/g, '');
  if (!phone || phone.length < 9) return res.status(400).json({ ok: false, message: 'phone obrigatório' });
  try {
    // Grupos com dispositivo ativo e licença válida
    const q = await pool.query(`
      SELECT gd.group_id AS "groupId",
             d.id AS "androidId",
             d.status AS "mbStatus",
             d.last_seen AS "mbLastSeen",
             d.license_expires_at AS "expiresAt",
             GREATEST(0, CEIL(EXTRACT(EPOCH FROM (d.license_expires_at - now()))/86400.0))::int AS "diasRestantes",
             pvc.mode AS "smsProvider",
             pvc.verification_enabled AS "smsVerificationActive",
             pvc.sms_device_id,
             sd.device_id AS "smsAndroidId",
             sd.status AS "smsStatus",
             sd.last_seen AS "smsLastSeen",
             COALESCE(d_sms.metadata->>'smsPermission', d.metadata->>'smsPermission') AS "smsPermissionMeta"
      FROM group_devices gd
      JOIN devices d ON d.id = gd.device_id
      LEFT JOIN payment_verification_configs pvc ON pvc.group_id = gd.group_id
      LEFT JOIN sms_devices sd ON sd.id = pvc.sms_device_id
      LEFT JOIN devices d_sms ON d_sms.id = sd.device_id
      WHERE d.license_expires_at > now() AND d.status <> 'revoked'
      ORDER BY d.license_expires_at DESC
    `);
    const grupos = q.rows.map(r => ({
      groupId: r.groupId,
      androidId: r.androidId,
      mbAndroidId: r.androidId,
      mbStatus: r.mbStatus,
      expiresAt: r.expiresAt ? new Date(r.expiresAt).toISOString().slice(0, 10) : null,
      diasRestantes: r.diasRestantes,
      smsProvider: r.smsProvider || 'off',
      smsVerificationActive: !!r.smsVerificationActive,
      smsMode: r.smsVerificationActive ? (r.smsProvider || 'on') : 'off',
      smsAndroidId: r.smsAndroidId || null,
      smsStatus: r.smsStatus || null,
      smsOnline: r.smsLastSeen ? (Date.now() - new Date(r.smsLastSeen).getTime() < 5 * 60 * 1000) : false,
      mbOnline: r.mbLastSeen ? (Date.now() - new Date(r.mbLastSeen).getTime() < 5 * 60 * 1000) : false,
      smsPermission: r.smsPermissionMeta === null || r.smsPermissionMeta === undefined ? null : String(r.smsPermissionMeta) === 'true',
      mbStatus: r.mbStatus === 'online' || (r.mbLastSeen && Date.now() - new Date(r.mbLastSeen).getTime() < 5*60*1000) ? 'online' : (r.mbStatus || 'offline')
    }));
    // Nota: o filtro de "é admin do grupo" é feito no bot com groupMetadata.
    // Aqui devolvemos todos os grupos com dias ativos; o bot cruza com o número.
    res.json({ ok: true, phone, grupos });
  } catch (e) {
    console.error('cliente/plano', e);
    res.status(500).json({ ok: false, message: e.message });
  }
});


legacy.post('/dispositivos/listar',async(_req,res)=>{const q=await pool.query('SELECT id,name,status,last_seen,metadata,license_key,license_expires_at,slot FROM devices ORDER BY last_seen DESC NULLS LAST');res.json({ok:true,dispositivos:q.rows})});
legacy.post('/licencas/listar',async(_req,res)=>{const q=await pool.query(`SELECT l.id,l.license_key,l.android_id,l.model,l.status,l.days,l.requested_at,l.approved_at,l.expires_at,l.rejection_reason,d.slot,d.status AS device_status,d.last_seen FROM license_requests l LEFT JOIN devices d ON d.id=l.android_id ORDER BY CASE WHEN l.status='pending' THEN 0 ELSE 1 END,l.requested_at DESC LIMIT 200`);res.json({ok:true,licencas:q.rows,licenses:q.rows})});
legacy.post('/licenca/ajustar-dias',async(req,res)=>{
 const id=String(req.body?.androidId||req.body?.id||'').trim(),delta=Number(req.body?.days),mode=String(req.body?.mode||'add');
 if(!id||!Number.isInteger(delta)||delta<=0||!['add','remove'].includes(mode))return res.status(400).json({ok:false,message:'ID e quantidade positiva de dias obrigatórios'});
 const q=await pool.query("SELECT l.id,l.android_id,l.expires_at FROM license_requests l WHERE (l.android_id=$1 OR l.id=$1) AND l.status IN ('approved','expired') ORDER BY l.requested_at DESC LIMIT 1",[id]);
 if(!q.rowCount)return res.status(404).json({ok:false,message:'Aluguer não encontrado'});
 const current=new Date(q.rows[0].expires_at||Date.now()),base=Math.max(Date.now(),current.getTime()),ms=delta*86400000,next=new Date(mode==='add'?base+ms:Math.max(Date.now(),base-ms));
 await pool.query("UPDATE license_requests SET expires_at=$2,status=CASE WHEN $4='add' THEN 'approved' ELSE status END,days=GREATEST(0,COALESCE(days,0)+$3) WHERE id=$1",[q.rows[0].id,next,mode==='add'?delta:-delta,mode]);
 await pool.query(`UPDATE devices SET license_expires_at=$2,status=CASE WHEN $3='add' THEN 'active' ELSE status END WHERE id=$1`,[q.rows[0].android_id,next,mode]);
 res.json({ok:true,androidId:q.rows[0].android_id,expiresAt:next.toISOString(),daysChanged:delta,mode});
});
legacy.post('/licenca/aprovar',async(req,res)=>{const b=req.body||{},key=String(b.requestId||'').trim(),days=Math.max(1,Math.min(3650,Number(b.days||30)));if(!key||!Number.isFinite(days))return res.status(400).json({ok:false,message:'requestId e dias válidos são obrigatórios'});const c=await pool.connect();try{await c.query('BEGIN');let q=await c.query('SELECT * FROM license_requests WHERE id::text=$1 FOR UPDATE',[key]);if(!q.rowCount)q=await c.query("SELECT * FROM license_requests WHERE id::text ILIKE $1 OR license_key=$2 OR android_id=$2 ORDER BY requested_at DESC LIMIT 1 FOR UPDATE",[key+'%',key]);if(!q.rowCount){await c.query('ROLLBACK');return res.status(404).json({ok:false,message:'Pedido de licença não encontrado'})}const r=q.rows[0];if(r.status!=='pending'){await c.query('ROLLBACK');return res.status(409).json({ok:false,message:'Pedido já processado'})}const token=`${String(r.android_id)}-${crypto.randomBytes(24).toString('hex')}`,expires=new Date(Date.now()+days*86400000);const role=String(r.device_role||'auto').toLowerCase();let slot=null;if(role!=='verification'){const used=await c.query("SELECT COUNT(*)::int n FROM devices WHERE license_key=$1 AND status='active' AND id<>$2 AND license_expires_at>now()",[r.license_key,r.android_id]);if(Number(used.rows[0].n)>=2){await c.query('ROLLBACK');return res.status(409).json({ok:false,message:'Este aluguer já possui 2 dispositivos ativos'})}const slots=await c.query("SELECT slot FROM devices WHERE license_key=$1 AND id<>$2 AND status='active' AND license_expires_at>now() AND slot IN (1,2)",[r.license_key,r.android_id]);const occupied=new Set(slots.rows.map(x=>Number(x.slot)));slot=[1,2].find(x=>!occupied.has(x));if(!slot){await c.query('ROLLBACK');return res.status(409).json({ok:false,message:'Não há vaga de dispositivo neste aluguer'})}}await c.query("UPDATE license_requests SET status='approved',days=$2,approved_at=now(),expires_at=$3,device_token=$4,rejection_reason=NULL WHERE id=$1",[r.id,days,expires,token]);await c.query("UPDATE devices SET status='active',license_key=$2,license_expires_at=$3,license_request_id=$4,slot=$5,device_role=$6,device_token=$7 WHERE id=$1",[r.android_id,r.license_key,expires,r.id,slot,role==='verification'?'verification':'transfer',token]);await c.query('COMMIT');res.json({ok:true,status:'approved',requestId:r.id,days,expiresAt:expires.toISOString(),deviceToken:token,slot,deviceRole:role})}catch(e){await c.query('ROLLBACK');console.error('license approve',e);res.status(500).json({ok:false,message:'Falha ao aprovar aluguer'})}finally{c.release()}});
legacy.post('/licenca/rejeitar',async(req,res)=>{const id=String(req.body?.requestId||'').trim(),reason=String(req.body?.reason||'Rejeitado pelo gestor');if(!id)return res.status(400).json({ok:false,message:'requestId obrigatório'});const q=await pool.query("UPDATE license_requests SET status='rejected',rejection_reason=$2 WHERE id::text=$1 AND status='pending' RETURNING id",[id,reason]);if(!q.rowCount)return res.status(404).json({ok:false,message:'Pedido não encontrado ou já processado'});res.json({ok:true,status:'rejected',requestId:id,reason})});
legacy.post('/grupos/dispositivos',async(_req,res)=>{const q=await pool.query('SELECT gd.group_id,d.id,d.name,d.status FROM group_devices gd JOIN devices d ON d.id=gd.device_id ORDER BY gd.group_id');res.json({ok:true,grupos:q.rows})});

legacy.post('/dispositivo/fcm-diag', async (req,res)=>{
  try{
    const id=String(req.body?.androidId||req.body?.deviceId||'').trim();
    if(!id) return res.status(400).json({ok:false,message:'androidId obrigatório'});
    const q=await pool.query(`SELECT id,status,last_seen,fcm_token IS NOT NULL AND fcm_token<>'' AS has_fcm, length(COALESCE(fcm_token,'')) AS fcm_len FROM devices WHERE lower(id)=lower($1)`,[id]);
    res.json({ok:true,fcmReady:!!fcmReady,project:process.env.FIREBASE_PROJECT_ID||null,device:q.rows[0]||null});
  }catch(e){res.status(500).json({ok:false,message:e.message});}
});


legacy.post('/dispositivo/push-test', async (req,res)=>{
  try{
    const id=String(req.body?.androidId||req.body?.deviceId||'').trim();
    if(!id) return res.status(400).json({ok:false,message:'androidId obrigatório'});
    const q=await pool.query(`SELECT id,fcm_token,status FROM devices WHERE lower(id)=lower($1)`,[id]);
    if(!q.rowCount) return res.status(404).json({ok:false,message:'device not found'});
    const row=q.rows[0];
    const tok=String(row.fcm_token||'');
    const looksFake=/^(test_fcm|termux_test)/i.test(tok) || tok.length<20;
    if(!tok) return res.json({ok:false,reason:'fcm_token_missing',message:'Sem token FCM na BD. O app ainda não registou.'});
    if(looksFake){
      await pool.query(`UPDATE devices SET fcm_token=NULL WHERE id=$1`,[row.id]);
      return res.json({ok:false,reason:'fcm_token_fake',message:'Token FCM era de teste/diagnóstico. Foi limpo. Reabre o app para registar o token real do Firebase.',cleared:true});
    }
    const result=await notifyDevice(row.id,{type:'NEW_ORDER',pedidoId:String(req.body?.pedidoId||'push-test'),diag:'1'});
    res.json({ok:!!result.sent,push:result,fcmLen:tok.length,fcmPrefix:tok.slice(0,12)+'…'});
  }catch(e){res.status(500).json({ok:false,message:e.message});}
});
legacy.post('/dispositivo/fcm-clear', async (req,res)=>{
  try{
    const id=String(req.body?.androidId||req.body?.deviceId||'').trim();
    if(!id) return res.status(400).json({ok:false,message:'androidId obrigatório'});
    await pool.query(`UPDATE devices SET fcm_token=NULL WHERE lower(id)=lower($1)`,[id]);
    res.json({ok:true,cleared:true,androidId:id});
  }catch(e){res.status(500).json({ok:false,message:e.message});}
});

// Pagamentos do saldo de aluguer: usa as mesmas tabelas e o mesmo inbox SMS
// das vendas, sem criar um segundo motor de leitura/validação de SMS.
legacy.post('/aluguel/pagamento/criar', async (req,res) => {
  const b = req.body || {};
  const groupId = String(b.groupId || '').trim();
  const sender = String(b.sender || b.remetente || '').trim();
  const reference = String(b.reference || b.referencia || '').trim();
  const amount = Number(b.amount ?? b.valor);
  if (!groupId.endsWith('@g.us') || !sender || !reference || !Number.isFinite(amount) || amount <= 0) {
    return res.status(400).json({ok:false,message:'Grupo, remetente, referência e valor são obrigatórios.'});
  }
  try {
    const cfg = (await pool.query('SELECT mode,verification_enabled,sms_device_id FROM payment_verification_configs WHERE group_id=$1',[groupId])).rows[0];
    if (!cfg?.verification_enabled || !cfg.sms_device_id || normProvider(cfg.mode)==='off') {
      return res.status(409).json({ok:false,message:'Verificação SMS do grupo não está ativa ou falta associar o dispositivo SMS.'});
    }
    const verifier = (await pool.query("SELECT id FROM sms_devices WHERE id=$1 AND status='active'",[cfg.sms_device_id])).rows[0];
    if (!verifier) return res.status(409).json({ok:false,message:'O dispositivo SMS associado não está ativo.'});
    const normalized = reference.toUpperCase().replace(/[.\s-]/g,'');
    const duplicate = await pool.query(`SELECT pv.order_id,o.status,pv.status AS verification_status FROM payment_verifications pv JOIN orders o ON o.id=pv.order_id WHERE upper(regexp_replace(pv.expected_payment_id,'[.\\s-]','','g'))=$1 LIMIT 1`,[normalized]);
    if (duplicate.rowCount) return res.json({ok:true,duplicate:true,pedidoId:duplicate.rows[0].order_id,status:duplicate.rows[0].status,verificationStatus:duplicate.rows[0].verification_status,message:'Esta referência já foi registada; não será criado outro pagamento.'});

    const orderId = crypto.randomUUID();
    const expectedProvider = normProvider(cfg.mode);
    const key = `rental:${groupId}:${normalized}`;
    await pool.query(`INSERT INTO orders(id,customer_phone,destination,package_code,amount,status,idempotency_key,payload,payment_id,type,source,bot_group_id)
      VALUES($1,$2,NULL,'SALDO-ALUGUER',$3,'waiting_verification',$4,$5,$6,'aluguel','rental_sms',$7)`,
      [orderId,sender,amount,key,{groupId,sender,reference,amount},reference,groupId]);
    await pool.query(`INSERT INTO payment_verifications(id,order_id,group_id,reference,expected_provider,expected_payment_id,amount_mt,expected_amount,expires_at,sms_device_id)
      VALUES($1,$2,$3,$4,$5,$4,$6,$6,now()+interval '10 minutes',$7)`,
      [crypto.randomUUID(),orderId,groupId,reference,expectedProvider,amount,cfg.sms_device_id]);

    const inbox = await pool.query(`SELECT id,provider,sms_text,sms_sender FROM verification_inbox
      WHERE matched_at IS NULL AND expires_at>now()
        AND upper(regexp_replace(payment_id,'[.\\s-]','','g'))=$1 AND round(amount_mt::numeric,2)=round($2::numeric,2)
        AND (provider=$3 OR $3='todos') AND (sms_device_id=$4 OR sms_device_id IS NULL)
      ORDER BY received_at LIMIT 20`,[normalized,amount,expectedProvider,cfg.sms_device_id]);
    const match = inbox.rows.find(x => matchesPayment(
      {reference,amount,provider:expectedProvider,payerNumber:sender},
      {reference,amount:Number(amount),provider:x.provider,payerNumber:extractPayerNumber(x.sms_text)}
    ));
    if (match) {
      await pool.query("UPDATE payment_verifications SET status='verified',provider=$2,sms_text=$3,sms_sender=$4,received_at=now(),verified_at=now() WHERE order_id=$1 AND status='pending'",[orderId,match.provider,match.sms_text,match.sms_sender]);
      await pool.query("UPDATE orders SET status='queued',source='rental_sms_verified',updated_at=now() WHERE id=$1 AND status='waiting_verification'",[orderId]);
      await pool.query('UPDATE verification_inbox SET matched_at=now() WHERE id=$1 AND matched_at IS NULL',[match.id]);
      return res.status(201).json({ok:true,pedidoId:orderId,status:'verified',verificationStatus:'verified',message:'SMS anterior corresponde ao comprovativo.'});
    }
    return res.status(201).json({ok:true,pedidoId:orderId,status:'waiting_verification',verificationStatus:'pending',expiresInSeconds:600,message:'Pagamento de aluguer pendente; aguarda confirmação SMS.'});
  } catch (e) {
    console.error('rental payment create',e);
    return res.status(500).json({ok:false,message:'Não foi possível registar o pagamento de aluguer.'});
  }
});
legacy.post('/aluguel/pagamento/status', async (req,res) => {
  const pedidoId = String(req.body?.pedidoId || '').trim();
  if (!pedidoId) return res.status(400).json({ok:false,message:'pedidoId obrigatório.'});
  try {
    await expirePayments();
    const row = (await pool.query(`SELECT o.status,o.fail_reason,pv.status AS verification_status,pv.failure_reason,pv.expires_at,pv.verified_at
      FROM orders o LEFT JOIN payment_verifications pv ON pv.order_id=o.id
      WHERE o.id=$1 AND o.type='aluguel' AND o.source IN ('rental_sms','rental_sms_verified') LIMIT 1`,[pedidoId])).rows[0];
    if (!row) return res.status(404).json({ok:false,message:'Pagamento de aluguer não encontrado.'});
    res.json({ok:true,pedidoId,status:row.status,verificationStatus:row.verification_status||'pending',motivo:row.failure_reason||row.fail_reason||'',expiresAt:row.expires_at,verifiedAt:row.verified_at});
  } catch (e) {
    console.error('rental payment status',e);
    res.status(500).json({ok:false,message:'Não foi possível consultar a verificação do pagamento.'});
  }
});

app.use('/api/bot',legacy);
console.log('[LACOSTE AUTO API] Rotas /api/bot montadas');

// Registo do sistema SMS nativo do LACOSTE AUTO: ADMIN recebe o token uma única vez.
app.post('/v1/device/sms/register',deviceScoped,async(req,res)=>{const mbAndroidId=String(req.deviceId||'').trim();const id='SMS-'+mbAndroidId;const token=crypto.randomBytes(32).toString('hex');await pool.query(`INSERT INTO sms_devices(id,device_id,token,mb_android_id,status,last_seen) VALUES($1,$2,$3,$2,'active',now()) ON CONFLICT(id) DO UPDATE SET device_id=EXCLUDED.device_id,token=EXCLUDED.token,mb_android_id=EXCLUDED.mb_android_id,status='active',last_seen=now(),updated_at=now()`,[id,mbAndroidId,crypto.createHash('sha256').update(token).digest('hex')]);await pool.query(`UPDATE payment_verification_configs pvc SET sms_device_id=$2,updated_at=now() FROM group_devices gd WHERE pvc.group_id=gd.group_id AND gd.device_id=$1 AND pvc.verification_enabled=TRUE`,[mbAndroidId,id]);res.status(201).json({ok:true,id,token,message:'Token SMS individual criado para o SMS nativo do LACOSTE AUTO.'})});
app.post('/v1/sms/devices/register',admin,async(req,res)=>{const id=String(req.body?.id||'').trim(),deviceId=String(req.body?.device_id||id).trim(),mbAndroidId=String(req.body?.mb_android_id||'').trim();if(!id||!deviceId||!mbAndroidId)return res.status(400).json({ok:false,message:'id, device_id e mb_android_id obrigatórios'});const mb=await pool.query('SELECT id FROM devices WHERE id=$1',[mbAndroidId]);if(!mb.rowCount)return res.status(404).json({ok:false,message:'Regista primeiro o dispositivo LACOSTE AUTO de envio de MB'});const token=crypto.randomBytes(32).toString('hex');await pool.query(`INSERT INTO sms_devices(id,device_id,token,mb_android_id,status,last_seen) VALUES($1,$2,$3,$4,'active',now()) ON CONFLICT(id) DO UPDATE SET device_id=EXCLUDED.device_id,token=EXCLUDED.token,mb_android_id=EXCLUDED.mb_android_id,status='active',last_seen=now(),updated_at=now()`,[id,deviceId,crypto.createHash('sha256').update(token).digest('hex'),mbAndroidId||null]);res.status(201).json({ok:true,id,device_id:deviceId,token,message:'Guarde este token no dispositivo SMS LACOSTE AUTO; ele não será mostrado novamente.'})});
app.post('/v1/sms/configure',admin,async(req,res)=>{const {group_id,sms_device_id,mode='off',enabled=true}=req.body||{};if(!group_id)return res.status(400).json({ok:false,message:'group_id obrigatório'});const m=normProvider(mode);if(enabled&&m==='off')return res.status(400).json({ok:false,message:'Operador SMS inválido'});if(enabled){const d=await pool.query("SELECT id,mb_android_id FROM sms_devices WHERE id=$1 AND status='active'",[sms_device_id]);if(!d.rowCount)return res.status(404).json({ok:false,message:'Dispositivo SMS LACOSTE AUTO não ativo'});const gd=await pool.query('SELECT device_id FROM group_devices WHERE group_id=$1',[group_id]);if(!gd.rowCount||gd.rows[0].device_id!==d.rows[0].mb_android_id)return res.status(409).json({ok:false,message:'O dispositivo SMS não está associado ao mesmo dispositivo de MB deste grupo'});}await pool.query(`INSERT INTO payment_verification_configs(group_id,mode,verification_enabled,sms_device_id) VALUES($1,$2,$3,$4) ON CONFLICT(group_id) DO UPDATE SET mode=EXCLUDED.mode,verification_enabled=EXCLUDED.verification_enabled,sms_device_id=EXCLUDED.sms_device_id,updated_at=now()`,[group_id,m,!!enabled,enabled?sms_device_id:null]);res.json({ok:true})});

// Valida token (device ou SMS) e devolve capabilities
app.post('/v1/device/token/validate',async(req,res)=>{
  try{
    const token=String(req.headers.authorization||'').replace(/^Bearer /i,'').trim()
      || String(req.body?.token||'').trim();
    if(!token) return res.status(401).json({ok:false,message:'Token obrigatório'});
    const hash=crypto.createHash('sha256').update(token).digest('hex');
    // SMS token?
    const sms=await pool.query(
      `SELECT sd.id,sd.status,sd.device_id,d.license_expires_at,d.status AS device_status,d.metadata,d.device_role
       FROM sms_devices sd LEFT JOIN devices d ON d.id=sd.device_id
       WHERE sd.token=$1 LIMIT 1`,[hash]);
    if(sms.rowCount){
      const row=sms.rows[0];
      if(row.status!=='active') return res.status(403).json({ok:false,message:'Token SMS inactivo',capabilities:[]});
      if(row.license_expires_at && new Date(row.license_expires_at)<=new Date())
        return res.status(403).json({ok:false,message:'Token SMS expirado',expired:true,capabilities:[]});
      let caps=Array.isArray(row.metadata?.capabilities)?row.metadata.capabilities:['sms'];
      if(!caps.includes('sms')) caps=['sms'];
      return res.json({ok:true,type:'sms',capabilities:caps,deviceId:row.device_id,smsDeviceId:row.id});
    }
    // Device token (transfer / full)
    const d=await pool.query(
      `SELECT id,status,license_expires_at,device_role,metadata,device_token,token_hash FROM devices
       WHERE token_hash=$1 OR device_token=$2 LIMIT 1`,[hash,token]);
    if(!d.rowCount) return res.status(403).json({ok:false,message:'Token inválido',capabilities:[]});
    const row=d.rows[0];
    if(row.status==='revoked') return res.status(403).json({ok:false,message:'Token revogado',capabilities:[]});
    if(row.license_expires_at && new Date(row.license_expires_at)<=new Date())
      return res.status(403).json({ok:false,message:'Token expirado',expired:true,capabilities:[]});
    let caps=Array.isArray(row.metadata?.capabilities)?row.metadata.capabilities:null;
    if(!caps){
      const role=String(row.device_role||'auto');
      if(role==='verification') caps=['sms'];
      else if(role==='transfer') caps=['transfer'];
      else caps=['sms','transfer'];
    }
    return res.json({ok:true,type:'device',capabilities:caps,deviceId:row.id,deviceRole:row.device_role});
  }catch(e){
    console.error('token validate',e);
    res.status(500).json({ok:false,message:e.message});
  }
});

app.post('/api/recibo',async(req,res)=>{
  const rawAuth=String(req.headers.authorization||'');
  const token=rawAuth.replace(/^Bearer\s+/i,'').trim();
  if(!token)return res.status(401).json({ok:false,message:'Token SMS obrigatório',authReason:'token_missing'});
  const tokenHash=crypto.createHash('sha256').update(token).digest('hex');

  // Fonte única: sms_devices OU devices com capability sms (token completo / verificador)
  let vd=null;
  const smsRow=(await pool.query(
    `SELECT sd.id,sd.mb_android_id,sd.device_id,d.license_expires_at,d.metadata,d.device_role,d.status AS device_status
     FROM sms_devices sd LEFT JOIN devices d ON d.id=sd.device_id
     WHERE sd.token=$1 AND sd.status='active' LIMIT 1`,[tokenHash])).rows[0];
  if(smsRow){
    vd=smsRow;
  } else {
    const dev=(await pool.query(
      `SELECT id,license_expires_at,metadata,device_role,status,token_hash,device_token
       FROM devices WHERE (token_hash=$1 OR device_token=$2) AND status<>'revoked' LIMIT 1`,
      [tokenHash,token])).rows[0];
    if(!dev){
      return res.status(403).json({ok:false,message:'Token não reconhecido. Guarda no ecrã SMS o token do bot (.associardispositivo ou .associarsms verificador).',authReason:'token_unknown'});
    }
    let meta=dev.metadata||{};
    if(typeof meta==='string'){ try{meta=JSON.parse(meta);}catch(_){meta={};} }
    let caps=Array.isArray(meta.capabilities)?meta.capabilities.map(String):null;
    if(!caps){
      const role=String(dev.device_role||'auto');
      if(role==='verification') caps=['sms'];
      else if(role==='transfer') caps=['transfer'];
      else caps=['sms','transfer'];
    }
    if(!caps.includes('sms')){
      return res.status(403).json({ok:false,message:'Token só de transferência — sem capability sms. Usa o token do verificador ou token completo.',authReason:'capability_sms_required'});
    }
    // Auto-heal: regista em sms_devices para próximas vezes
    const smsId='SMS-'+dev.id;
    await pool.query(
      `INSERT INTO sms_devices(id,device_id,token,mb_android_id,status,last_seen)
       VALUES($1,$2,$3,$2,'active',now())
       ON CONFLICT(id) DO UPDATE SET token=EXCLUDED.token,status='active',last_seen=now(),updated_at=now()`,
      [smsId,dev.id,tokenHash]
    );
    vd={id:smsId,mb_android_id:dev.id,device_id:dev.id,license_expires_at:dev.license_expires_at,metadata:meta,device_role:dev.device_role,device_status:dev.status};
  }
  if(vd.device_status==='revoked')return res.status(403).json({ok:false,message:'Dispositivo revogado.',authReason:'revoked'});
  if(vd.license_expires_at && new Date(vd.license_expires_at)<=new Date())
    return res.status(403).json({ok:false,message:'Token SMS expirado. Renova com .associarsms ou .associardispositivo DIAS no bot.',authReason:'token_expired'});
  try{
    const meta=typeof vd.metadata==='string'?JSON.parse(vd.metadata):vd.metadata;
    const caps=Array.isArray(meta?.capabilities)?meta.capabilities:[];
    if(caps.length && !caps.includes('sms'))
      return res.status(403).json({ok:false,message:'Token sem capability sms.',authReason:'capability_sms_required'});
  }catch(_){}
const text=String(req.body?.text||req.body?.sms||'').trim(),sender=String(req.body?.sender||''),eventId=String(req.headers['idempotency-key']||req.body?.eventId||'').trim();const parsed=parseReceipt(text);if(!parsed)return res.status(400).json({ok:false,stored:false,message:'SMS não é comprovativo válido de RECEBIMENTO com referência e valor. SMS de envio é recusado.'});
// Idade do SMS: usa sentAt/receivedAt do telemóvel (ms), não a hora de chegada à API
let smsTsRaw=req.body?.sentAt??req.body?.receivedAt??req.body?.smsAt??null;
let smsTs=smsTsRaw!=null?Number(smsTsRaw):NaN;
const nowMs=Date.now();
if(!Number.isFinite(smsTs)||smsTs<=0){
  console.warn('[SMS] sem sentAt/receivedAt device=%s path=/api/recibo', vd?.device_id||vd?.id||'?');
  smsTs=NaN;
} else {
  // Relógio adiantado: tolerância 2 min; acima disso clamp a now()
  if(smsTs > nowMs + 2*60*1000) smsTs = nowMs;
  const ageMs=nowMs-smsTs;
  if(ageMs>30*60*1000){
    return res.status(400).json({ok:false,stored:false,tooOld:true,message:'SMS com mais de 30 minutos de idade; não entra como válido.',smsAt:new Date(smsTs).toISOString()});
  }
}
try{const existing=eventId?await pool.query('SELECT id FROM verification_inbox WHERE event_id=$1',[eventId]):{rowCount:0};if(existing.rowCount)return res.json({ok:true,duplicate:true,stored:true});const alreadyVerified=await pool.query(`SELECT pv.order_id FROM payment_verifications pv WHERE pv.status='verified' AND pv.sms_device_id=$1 AND upper(regexp_replace(pv.expected_payment_id,'[.\\s-]','','g'))=upper(regexp_replace($2,'[.\\s-]','','g')) AND round(pv.expected_amount::numeric,2)=round($3::numeric,2) LIMIT 1`,[vd.id,parsed.reference,parsed.amount]);if(alreadyVerified.rowCount)return res.json({ok:true,duplicate:true,matched:true,stored:false,message:'Este SMS já confirmou o pagamento; não foi aplicado novamente.'});const sameSms=await pool.query(`SELECT id FROM verification_inbox WHERE sms_device_id=$1 AND payment_id=$2 AND amount_mt=$3 AND provider=$4 AND sms_text=$5 AND sms_sender=$6 LIMIT 1`,[vd.id,parsed.reference,parsed.amount,parsed.provider,text,sender]);if(sameSms.rowCount)return res.json({ok:true,duplicate:true,stored:true});const matched=await matchReceipt({...parsed,text,sender,smsDeviceId:vd.id,payerNumber:extractPayerNumber(text)});if(matched>0)return res.json({ok:true,matched:true,verified:matched,reference:parsed.reference,amount:parsed.amount,provider:parsed.provider});if(matched<0)return res.json({ok:true,matched:false,conflict:true,estado:'CONFLITO_VALOR',reference:parsed.reference,amount:parsed.amount,message:'Valor do SMS não coincide com o comprovante pendente.'});const smsBase=Number.isFinite(smsTs)&&smsTs>0?new Date(smsTs):new Date();
let expFromSms=new Date(smsBase.getTime()+30*60*1000);
const maxExp=new Date(Date.now()+30*60*1000);
if(expFromSms>maxExp) expFromSms=maxExp;
await pool.query(`INSERT INTO verification_inbox(id,payment_id,amount_mt,provider,sms_text,sms_sender,sms_device_id,event_id,expires_at) VALUES($1,$2,$3,$4,$5,$6,$7,$8,$9) ON CONFLICT DO NOTHING`,[crypto.randomUUID(),parsed.reference,parsed.amount,parsed.provider,text,sender,vd.id,eventId||null,expFromSms]);return res.json({ok:true,matched:false,stored:true,message:'SMS recebido e guardado por 30 minutos à espera de comprovante.'});}catch(e){console.error('SMS receipt',e);return res.status(500).json({ok:false,message:'Falha ao processar SMS'})}});
app.post('/api/autosistema/sms/pedido',deviceScoped,async(req,res)=>{const b=req.body||{},aid=String(req.headers['x-android-id']||b.androidId||b.deviceId||'').trim(),numero=String(b.numero||'').replace(/\D/g,''),ref=String(b.pagamentoId||'').trim(),amount=Number(b.valorPagamento),mb=Number(b.quantidadeMB),sender=String(b.senderPhone||'').trim(),groupId=String(b.groupId||'').trim();if(!aid||!/^8[4-7]\d{7}$/.test(numero)||!ref||!Number.isFinite(amount)||amount<=0||!Number.isFinite(mb)||mb<=0||!sender)return res.status(400).json({ok:false,message:'Número, referência, valor, MB e remetente são obrigatórios'});const d=await pool.query('SELECT id FROM devices WHERE id=$1',[aid]);if(!d.rowCount)return res.status(403).json({ok:false,message:'Dispositivo MB não registado'});const groups=await pool.query('SELECT group_id FROM group_devices WHERE device_id=$1 AND ($2::text IS NULL OR group_id=$2)',[aid,groupId||null]);if(groups.rowCount!==1)return res.status(409).json({ok:false,message:groups.rowCount?'Escolha o grupo associado no app':'Dispositivo sem grupo associado'});const gid=groups.rows[0].group_id;const cfg=(await pool.query('SELECT * FROM payment_verification_configs WHERE group_id=$1',[gid])).rows[0];if(!cfg?.verification_enabled||!cfg.sms_device_id)return res.status(409).json({ok:false,message:'SMS do LACOSTE AUTO não está configurado; nenhum MB foi enviado'});const dupe=await pool.query('SELECT id,status FROM orders WHERE payment_id=$1',[ref]);if(dupe.rowCount)return res.status(409).json({ok:false,message:'Referência já utilizada',pedidoId:dupe.rows[0].id,status:dupe.rows[0].status});const id=crypto.randomUUID();const q=await pool.query(`INSERT INTO orders(id,customer_phone,destination,package_code,amount,status,idempotency_key,payload,payment_id,number,quantity_mb,value_mt,type,source,device_id,device_android_id,bot_group_id) VALUES($1,$2,$3,$4,$5,'waiting_verification',$6,$7,$8,$3,$9,$5,'megas','sms',$10,$10,$11) RETURNING *`,[id,sender,numero,`${mb}MB`,amount,`sms:${ref}`,b,ref,mb,aid,gid]);await pool.query(`INSERT INTO payment_verifications(id,order_id,group_id,reference,expected_provider,expected_payment_id,amount_mt,expected_amount,expires_at,sms_device_id) VALUES($1,$2,$3,$4,$5,$4,$6,$6,now()+interval '10 minutes',$7)`,[crypto.randomUUID(),id,gid,ref,normProvider(cfg.mode),amount,cfg.sms_device_id]);const inbox=await pool.query(`SELECT id,provider,sms_text,sms_sender FROM verification_inbox WHERE matched_at IS NULL AND expires_at>now() AND upper(regexp_replace(payment_id,'[.\\s-]','','g'))=upper(regexp_replace($1,'[.\\s-]','','g')) AND round(amount_mt::numeric,2)=round($2::numeric,2) AND (provider=$3 OR $3='todos') ORDER BY received_at LIMIT 1`,[ref,amount,normProvider(cfg.mode)]);if(inbox.rowCount){await pool.query("UPDATE payment_verifications SET status='verified',provider=$2,sms_text=$3,sms_sender=$4,received_at=now(),verified_at=now() WHERE order_id=$1",[id,inbox.rows[0].provider,inbox.rows[0].sms_text,inbox.rows[0].sms_sender]);await pool.query("UPDATE orders SET status='queued',source='sms-venda-auto' WHERE id=$1",[id]);await pool.query('UPDATE verification_inbox SET matched_at=now() WHERE id=$1',[inbox.rows[0].id]);await notifyDevice(aid,{type:'NEW_ORDER',pedidoId:id,paymentVerified:'true'});}res.status(201).json({ok:true,pedidoId:id,status:inbox.rowCount?'queued':'waiting_verification',verificationRequired:true})});
app.get('/api/autosistema/sms/status',deviceScoped,async(req,res)=>{const id=String(req.query.pedidoId||'').trim(),aid=String(req.headers['x-android-id']||req.query.androidId||'').trim();if(!id||!aid)return res.status(400).json({ok:false,message:'pedidoId e androidId obrigatórios'});await expirePayments();const q=await pool.query("SELECT * FROM orders WHERE id=$1 AND device_android_id=$2 AND source IN ('sms','sms-venda-auto')",[id,aid]);if(!q.rowCount)return res.status(404).json({ok:false,message:'Pedido não encontrado'});res.json({ok:true,pedidoId:id,status:q.rows[0].status,motivo:q.rows[0].fail_reason||'',numero:q.rows[0].number,quantidadeMB:q.rows[0].quantity_mb,referencia:q.rows[0].payment_id})});


const port = 25544; // Porta fixa configurada para este alojamento.

// Executa as migrações antes de aceitar pedidos.



// ===== Compat hosting / exemplo: aliases e endpoints extras =====
function mapPedidoHost(o){
  const payload=o.payload||{};
  const mb=Number(o.quantity_mb||payload.quantidadeMB||0)||0;
  const statusPt={queued:'em fila',pending:'em fila',sent:'enviado ao telefone',received:'recebido',running:'em processamento',payment_pending:'à espera de pagamento',paid:'pago',completed:'concluído',failed:'falhou',cancelled:'cancelado',uncertain:'resultado incerto',waiting_verification:'à espera de SMS'};
  return {
    pedidoId:o.id, id:o.id, numero:o.destination||o.number||'', quantidadeMB:mb, quantity_mb:mb,
    status:o.status, statusLabel:statusPt[o.status]||o.status, tipo:o.type||payload.tipo||'megas',
    valorMT:o.value_mt, groupId:o.bot_group_id, deviceId:o.device_id||o.device_android_id,
    created_at:o.created_at, fail_reason:o.fail_reason||null
  };
}

// Hosting-style: listar pedidos do dispositivo (app)
app.get('/autosistema/pedidos/dispositivo', deviceScoped, async (req,res)=>{if(!requireTransferCapability(req,res))return;
  try{
    // UNIÃO: esta rota NÃO é executor. Não devolve sent/running (só fila legível).
    // Claim/execução: POST /devices/:deviceId/pull
    const aid=String(req.deviceId||'');
    const q=await pool.query(`SELECT * FROM orders WHERE (lower(COALESCE(device_id,''))=lower($1) OR lower(COALESCE(device_android_id,''))=lower($1)) AND status IN ('queued','pending','paid') ORDER BY created_at ASC LIMIT 30`,[aid]);
    const hist=await pool.query(`SELECT * FROM orders WHERE (lower(COALESCE(device_id,''))=lower($1) OR lower(COALESCE(device_android_id,''))=lower($1)) AND status IN ('completed','failed','cancelled','uncertain') ORDER BY created_at DESC LIMIT 40`,[aid]);
    const fila=q.rows.map(mapPedidoHost);
    // ApiClient do exemplo lê `pedidos` (fallback `fila`)
    res.json({ok:true, pedidos:fila, fila, historico:hist.rows.map(mapPedidoHost)});
  }catch(e){ console.error(e); res.status(500).json({ok:false,message:e.message}); }
});
app.post('/autosistema/pedidos/dispositivo', deviceScoped, async (req,res)=>{if(!requireTransferCapability(req,res))return;
  try{
    const aid=String(req.deviceId||'');
    const q=await pool.query(`SELECT * FROM orders WHERE (lower(COALESCE(device_id,''))=lower($1) OR lower(COALESCE(device_android_id,''))=lower($1)) AND status IN ('queued','pending','paid','sent','received','running') ORDER BY created_at ASC LIMIT 30`,[aid]);
    const fila=q.rows.map(mapPedidoHost);
    res.json({ok:true, pedidos:fila, fila});
  }catch(e){ res.status(500).json({ok:false,message:e.message}); }
});

app.post('/autosistema/pedido/concluir', deviceScoped, async (req,res)=>{if(!requireTransferCapability(req,res))return;
  try{
    const id=String(req.body?.pedidoId||req.body?.jobId||req.body?.id||'');
    if(!id) return res.status(400).json({ok:false,message:'pedidoId obrigatório'});
    const r=await pool.query(`UPDATE orders SET status='completed',updated_at=now() WHERE id=$1 AND (device_id=$2 OR device_android_id=$2) RETURNING *`,[id,req.deviceId]);
    if(!r.rowCount) return res.status(404).json({ok:false,message:'Pedido não encontrado'});
    await pool.query(`INSERT INTO order_events(order_id,old_status,new_status,source,detail) VALUES($1,$2,'completed','autosistema',$3)`,[id,r.rows[0].status,{result:req.body}]).catch(()=>{});
    res.json({ok:true,pedido:mapPedidoHost(r.rows[0])});
  }catch(e){ res.status(500).json({ok:false,message:e.message}); }
});

app.post('/autosistema/pedido/falhou', deviceScoped, async (req,res)=>{if(!requireTransferCapability(req,res))return;
  try{
    const id=String(req.body?.pedidoId||req.body?.jobId||req.body?.id||'');
    const reason=String(req.body?.motivo||req.body?.fail_reason||req.body?.error||'falhou');
    if(!id) return res.status(400).json({ok:false,message:'pedidoId obrigatório'});
    const r=await pool.query(`UPDATE orders SET status='failed',fail_reason=$3,updated_at=now() WHERE id=$1 AND (device_id=$2 OR device_android_id=$2) RETURNING *`,[id,req.deviceId,reason]);
    if(!r.rowCount) return res.status(404).json({ok:false,message:'Pedido não encontrado'});
    res.json({ok:true,pedido:mapPedidoHost(r.rows[0])});
  }catch(e){ res.status(500).json({ok:false,message:e.message}); }
});

app.post('/autosistema/dispositivo/heartbeat', deviceScoped, async (req,res)=>{
  try{
    const id=String(req.deviceId||'');
    const hasSms = Object.prototype.hasOwnProperty.call(req.body||{},'smsPermission');
    const hasBat = Object.prototype.hasOwnProperty.call(req.body||{},'batteryUnrestricted');
    if (hasSms || hasBat) {
      const smsPermission = hasSms ? !!req.body.smsPermission : null;
      const batteryUnrestricted = hasBat ? !!req.body.batteryUnrestricted : null;
      const manufacturer = req.body?.manufacturer ? String(req.body.manufacturer).slice(0,64) : null;
      const model = req.body?.model ? String(req.body.model).slice(0,64) : null;
      await pool.query(
        `UPDATE devices SET status='online',last_seen=now(),
           metadata = COALESCE(metadata,'{}'::jsonb)
             || CASE WHEN $2::boolean IS NULL THEN '{}'::jsonb ELSE jsonb_build_object('smsPermission',$2::boolean) END
             || CASE WHEN $3::boolean IS NULL THEN '{}'::jsonb ELSE jsonb_build_object('batteryUnrestricted',$3::boolean) END
             || CASE WHEN $4::text IS NULL THEN '{}'::jsonb ELSE jsonb_build_object('manufacturer',$4::text) END
             || CASE WHEN $5::text IS NULL THEN '{}'::jsonb ELSE jsonb_build_object('model',$5::text) END
         WHERE id=$1`,
        [id, smsPermission, batteryUnrestricted, manufacturer, model]
      );
    } else {
      await pool.query(`UPDATE devices SET status='online',last_seen=now() WHERE id=$1`,[id]);
    }
    try { await pool.query(`UPDATE sms_devices SET last_seen=now(), status='active' WHERE device_id=$1 OR id=$2`,[id,'SMS-'+id]); } catch(_){}
    res.json({ok:true,deviceId:id,status:'online'});
  }catch(e){ res.status(500).json({ok:false,message:e.message}); }
});

app.post('/autosistema/dispositivo/push', async (req,res)=>{
  try{
    const id=String(req.headers['x-device-id']||req.headers['x-android-id']||req.body?.device_id||req.body?.androidId||req.deviceId||'').trim();
    const deviceToken=String(req.headers.authorization||'').replace(/^Bearer /,'').trim()||String(req.headers['x-app-token']||req.body?.deviceToken||'');
    const fcm=String(req.body?.fcm_token||req.body?.fcmToken||'').trim();
    if(!id||!fcm) return res.status(400).json({ok:false,message:'device_id e fcm_token obrigatórios'});
    if(deviceToken){
      const hash=crypto.createHash('sha256').update(deviceToken).digest('hex');
      const q=await pool.query(`SELECT id FROM devices WHERE lower(id)=lower($1) AND token_hash=$2 AND status<>'revoked'`,[id,hash]);
      if(!q.rowCount) return res.status(403).json({ok:false,message:'Dispositivo não autorizado'});
    }
    await pool.query(`UPDATE devices SET fcm_token=$2,last_seen=now(),status='online' WHERE lower(id)=lower($1)`,[id,fcm]);
    res.json({ok:true,fcm:true,deviceId:id});
  }catch(e){ res.status(500).json({ok:false,message:e.message}); }
});


app.get('/v1/device/fcm-status', async (req,res)=>{
  try{
    const id=String(req.query.device_id||req.query.androidId||'').trim();
    if(!id) return res.status(400).json({ok:false,message:'device_id obrigatório'});
    const q=await pool.query('SELECT id,fcm_token IS NOT NULL AND fcm_token<>\'\' AS has_fcm, status, last_seen FROM devices WHERE lower(id)=lower($1)',[id]);
    res.json({ok:true,fcmReady:!!fcmReady,device:q.rows[0]||null});
  }catch(e){res.status(500).json({ok:false,message:e.message});}
});

// ===== Arranque HTTP — listen PRIMEIRO, depois migrações em background =====
process.on('uncaughtException', (err) => {
  console.error('[LACOSTE AUTO API] uncaughtException:', err?.stack || err);
});
process.on('unhandledRejection', (err) => {
  console.error('[LACOSTE AUTO API] unhandledRejection:', err?.stack || err);
});

const PORT = Number(process.env.SERVER_PORT || process.env.PORT || 25544);
const HOST = process.env.HOST || '0.0.0.0';

console.log('[LACOSTE AUTO API] A abrir porta', HOST + ':' + PORT, '…');
console.log('[LACOSTE AUTO API] FCM ready:', !!fcmReady, '| project:', process.env.FIREBASE_PROJECT_ID || '(n/d)');

// Reprocessar pedidos à espera de SMS (match atrasado)
setInterval(()=>{reprocessWaitingPayments().catch(()=>{});}, 60*1000);
setTimeout(()=>{reprocessWaitingPayments().catch(()=>{});}, 3000);

let server;
try {
  server = app.listen(PORT, HOST, () => {
    console.log('[LACOSTE AUTO API] Servidor ativo em ' + HOST + ':' + PORT);
  });
  if (server && typeof server.on === 'function') {
    server.on('error', (err) => {
      console.error('[LACOSTE AUTO API] Erro ao abrir porta:', err?.message || err);
    });
  }
} catch (err) {
  console.error('[LACOSTE AUTO API] Falha imediata no listen:', err?.message || err);
}

// BD + migrações em background — NUNCA bloqueiam o listen
(async () => {
  try {
    await pool.query('SELECT 1 AS ok');
    console.log('[LACOSTE AUTO API] Base de dados: connected');
  } catch (e) {
    console.error('[LACOSTE AUTO API] Base de dados indisponível:', e?.message || e);
  }
  try {
    console.log('[LACOSTE AUTO API] A aplicar migrações…');
    const mig = await migrate();
    console.log('[LACOSTE AUTO API] Migrações OK:', mig);
  } catch (e) {
    console.error('[LACOSTE AUTO API] Falha nas migrações (servidor continua):', e?.message || e);
  }
})();


// ---- Dashboard / estatísticas dispositivo (layout HTML) ----
app.get('/v1/device/dashboard', deviceScoped, async (req, res) => {
  try {
    const aid = String(req.deviceId || '');
    const day = await pool.query(
      `SELECT COUNT(*)::int AS orders,
              COALESCE(SUM(CASE WHEN status IN ('completed','success','done','concluido','concluído') THEN COALESCE(quantity_mb,0) ELSE 0 END),0)::int AS mb,
              COALESCE(SUM(CASE WHEN status IN ('completed','success','done','concluido','concluído') THEN COALESCE(value_mt,amount,0) ELSE 0 END),0)::float AS revenue
       FROM orders
       WHERE (lower(COALESCE(device_id,''))=lower($1) OR lower(COALESCE(device_android_id,''))=lower($1)
                OR bot_group_id IN (SELECT group_id FROM group_devices WHERE lower(device_id)=lower($1)))
         AND created_at >= (date_trunc('day', now() AT TIME ZONE 'Africa/Maputo') AT TIME ZONE 'Africa/Maputo')`,
      [aid]
    );
    let profit = 0;
    try {
      const pr = await pool.query(
        `SELECT COALESCE(SUM(profit_mt),0)::float AS p FROM profit_entries
         WHERE lower(COALESCE(device_id,''))=lower($1) AND created_at >= date_trunc('day', now())`,
        [aid]
      );
      profit = Number(pr.rows[0]?.p || 0);
    } catch {}
    const o = day.rows[0] || {};
    res.json({
      ok: true,
      ordersToday: o.orders || 0,
      mbToday: o.mb || 0,
      revenue: o.revenue || 0,
      profit,
    });
  } catch (e) {
    console.error('dashboard', e);
    res.status(500).json({ ok: false, message: 'dashboard_failed' });
  }
});

app.get('/v1/device/top-packages', deviceScoped, async (req, res) => {
  try {
    const aid = String(req.deviceId || '');
    const q = await pool.query(
      `SELECT COALESCE(package_code, quantity_mb::text, 'pacote') AS package,
              COUNT(*)::int AS sales,
              COALESCE(SUM(quantity_mb),0)::int AS mb,
              COALESCE(SUM(value_mt),0)::float AS revenue
       FROM orders
       WHERE (lower(COALESCE(device_id,''))=lower($1) OR lower(COALESCE(device_android_id,''))=lower($1))
         AND status IN ('completed','success')
       GROUP BY 1
       ORDER BY sales DESC
       LIMIT 12`,
      [aid]
    );
    res.json({ ok: true, packages: q.rows });
  } catch (e) {
    console.error('top-packages', e);
    res.json({ ok: true, packages: [] });
  }
});

app.get('/v1/device/orders', deviceScoped, async (req, res) => {
  try {
    const aid = String(req.deviceId || '');
    const q = await pool.query(
      `SELECT id, status, destination, customer_phone, package_code, quantity_mb, value_mt, created_at, updated_at
       FROM orders
       WHERE (lower(COALESCE(device_id,''))=lower($1) OR lower(COALESCE(device_android_id,''))=lower($1))
       ORDER BY created_at DESC
       LIMIT 80`,
      [aid]
    );
    res.json({ ok: true, orders: q.rows });
  } catch (e) {
    console.error('device orders', e);
    res.status(500).json({ ok: false, orders: [] });
  }
});

app.get('/v1/device/payment-queue', deviceScoped, async (req, res) => {
  try {
    const aid = String(req.deviceId || '');
    const q = await pool.query(
      `SELECT id, status, payment_id, value_mt, created_at FROM orders
       WHERE (lower(COALESCE(device_id,''))=lower($1) OR lower(COALESCE(device_android_id,''))=lower($1))
         AND status IN ('pending_payment','waiting_verification','queued','pending')
       ORDER BY created_at ASC LIMIT 50`,
      [aid]
    ).catch(() => ({ rows: [] }));
    res.json({ ok: true, items: q.rows || [] });
  } catch (e) {
    res.json({ ok: true, items: [] });
  }
});

