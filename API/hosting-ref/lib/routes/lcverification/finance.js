const { sql } = require('../../db');
const { json, body } = require('../../common');

function round2(n) { return Math.round((Number(n) || 0) * 100) / 100; }
function dayKey(value) {
  if (!value) return '';
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? String(value).slice(0, 10) : d.toISOString().slice(0, 10);
}
function startOfDay(d) { const x = new Date(d); x.setHours(0, 0, 0, 0); return x; }

module.exports = async (req, res) => {
  if (req.method !== 'POST') return json(res, 405, { ok: false, message: 'Método não permitido.' });
  try {
    const b = await body(req);
    const deviceId = String(req.headers['x-verification-device'] || b.deviceId || '').trim();
    const token = String(req.headers['x-verification-token'] || req.headers['x-app-token'] || b.token || '').trim();
    if (!deviceId || !token) return json(res, 403, { ok: false, message: 'ID e token do LC Verification são obrigatórios.' });
    const vd = (await sql`SELECT id,mb_android_id FROM verification_devices WHERE (id=${deviceId} OR device_id=${deviceId}) AND token=${token} AND status='active' LIMIT 1`).rows[0];
    if (!vd) return json(res, 403, { ok: false, message: 'Dispositivo LC Verification não autorizado.' });
    if (!vd.mb_android_id) return json(res, 409, { ok: false, message: 'Associa primeiro este LC Verification ao mainMB.' });

    await sql`CREATE TABLE IF NOT EXISTS profit_margins (android_id TEXT NOT NULL, quantity_mb INTEGER NOT NULL, lucro_mt REAL NOT NULL DEFAULT 0, updated_at TIMESTAMPTZ DEFAULT NOW(), PRIMARY KEY (android_id, quantity_mb))`;
    const action = String(b.action || 'dashboard').trim();

    if (action === 'savePackage') {
      const mb = Math.floor(Number(b.mb));
      const profit = Number(String(b.profitMt ?? b.mt ?? '').replace(',', '.'));
      if (!Number.isFinite(mb) || mb < 1 || !Number.isFinite(profit) || profit < 0) {
        return json(res, 400, { ok: false, message: 'Quantidade MB ou lucro inválido.' });
      }
      const pm=(await sql`SELECT android_id FROM profit_margins WHERE android_id=${vd.mb_android_id} AND quantity_mb=${mb} LIMIT 1`).rows[0];
      if(pm){
        await sql`UPDATE profit_margins SET lucro_mt=${profit},updated_at=NOW() WHERE android_id=${vd.mb_android_id} AND quantity_mb=${mb}`;
      }else{
        await sql`INSERT INTO profit_margins(android_id,quantity_mb,lucro_mt,updated_at) VALUES(${vd.mb_android_id},${mb},${profit},NOW())`;
      }
      return json(res, 200, { ok: true, mb, profit_mt: profit, message: `Margem guardada: ${mb}MB → ${profit}MT.` });
    }

    if (action === 'searchReceipt') {
      const reference = String(b.reference || '').trim();
      if (reference.length < 4) return json(res, 400, { ok: false, message: 'Referência inválida.' });
      const rows = (await sql`
        SELECT COALESCE(pv.expected_payment_id,pv.reference,o.payment_id) AS reference,
          COALESCE(pv.status,o.status) AS status,
          COALESCE(pv.amount_mt,pv.expected_amount,o.value_mt,0) AS amount_mt,
          o.id AS order_id,o.number,o.quantity_mb,o.created_at
        FROM orders o LEFT JOIN payment_verifications pv ON pv.order_id=o.id
        WHERE o.device_android_id=${vd.mb_android_id}
          AND (UPPER(REPLACE(COALESCE(pv.expected_payment_id,pv.reference,o.payment_id,''),'.',''))=UPPER(REPLACE(${reference},'.',''))
            OR UPPER(REPLACE(COALESCE(o.payment_id,''),'.',''))=UPPER(REPLACE(${reference},'.','')))
        ORDER BY o.created_at DESC LIMIT 25
      `).rows;
      return json(res, 200, { ok: true, results: rows.map(x => ({ ...x, amount_mt: Number(x.amount_mt) || 0, quantity_mb: Number(x.quantity_mb) || 0 })) });
    }

    if (action !== 'dashboard') return json(res, 400, { ok: false, message: 'Ação financeira inválida.' });

    const margins = (await sql`SELECT quantity_mb,lucro_mt FROM profit_margins WHERE android_id=${vd.mb_android_id} ORDER BY quantity_mb ASC`).rows;
    const marginMap = new Map(margins.map(x => [Number(x.quantity_mb), Number(x.lucro_mt) || 0]));
    const orders = (await sql`
      SELECT id,type,number,quantity_mb,value_mt,payment_id,completed_at,created_at,bot_group_id
      FROM orders WHERE device_android_id=${vd.mb_android_id} AND status='completed' AND completed_at IS NOT NULL
      ORDER BY completed_at DESC
    `).rows;

    const now = new Date();
    const today = startOfDay(now);
    const weekStart = new Date(today); weekStart.setDate(weekStart.getDate() - 6);
    const monthStart = new Date(now.getFullYear(), now.getMonth(), 1);
    const dayProfit = Object.create(null);
    const daySales = Object.create(null);
    const packageSales = Object.create(null);
    const totals = {
      today: { total: 0, vendas: 0 },
      week: { total: 0, vendas: 0 },
      month: { total: 0, vendas: 0 },
      total: { total: 0, vendas: 0 }
    };
    const history = [];
    let unconfiguredMarginOrders = 0;

    for (const o of orders) {
      const date = new Date(o.completed_at);
      if (Number.isNaN(date.getTime())) continue;
      const key = dayKey(o.completed_at);
      const mb = Number(o.quantity_mb) || 0;
      const hasMargin = marginMap.has(mb);
      const profit = hasMargin ? marginMap.get(mb) : 0;
      if (!hasMargin && mb > 0) unconfiguredMarginOrders++;
      const value = Number(o.value_mt) || 0;
      totals.total.total += profit; totals.total.vendas++;
      if (date >= monthStart) { totals.month.total += profit; totals.month.vendas++; }
      if (date >= weekStart) {
        totals.week.total += profit; totals.week.vendas++;
        packageSales[mb] = (packageSales[mb] || 0) + 1;
      }
      if (date >= today) { totals.today.total += profit; totals.today.vendas++; }
      dayProfit[key] = (dayProfit[key] || 0) + profit;
      daySales[key] = (daySales[key] || 0) + 1;
      if (history.length < 15) history.push({ completed_at: o.completed_at, mb, profit_mt: round2(profit), order_id: o.id, value_mt: value });
    }

    for (const k of Object.keys(totals)) totals[k].total = round2(totals[k].total);
    const days = [], dailySales = [], chart30 = [], chart7 = [];
    for (let i = 29; i >= 0; i--) {
      const d = new Date(today); d.setDate(d.getDate() - i);
      const key = d.toISOString().slice(0, 10);
      const label = key;
      const profit = round2(dayProfit[key] || 0);
      const sales = daySales[key] || 0;
      days.push({ dia: label, lucro: profit });
      dailySales.push({ day: label, sales });
      chart30.push({ day: label, total: profit });
      if (i <= 6) chart7.push({ day: label, total: profit });
    }
    const topPackages = Object.entries(packageSales).map(([mb, sales]) => ({ mb: Number(mb), sales })).sort((a, b) => b.sales - a.sales).slice(0, 10);
    const yesterday = new Date(today); yesterday.setDate(yesterday.getDate() - 1);
    const beforeYesterday = new Date(today); beforeYesterday.setDate(beforeYesterday.getDate() - 2);
    totals.sales = {
      today: daySales[today.toISOString().slice(0, 10)] || 0,
      yesterday: daySales[yesterday.toISOString().slice(0, 10)] || 0,
      before_yesterday: daySales[beforeYesterday.toISOString().slice(0, 10)] || 0,
      week: orders.filter(o => { const d = new Date(o.completed_at); return !Number.isNaN(d.getTime()) && d >= weekStart; }).length
    };

    return json(res, 200, {
      ok: true,
      summary: totals,
      days,
      packages: margins.map(x => ({ mb: Number(x.quantity_mb), profit_mt: Number(x.lucro_mt) || 0 })),
      history,
      topPackages,
      dailySales,
      chart7,
      chart30,
      message: margins.length ? (unconfiguredMarginOrders ? `Estatísticas calculadas; ${unconfiguredMarginOrders} venda(s) sem margem configurada não entram no lucro.` : 'Estatísticas calculadas com as margens configuradas.') : 'Sem margens configuradas; o lucro aparece como zero até configurar MB → MT.'
    });
  } catch (e) {
    console.error('LC VERIFICATION FINANCE ERROR:', e);
    return json(res, 500, { ok: false, message: e.message });
  }
};
