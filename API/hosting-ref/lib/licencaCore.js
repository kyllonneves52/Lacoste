const { sql } = require('./db');
const crypto = require('crypto');

/**
 * Núcleo ÚNICO de aprovação/rejeição de licenças.
 * Usado pelo bot (.aprovar / .rejeitar) e pelo painel admin (/api/licenca/approve|reject),
 * para que os dois se comportem exactamente da mesma forma.
 *
 * O "ref" pode ser:
 *   - ID do pedido (LIC-20261105-505977) em QUALQUER capitalização
 *   - Android ID do aparelho (ad8e882e8d455091) → usa o pedido pendente mais recente
 */

function limparRef(ref) {
  return String(ref || '')
    .trim()
    .replace(/^[`'"*_~\s]+|[`'"*_~.,;:\s]+$/g, '');
}

async function resolverPedido(refBruto) {
  const ref = limparRef(refBruto);
  if (!ref) return null;

  // 1) Por ID do pedido (case-insensitive)
  let r = (await sql`
    SELECT * FROM license_requests WHERE UPPER(id) = UPPER(${ref}) LIMIT 1
  `).rows[0];
  if (r) return r;

  // 2) Por Android ID (case-insensitive) → pendente mais recente; senão o mais recente
  r = (await sql`
    SELECT * FROM license_requests
    WHERE LOWER(android_id) = LOWER(${ref})
    ORDER BY CASE WHEN status = 'pending' THEN 0 ELSE 1 END, requested_at DESC
    LIMIT 1
  `).rows[0];
  return r || null;
}

function limitarDias(days) {
  const n = Number(days);
  if (!Number.isFinite(n) || n < 1) return 30;
  return Math.max(1, Math.min(3650, Math.floor(n)));
}

async function aprovar(refBruto, daysIn) {
  const days = limitarDias(daysIn);
  const r = await resolverPedido(refBruto);
  if (!r) {
    return { http: 404, body: { ok: false, message: 'Pedido de licença não encontrado.' } };
  }

  if (String(r.status) === 'approved') {
    const d = (await sql`SELECT slot, token, license_expires_at FROM devices WHERE android_id = ${r.android_id} LIMIT 1`).rows[0];
    return {
      http: 200,
      body: {
        ok: true,
        status: 'approved',
        requestId: r.id,
        androidId: r.android_id,
        licenseKey: r.license_key,
        model: r.model || null,
        days: Number(r.days) || days,
        expiresAt: r.expires_at || (d && d.license_expires_at) || null,
        deviceToken: r.device_token || (d && d.token) || null,
        slot: d && d.slot != null ? Number(d.slot) : null,
        deviceRole: r.device_role || 'auto',
        message: 'Pedido já estava aprovado.'
      }
    };
  }
  if (String(r.status) === 'rejected') {
    return { http: 409, body: { ok: false, message: 'Este pedido já foi rejeitado.' } };
  }
  if (String(r.status) !== 'pending') {
    // expired / outro → permite reaprovar como se fosse novo pedido
  }

  const token = crypto.randomBytes(24).toString('hex');
  const expiresIso = new Date(Date.now() + days * 86400000).toISOString();
  const role = String(r.device_role || 'auto').toLowerCase();
  let slot = null;

  if (role === 'verification') {
    const did = `LC-${r.android_id}`;
    const ativos = Number(
      (await sql`
        SELECT COUNT(*) AS n FROM verification_devices
        WHERE license_key = ${r.license_key} AND status = 'active' AND device_id <> ${r.android_id}
      `).rows[0]?.n || 0
    );
    if (ativos >= 1) {
      return { http: 409, body: { ok: false, message: 'Este aluguel já possui um LC Verification ativo.' } };
    }
    await sql`
      INSERT INTO verification_devices (id, platform, device_id, token, status, license_key, last_seen, updated_at)
      VALUES (${did}, 'android', ${r.android_id}, ${token}, 'active', ${r.license_key}, NOW(), NOW())
      ON CONFLICT(platform, device_id) DO UPDATE SET
        token = excluded.token,
        status = 'active',
        license_key = excluded.license_key,
        last_seen = NOW(),
        updated_at = NOW()
    `;
  } else {
    // Lacoste Auto: escolhe slot livre (1 ou 2) entre dispositivos ACTIVOS do mesmo aluguel
    const usados = await sql`
      SELECT slot FROM devices
      WHERE license_key = ${r.license_key}
        AND android_id <> ${r.android_id}
        AND slot IS NOT NULL
        AND status = 'active'
        AND (license_expires_at IS NULL OR license_expires_at::timestamptz > NOW())
    `;
    const ocupados = new Set(usados.rows.map((x) => Number(x.slot)).filter((x) => x === 1 || x === 2));
    const own = (await sql`
      SELECT slot FROM devices WHERE android_id = ${r.android_id} AND license_key = ${r.license_key} LIMIT 1
    `).rows[0];
    if (own && [1, 2].includes(Number(own.slot)) && !ocupados.has(Number(own.slot))) slot = Number(own.slot);
    if (!slot) for (let i = 1; i <= 2; i++) if (!ocupados.has(i)) { slot = i; break; }
    if (!slot) {
      return { http: 409, body: { ok: false, message: 'Não há vaga de dispositivo Lacoste Auto neste aluguel (slots 1 e 2 ocupados).' } };
    }

    // Liberta o slot se estiver preso a um dispositivo inactivo/expirado (evita UNIQUE license_key+slot)
    await sql`
      UPDATE devices SET slot = NULL
      WHERE license_key = ${r.license_key} AND slot = ${slot} AND android_id <> ${r.android_id}
    `;

    await sql`
      INSERT INTO devices (
        android_id, model, status, license_request_id, license_key,
        token, device_token, license_expires_at, slot, device_role, last_seen
      )
      VALUES (
        ${r.android_id}, ${r.model || null}, 'active', ${r.id}, ${r.license_key},
        ${token}, ${token}, ${expiresIso}, ${slot}, 'transfer', NOW()
      )
      ON CONFLICT(android_id) DO UPDATE SET
        model = COALESCE(excluded.model, devices.model),
        status = 'active',
        license_request_id = excluded.license_request_id,
        license_key = excluded.license_key,
        token = excluded.token,
        device_token = excluded.device_token,
        license_expires_at = excluded.license_expires_at,
        slot = excluded.slot,
        device_role = 'transfer',
        last_seen = NOW()
    `;
  }

  // Aprova o pedido escolhido E todos os pendentes duplicados do mesmo aparelho+chave.
  // (O app consulta o status pelo seu último requestId, que pode não ser o que o gestor escolheu.)
  await sql`
    UPDATE license_requests
    SET status = 'approved',
        days = ${days},
        approved_at = NOW(),
        expires_at = ${expiresIso},
        device_token = ${token},
        rejection_reason = NULL
    WHERE id = ${r.id}
       OR (status = 'pending' AND android_id = ${r.android_id} AND license_key = ${r.license_key})
  `;

  // Confirmação real na base
  const check = (await sql`SELECT status FROM license_requests WHERE id = ${r.id} LIMIT 1`).rows[0];
  if (!check || String(check.status) !== 'approved') {
    return { http: 500, body: { ok: false, message: 'O pedido não ficou approved na base de dados. Tente de novo.' } };
  }
  if (role !== 'verification') {
    const dev = (await sql`SELECT status FROM devices WHERE android_id = ${r.android_id} LIMIT 1`).rows[0];
    if (!dev || String(dev.status) !== 'active') {
      return { http: 500, body: { ok: false, message: 'Pedido aprovado, mas o dispositivo não ficou active.' } };
    }
  }

  return {
    http: 200,
    body: {
      ok: true,
      status: 'approved',
      requestId: r.id,
      androidId: r.android_id,
      licenseKey: r.license_key,
      model: r.model || null,
      days,
      expiresAt: expiresIso,
      deviceToken: token,
      slot,
      deviceRole: role === 'verification' ? 'verification' : 'auto',
      message: `Licença aprovada: ${days} dia(s)${slot ? `, slot ${slot}` : ''}`
    }
  };
}

async function rejeitar(refBruto, motivo) {
  const reason = String(motivo || 'Rejeitado pelo gestor').trim();
  const r = await resolverPedido(refBruto);
  if (!r) return { http: 404, body: { ok: false, message: 'Pedido de licença não encontrado.' } };
  if (String(r.status) === 'approved') {
    return { http: 409, body: { ok: false, message: 'Este pedido já está aprovado; não pode ser rejeitado.' } };
  }

  await sql`
    UPDATE license_requests
    SET status = 'rejected', rejection_reason = ${reason}
    WHERE id = ${r.id}
       OR (status = 'pending' AND android_id = ${r.android_id} AND license_key = ${r.license_key})
  `;
  await sql`
    UPDATE devices SET status = 'rejected'
    WHERE android_id = ${r.android_id} AND status = 'pending'
  `;

  return { http: 200, body: { ok: true, status: 'rejected', requestId: r.id, androidId: r.android_id, reason } };
}

module.exports = { resolverPedido, aprovar, rejeitar, limparRef };
