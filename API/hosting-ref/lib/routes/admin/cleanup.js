'use strict';
const { query } = require('../../db');
const { json, adminOk } = require('../../common');
// Deliberately excludes orders, devices, licenses, users, configuration and financial history.
module.exports = async (req, res) => {
  if (!adminOk(req)) return json(res, 403, { ok: false, message: 'Não autorizado.' });
  if (req.method !== 'POST') return json(res, 405, { ok: false, message: 'Use POST.' });
  try {
    const dryRun = String(req.query?.dryRun ?? 'true').toLowerCase() !== 'false';
    const inboxDays = Math.min(365, Math.max(7, Number(req.query?.inboxDays || 30)));
    const verificationDays = Math.min(365, Math.max(30, Number(req.query?.verificationDays || 90)));
    const pairingHours = Math.min(720, Math.max(1, Number(req.query?.pairingHours || 24)));
    const tasks = [
      ['verification_inbox', `received_at::timestamptz < NOW() - ($1::int * INTERVAL '1 day')`, [inboxDays]],
      ['payment_verifications', `status IN ('verified','failed','expired','cancelled') AND COALESCE(updated_at::timestamptz, created_at::timestamptz) < NOW() - ($1::int * INTERVAL '1 day')`, [verificationDays]],
      ['pairing_codes', `(created_at < NOW() - ($1::int * INTERVAL '1 hour') OR used = TRUE)`, [pairingHours]]
    ];
    const found = {}, deleted = {};
    for (const [table, where, params] of tasks) {
      const count = await query(`SELECT COUNT(*)::int AS n FROM ${table} WHERE ${where}`, params);
      found[table] = Number(count.rows[0]?.n || 0);
      if (!dryRun) {
        const result = await query(`DELETE FROM ${table} WHERE ${where}`, params);
        deleted[table] = result.rowCount;
      }
    }
    return json(res, 200, { ok: true, dryRun, retention: { inboxDays, verificationDays, pairingHours }, found, deleted,
      preserved: ['orders','devices','license_requests','authorized_users','bot_group_devices','profit_margins','payment_verification_configs'] });
  } catch (err) {
    console.error('[ADMIN CLEANUP]', err);
    return json(res, 500, { ok: false, message: err.message });
  }
};
