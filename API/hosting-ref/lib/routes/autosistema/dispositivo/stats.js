const { sql } = require('../../../db');
const { json } = require('../../../common');

/**
 * Estatísticas de lucro + tabela de margens para o dispositivo.
 * SQL adaptado para Turso/SQLite.
 */
module.exports = async (req, res) => {
  try {
    const aid = String(req.headers['x-android-id'] || '');
    const tok = String(req.headers['x-app-token'] || '');
    if (!aid || !tok) {
      return json(res, 403, { ok: false, message: 'Android ID e token são obrigatórios.' });
    }

    const d = (await sql`SELECT * FROM devices WHERE android_id=${aid} LIMIT 1`).rows[0];
    if (!d || !d.token || tok !== d.token || d.status !== 'active') {
      return json(res, 403, { ok: false, message: 'Dispositivo não autorizado.' });
    }

    // Garante tabela de margens (SQLite)
    try {
      await sql`
        CREATE TABLE IF NOT EXISTS profit_margins (
          android_id TEXT NOT NULL,
          quantity_mb INTEGER NOT NULL,
          lucro_mt REAL NOT NULL DEFAULT 0,
          updated_at TIMESTAMPTZ DEFAULT NOW(),
          PRIMARY KEY (android_id, quantity_mb)
        )
      `;
    } catch (e) {
      /* ignore se já existe */
    }

    // Últimos 7 dias — pedidos completed deste dispositivo
    const rows = (
      await sql`
        SELECT
          date(completed_at) AS dia,
          COUNT(*) AS qtd,
          COALESCE(SUM(quantity_mb), 0) AS total_mb,
          COALESCE(SUM(value_mt), 0) AS total_mt
        FROM orders
        WHERE device_android_id = ${aid}
          AND status = 'completed'
          AND completed_at IS NOT NULL
          AND completed_at >= CURRENT_DATE - INTERVAL '6 days'
        GROUP BY date(completed_at)
        ORDER BY dia ASC
      `
    ).rows;

    // Margens configuradas
    const margins = (
      await sql`
        SELECT quantity_mb, lucro_mt
        FROM profit_margins
        WHERE android_id = ${aid}
      `
    ).rows;

    const marginMap = {};
    for (const m of margins) {
      marginMap[Number(m.quantity_mb)] = Number(m.lucro_mt) || 0;
    }

    // Detalhe pedido a pedido para lucro preciso
    const detalhe = (
      await sql`
        SELECT quantity_mb, value_mt, date(completed_at) AS dia
        FROM orders
        WHERE device_android_id = ${aid}
          AND status = 'completed'
          AND completed_at IS NOT NULL
          AND completed_at >= CURRENT_DATE - INTERVAL '6 days'
      `
    ).rows;

    const lucroPorDia = {};
    const receitaPorDia = {};
    const qtdPorDia = {};
    for (const o of detalhe) {
      const dia = String(o.dia || '').slice(0, 10);
      if (!dia) continue;
      const mb = Number(o.quantity_mb) || 0;
      const valor = Number(o.value_mt) || 0;
      const lucroUnit = marginMap[mb];
      const lucro = lucroUnit != null ? lucroUnit : 0;
      lucroPorDia[dia] = (lucroPorDia[dia] || 0) + lucro;
      receitaPorDia[dia] = (receitaPorDia[dia] || 0) + valor;
      qtdPorDia[dia] = (qtdPorDia[dia] || 0) + 1;
    }

    // Série dos últimos 7 dias (mesmo sem vendas)
    const serie = [];
    const hoje = new Date();
    let lucroHoje = 0;
    let pedidosHoje = 0;
    let receitaHoje = 0;
    let totalLucro7 = 0;
    let totalPedidos7 = 0;
    let totalReceita7 = 0;
    let totalMb7 = 0;

    for (let i = 6; i >= 0; i--) {
      const dte = new Date(hoje);
      dte.setDate(dte.getDate() - i);
      const key = dte.toISOString().slice(0, 10);
      const label =
        String(dte.getDate()).padStart(2, '0') +
        '/' +
        String(dte.getMonth() + 1).padStart(2, '0');
      const lucro = Math.round((lucroPorDia[key] || 0) * 100) / 100;
      const receita = Math.round((receitaPorDia[key] || 0) * 100) / 100;
      const qtd = qtdPorDia[key] || 0;
      serie.push({ d: label, v: lucro, pedidos: qtd, receita });
      totalLucro7 += lucro;
      totalPedidos7 += qtd;
      totalReceita7 += receita;
      if (i === 0) {
        lucroHoje = lucro;
        pedidosHoje = qtd;
        receitaHoje = receita;
      }
    }

    for (const r of rows) {
      totalMb7 += Number(r.total_mb) || 0;
    }

    const tabelaLucro = margins
      .map((m) => ({
        mb: Number(m.quantity_mb),
        mt: Number(m.lucro_mt)
      }))
      .sort((a, b) => a.mb - b.mb);

    return json(res, 200, {
      ok: true,
      lucroHoje,
      pedidosHoje,
      receitaHoje,
      totalLucro7: Math.round(totalLucro7 * 100) / 100,
      totalPedidos7,
      totalReceita7: Math.round(totalReceita7 * 100) / 100,
      totalMb7,
      serie,
      tabelaLucro,
      message: margins.length
        ? 'Lucro calculado com as margens configuradas.'
        : 'Sem margens configuradas — lucro=0. Configure MB→MT no app.'
    });
  } catch (e) {
    console.error('stats error', e);
    return json(res, 500, { ok: false, message: e.message || String(e) });
  }
};
