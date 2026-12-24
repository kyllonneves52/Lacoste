'use strict';

const { sql } = require('./db');

const MAX_TEXT = 1000;
function cleanText(value, max = MAX_TEXT) {
  return String(value == null ? '' : value)
    .replace(/(token|password|authorization|secret|api[_-]?key)\s*[:=]\s*[^\s,;]+/gi, '$1=[REDACTED]')
    .slice(0, max);
}
function safeContext(input) {
  if (!input || typeof input !== 'object') return null;
  const out = {};
  const allowed = ['httpStatus', 'attempt', 'deviceId', 'provider', 'operation', 'partNumber', 'source'];
  for (const key of allowed) {
    if (input[key] !== undefined && input[key] !== null) out[key] = cleanText(input[key], 160);
  }
  return out;
}

async function recordOrderDiagnostic({ orderId, parentOrderId = null, stage, code, severity = 'error', message, source = 'api', actor = 'system', context = null }) {
  if (!orderId) return false;
  try {
    await sql`
      INSERT INTO order_diagnostics(order_id,parent_order_id,stage,code,severity,message,source,actor,context)
      VALUES(${String(orderId)},${parentOrderId ? String(parentOrderId) : null},${cleanText(stage,80) || 'unknown'},${cleanText(code,80) || 'UNCLASSIFIED'},${cleanText(severity,20)},${cleanText(message)},${cleanText(source,80)},${cleanText(actor,80)},${safeContext(context) == null ? null : JSON.stringify(safeContext(context))})
    `;
    return true;
  } catch (error) {
    console.error('[ORDER DIAGNOSTIC WRITE FAILED]', error.message);
    return false;
  }
}

async function latestOrderDiagnostic(orderId) {
  const result = await sql`
    SELECT stage,code,severity,message,source,actor,context,created_at
    FROM order_diagnostics
    WHERE order_id=${String(orderId)} OR parent_order_id=${String(orderId)}
    ORDER BY created_at DESC LIMIT 1
  `;
  return result.rows[0] || null;
}

module.exports = { recordOrderDiagnostic, latestOrderDiagnostic };
