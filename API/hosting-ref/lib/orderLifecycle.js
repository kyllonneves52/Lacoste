"use strict";

const { sql } = require('./db');

const ORDER_STATES = Object.freeze([
  'waiting_verification', 'pending', 'queued', 'processing', 'running',
  'completed', 'failed', 'cancelled'
]);
const TERMINAL_STATES = new Set(['completed', 'failed', 'cancelled']);

function aggregateOrder(rows = []) {
  const list = Array.isArray(rows) ? rows : [];
  if (!list.length) return { status: 'not_found', totalParts: 0, completedParts: 0, failedParts: 0, cancelledParts: 0, waitingParts: 0 };
  const count = (s) => list.filter(x => String(x.status || '').toLowerCase() === s).length;
  const completedParts = count('completed');
  const failedParts = count('failed');
  const cancelledParts = count('cancelled') + count('canceled');
  const waitingParts = count('waiting_verification');
  const activeParts = count('processing') + count('running');
  const queuedParts = count('queued');
  let status = 'pending';
  // Um pedido composto só é concluído quando todas as partes terminam.
  if (failedParts) status = 'failed';
  else if (cancelledParts && completedParts + cancelledParts === list.length) status = 'cancelled';
  else if (completedParts === list.length) status = 'completed';
  else if (waitingParts) status = 'waiting_verification';
  else if (activeParts) status = 'processing';
  else if (queuedParts) status = 'queued';
  return {
    status,
    totalParts: list.length,
    completedParts,
    failedParts,
    cancelledParts,
    waitingParts,
    activeParts,
    queuedParts,
    terminal: TERMINAL_STATES.has(status),
    states: list.map(x => ({ id: x.id, status: x.status }))
  };
}

async function recordOrderEvent({ orderId, parentOrderId = null, eventType, fromStatus = null, toStatus = null, actor = 'system', source = null, detail = null, eventKey = null }) {
  if (!orderId || !eventType) return false;
  try {
    await sql`
      INSERT INTO order_events(order_id,parent_order_id,event_type,from_status,to_status,actor,source,detail,event_key)
      VALUES(${String(orderId)},${parentOrderId ? String(parentOrderId) : null},${String(eventType)},${fromStatus},${toStatus},${String(actor)},${source},${detail == null ? null : JSON.stringify(detail)},${eventKey})
      ON CONFLICT (event_key) DO NOTHING
    `;
    return true;
  } catch (e) {
    // O diário nunca deve impedir uma operação já aceite no fluxo legado.
    console.error('[ORDER EVENT JOURNAL]', e.message);
    return false;
  }
}

async function recordManyOrderEvents(ids, options = {}) {
  for (const id of ids || []) await recordOrderEvent({ ...options, orderId: id });
}

module.exports = { ORDER_STATES, TERMINAL_STATES, aggregateOrder, recordOrderEvent, recordManyOrderEvents };
