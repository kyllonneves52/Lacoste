/**
 * Sistema de aluguer do bot Lacoste — dados em JSON local do bot.
 * Planos, saldos, comprovativos e registos NÃO vão para o servidor
 * (exceto associação dispositivo/token via API já existente).
 */
const fs = require('fs');
const path = require('path');

const DATA = path.join(__dirname, 'data');
const PATH_CFG = path.join(DATA, 'aluguel_config.json');
const PATH_PLANOS = path.join(DATA, 'aluguel_planos.json');
const PATH_SALDOS = path.join(DATA, 'saldos_aluguel.json');
const PATH_REGS = path.join(DATA, 'registos_aluguel.json');
const PATH_PENDENTES = path.join(DATA, 'aluguel_pagamentos_pendentes.json');

function ensure() {
  if (!fs.existsSync(DATA)) fs.mkdirSync(DATA, { recursive: true });
  for (const p of [PATH_CFG, PATH_PLANOS, PATH_SALDOS, PATH_REGS, PATH_PENDENTES]) {
    if (!fs.existsSync(p)) {
      const empty = p === PATH_PLANOS || p === PATH_REGS ? (p === PATH_PLANOS ? { planos: [] } : { registos: [] }) : {};
      if (p === PATH_CFG) fs.writeFileSync(p, JSON.stringify({ grupoAluguel: null, smsVerificacao: 'off' }, null, 2));
      else if (p === PATH_PLANOS) fs.writeFileSync(p, JSON.stringify({ planos: [] }, null, 2));
      else if (p === PATH_PENDENTES) fs.writeFileSync(p, JSON.stringify({ pagamentos: {} }, null, 2));
      else if (p === PATH_SALDOS) fs.writeFileSync(p, JSON.stringify({ saldos: {} }, null, 2));
      else fs.writeFileSync(p, JSON.stringify({ registos: [] }, null, 2));
    }
  }
}

function ler(p, def) {
  ensure();
  try { return JSON.parse(fs.readFileSync(p, 'utf8') || 'null') || def; } catch { return def; }
}
function gravar(p, data) {
  ensure();
  const json = JSON.stringify(data, null, 2);
  const tmp = p + '.tmp';
  try {
    fs.writeFileSync(tmp, json, { encoding: 'utf8', mode: 0o644 });
    const fd = fs.openSync(tmp, 'r+');
    try { fs.fsyncSync(fd); } finally { fs.closeSync(fd); }
    fs.renameSync(tmp, p);
    // verifica leitura imediata
    const check = fs.readFileSync(p, 'utf8');
    if (check !== json) {
      console.error('[ALUGUEL] gravar verificação falhou', p);
      fs.writeFileSync(p, json, 'utf8');
    }
    console.log('[ALUGUEL] gravado', path.basename(p), 'bytes=' + json.length);
  } catch (e) {
    console.error('[ALUGUEL] falha ao gravar', p, e.message);
    try { fs.writeFileSync(p, json, 'utf8'); } catch (e2) {
      console.error('[ALUGUEL] fallback write falhou', e2.message);
      throw e2;
    }
  }
}

function getConfig() { return ler(PATH_CFG, { grupoAluguel: null, smsVerificacao: 'off' }); }
function setConfig(patch) {
  const c = { ...getConfig(), ...patch, atualizadoEm: Date.now() };
  gravar(PATH_CFG, c);
  return c;
}

function listarPlanos() {
  const d = ler(PATH_PLANOS, { planos: [] });
  return Array.isArray(d.planos) ? d.planos.slice().sort((a, b) => a.dias - b.dias) : [];
}

function addPlano(dias, mt) {
  const d = Math.floor(Number(dias));
  const valor = Number(mt);
  if (!Number.isInteger(d) || d < 1 || d > 3650) throw new Error('Dias inválidos (1–3650).');
  if (!Number.isFinite(valor) || valor <= 0) throw new Error('Valor MT inválido.');
  const data = ler(PATH_PLANOS, { planos: [] });
  if (!Array.isArray(data.planos)) data.planos = [];
  const i = data.planos.findIndex(p => Number(p.dias) === d);
  if (i >= 0) data.planos[i] = { dias: d, mt: valor };
  else data.planos.push({ dias: d, mt: valor });
  gravar(PATH_PLANOS, data);
  return data.planos.find(p => p.dias === d);
}

function removerPlano(dias) {
  const d = Math.floor(Number(dias));
  const data = ler(PATH_PLANOS, { planos: [] });
  data.planos = (data.planos || []).filter(p => Number(p.dias) !== d);
  gravar(PATH_PLANOS, data);
  return true;
}

function lidKey(sender) {
  return String(sender || '').trim();
}

function getSaldo(lid) {
  const data = ler(PATH_SALDOS, { saldos: {} });
  const k = lidKey(lid);
  return Number(data.saldos[k]?.mt || 0);
}

