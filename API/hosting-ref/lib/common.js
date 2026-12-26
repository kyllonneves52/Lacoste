const crypto=require('crypto');
function json(res,status,data){res.status(status).setHeader('Content-Type','application/json; charset=utf-8');res.end(JSON.stringify(data));}
function id(prefix){
  // PED-DDMMAA-NNNNN  (dia, mês, ano 2 dígitos, 5 dígitos aleatórios)
  const now = new Date();
  // África/Maputo approx UTC+2
  const utc = now.getTime() + now.getTimezoneOffset() * 60000;
  const moz = new Date(utc + 2 * 3600000);
  const dd = String(moz.getDate()).padStart(2, '0');
  const mm = String(moz.getMonth() + 1).padStart(2, '0');
  const aa = String(moz.getFullYear()).slice(-2);
  const nnnnn = String(Math.floor(Math.random() * 90000) + 10000); // 10000-99999
  return `${prefix}-${dd}${mm}${aa}-${nnnnn}`;
}
function idWithQueue(prefix, position){
  const base = id(prefix);
  const p = Math.max(1, Math.floor(Number(position) || 1));
  return `${base}-${p}`;
}
function token(){return crypto.randomBytes(24).toString('hex');}
function adminOk(req){const supplied=String(req.headers['x-admin-password']||req.query?.password||'');const expected=String(process.env.ADMIN_PASSWORD||'');if(!supplied||!expected)return false;const a=Buffer.from(supplied),b=Buffer.from(expected);return a.length===b.length&&crypto.timingSafeEqual(a,b);}
function deviceAuth(req,row){const aid=req.headers['x-android-id'];const t=req.headers['x-app-token'];return row&&aid===row.android_id&&t===row.token;}
function body(req){return new Promise((resolve,reject)=>{let b='';req.on('data',c=>b+=c);req.on('end',()=>{try{resolve(b?JSON.parse(b):{})}catch(e){reject(e)}})});}
function normalizePaymentProvider(value){const v=String(value||'').toLowerCase().replace(/[\s_-]+/g,'');if(v==='voda'||v==='vodacom'||v==='mpesa')return 'voda';if(v==='emola'||v==='movitel')return 'emola';if(v==='todos'||v==='all'||v==='sms')return 'todos';return 'off';}
// IMPORTANT: these parsers are for the RECEIPT sent by the customer. They extract
// the transaction reference + amount only. They never mean that money was received.
function detectOutgoingPaymentProvider(text){
  const t=String(text||'');
  if(/\bConfirmado\s+[A-Z0-9.]+\b/i.test(t)&&/Transferiste\s+[\d.,]+\s*MT/i.test(t))return 'voda';
  // e-Mola: ID da transacao / transação / transaccao / transacção
  if(/\bID\s+da\s+transa(?:cc?|ç)[aã]?o\s+[A-Z0-9.]+/i.test(t)&&/Transferiste\s+[\d.,]+\s*MT/i.test(t))return 'emola';
  return null;
}
function isIncomingMoneySms(text){
  const t=String(text||'');
  if(/\btransferiste\b/i.test(t)&&!/\brecebeste\b/i.test(t)&&!/\brecebeu\b/i.test(t)&&!/\brecebido\b/i.test(t))return false;
  return /\b(?:recebeste|recebeu|recebido|recebesteu|you have received|received)\b/i.test(t);
}
function detectIncomingPaymentProvider(text){
  const t=String(text||'');
  if(!isIncomingMoneySms(t))return null;
  if(/\bConfirmado\s+[A-Z0-9.]+\b/i.test(t)&&/(?:[\d.,]+\s*MT|MT\s*[\d.,]+)/i.test(t))return 'voda';
  // e-Mola / Movitel – variantes oficiais de "ID da transação"
  if(/\bID\s+da\s+transa(?:cc?|ç)[aã]?o\s+[A-Z0-9.]+/i.test(t)&&/(?:[\d.,]+\s*MT|MT\s*[\d.,]+)/i.test(t))return 'emola';
  if(/\bmpesa|m-pesa|vodacom/i.test(t)&&/(?:[\d.,]+\s*MT)/i.test(t))return 'voda';
  if(/\bemola|e-mola|movitel/i.test(t)&&/(?:[\d.,]+\s*MT)/i.test(t))return 'emola';
  return null;
}
function detectPaymentProvider(text){return detectIncomingPaymentProvider(text);}
function extractIncomingPaymentId(text){
  const t=String(text||'');
  const patterns=[
    // e-Mola / Movitel – transacao, transação, transaccao, transacção
    /\bID\s+da\s+transa(?:cc?|ç)[aã]?o\s*[:#.-]?\s*([A-Z0-9.]+)/i,
    /\bConfirmado\s+([A-Z0-9.]+)/i,
    /\bID\s+trans(?:ac[aã]o)?\s*[:#.-]?\s*([A-Z0-9.]+)/i,
    /refer(?:e|ê)ncia\s*[:#.-]?\s*([A-Z0-9.]+)/i,
    /\b(?:TxId|TxnId|TransId|Transaction\s*ID)\s*[:#.-]?\s*([A-Z0-9.]+)/i,
    /\b(PP\d{6}\.\d{4}\.[A-Za-z0-9]+)\b/,
    /\b(CI\d{6}\.\d{4}\.[A-Za-z0-9]+)\b/,
    /\b(EM\d{6,}\.?[A-Za-z0-9.]*)\b/i,
    /\b([A-Z]{2}\d{6}\.\d{4}\.[A-Za-z0-9]+)\b/
  ];
  for(const re of patterns){
    const m=t.match(re);
    if(m) return String(m[1]).trim().replace(/[.\s]+$/,'');
  }
  return '';
}
function extractPaymentId(text){const t=String(text||'');const m=t.match(/\b(?:Confirmado|ID\s+da\s+transa(?:cc?|ç)[aã]?o|ID\s+trans)\s*[:#.-]?\s*([A-Z0-9.]+)/i)||t.match(/refer(?:e|ê)ncia\s*[:#.-]?\s*([A-Z0-9.]+)/i);return m?m[1].trim().replace(/[.\s]+$/,''):'';}
function extractIncomingPaymentAmount(text){
  const t=String(text||'');
  let m=t.match(/\b(?:recebeste|recebeu|recebido|you have received)\b[^\d]{0,80}([\d.,]+)\s*MT/i);
  if(!m)m=t.match(/([\d.,]+)\s*MT[^\n]{0,80}\b(?:recebeste|recebeu|recebido)\b/i);
  if(!m)m=t.match(/(?:montante|valor)\s*[:=-]?\s*([\d.,]+)\s*MT/i);
  if(!m)return null;
  const n=Number(String(m[1]).replace(/\.(?=\d{3}(?:\D|$))/g,'').replace(',','.'));
  return Number.isFinite(n)?n:null;
}
function extractPaymentAmount(text){const t=String(text||'');let m=t.match(/\b(?:recebeste|recebeu|recebido)\b[^\d]{0,80}([\d.,]+)\s*MT/i);if(!m)m=t.match(/([\d.,]+)\s*MT[^\n]{0,80}\b(?:recebeste|recebeu|recebido)\b/i);if(!m)m=t.match(/\b(?:transferiste|transferiu)\s*([\d.,]+)\s*MT/i);if(!m)m=t.match(/(?:montante|valor)\s*[:=-]?\s*([\d.,]+)\s*MT/i);if(!m)return null;const n=Number(String(m[1]).replace(/\.(?=\d{3}(?:\D|$))/g,'').replace(',','.'));return Number.isFinite(n)?n:null;}
function extractOutgoingPaymentAmount(text){const t=String(text||'');const m=t.match(/\bTransferiste\s*([\d.,]+)\s*MT/i)||t.match(/(?:montante|valor)\s*[:=-]?\s*([\d.,]+)\s*MT/i);if(!m)return null;const n=Number(String(m[1]).replace(/\.(?=\d{3}(?:\D|$))/g,'').replace(',','.'));return Number.isFinite(n)?n:null;}
function normalizePaymentId(id){
  return String(id||'').trim().toUpperCase().replace(/\s+/g,'').replace(/\./g,'');
}
module.exports={json,id,idWithQueue,token,adminOk,deviceAuth,body,normalizePaymentProvider,detectPaymentProvider,detectIncomingPaymentProvider,detectOutgoingPaymentProvider,extractPaymentId,extractIncomingPaymentId,extractPaymentAmount,extractIncomingPaymentAmount,extractOutgoingPaymentAmount,isIncomingMoneySms,normalizePaymentId};
