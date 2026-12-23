const { sql } = require('../../db');
const { json, body } = require('../../common');

async function authorized(req) {
  const bot = String(req.headers['x-bot-token'] || '');
  if (bot && process.env.LACOSTE_BOT_TOKEN && bot === process.env.LACOSTE_BOT_TOKEN) return true;
  const deviceId = String(req.headers['x-verification-device'] || '').trim();
  const token = String(req.headers['x-verification-token'] || req.headers['x-app-token'] || '').trim();
  if (!deviceId || !token) return false;
  const q = await sql`SELECT token,status FROM verification_devices WHERE id=${deviceId} LIMIT 1`;
  const d = q.rows[0];
  return !!d && String(d.token || '') === token && ['active','approved'].includes(String(d.status || '').toLowerCase());
}

module.exports = async (req, res) => {
  try {
    if (!(await authorized(req))) return json(res, 403, { ok:false, message:'Dispositivo ou bot não autorizado.' });
    if (req.method === 'GET') {
      const action = String(req.query.action || 'summary').toLowerCase();
      if (action === 'packages') {
        const q = await sql`SELECT mb,profit_mt,updated_at FROM profit_packages ORDER BY mb ASC`;
        return json(res, 200, { ok:true, packages:q.rows });
      }
      if (action !== 'summary') return json(res, 400, {ok:false,message:'Ação inválida.'});
      const q = await sql`SELECT id,order_id,group_id,package_mb,profit_mt,amount_mt,reference,created_at FROM profit_entries ORDER BY created_at DESC LIMIT 200`;
      const dailyQ = await sql`SELECT date(created_at,'+2 hours') AS date, SUM(profit_mt) AS value FROM profit_entries WHERE created_at >= datetime('now','-30 days') GROUP BY date(created_at,'+2 hours') ORDER BY date ASC`;
      const aggregate = await sql`SELECT COALESCE(SUM(CASE WHEN date(created_at,'+2 hours')=date('now','+2 hours') THEN profit_mt ELSE 0 END),0) AS today, COALESCE(SUM(CASE WHEN created_at>=datetime('now','-6 days','+2 hours') THEN profit_mt ELSE 0 END),0) AS week, COALESCE(SUM(CASE WHEN substr(date(created_at,'+2 hours'),1,7)=substr(date('now','+2 hours'),1,7) THEN profit_mt ELSE 0 END),0) AS month, COALESCE(SUM(profit_mt),0) AS total, COUNT(*) AS count FROM profit_entries`;
      const rows = q.rows || [];
      const sums = aggregate.rows[0] || {};
      return json(res,200,{ok:true,summary:{today:Number(sums.today||0),week:Number(sums.week||0),month:Number(sums.month||0),total:Number(sums.total||0),count:Number(sums.count||0),daily:dailyQ.rows||[]},entries:rows});
    }
    if (req.method !== 'POST') return json(res,405,{ok:false,message:'Método não permitido.'});
    const b=await body(req); const action=String(b.action||'').toLowerCase();
    if(action==='package'){
      const mb=Number(b.mb), profit=Number(b.profitMt);
      if(!Number.isInteger(mb)||mb<=0||!Number.isFinite(profit)||profit<0) return json(res,400,{ok:false,message:'Informe MB inteiro positivo e lucro não negativo.'});
      await sql`INSERT INTO profit_packages(mb,profit_mt,updated_at) VALUES(${mb},${profit},datetime('now')) ON CONFLICT(mb) DO UPDATE SET profit_mt=excluded.profit_mt,updated_at=datetime('now')`;
      return json(res,200,{ok:true,mb,profitMt:profit});
    }
    if(action==='remove_package'){
      const mb=Number(b.mb); if(!Number.isInteger(mb)||mb<=0)return json(res,400,{ok:false,message:'Pacote inválido.'});
      await sql`DELETE FROM profit_packages WHERE mb=${mb}`;
      return json(res,200,{ok:true,removed:mb});
    }
    return json(res,400,{ok:false,message:'Ação não suportada.'});
  } catch(e) { console.error('LC FINANCE:',e); return json(res,500,{ok:false,message:e.message}); }
};