function depositar(lid, mt, meta = {}) {
  const data = ler(PATH_SALDOS, { saldos: {} });
  const k = lidKey(lid);
  if (!data.saldos[k]) data.saldos[k] = { mt: 0, historico: [] };
  data.saldos[k].mt = Number(data.saldos[k].mt || 0) + Number(mt);
  data.saldos[k].historico = data.saldos[k].historico || [];
  data.saldos[k].historico.unshift({
    tipo: 'deposito',
    mt: Number(mt),
    ref: meta.ref || null,
    grupo: meta.grupo || null,
    hora: new Date().toISOString()
  });
  if (data.saldos[k].historico.length > 100) data.saldos[k].historico = data.saldos[k].historico.slice(0, 100);
  gravar(PATH_SALDOS, data);
  registo({ tipo: 'deposito', lid: k, mt: Number(mt), ...meta });
  return data.saldos[k].mt;
}

function debitar(lid, mt, meta = {}) {
  const data = ler(PATH_SALDOS, { saldos: {} });
  const k = lidKey(lid);
  const atual = Number(data.saldos[k]?.mt || 0);
  if (atual < Number(mt)) throw new Error(`Saldo insuficiente. Tens ${atual} MT.`);
  data.saldos[k].mt = atual - Number(mt);
  data.saldos[k].historico = data.saldos[k].historico || [];
  data.saldos[k].historico.unshift({
    tipo: 'saque',
    mt: Number(mt),
    grupo: meta.grupo || null,
    hora: new Date().toISOString()
  });
  gravar(PATH_SALDOS, data);
  registo({ tipo: 'saque', lid: k, mt: Number(mt), ...meta });
  return data.saldos[k].mt;
}

function registo(entry) {
  const data = ler(PATH_REGS, { registos: [] });
  data.registos = data.registos || [];
  data.registos.unshift({ ...entry, hora: entry.hora || new Date().toISOString() });
  if (data.registos.length > 2000) data.registos = data.registos.slice(0, 2000);
  gravar(PATH_REGS, data);
}

function planoPorValor(mt) {
  const planos = listarPlanos();
  return planos.find(p => Number(p.mt) === Number(mt)) || null;
}

function parseDiasValor(args) {
  // .addaluguel 1D 10MT  ou  1d 10mt
  const a = (args || []).map(String);
  let dias = null, mt = null;
  for (const x of a) {
    const mD = x.match(/^(\d+)\s*[dD]$/);
    const mM = x.match(/^(\d+(?:[.,]\d+)?)\s*(?:mt|MT|Mt|mT)?$/i);
    if (mD) dias = parseInt(mD[1], 10);
    else if (mM && mt === null) mt = parseFloat(mM[1].replace(',', '.'));
    else if (/^\d+$/.test(x) && dias === null) dias = parseInt(x, 10);
    else if (/^\d+([.,]\d+)?$/.test(x) && mt === null) mt = parseFloat(x.replace(',', '.'));
  }
  return { dias, mt };
}

function textoPlanos() {
  const planos = listarPlanos();
  if (!planos.length) return 'Nenhum plano configurado. Usa *.addaluguel 1D 10MT*';
  return planos.map(p => `• *${p.dias}D* = *${p.mt} MT*`).join('\n');
}

/**
 * Processa comprovativo no grupo de aluguer → deposita saldo.
 * Reutiliza detecção de pagamento do fluxo de MB se disponível.
 */
function normalizarReferencia(ref) {
  return String(ref || '').trim().toUpperCase().replace(/[.\s-]/g, '');
}
function referenciaJaDepositada(ref) {
  const key = normalizarReferencia(ref);
  if (!key) return false;
  const data = ler(PATH_SALDOS, { saldos: {} });
  return Object.values(data.saldos || {}).some(user =>
    (user?.historico || []).some(item => normalizarReferencia(item.ref) === key)
  );
}
function guardarPagamentoPendente(lid, valor, ref, grupo, pedidoId, expiresAt = null) {
  const key = normalizarReferencia(ref);
  if (!key) throw new Error('Referência do pagamento obrigatória para verificação SMS.');
  if (referenciaJaDepositada(ref)) return { duplicate: true, status: 'already_deposited' };
  const data = ler(PATH_PENDENTES, { pagamentos: {} });
  data.pagamentos = data.pagamentos || {};
  if (data.pagamentos[key]) return { duplicate: true, ...data.pagamentos[key] };
  const item = { key, lid: lidKey(lid), valor: Number(valor), ref: String(ref), grupo, pedidoId, status: 'pending', expiresAt, criadoEm: new Date().toISOString() };
  data.pagamentos[key] = item;
  gravar(PATH_PENDENTES, data);
  return item;
}
function listarPagamentosPendentes() {
  const data = ler(PATH_PENDENTES, { pagamentos: {} });
  return Object.values(data.pagamentos || {}).filter(x => x && x.status === 'pending');
}
function atualizarPagamentoPendente(ref, patch = {}) {
  const key = normalizarReferencia(ref);
  const data = ler(PATH_PENDENTES, { pagamentos: {} });
  data.pagamentos = data.pagamentos || {};
  if (!data.pagamentos[key]) return null;
  data.pagamentos[key] = { ...data.pagamentos[key], ...patch, atualizadoEm: new Date().toISOString() };
  gravar(PATH_PENDENTES, data);
  return data.pagamentos[key];
}
function processarPagamentoAluguel(lid, valor, ref, grupo) {
  const cfg = getConfig();
  if (!cfg.grupoAluguel || cfg.grupoAluguel !== grupo) return null;
  if (referenciaJaDepositada(ref)) return { duplicado: true, mensagem: `⚠️ A referência *${ref}* já foi depositada. O saldo não foi alterado.` };
  const novo = depositar(lid, valor, { ref, grupo, estado: 'depositado' });
  atualizarPagamentoPendente(ref, { status: 'deposited', depositedAt: new Date().toISOString() });
  return {
    depositado: valor,
    saldo: novo,
    mensagem:
      `✅ *SALDO DE ALUGUER DEPOSITADO*\n\n` +
      `💵 Valor: *${valor} MT*\n` +
      `💰 O teu saldo: *${novo} MT*\n` +
      (ref ? `📄 Ref: ${ref}\n` : '') +
      `\n📋 *Próximos passos:*\n` +
      `1. Abre o *app Lacoste Auto* e copia o *Android ID*\n` +
      `2. Adiciona o bot no *teu* grupo\n` +
      `3. Nesse grupo envia *.meuid* e copia o ID do grupo\n` +
      `4. Volta *aqui* e envia:\n` +
      `   *.sacar VALOR ANDROID_ID ID_DO_GRUPO*\n` +
      `   Ex.: .sacar 10 e0d0a8eabe77aac0 120363…@g.us\n\n` +
      `📦 Planos:\n${textoPlanos()}`
  };
}


