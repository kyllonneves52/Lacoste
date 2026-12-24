'use strict';

const { sql } = require('../../db');
const { json, body } = require('../../common');


module.exports = async (req, res) => {
  if (String(req.headers['x-bot-token'] || '') !== String(process.env.LACOSTE_BOT_TOKEN || '')) {
    return json(res, 403, { ok: false, message: 'Bot não autorizado.' });
  }
  if (req.method !== 'POST') return json(res, 405, { ok: false, message: 'Método não permitido.' });

  try {
    const b = await body(req);
    const groupId = String(b.groupId || '').trim();
    if (!groupId) return json(res, 400, { ok: false, message: 'groupId obrigatório.' });

    // Inclui partes concluídas do mesmo pedido principal para calcular o progresso,
    // mas só devolve grupos que ainda tenham pelo menos uma parte ativa.
    const q = await sql`
      SELECT o.*
      FROM orders o
      WHERE o.bot_group_id = ${groupId}
        AND o.status IN ('pending', 'processing', 'queued', 'running', 'waiting_verification', 'completed', 'failed', 'cancelled')
        AND (
          o.status IN ('pending', 'processing', 'queued', 'running', 'waiting_verification')
          OR COALESCE(o.parent_order_id, o.id) IN (
            SELECT COALESCE(x.parent_order_id, x.id)
            FROM orders x
            WHERE x.bot_group_id = ${groupId}
              AND x.status IN ('pending', 'processing', 'queued', 'running', 'waiting_verification')
          )
        )
      ORDER BY COALESCE(o.parent_order_id, o.id), o.part_number ASC NULLS LAST, o.created_at ASC
    `;

    const parents = new Map();
    for (const row of q.rows) {
      const id = String(row.parent_order_id || row.id);
      if (!parents.has(id)) {
        parents.set(id, {
          pedidoId: id,
          numero: row.number || '',
          tipo: row.type || 'megas',
          quantidadeMB: 0,
          status: 'pending',
          partesTotal: Number(row.total_parts || 1),
          partesConcluidas: 0,
          criadoEm: row.created_at,
          groupId
        });
      }
      const parent = parents.get(id);
      parent.quantidadeMB += Number(row.quantity_mb || 0);
      parent.partesTotal = Math.max(parent.partesTotal, Number(row.total_parts || 1));
      if (row.status === 'completed') parent.partesConcluidas += 1;
      if (row.status === 'waiting_verification') parent.status = 'waiting_verification';
      else if (['processing', 'running'].includes(row.status) && parent.status !== 'waiting_verification') parent.status = 'processing';
      else if (row.status === 'queued' && parent.status === 'pending') parent.status = 'queued';
    }

    return json(res, 200, { ok: true, pedidos: Array.from(parents.values()) });
  } catch (e) {
    console.error('BOT PEDIDOS FILA:', e);
    return json(res, 500, { ok: false, message: 'Não foi possível consultar a fila.' });
  }
};
