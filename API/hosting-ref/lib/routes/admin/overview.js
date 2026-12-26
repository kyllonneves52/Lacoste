'use strict';
const { sql } = require('../../db');
const { json, adminOk } = require('../../common');

module.exports = async (req, res) => {
  if (!adminOk(req)) return json(res, 403, { ok: false, message: 'Não autorizado' });
  if (req.method !== 'GET') return json(res, 405, { ok: false, message: 'Método não permitido' });
  try {
    const [orderCounts, receiptCounts, salesTotals, orders, receipts, sales, diagnostics, recovery] = await Promise.all([
      sql`SELECT status, COUNT(*)::int AS total FROM orders GROUP BY status`,
      sql`SELECT status, COUNT(*)::int AS total FROM receipt_records GROUP BY status`,
      sql`SELECT COUNT(*)::int AS total, COALESCE(SUM(value_mt),0)::numeric(14,2) AS value_mt, COUNT(*) FILTER (WHERE status='completed')::int AS completed FROM sales_ledger`,
      sql`SELECT id, bot_group_id AS group_id, number, quantity_mb, value_mt, payment_id, status, device_android_id, created_at FROM orders ORDER BY created_at DESC LIMIT 100`,
      sql`SELECT id, group_id, sender_id, reference, amount_mt, provider, status, stage, error_code, received_at FROM receipt_records ORDER BY received_at DESC LIMIT 100`,
      sql`SELECT id, order_id, group_id, sale_type, quantity, value_mt, payment_reference, status, feedback_status, created_at FROM sales_ledger ORDER BY created_at DESC LIMIT 100`,
      sql`SELECT id, order_id, parent_order_id, stage, severity, code AS error_code, message, source, created_at FROM order_diagnostics ORDER BY created_at DESC LIMIT 100`,
      sql`SELECT id, order_id, reason, status, resolution, created_at, resolved_at FROM order_recovery_jobs ORDER BY created_at DESC LIMIT 100`
    ]);
    return json(res, 200, {
      ok: true,
      generatedAt: new Date().toISOString(),
      metrics: {
        orders: orderCounts.rows,
        receipts: receiptCounts.rows,
        sales: salesTotals.rows[0] || { total: 0, value_mt: 0, completed: 0 }
      },
      orders: orders.rows,
      receipts: receipts.rows,
      sales: sales.rows,
      diagnostics: diagnostics.rows,
      recoveryJobs: recovery.rows
    });
  } catch (e) {
    console.error('[ADMIN OVERVIEW]', e.message);
    return json(res, 500, { ok: false, message: 'Não foi possível carregar o painel operacional.' });
  }
};