function reservar(lid, mt, key) {
  const data = ler(PATH_SALDOS, { saldos: {}, reservas: {} });
  const k = lidKey(lid);
  data.reservas = data.reservas || {};
  if (key && data.reservas[key]) {
    return { ok: false, motivo: 'idempotent', reserva: data.reservas[key] };
  }
  const atual = Number(data.saldos[k]?.mt || 0);
  if (atual < Number(mt)) throw new Error(`Saldo insuficiente. Tens ${atual} MT.`);
  // reserva: congela valor sem debitar definitivo
  data.reservas[key || ('r'+Date.now())] = {
    lid: k, mt: Number(mt), estado: 'reservado', hora: new Date().toISOString()
  };
  // debita temporariamente para impedir double-spend
  if (!data.saldos[k]) data.saldos[k] = { mt: 0, historico: [] };
  data.saldos[k].mt = atual - Number(mt);
  data.saldos[k].historico = data.saldos[k].historico || [];
  data.saldos[k].historico.unshift({ tipo: 'reserva', mt: Number(mt), key, hora: new Date().toISOString() });
  gravar(PATH_SALDOS, data);
  return { ok: true, saldo: data.saldos[k].mt, key };
}

function confirmarReserva(key, meta = {}) {
  const data = ler(PATH_SALDOS, { saldos: {}, reservas: {} });
  data.reservas = data.reservas || {};
  const r = data.reservas[key];
  if (!r) return { ok: false, motivo: 'reserva_inexistente' };
  if (r.estado === 'confirmado') return { ok: true, idempotent: true, saldo: Number(data.saldos[r.lid]?.mt || 0) };
  r.estado = 'confirmado';
  r.confirmadoEm = new Date().toISOString();
  r.meta = meta;
  gravar(PATH_SALDOS, data);
  registo({ tipo: 'saque_confirmado', lid: r.lid, mt: r.mt, ...meta });
  return { ok: true, saldo: Number(data.saldos[r.lid]?.mt || 0) };
}

function libertarReserva(key) {
  const data = ler(PATH_SALDOS, { saldos: {}, reservas: {} });
  data.reservas = data.reservas || {};
  const r = data.reservas[key];
  if (!r || r.estado !== 'reservado') return { ok: false };
  const k = r.lid;
  if (!data.saldos[k]) data.saldos[k] = { mt: 0, historico: [] };
  data.saldos[k].mt = Number(data.saldos[k].mt || 0) + Number(r.mt);
  r.estado = 'libertado';
  r.libertadoEm = new Date().toISOString();
  data.saldos[k].historico = data.saldos[k].historico || [];
  data.saldos[k].historico.unshift({ tipo: 'reserva_libertada', mt: r.mt, key, hora: new Date().toISOString() });
  gravar(PATH_SALDOS, data);
  return { ok: true, saldo: data.saldos[k].mt };
}

module.exports = {
  ensure,
  getConfig,
  setConfig,
  listarPlanos,
  addPlano,
  removerPlano,
  getSaldo,
  depositar,
  debitar,
  reservar,
  confirmarReserva,
  libertarReserva,
  planoPorValor,
  parseDiasValor,
  textoPlanos,
  processarPagamentoAluguel,
  guardarPagamentoPendente,
  listarPagamentosPendentes,
  atualizarPagamentoPendente,
  referenciaJaDepositada,
  lidKey,
  PATH_CFG,
  PATH_PLANOS,
  PATH_SALDOS
};
