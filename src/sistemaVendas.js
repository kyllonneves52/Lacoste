const fs = require("fs");

// ============================================================
// SISTEMA DE VENDAS - LACOSTE AUTO
// Fluxo: BOT -> API -> APP -> SMS -> envio -> API -> BOT
// ============================================================

const DATA = "./data";
const pathPacotes = `${DATA}/pacotes_rcbd.json`;
const pathFila = `${DATA}/fila_envios.json`;
const pathReferencias = `${DATA}/referencias.json`;
const pathComprovantes = `${DATA}/comprovantes.json`;
const pathAutomacao = `${DATA}/automacao.json`;
const pathGrupoConfig = `${DATA}/grupo_config.json`;
const pathCarteiras = `${DATA}/carteiras.json`;
const pathAntiDuplicado = `${DATA}/anti_duplicado_comprovativos.json`;

function lerAntiDuplicado() {
  try {
    if (!fs.existsSync(pathAntiDuplicado)) return { refs: {} };
    return JSON.parse(fs.readFileSync(pathAntiDuplicado, 'utf8')) || { refs: {} };
  } catch { return { refs: {} }; }
}
function guardarAntiDuplicado(dados) {
  try {
    if (!fs.existsSync(DATA)) fs.mkdirSync(DATA, { recursive: true });
    fs.writeFileSync(pathAntiDuplicado, JSON.stringify(dados, null, 2));
  } catch (e) { console.error('anti-dup save', e.message); }
}
function comprovativoJaUsado(ref) {
  const key = String(ref || '').trim().toUpperCase().replace(/[.\s-]/g, '');
  if (!key || key.length < 4) return false;
  const d = lerAntiDuplicado();
  return !!(d.refs && d.refs[key]);
}
function registarComprovativoUsado(ref, meta = {}) {
  const key = String(ref || '').trim().toUpperCase().replace(/[.\s-]/g, '');
  if (!key || key.length < 4) return;
  const d = lerAntiDuplicado();
  if (!d.refs) d.refs = {};
  if (!d.registos) d.registos = [];
  if (d.refs[key]) return; // já existe — anti-duplicado
  const entry = {
    ref: String(ref),
    lid: meta.lid || meta.sender || null,
    numero: meta.numero || null,
    valor: meta.valor || null,
    grupo: meta.grupo || meta.groupId || null,
    hora: new Date().toISOString(),
    estado: meta.estado || 'usado',
    idTransacao: key
  };
  d.refs[key] = entry;
  d.registos.unshift(entry);
  if (d.registos.length > 5000) d.registos = d.registos.slice(0, 5000);
  const keys = Object.keys(d.refs);
  if (keys.length > 5000) {
    keys.slice(0, keys.length - 5000).forEach(k => delete d.refs[k]);
  }
  guardarAntiDuplicado(d);
  // espelho em ficheiro especializado anti-roubo
  try {
    const pathAr = require('path').join(DATA, 'anti_roubo_comprovativos.json');
    let ar = { registos: [] };
    if (fs.existsSync(pathAr)) {
      try { ar = JSON.parse(fs.readFileSync(pathAr, 'utf8') || '{}'); } catch (_) {}
    }
    if (!Array.isArray(ar.registos)) ar.registos = [];
    ar.registos.unshift(entry);
    if (ar.registos.length > 3000) ar.registos = ar.registos.slice(0, 3000);
    fs.writeFileSync(pathAr, JSON.stringify(ar, null, 2));
  } catch (e) { console.error('anti-roubo mirror', e.message); }
}



// MESMO ficheiro e estrutura que o .compra do comandos.js
const pathCompras = "./config/compras.json";

function getMozDateOnly() {
  const now = new Date();
  const utc = now.getTime() + now.getTimezoneOffset() * 60000;
  const moz = new Date(utc + 2 * 3600000);
  return moz.toISOString().split("T")[0];
}
function getMozTimeISOString() {
  const now = new Date();
  const utc = now.getTime() + now.getTimezoneOffset() * 60000;
  const moz = new Date(utc + 2 * 3600000);
  return moz.toISOString();
}
function formatarGB(mb) {
  mb = Number(mb) || 0;
  if (mb >= 1024) return (mb / 1024).toFixed(2) + "GB";
  return mb + "MB";
}

/**
 * Registo central de compras — idêntico ao registrarCompraNoSistema de comandos.js
 * Grava sempre em ./config/compras.json (o mesmo JSON do .compra / .picos).
 * Megashoje = nº de compras hoje | MegashojeMB = MB vendidos hoje (para total do dia)
 */
function registrarCompraNoSistemaVendas(from, numeroComprador, quantidadeStr, unidadeForcada = null) {
  if (!from || !from.endsWith("@g.us")) {
    throw new Error("Compra automática só pode ser registrada em grupos.");
  }

  const textoQuantidade = String(quantidadeStr || "").trim();
  const match = textoQuantidade.match(/^([\d.,]+)\s*(mb|gb|saldo)$/i);
  if (!match) {
    throw new Error(`Quantidade inválida: ${textoQuantidade}`);
  }

  const valor = parseFloat(match[1].replace(",", "."));
  const unidade = (unidadeForcada || match[2]).toLowerCase();

  if (!["mb", "gb", "saldo"].includes(unidade) || !Number.isFinite(valor)) {
    throw new Error("Tipo ou quantidade de compra inválido.");
  }

  let quantidadeMB = 0;
  if (unidade === "mb") quantidadeMB = Math.round(valor);
  else if (unidade === "gb") quantidadeMB = Math.round(valor * 1024);
  else quantidadeMB = Math.round(valor);

  let compras = {};
  if (fs.existsSync(pathCompras)) {
    compras = JSON.parse(fs.readFileSync(pathCompras, "utf-8") || "{}");
  }

  // Reset global de "hoje" quando muda o dia (igual comandos.js)
  const hoje = getMozDateOnly();
  if (!compras._dataAtual) {
    compras._dataAtual = hoje;
  } else if (compras._dataAtual !== hoje) {
    for (const grupo in compras) {
      if (grupo === "_dataAtual") continue;
      if (!compras[grupo] || typeof compras[grupo] !== "object") continue;
      for (const user in compras[grupo]) {
        if (!compras[grupo][user]) continue;
        compras[grupo][user].Megashoje = 0;
        compras[grupo][user].Saldohoje = 0;
        compras[grupo][user].MegashojeMB = 0;
      }
    }
    compras._dataAtual = hoje;
  }

  // NÃO converter @lid em número (evita menção errada tipo +43...)
  function jidMencaoCompra(valor) {
    const texto = String(valor || "").trim();
    if (!texto) return "";
    if (texto.includes("@lid") || texto.includes("@s.whatsapp.net") || texto.includes("@c.us")) {
      return texto.split(":")[0];
    }
    return "";
  }

  function normalizarNumeroComprador(valor) {
    const texto = String(valor || "").trim();
    if (texto.includes("@lid")) return "";
    const jid = texto.includes("@") ? texto.split("@")[0] : texto;
    let n = jid.replace(/\D/g, "");
    if (n.startsWith("258") && n.length >= 11) n = n.slice(3);
    if (n.startsWith("0") && n.length >= 10) n = n.slice(1);
    if (/^8[4-7]\d{7}$/.test(n)) return n;
    return n;
  }

  const mentionReal = jidMencaoCompra(numeroComprador);
  const numeroCanonico = normalizarNumeroComprador(numeroComprador);
  const userKey =
    mentionReal ||
    (numeroCanonico ? `${numeroCanonico}@s.whatsapp.net` : String(numeroComprador));

  if (!compras[from]) compras[from] = {};
  if (!compras[from][userKey]) {
    compras[from][userKey] = {
      Megas: 0,
      Megashoje: 0,
      MegashojeMB: 0,
      Saldo: 0,
      Saldohoje: 0,
      comprasTotal: 0,
      data: getMozTimeISOString()
    };
  }

  const user = compras[from][userKey];
  if (!Number.isFinite(Number(user.MegashojeMB))) user.MegashojeMB = 0;
  if (!Number.isFinite(Number(user.comprasTotal))) user.comprasTotal = 0;

  const ultimaData = user.data ? String(user.data).split("T")[0] : null;
  const novoDia = hoje !== ultimaData;

  if (novoDia) {
    user.Megashoje = 0;
    user.Saldohoje = 0;
    user.MegashojeMB = 0;
  }

  user.comprasTotal += 1;

  if (unidade === "mb" || unidade === "gb") {
    user.Megas = (Number(user.Megas) || 0) + quantidadeMB;
    user.Megashoje = novoDia ? 1 : (Number(user.Megashoje) || 0) + 1;
    user.MegashojeMB = novoDia ? quantidadeMB : (Number(user.MegashojeMB) || 0) + quantidadeMB;
  } else {
    user.Saldo = (Number(user.Saldo) || 0) + quantidadeMB;
    user.Saldohoje = novoDia ? 1 : (Number(user.Saldohoje) || 0) + 1;
  }

  user.data = getMozTimeISOString();
  fs.writeFileSync(pathCompras, JSON.stringify(compras, null, 2));

  const comprasHoje = unidade === "saldo" ? user.Saldohoje : user.Megashoje;
  const totalCompradoUser =
    unidade === "saldo" ? user.Saldo + "Saldo" : user.Megas + "MB";

  const ranking = Object.entries(compras[from])
    .filter(([, dados]) => dados && typeof dados === "object")
    .sort((a, b) => {
      const totalA = unidade === "saldo" ? a[1].Saldo : a[1].Megas;
      const totalB = unidade === "saldo" ? b[1].Saldo : b[1].Megas;
      return (Number(totalB) || 0) - (Number(totalA) || 0);
    });

  const posicao = ranking.findIndex(([id]) => id === userKey) + 1;
  const maiorCompradorTotal = ranking.length
    ? Number(ranking[0][1][unidade === "saldo" ? "Saldo" : "Megas"]) || 0
    : 0;

  const compradoresHoje = Object.values(compras[from]).filter(
    (d) => d && typeof d === "object" && (Number(d.Megashoje) > 0 || Number(d.Saldohoje) > 0)
  ).length;

  const totalMBHojeGrupo = Object.values(compras[from]).reduce(
    (acc, d) => acc + (Number(d && d.MegashojeMB) || 0),
    0
  );

  return {
    texto: "",
    mentionJid: userKey,
    numeroComprador: userKey,
    quantidadeMB,
    unidade,
    comprasHoje,
    posicao,
    totalCompradoUser,
    maiorCompradorTotal,
    dadosUser: user,
    totalGrupo: Object.keys(compras[from]).length,
    compradoresHoje,
    totalMBHojeGrupo,
    megasHojeUser: Number(user.MegashojeMB) || 0
  };
}

const LIMITE_MB = 10240;
const TEMPO_ENTRE_PARTES = 22000;
const TEMPO_CACHE = 300000;
const MAX_TENTATIVAS = 3;

// O APP usa 35 segundos para verificar o SMS.
// O BOT NÃO usa 35 segundos como timeout.
// O BOT continua consultando a API até completed ou failed.
const INTERVALO_STATUS_PEDIDO = 5000;

// URL FIXA OFICIAL DA API LACOSTE AUTO.
// Não depende de variáveis do painel: LACOSTE_API_URL vazia nunca desativa a API.
// Para mudar o servidor no futuro, alterar esta constante no código.
const API_URL = "http://fi19.bot-hosting.cloud:25544";
// Fallback opcional; não substitui nem apaga a URL fixa acima.
const API_IP_FALLBACK = String(process.env.LACOSTE_API_IP_FALLBACK || process.env.API_IP_FALLBACK || "").trim().replace(/\/$/, "");
// A ordem é igual à API: LACOSTE_BOT_TOKEN -> BOT_TOKEN -> fallback legado.
const API_TOKEN = String(process.env.LACOSTE_BOT_TOKEN || process.env.BOT_TOKEN || process.env.LACOSTE_API_TOKEN || "lacoste_bot_kyllon_2026_xyz_789");
const API_ATIVA = Boolean((API_URL || API_IP_FALLBACK) && API_TOKEN);
const API_TIMEOUT_MS = Math.max(10000, Math.min(45000, Number(process.env.LACOSTE_API_TIMEOUT_MS) || 30000));
console.log(`[LACOSTE API] URL fixa: ${API_URL}`);

function erroRedeAPI(error, url) {
    const cause = error && error.cause ? error.cause : error;
    const code = String(cause?.code || error?.code || "");
    const name = String(cause?.name || error?.name || "");
    const message = String(cause?.message || error?.message || "erro de rede desconhecido");
    const host = cause?.hostname || cause?.host || "";
    const port = cause?.port ? `:${cause.port}` : "";
    let diagnosis = "falha de ligação";
    if (code === "ENOTFOUND" || code === "EAI_AGAIN") diagnosis = "DNS não conseguiu resolver o domínio";
    else if (code === "ECONNREFUSED") diagnosis = "ligação recusada: não há serviço a escutar nessa porta ou a porta está bloqueada";
    else if (code === "ETIMEDOUT" || name === "AbortError" || /timeout|aborted/i.test(message)) diagnosis = "tempo de ligação esgotado";
    else if (code === "EHOSTUNREACH" || code === "ENETUNREACH") diagnosis = "host/rede inacessível";
    else if (code.startsWith("ERR_TLS") || /certificate|tls|ssl/i.test(message)) diagnosis = "falha TLS/certificado ou protocolo HTTP/HTTPS incorreto";
    const errnoText = Number.isFinite(Number(cause?.errno)) ? ` (errno numérico ${cause.errno})` : "";
    const hostText = host ? `; destino ${host}${port}` : "";
    return `Falha de rede em ${url}: ${diagnosis}${code ? ` [${code}]` : ""}${errnoText}${hostText}. ${message}`;
}

async function fetchComTimeout(url, options = {}) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), API_TIMEOUT_MS);
    try {
        return await fetch(url, { ...options, signal: controller.signal });
    } catch (error) {
        throw new Error(erroRedeAPI(error, url));
    } finally {
        clearTimeout(timer);
    }
}


function numeroDoSender(sender) {
    return String(sender || "");
}

// ============================================================
// JSON / ARQUIVOS
// ============================================================

function garantirData() {
    if (!fs.existsSync(DATA)) {
        fs.mkdirSync(DATA, { recursive: true });
    }
}

function lerJSON(caminho, padrao) {
    try {
        garantirData();

        if (!fs.existsSync(caminho)) {
            fs.writeFileSync(
                caminho,
                JSON.stringify(padrao, null, 2)
            );
            return padrao;
        }

        const texto = fs.readFileSync(caminho, "utf8");

        if (!texto.trim()) {
            return padrao;
        }

        return JSON.parse(texto);

    } catch (erro) {
        console.log(
            "ERRO JSON:",
            caminho,
            erro.message
        );

        return padrao;
    }
}

function salvarJSON(caminho, dados) {
    try {
        garantirData();

        const temporario = `${caminho}.tmp`;

        fs.writeFileSync(
            temporario,
            JSON.stringify(dados, null, 2)
        );

        fs.renameSync(
            temporario,
            caminho
        );

    } catch (erro) {
        console.log(
            "ERRO AO SALVAR:",
            caminho,
            erro.message
        );
    }
}

// ============================================================
// API LACOSTE AUTO
// ============================================================

async function fetchJsonComTimeout(url, options = {}, timeoutMs = API_TIMEOUT_MS) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
        const response = await fetch(url, { ...options, signal: controller.signal });
        // O timeout fica ativo até o corpo inteiro ser lido. Antes, só cobria os headers.
        const raw = await response.text();
        let data = {};
        if (raw) { try { data = JSON.parse(raw); } catch { data = { message: raw.slice(0, 500) }; } }
        return { response, data };
    } catch (error) {
        throw new Error(erroRedeAPI(error, url));
    } finally {
        clearTimeout(timer);
    }
}

const API_RETRY_SAFE_PATHS = new Set([
    '/api/bot/pedido/status', '/api/bot/pedidos/fila', '/api/bot/grupo/config',
    '/api/bot/grupo/dispositivo/status',
    '/api/bot/grupo/dispositivo/associarsms/status',
    '/api/bot/aluguel/pagamento/status', '/api/bot/logs/consulta'
]);


const path = require("path");
const DEVICE_REG_PATH = path.join(__dirname, "data", "dispositivos_registos.json");
function carregarRegistosDispositivos() {
  try {
    const raw = require("fs").readFileSync(DEVICE_REG_PATH, "utf8");
    return JSON.parse(raw || "{}") || {};
  } catch { return { dispositivos: {} }; }
}
function guardarRegistosDispositivos(data) {
  try {
    const fs = require("fs");
    const dir = path.dirname(DEVICE_REG_PATH);
    if (!fs.existsSync(dir)) fs.mkdirSync(dir, { recursive: true });
    const tmp = DEVICE_REG_PATH + ".tmp";
    const json = JSON.stringify(data, null, 2);
    fs.writeFileSync(tmp, json);
    fs.renameSync(tmp, DEVICE_REG_PATH);
  } catch (e) { console.error("[DEVICE REG]", e.message); }
}
/** Regista marca/modelo e devolve número de ordem estável (1,2,3…). */
function registoDispositivoMarca(androidId, manufacturer, model) {
  const id = String(androidId || "").trim();
  if (!id) return null;
  const data = carregarRegistosDispositivos();
  data.dispositivos = data.dispositivos || {};
  if (!data.dispositivos[id]) {
    const usados = Object.values(data.dispositivos).map(d => Number(d.ordem) || 0);
    const ordem = (usados.length ? Math.max(...usados) : 0) + 1;
    data.dispositivos[id] = {
      id,
      manufacturer: String(manufacturer || "").trim() || "Desconhecido",
      model: String(model || "").trim() || "",
      ordem,
      criadoEm: new Date().toISOString()
    };
    guardarRegistosDispositivos(data);
  } else if (manufacturer || model) {
    if (manufacturer) data.dispositivos[id].manufacturer = String(manufacturer).trim();
    if (model) data.dispositivos[id].model = String(model).trim();
    data.dispositivos[id].atualizadoEm = new Date().toISOString();
    guardarRegistosDispositivos(data);
  }
  return data.dispositivos[id];
}
function linhaDispositivoMsg(androidId) {
  const data = carregarRegistosDispositivos();
  const d = (data.dispositivos || {})[String(androidId || "")];
  if (!d) return "";
  const marca = (d.manufacturer || "Dispositivo").split(/\s+/)[0];
  return `📲 *Dispositivo: ${marca} (${d.ordem})*`;
}

async function apiPost(path, body) {
    const urls = [...new Set([API_URL, API_IP_FALLBACK].filter(Boolean))];
    if (!API_TOKEN) throw new Error("BOT_TOKEN/LACOSTE_BOT_TOKEN não configurado no bot.");
    if (!urls.length) throw new Error("URL fixa da API LACOSTE AUTO não disponível no código.");

    const networkFailures = [];
    const attempts = API_RETRY_SAFE_PATHS.has(path) ? 2 : 1;
    for (const base of urls) {
        for (let attempt = 1; attempt <= attempts; attempt++) {
            let response, data;
            try {
                ({ response, data } = await fetchJsonComTimeout(base + path, {
                    method: "POST",
                    headers: { "Content-Type": "application/json", "X-Bot-Token": API_TOKEN },
                    body: JSON.stringify(body || {})
                }));
            } catch (error) {
                networkFailures.push(error?.message || String(error));
                if (attempt < attempts) { await esperar(700 * attempt); continue; }
                break;
            }
            if (!response.ok || data.ok === false) {
                const message = data.message || data.error || `Servidor HTTP ${response.status}`;
                if (response.status === 401 || response.status === 403) {
                    throw new Error(`A API respondeu, mas recusou a autenticação na rota ${path}: HTTP ${response.status}: ${message}.`);
                }
                throw new Error(`A API respondeu em ${base}, mas a rota ${path} falhou: HTTP ${response.status}: ${message}`);
            }
            return data;
        }
    }
    throw new Error(`Não foi possível contactar a API na rota ${path}.\n${networkFailures.map((failure, index) => `${index + 1}. ${failure}`).join("\n")}\nA rota existe no código; esta falha ocorreu antes de receber uma resposta HTTP válida.`);
}

async function registarEventoPedido(pedidoId, groupId, stage, message, level='info', detail={}) {
    if (!pedidoId || !API_ATIVA) return;
    try { await apiPost('/api/bot/trace/event', { pedidoId, groupId, stage, message, level, detail }); }
    catch (e) { console.warn('[LACOSTE TRACE] Evento não confirmado pela API:', e.message); }
}

async function testarConexaoAPI() {
    const urls = [...new Set([API_URL, API_IP_FALLBACK].filter(Boolean))];
    if (!urls.length) throw new Error("URL fixa da API LACOSTE AUTO não disponível no código.");
    const failures = [];
    for (const base of urls) {
        try {
            const health = await fetchJsonComTimeout(base + "/health", { method: "GET", headers: { "Accept": "application/json" } });
            const data = health.data;
            if (!health.response.ok || data.ok === false) throw new Error(`Health HTTP ${health.response.status}: ${data.message || data.database || "API não saudável"}`);
            const authCheck = await fetchJsonComTimeout(base + "/api/bot/pedidos/fila", {
                method: "POST", headers: { "Content-Type": "application/json", "X-Bot-Token": API_TOKEN }, body: JSON.stringify({})
            });
            if (!authCheck.response.ok || authCheck.data.ok === false) {
                const reason = authCheck.data.message || authCheck.data.error || `HTTP ${authCheck.response.status}`;
                throw new Error(`Rota /api/bot/pedidos/fila respondeu HTTP ${authCheck.response.status}: ${reason}`);
            }
            return { ok: true, url: base, database: data.database || "unknown", botAuth: true };
        } catch (error) {
            failures.push(`${base}: ${error?.message || String(error)}`);
        }
    }
    throw new Error(`Diagnóstico da API falhou em todos os endereços:\n${failures.map((failure, index) => `${index + 1}. ${failure}`).join("\n")}`);
}

function carregarGrupoConfig(groupId) {
    const dados = lerJSON(pathGrupoConfig, {});
    const c = dados[groupId] || {};
    return { smsVerificationActive: c.smsVerificationActive === true, smsProvider: c.smsProvider || "all", simPreference: Number(c.simPreference || 0), silencio: c.silencio === true };
}
function salvarGrupoConfig(groupId, config) { const dados=lerJSON(pathGrupoConfig,{}); dados[groupId]={...carregarGrupoConfig(groupId),...config,atualizadoEm:Date.now()}; salvarJSON(pathGrupoConfig,dados); return dados[groupId]; }
async function configurarGrupoServidor(groupId, config) { return apiPost("/api/bot/grupo/config", {groupId,...config}); }
function tipoPagamentoComprovativo(body) { const t=String(body||"").toLowerCase(); if(/\bconfirmado\s+[a-z0-9.]+/.test(t)) return "vodacom"; if(/id\s+da\s+transacao\s+[a-z0-9.]+/.test(t)) return "emola"; return null; }
async function comandoConfig(sock, data, args) {
    const from = data.from;
    if (!from || !from.endsWith("@g.us")) {
        await sock.sendMessage(from, { text: "Use este comando dentro do grupo." });
        return true;
    }
    if (!await isAdmin(sock, from, data.sender)) {
        await sock.sendMessage(from, { text: "Sem permissão. Só administradores do grupo." });
        return true;
    }

    const sub = String(args[0] || "").toLowerCase();
    const valor = String(args[1] || "").toLowerCase();
    const atual = carregarGrupoConfig(from);
    let proxima = { ...atual };

    if (sub === "aluguel") {
        const aluguel = require('./sistemaAluguel');
        const cfgAluguel = aluguel.getConfig();
        if (valor === 'on' || valor === 'ligado' || valor === 'ativo') {
            if (cfgAluguel.grupoAluguel && cfgAluguel.grupoAluguel !== from) {
                await sock.sendMessage(from, { text: `⚠️ O modo aluguel já está ativo noutro grupo. Desativa primeiro com .config aluguel off nesse grupo.` });
                return true;
            }
            aluguel.setConfig({ grupoAluguel: from });
            await sock.sendMessage(from, { text: '🏠 *MODO ALUGUEL ATIVADO NESTE GRUPO*\n\nComprovativos recebidos aqui serão tratados exclusivamente como pagamentos de aluguer. Não serão criados pedidos de MB.\n\nPara voltar às vendas normais: *.config aluguel off*.' });
            return true;
        }
        if (valor === 'off' || valor === 'desligado' || valor === 'inativo') {
            if (cfgAluguel.grupoAluguel === from) aluguel.setConfig({ grupoAluguel: null, smsVerificacao: 'off' });
            await sock.sendMessage(from, { text: '✅ *MODO ALUGUEL DESATIVADO*\n\nOs comprovativos deste grupo voltam a seguir o fluxo normal de vendas/MB, conforme a configuração de SMS do grupo.' });
            return true;
        }
        await sock.sendMessage(from, { text: 'Use *.config aluguel on* para marcar este grupo como aluguer ou *.config aluguel off* para voltar às vendas normais.' });
        return true;
    }

    if (sub === "sim") {
        if (!["1", "2", "auto", "automatico", "automático"].includes(valor)) {
            await sock.sendMessage(from, { text: "Use .config sim auto, .config sim1 ou .config sim2" });
            return true;
        }
        proxima.simPreference = ["auto", "automatico", "automático"].includes(valor) ? 0 : Number(valor);
    } else if (sub === "sms") {
        const map = { on: "all", ligado: "all", ativo: "all", voda: "vodacom", vodacom: "vodacom", mpesa: "vodacom", mov: "emola", movitel: "emola", emola: "emola", "e-mola": "emola", todos: "all", all: "all", off: "off", desligado: "off" };
        if (!(valor in map)) {
            await sock.sendMessage(from, { text: "Use .config sms on / voda / mov / emola / todos / off" });
            return true;
        }
        const provider = map[valor];
        proxima.smsVerificationActive = provider !== "off";
        proxima.smsProvider = provider === "off" ? "off" : provider;
    } else if (sub === "silencio" || sub === "silêncio") {
        if (["on", "ligado", "1", "true", "sim"].includes(valor)) {
            proxima.silencio = true;
        } else if (["off", "desligado", "0", "false", "nao", "não"].includes(valor)) {
            proxima.silencio = false;
        } else {
            await sock.sendMessage(from, { text: "Use *.config silencio on* ou *.config silencio off*\n\nCom silêncio ligado, comprovativos do provedor errado são ignorados sem aviso no grupo." });
            return true;
        }
    } else {
        await sock.sendMessage(from, { text: "Use .config sim auto|1|2, .config sms voda|mov|emola|todos|off, .config silencio on|off ou .config aluguel on|off" });
        return true;
    }

    // Primeiro confirmar na API. Só depois gravar localmente para não deixar
    // bot e servidor com configurações diferentes quando a rede estiver em baixo.
    let confirmacaoServidor;
    try {
        confirmacaoServidor = await configurarGrupoServidor(from, proxima);
        if (!confirmacaoServidor || confirmacaoServidor.ok === false) {
            throw new Error(confirmacaoServidor?.message || "A API não confirmou a gravação.");
        }
    } catch (error) {
        await sock.sendMessage(from, {
            text: `⚠️ *CONFIGURAÇÃO NÃO ALTERADA*\n\nO bot não conseguiu confirmar a gravação na API. A configuração local anterior foi mantida para evitar divergência.\n\n${error.message}\n\nExecuta .apistatus para ver o diagnóstico completo.`
        });
        return true;
    }

    const cfg = salvarGrupoConfig(from, proxima);
    try {
        const aluguel = require("./sistemaAluguel");
        if (aluguel.getConfig().grupoAluguel === from && sub === "sms") {
            aluguel.setConfig({ smsVerificacao: cfg.smsVerificationActive ? "on" : "off" });
        }
    } catch (_) {}

    const avisoSms = cfg.smsVerificationActive && confirmacaoServidor?.smsDeviceBound === false
        ? "\n\n⚠️ Falta registar o dispositivo SMS no app. A verificação fica ligada, mas os pagamentos não serão libertados até o dispositivo SMS estar associado."
        : "";
    await sock.sendMessage(from, {
        text: `⚙️ *CONFIGURAÇÃO ATUALIZADA E CONFIRMADA PELA API*\n\n📡 Envio de MB: *${cfg.simPreference ? `SIM ${cfg.simPreference}` : "automático inteligente"}*\n🔐 LC Verification: *${cfg.smsVerificationActive ? cfg.smsProvider : "desativado"}*${avisoSms}`
    });
    return true;
}


async function criarPedidoServidor(payload) {

    const body = { ...payload };
    if(body.groupId){
        const cfg=carregarGrupoConfig(body.groupId)||{};
        body.smsVerificationActive=cfg.smsVerificationActive === true;
        body.smsProvider=cfg.smsVerificationActive === true ? cfg.smsProvider : "off";
        let sim=Number(body.simPreference ?? cfg.simPreference ?? 1);
        if(sim!==1 && sim!==2) sim=1;
        body.simPreference=sim;
    } else {
        let sim=Number(body.simPreference ?? 1);
        if(sim!==1 && sim!==2) sim=1;
        body.simPreference=sim;
    }

    delete body.androidId;

    return apiPost(
        "/api/bot/pedido/criar",
        body
    );
}

async function consultarPedidoServidor(
    pedidoId,
    groupId
) {
    return apiPost(
        "/api/bot/pedido/status",
        {
            pedidoId,
            groupId
        }
    );
}

async function listarFilaServidor(groupId) { return apiPost("/api/bot/pedidos/fila", { groupId }); }
async function cancelarPedidoServidor(pedidoId, groupId) { return apiPost("/api/bot/pedido/cancelar", { pedidoId, groupId }); }

async function associarDispositivoGrupo(
    groupId,
    androidId,
    days = 7,
    sim = null
) {
    const body = {
        groupId,
        androidId,
        days
    };
    if (sim === 1 || sim === 2) body.sim = sim;
    const r = await apiPost(
        "/api/bot/grupo/dispositivo/associar",
        body
    );
    // Persistência local da associação (fallback se API reiniciar e DB ok)
    if (r && (r.ok || r.androidId)) {
        try {
            const cfg = carregarGrupoConfig(groupId);
            salvarGrupoConfig(groupId, {
                ...cfg,
                androidId: r.androidId || androidId,
                simPreference: (sim === 1 || sim === 2) ? sim : (cfg.simPreference || 1),
                associadoEm: Date.now()
            });
        } catch (_) {}
    }
    return r;
}

async function associarSmsGrupo(groupId, mbAndroidId, smsAndroidId, days = null) {
    const body = { groupId, mbAndroidId, smsAndroidId };
    if (days != null && Number.isFinite(Number(days)) && Number(days) >= 1) {
        body.days = Math.max(1, Math.min(3650, Math.floor(Number(days))));
    }
    return apiPost('/api/bot/grupo/dispositivo/associarsms', body);
}

async function associarDispositivoApenas(groupId, androidId) {
    // Só associa o Android ID ao grupo se já tiver dias ativos. Não gera token nem dias novos.
    const body = { groupId, androidId, onlyAssociate: true };
    const r = await apiPost("/api/bot/grupo/dispositivo/associar", body);
    if (r && (r.ok || r.androidId)) {
        try {
            const cfg = carregarGrupoConfig(groupId);
            salvarGrupoConfig(groupId, {
                ...cfg,
                androidId: r.androidId || androidId,
                associadoEm: Date.now()
            });
        } catch (_) {}
    }
    return r;
}

async function statusAssociacaoSmsGrupo(groupId) {
    return apiPost('/api/bot/grupo/dispositivo/associarsms/status', { groupId });
}

async function statusDispositivoGrupo(groupId) {
    const r = await apiPost(
        "/api/bot/grupo/dispositivo/status",
        {
            groupId
        }
    );
    // Normalizar resposta da API (registado/grupo OU associado/dispositivo)
    if (r && typeof r === 'object') {
        if (r.registado === undefined && r.associado !== undefined) {
            r.registado = !!r.associado;
        }
        if (!r.grupo && r.dispositivo) {
            const d = r.dispositivo;
            r.grupo = {
                group_id: d.group_id,
                android_id: d.android_id || d.device_id,
                device_id: d.device_id,
                name: d.name,
                status: d.status,
                slot: d.slot,
                last_seen: d.last_seen,
                license_expires_at: d.license_expires_at,
                push_configurado: d.push_configurado,
                sim: d.sim
            };
        }
        // Fallback: associação local se API não devolver
        if (!r.registado) {
            try {
                const cfg = carregarGrupoConfig(groupId);
                if (cfg && cfg.androidId) {
                    r.registado = true;
                    r.associado = true;
                    r.grupo = r.grupo || {
                        android_id: cfg.androidId,
                        sim: cfg.simPreference || 1,
                        status: 'local'
                    };
                }
            } catch (_) {}
        }
    }
    return r;
}

async function removerDispositivoGrupo(groupId) {
    return apiPost(
        "/api/bot/grupo/dispositivo/remover",
        {
            groupId
        }
    );
}


async function listarDispositivosGestao() {
    return apiPost("/api/bot/dispositivos/listar", {});
}

async function listarLicencasGestao() {
    return apiPost("/api/bot/licencas/listar", {});
}

async function aprovarLicencaGestao(requestId, days = 30) {
    return apiPost("/api/bot/licenca/aprovar", {
        requestId,
        days
    });
}

async function rejeitarLicencaGestao(requestId, reason = "Rejeitado pelo gestor") {
    return apiPost("/api/bot/licenca/rejeitar", {
        requestId,
        reason
    });
}

async function ajustarDiasDispositivo(androidId, days, mode = 'add') {
    return apiPost('/api/bot/licenca/ajustar-dias', { androidId, days, mode });
}

async function listarGruposDispositivosGestao() {
    return apiPost("/api/bot/grupos/dispositivos", {});
}


// ============================================================
// ACOMPANHAMENTO DO PEDIDO
// ============================================================

function esperar(ms) {
    return new Promise(resolve => {
        setTimeout(resolve, ms);
    });
}

function pedidoJaFinalizado(id) {

    global.pedidosFinalizados =
        global.pedidosFinalizados || {};

    return !!global.pedidosFinalizados[id];
}

function marcarPedidoFinalizado(id) {

    global.pedidosFinalizados =
        global.pedidosFinalizados || {};

    global.pedidosFinalizados[id] =
        Date.now();

    const agora = Date.now();

    for (
        const [k, v]
        of Object.entries(global.pedidosFinalizados)
    ) {
        if (
            agora - Number(v) >
            3600000
        ) {
            delete global.pedidosFinalizados[k];
        }
    }
}

async function acompanharPedidoServidor(
    sock,
    dados
) {

    const pedidoId =
        String(dados.pedidoId || "").trim();

    const from = dados.from;

    if (!pedidoId || !API_ATIVA) {
        return;
    }

    if (pedidoJaFinalizado(pedidoId)) {
        return;
    }

    console.log(
        "ACOMPANHANDO PEDIDO:",
        pedidoId
    );

    const maxTentativas = 120; // ~10 min se INTERVALO ~5s
    let tentativas = 0;

    while (true) {
        tentativas++;
        if (tentativas > maxTentativas) {
            await enviarMensagem(from, {
                text: [
                    "⏱️ *TEMPO LIMITE DO PEDIDO*",
                    "",
                    `🆔 *Pedido:* ${pedidoId}`,
                    "",
                    "O dispositivo não devolveu resultado a tempo.",
                    "Verifica se o app está online, com automação ativa e Acessibilidade ligada.",
                    "O pedido não será repetido automaticamente."
                ].join("\n")
            });
            marcarPedidoFinalizado(pedidoId);
            return;
        }

        try {

            const r =
                await consultarPedidoServidor(
                    pedidoId,
                    from
                );

            const pedido =
                r.pedido || {};

            const status =
                String(
                    pedido.status || ""
                ).toLowerCase();

            // Quando o SMS da operadora valida o pagamento, a API liberta
            // o pedido para a fila. Avisar o grupo uma única vez antes da
            // conclusão da transferência.
            
            // Aviso aos ~5 minutos se ainda à espera de SMS
            if (dados.aguardandoSMS === true && !dados.aviso5min && status === "waiting_verification") {
                const started = Number(dados.aguardandoDesde || dados.startedAt || 0) || 0;
                const elapsed = started ? (Date.now() - started) : (tentativas * (typeof INTERVALO_STATUS_PEDIDO === "number" ? INTERVALO_STATUS_PEDIDO : 5000));
                if (elapsed >= 5 * 60 * 1000) {
                    dados.aviso5min = true;
                    await enviarMensagem(from, {
                        text: `⏳ *AINDA À ESPERA DO SMS*\n\n📄 Ref: *${dados.referencia || dados.pagamentoId || "N/D"}*\n💵 Valor: *${dados.valorPagamento || "N/D"} MT*\n🆔 Pedido: *${pedidoId}*\n\nPassaram ~5 minutos sem o SMS da operadora no celular verificador.\nConfirma que o pagamento foi para o número correcto e que o app SMS está activo.`
                    });
                }
            }

            if (dados.aguardandoSMS === true && !dados.smsConfirmadoAvisado
                && status && status !== "waiting_verification"
                && status !== "failed" && status !== "cancelled") {
                dados.smsConfirmadoAvisado = true;
                await enviarMensagem(from, {
                    text: `✅ *PAGAMENTO VERIFICADO*\n\n📄 *Ref:* ${dados.referencia || dados.pagamentoId || pedido.payment_id || "N/D"}\n💵 *Valor:* ${dados.valorPagamento || pedido.value_mt || "N/D"} MT\n\nO SMS da operadora corresponde ao comprovativo. O pedido foi libertado para processamento.`
                });
            }

            // ==================================================
            // PEDIDO CONCLUÍDO
            // ==================================================

            if (status === "completed") {

                marcarPedidoFinalizado(
                    pedidoId
                );

                const tipoFinal = String(
                    dados.tipo ||
                    pedido.tipo ||
                    "megas"
                ).toLowerCase();

                const numeroFinal = String(
                    dados.numero ||
                    pedido.numero ||
                    ""
                ).replace(/\D/g, "");

                const quantidadeMB = Number(
                    dados.quantidadeMB ||
                    pedido.quantidadeMB ||
                    dados.quantidade ||
                    pedido.quantidade ||
                    0
                );

                let textoConcluido =
                    mensagemPedidoConcluido({
                        ...dados,
                        ...pedido,
                        pedidoId,
                        numero: numeroFinal ||
                            dados.numero ||
                            pedido.numero,
                        quantidadeMB:
                            quantidadeMB ||
                            dados.quantidadeMB ||
                            pedido.quantidadeMB,
                        quantidade:
                            quantidadeMB ||
                            dados.quantidade ||
                            pedido.quantidade
                    });

                let mentionId = null;

                if (
                    quantidadeMB > 0 &&
                    (tipoFinal === "megas" ||
                        tipoFinal === "venda" ||
                        tipoFinal === "saldo" ||
                        tipoFinal === "credito")
                ) {
                    try {
                        const unidade =
                            tipoFinal === "saldo" || tipoFinal === "credito"
                                ? "saldo"
                                : "mb";

                        // Mesmo registo e mesmo JSON que o .compra (config/compras.json)
                        const resultado = registrarCompraNoSistemaVendas(
                            from,
                            dados.sender || dados.remetente || numeroFinal,
                            `${quantidadeMB}${unidade}`,
                            unidade
                        );

                        mentionId =
                            resultado.mentionJid ||
                            resultado.numeroComprador ||
                            dados.sender ||
                            dados.remetente ||
                            null;

                        const stats = formatarEstatisticasDoComandos(resultado);
                        if (stats) {
                            textoConcluido += stats;
                        }
                    } catch (e) {
                        console.log("ERRO RANKING:", e && e.message ? e.message : e);
                    }
                }

                const msg = {
                    text: textoConcluido
                };

                if (mentionId) {
                    msg.mentions = [mentionId];
                } else if (
                    numeroFinal &&
                    /^8[4-7]\d{7}$/.test(numeroFinal)
                ) {
                    msg.mentions = [`${numeroFinal}@s.whatsapp.net`];
                }

                await enviarMensagem(from, msg);

                return;
            }

            // ==================================================
            // PEDIDO FALHOU
            // ==================================================

            if (status === "failed" || status === "cancelled") {

                marcarPedidoFinalizado(
                    pedidoId
                );

                await enviarMensagem(
                    from,
                    {
                        text:
                            mensagemPedidoFalhou(
                                {
                                    ...dados,
                                    ...pedido,
                                    pedidoId
                                }
                            )
                    }
                );

                return;
            }

            if (status === "uncertain") {
                marcarPedidoFinalizado(pedidoId);
                await enviarMensagem(from, {
                    text: [
                        "⚠️ *PEDIDO COM RESULTADO INCERTO*",
                        "",
                        `📱 *Número:* ${dados.numero || pedido.numero || "N/D"}`,
                        `🆔 *Pedido:* ${pedidoId}`,
                        "",
                        "O dispositivo perdeu a confirmação final da operadora. Por segurança, o LACOSTE AUTO não vai repetir a transferência automaticamente.",
                        "Verifica o saldo/histórico da SIM antes de qualquer nova tentativa."
                    ].join("\n")
                });
                return;
            }

            // ==================================================
            // PENDING
            // ==================================================
            // Não existe timeout aqui.
            //
            // O bot continua esperando até o APP/API informar
            // completed ou failed.
            // ==================================================

        } catch (e) {

            // Uma falha temporária na consulta da API
            // não significa que o pedido falhou.

            console.log(
                "ERRO AO CONSULTAR PEDIDO",
                pedidoId,
                e.message
            );
        }

        await esperar(
            INTERVALO_STATUS_PEDIDO
        );
    }
}

function iniciarAcompanhamentoPedido(
    sock,
    dados
) {

    if (
        !dados ||
        !dados.pedidoId
    ) {
        return;
    }

    global.acompanhamentosPedidos =
        global.acompanhamentosPedidos || {};

    if (
        global.acompanhamentosPedidos[
            dados.pedidoId
        ]
    ) {
        return;
    }

    global.acompanhamentosPedidos[
        dados.pedidoId
    ] = true;

    if (!dados.aguardandoDesde) dados.aguardandoDesde = Date.now();

    acompanharPedidoServidor(
        sock,
        dados
    )
    .catch(e => {
        console.log(
            "ERRO NO ACOMPANHAMENTO:",
            e.message
        );
    })
    .finally(() => {

        delete global.acompanhamentosPedidos[
            dados.pedidoId
        ];
    });
}

// ============================================================
// MENSAGENS
// ============================================================


const __botTempos = new Map();
function botTempoStart(id, stage) {
  if (!id) return;
  const k = String(id);
  const row = __botTempos.get(k) || { t0: Date.now() };
  row[stage] = Date.now();
  if (!row.t0) row.t0 = Date.now();
  __botTempos.set(k, row);
}
function botTempoLog(id, extra) {
  const row = __botTempos.get(String(id||''));
  if (!row) return;
  const t0 = row.t0 || Date.now();
  const d = (a,b) => (a&&b) ? (b-a) : '-';
  console.log(`[TEMPOS] order=${id} intencao=${d(t0,row.intencao)}ms match=${d(row.intencao,row.match)}ms fcm=${d(row.match,row.fcm)}ms ussd=${d(row.ussdStart,row.ussdEnd)}ms total=${Date.now()-t0}ms`, extra||'');
}
function mensagemPedidoConcluido(p) {
    try { if (p?.pedidoId) { botTempoStart(p.pedidoId, 'ussdEnd'); botTempoLog(p.pedidoId, {tipo:p.tipo}); } } catch(_){}
    const tipo = String(p.tipo || "megas").toLowerCase();
    const numero = p.numero || "N/D";
    const id = p.pedidoId || "N/D";
    const ref = p.pagamentoId || p.referencia || "N/D";
    const devLine = linhaDispositivoMsg(p.deviceId || p.device_id || p.androidId || "");

    if (tipo === "credito" || tipo === "saldo") {
        return [
            "✅ *PEDIDO CONCLUÍDO*",
            "",
            `📱 *Número:* ${numero}`,
            `💰 *Saldo:* ${p.valorMT || p.quantidade || 0}MT`,
            `📄 *Ref:* ${ref}`,
            `🆔 *Pedido:* ${id}`,
            ...(devLine ? [devLine] : []),
            "",
            "🎉 _O saldo foi enviado com sucesso pelo LACOSTE AUTO._"
        ].join("\n");
    }

    if (tipo === "stock") {
        return [
            "✅ *STOCK CONCLUÍDO*",
            "",
            `🔁 *Ciclos:* ${p.stockRepetitions || p.quantidadeMB || "N/D"}`,
            `💰 *Valor:* ${p.stockTarget || p.valorMT || "N/D"}`,
            `🆔 *Pedido:* ${id}`,
            ...(devLine ? [devLine] : []),
            "",
            "🎉 _Stock executado pelo LACOSTE AUTO._"
        ].join("\n");
    }

    const mb = Number(p.quantidadeMB || p.quantidade || 0);

    return [
        "✅ *PEDIDO CONCLUÍDO*",
        "",
        `📱 *Número:* ${numero}`,
        `📊 *Pacote:* ${mb}MB`,
        `📄 *Ref:* ${ref}`,
        `🆔 *Pedido:* ${id}`,
        ...(devLine ? [devLine] : []),
        "",
        "🎉 _Os MB foram enviados com sucesso pelo LACOSTE AUTO._"
    ].join("\n");
}

function extrairMotivoOperadora(p) {
    // Prioridade: texto exacto da operadora no result do app
    const r = p.result || p.payload || {};
    const nested = r.result || r;
    const candidatos = [
        p.fail_reason,
        p.erro,
        p.error,
        p.motivo,
        p.message,
        nested && nested.message,
        nested && nested.carrierText,
        nested && nested.operatorMessage,
        nested && nested.finalText,
        nested && nested.content,
        typeof nested === "string" ? nested : null,
        typeof r === "string" ? r : null
    ];
    for (const x of candidatos) {
        const t = String(x || "").trim();
        if (t && t.length > 2 && t !== "[object Object]") return t.slice(0, 500);
    }
    return "O aplicativo não conseguiu confirmar ou concluir o envio.";
}

function mensagemPedidoFalhou(p) {

    const tipo = String(p.tipo || "megas").toLowerCase();
    const numero = p.numero || "N/D";
    const id = p.pedidoId || "N/D";
    const motivo = extrairMotivoOperadora(p);

    return [
        "❌ *PEDIDO NÃO CONCLUÍDO*",
        "",
        `📱 *Número:* ${numero}`,
        tipo === "credito" || tipo === "saldo"
            ? `💰 *Saldo:* ${p.valorMT || p.quantidade || 0}MT`
            : `📊 *Pacote:* ${Number(p.quantidadeMB || p.quantidade || 0)}MB`,
        `🆔 *Pedido:* ${id}`,
        "",
        `⚠️ *Motivo (operadora/app):* ${motivo}`
    ].join("\n");
}

// ============================================================
// MENSAGEM DE PAGAMENTO AGUARDANDO
// ============================================================

function mensagemAguardandoPedido(p) {
    const numero = p.numero || "N/D";
    const pacote = p.quantidadeLabel || (p.quantidadeMB ? `${p.quantidadeMB}MB` : "N/D");
    const ref = p.pagamentoId || p.referencia || "N/D";
    const valor = p.valorPagamento || p.valorMT || 0;

    return [
        "💳 *PAGAMENTO RECEBIDO*",
        "",
        `💵 *Valor:* ${valor}MT`,
        `📦 *Pacote:* ${pacote}`,
        `📱 *Número:* ${numero}`,
        `📄 *Ref:* ${ref}`,
        `🆔 *Pedido:* ${p.pedidoId || "N/D"}`,
        "",
        (p.aguardandoSMS === true
            ? "⏳ _Comprovativo registado. Aguardando confirmação do SMS da operadora; nenhum MB foi libertado ainda._"
            : "🕒 _Pedido registado na fila. Aguardando o dispositivo receber e iniciar a transferência._"),
        "",
        "_O pedido será concluído após o app confirmar o envio dos MB._"
    ].join("\n");
}

// ============================================================
// MENSAGEM DE PEDIDO MANUAL
// ============================================================

function mensagemPedidoManual(p) {
    const n = p.numero || "N/D";
    const q = Number(p.quantidadeMB || 0);
    const partes = Math.ceil(q / LIMITE_MB);

    return [
        "📤 *PEDIDO RECEBIDO*",
        "",
        `📱 *Número:* ${n}`,
        `📊 *Pacote:* ${q}MB`,
        `📦 *Partes:* ${partes}`,
        `🆔 *Pedido:* ${p.pedidoId || "N/D"}`,
        "",
        "🕒 _Pedido registado na fila. Aguardando o dispositivo receber e iniciar a transferência._"
    ].join("\n");
}

// ============================================================
// ADMIN / LID
// ============================================================
// Usa o mesmo conceito de administrador do sistema de comandos:
// consulta os participantes do grupo e aceita tanto p.id como
// p.lid. Isso evita falhas quando o WhatsApp entrega @lid.
// ============================================================

async function isAdmin(sock, from, sender) {
    if (!String(from || "").endsWith("@g.us")) return false;

    const alvo = String(sender || '').trim();
    if (!alvo) return false;

    try {
        const metadata = await sock.groupMetadata(from);
        const participantes = Array.isArray(metadata?.participants) ? metadata.participants : [];
        const alvoBase = alvo.split('@')[0];

        const participante = participantes.find(p => {
            const ids = [p?.id, p?.lid, p?.jid, p?.phoneNumber, p?.pn, p?.phone, p?.user]
                .filter(Boolean).map(String);
            return ids.some(id => id === alvo || id.split('@')[0] === alvoBase);
        });

        return Boolean(participante?.admin);
    } catch (e) {
        console.log("ERRO VERIFICAR ADMIN:", e?.message || e);
        return false;
    }
}

// ============================================================
// PERMISSÕES
// ============================================================
// Todos os comandos protegidos usam apenas a condição:
// o remetente precisa ser administrador do grupo.
// Não existe sistema de donos neste arquivo.

// ============================================================
// CARTEIRA / CAIXA INTERNO
// ============================================================

function carregarCarteiras() {
    return lerJSON(pathCarteiras, {});
}

function salvarCarteiras(dados) {
    salvarJSON(pathCarteiras, dados);
}

function chaveCarteira(grupo, usuario) {
    return `${String(grupo || "")}:${String(usuario || "")}`;
}

function nomeMencionado(data, usuario) {
    const n = String(usuario || "").split("@")[0];
    return data?.nome || `@${n}`;
}

function saldoCarteira(grupo, usuario) {
    const dados = carregarCarteiras();
    const c = dados[chaveCarteira(grupo, usuario)];
    return Number(c?.saldo || 0);
}

function alterarCarteira(grupo, usuario, valor, movimento, autor) {
    const dados = carregarCarteiras();
    const chave = chaveCarteira(grupo, usuario);
    const atual = dados[chave] || { saldo: 0, movimentos: [] };
    const saldoAnterior = Number(atual.saldo || 0);
    const novoSaldo = saldoAnterior + Number(valor);

    if (novoSaldo < -0.000001) {
        throw new Error("Saldo insuficiente.");
    }

    atual.saldo = Math.round(novoSaldo * 100) / 100;
    atual.movimentos = Array.isArray(atual.movimentos) ? atual.movimentos : [];
    atual.movimentos.unshift({
        tipo: movimento,
        valor: Math.round(Math.abs(Number(valor)) * 100) / 100,
        saldoAnterior: Math.round(saldoAnterior * 100) / 100,
        saldo: atual.saldo,
        autor: autor || null,
        data: new Date().toISOString()
    });
    atual.movimentos = atual.movimentos.slice(0, 10);
    dados[chave] = atual;
    salvarCarteiras(dados);
    return atual;
}

function primeiroNumeroNosArgs(args) {
    const lista = Array.isArray(args) ? args : [];
    for (const a of lista) {
        const s = String(a || "").replace(/MT/gi, "").replace(",", ".").trim();
        if (!s || s.startsWith("@")) continue;
        const n = Number(s);
        if (Number.isFinite(n) && n > 0) return s;
    }
    return "";
}

// Mesmo alvo do .compra em comandos.js:
// msg.message.extendedTextMessage.contextInfo.participant
function alvoEstiloCompra(data) {
    const msg = data?.msg || data;
    const ctx =
        msg?.message?.extendedTextMessage?.contextInfo ||
        msg?.message?.imageMessage?.contextInfo ||
        msg?.message?.videoMessage?.contextInfo ||
        {};
    if (ctx.participant) return ctx.participant;
    if (Array.isArray(ctx.mentionedJid) && ctx.mentionedJid[0]) {
        return ctx.mentionedJid[0];
    }
    return null;
}

function extrairAlvoCarteira(sock, data, args) {
    const valorArg = primeiroNumeroNosArgs(args) || args?.[0];

    // 1) Responder à mensagem — IGUAL ao .compra
    const quoted = alvoEstiloCompra(data);
    if (quoted) {
        return { usuario: quoted, valorArg };
    }

    // 2) .depositar 20,258848395255  (igual .compra 620MB,258...)
    const raw = Array.isArray(args) ? args.join(" ") : String(args || "");
    if (raw.includes(",")) {
        const partes = raw.split(",");
        const q = partes[0].trim();
        const num = String(partes[1] || "").replace(/[^0-9]/g, "");
        if (num) {
            return {
                usuario: num + "@s.whatsapp.net",
                valorArg: primeiroNumeroNosArgs([q]) || q
            };
        }
    }

    return { usuario: data.sender, valorArg };
}

function idsPossiveisPessoa(data, extra) {
    const out = new Set();
    const add = (v) => {
        if (!v) return;
        const s = String(v).trim();
        out.add(s);
        if (s.includes("@")) out.add(s.split("@")[0]);
    };
    add(extra);
    add(data?.sender);
    add(data?.numero);
    add(data?.msg?.key?.participant);
    add(data?.msg?.key?.participantPn);
    add(data?.msg?.key?.senderPn);
    add(data?.msg?.key?.remoteJid);
    const ctx = data?.msg?.message?.extendedTextMessage?.contextInfo || {};
    add(ctx.participant);
    add(ctx.participantPn);
    (ctx.mentionedJid || []).forEach(add);
    return [...out].filter(Boolean);
}

function acharPendentePorPessoa(ids, from) {
    global.pendentesEnvio = global.pendentesEnvio || {};
    const keys = Object.keys(global.pendentesEnvio);
    for (const k of keys) {
        const p = global.pendentesEnvio[k];
        if (!p) continue;
        if (from && p.from && p.from !== from) continue;
        const bag = [k, p.sender, p.from, p.remetente].filter(Boolean).map(String);
        if (ids.some(id => bag.includes(id) || bag.some(b => b.split("@")[0] === String(id).split("@")[0]))) {
            return { chave: k, pendente: p };
        }
    }
    return null;
}

async function comandoRemover(sock, data, args) {
    const from = data.from;
    if (!String(from || "").endsWith("@g.us")) {
        await sock.sendMessage(from, { text: "❌ Use .remover dentro do grupo." });
        return true;
    }
    if (!await isAdmin(sock, from, data.sender)) {
        await sock.sendMessage(from, { text: "❌ Só administradores podem usar .remover." });
        return true;
    }

    const alvoInfo = extrairAlvoCarteira(sock, data, args);
    const alvo = alvoInfo.usuario;
    const ids = idsPossiveisPessoa(data, alvo);

    const achado = acharPendentePorPessoa(ids, from);
    let texto = "🗑️ *REMOVER / ANULAR PENDENTE*\n\n";
    let fez = false;

    if (achado) {
        const p = achado.pendente;
        delete global.pendentesEnvio[achado.chave];
        // apaga também por sender
        if (p.sender && global.pendentesEnvio[p.sender]) delete global.pendentesEnvio[p.sender];
        fez = true;
        texto += `✅ Pedido pendente anulado.\n`;
        texto += `📦 Pacote/valor: *${p.quantidade || p.valor || "—"}*\n`;
        texto += `📄 Ref: *${p.referencia || "—"}*\n`;
        texto += `💵 Pagamento: *${p.valor || 0}MT*\n\n`;
        texto += `_O bot já não vai pedir número nem enviar MB deste comprovativo._\n`;

        if (p.pedidoId) {
            try {
                await cancelarPedidoServidor(p.pedidoId, from);
                texto += `\n🛑 Pedido no servidor cancelado: *${p.pedidoId}*`;
            } catch (e) {
                texto += `\n⚠️ Servidor: ${e.message}`;
            }
        }
    }

    // Tira o valor da carteira da pessoa (se existir saldo)
    const valorCarteira = Number(String(alvoInfo.valorArg || "").replace(/MT/gi, "").replace(",", "."));
    const valorTirar = Number.isFinite(valorCarteira) && valorCarteira > 0
        ? valorCarteira
        : Number(achado?.pendente?.valor || 0);

    if (valorTirar > 0 && alvo) {
        try {
            const atual = saldoCarteira(from, alvo);
            if (atual > 0) {
                const tira = Math.min(atual, valorTirar);
                const c = alterarCarteira(from, alvo, -tira, "retirada", data.sender);
                fez = true;
                texto += `\n\n👛 Carteira de @${String(alvo).split("@")[0]}: -${tira.toFixed(2)} MT\n💵 Saldo agora: ${Number(c.saldo).toFixed(2)} MT`;
            } else {
                texto += `\n\n👛 Carteira de @${String(alvo).split("@")[0]} já estava a 0 MT.`;
            }
        } catch (e) {
            texto += `\n\n⚠️ Carteira: ${e.message}`;
        }
    }

    if (!fez) {
        await sock.sendMessage(from, {
            text: "❌ Não achei pedido pendente nem saldo para remover.\n\nResponde à mensagem da pessoa ou menciona:\n.remover\n.remover 5\n.retirar @pessoa 5",
            mentions: alvo ? [alvo] : []
        });
        return true;
    }

    await sock.sendMessage(from, {
        text: texto,
        mentions: alvo ? [alvo] : [data.sender]
    });
    return true;
}

async function comandoCarteira(sock, data) {
    const grupo = data.from;
    const usuario = data.sender;
    const dados = carregarCarteiras();
    const c = dados[chaveCarteira(grupo, usuario)] || { saldo: 0, movimentos: [] };
    const movimentos = Array.isArray(c.movimentos) ? c.movimentos.slice(0, 5) : [];

    let texto = [
        "╭─👛✨ *MINHA CARTEIRA* ✨👛─╮",
        "",
        `👤 @${String(usuario).split("@")[0]}`,
        `💰 Saldo: *${Number(c.saldo || 0).toFixed(2)} MT*`,
        "",
        "🧾 *Últimos movimentos:*"
    ].join("\n");

    if (!movimentos.length) {
        texto += "\n📭 Nenhum movimento ainda.";
    } else {
        texto += "\n" + movimentos.map(m => {
            const sinal = m.tipo === "deposito" ? "+" : "-";
            const nome = m.tipo === "deposito" ? "Depósito" : "Retirada";
            return `${m.tipo === "deposito" ? "➕" : "➖"} ${nome}: *${sinal}${Number(m.valor || 0).toFixed(2)} MT*`;
        }).join("\n");
    }

    texto += "\n\n╰──────────────────────────╯";
    await sock.sendMessage(grupo, { text: texto, mentions: [usuario] });
    return true;
}

async function comandoAlterarCarteira(sock, data, args, tipo) {
    const grupo = data.from;
    if (!String(grupo).endsWith("@g.us")) {
        await sock.sendMessage(grupo, { text: "❌ A carteira só funciona em grupos." });
        return true;
    }

    const admin = await isAdmin(sock, grupo, data.sender);
    const alvoInfo = extrairAlvoCarteira(sock, data, args);
    const alvo = alvoInfo.usuario;
    const valor = Number(String(alvoInfo.valorArg || "").replace(/MT/gi, "").replace(",", "."));

    if (!Number.isFinite(valor) || valor <= 0) {
        await sock.sendMessage(grupo, {
            text: tipo === "deposito"
                ? "❌ Use: .depositar 20\nOu, para gestor: .depositar @pessoa 20"
                : "❌ Use: .retirar 20\nOu, para gestor: .retirar @pessoa 20"
        });
        return true;
    }

    // Cada utilizador pode mexer apenas na própria carteira.
    // Um administrador do grupo pode gerir a carteira de um membro mencionado.
    if (alvo !== data.sender && !admin) {
        await sock.sendMessage(grupo, { text: "❌ Só um administrador pode alterar a carteira de outra pessoa." });
        return true;
    }

    try {
        const c = alterarCarteira(
            grupo,
            alvo,
            tipo === "deposito" ? valor : -valor,
            tipo,
            data.sender
        );

        await sock.sendMessage(grupo, {
            text: tipo === "deposito"
                ? `✅ +${valor.toFixed(2)} MT na carteira de @${String(alvo).split("@")[0]}\n💵 Saldo: ${Number(c.saldo).toFixed(2)} MT`
                : `✅ -${valor.toFixed(2)} MT da carteira de @${String(alvo).split("@")[0]}\n💵 Saldo: ${Number(c.saldo).toFixed(2)} MT`,
            mentions: [alvo]
        });
    } catch (e) {
        await sock.sendMessage(grupo, { text: `❌ ${e.message}` });
    }
    return true;
}

// ============================================================
// AUTOMAÇÃO
// ============================================================

function carregarAutomacao() {

    return lerJSON(
        pathAutomacao,
        {}
    );
}

function salvarAutomacao(dados) {

    salvarJSON(
        pathAutomacao,
        dados
    );
}

function automacaoConfig(grupo) {

    const dados =
        carregarAutomacao();

    const v =
        dados[grupo];

    if (v === true) {
        return {
            ativa: true,
            androidId: ""
        };
    }

    if (
        v &&
        typeof v === "object"
    ) {

        return {
            ativa:
                v.ativa === true,

            androidId:
                String(
                    v.androidId || ""
                )
        };
    }

    return {
        ativa: false,
        androidId: ""
    };
}

function automacaoAtiva(grupo) {

    return automacaoConfig(
        grupo
    ).ativa;
}

function ativarAutomacao(
    grupo,
    androidId
) {

    const dados =
        carregarAutomacao();

    dados[grupo] = {
        ativa: true,
        androidId:
            String(
                androidId || ""
            ),
        atualizadoEm:
            Date.now()
    };

    salvarAutomacao(
        dados
    );
}

function desativarAutomacao(
    grupo
) {

    const dados =
        carregarAutomacao();

    if (
        dados[grupo] &&
        typeof dados[grupo] === "object"
    ) {

        dados[grupo].ativa = false;

        dados[grupo].atualizadoEm =
            Date.now();

    } else {

        dados[grupo] = {
            ativa: false,
            androidId: "",
            atualizadoEm:
                Date.now()
        };
    }

    salvarAutomacao(
        dados
    );
}

// ============================================================
// COMANDO AUTOMAÇÃO
// ============================================================

async function comandoAutomacao(
    sock,
    data,
    args
) {

    const from = data.from;
    const sender = data.sender;

    if (
        !await isAdmin(
            sock,
            from,
            sender
        )
    ) {

        await sock.sendMessage(
            from,
            {
                text:
                    "Sem permissão. Só admin do grupo."
            }
        );

        return true;
    }

    const opcao =
        String(
            args?.[0] || ""
        ).toLowerCase();

    // ========================================================
    // ON
    // ========================================================

    if (opcao === "on") {

        if (!API_ATIVA) {

            await sock.sendMessage(
                from,
                {
                    text:
                        "API LACOSTE AUTO não configurada."
                }
            );

            return true;
        }

        let androidId = String(args?.[1] || '').trim();
        let r;
        try {
            if (androidId) {
                r = await associarDispositivoGrupo(from, androidId);
                androidId = String(r?.androidId || androidId);
            } else {
                // Se o grupo já tem dispositivo associado, não exigir repetir o Android ID.
                const current = await statusDispositivoGrupo(from);
                androidId = String(current?.grupo?.android_id || current?.grupo?.device_id || current?.androidId || '').trim();
                if (!androidId) throw new Error('Nenhum dispositivo está associado. Usa .associardispositivo ANDROID_ID SIM e depois .automacao on.');
                r = current?.grupo || current;
            }

            ativarAutomacao(from, androidId);

            await sock.sendMessage(
                from,
                {
                    text:
                        "━━━━━━━━━━━━━━━━━━\n" +
                        "AUTOMAÇÃO ATIVADA\n" +
                        "━━━━━━━━━━━━━━━━━━\n\n" +
                        `Grupo: ${from}\n` +
                        `Android ID: ${r.androidId}\n` +
                        `Dispositivo: ${r.slot || "-"}\n\n` +
                        "Este grupo agora criará pedidos " +
                        "para este dispositivo.\n\n" +
                        "━━━━━━━━━━━━━━━━━━"
                }
            );

        } catch (e) {

            await sock.sendMessage(
                from,
                {
                    text:
                        "Não foi possível associar " +
                        "o dispositivo:\n" +
                        e.message
                }
            );
        }

        return true;
    }

    // ========================================================
    // OFF
    // ========================================================

    if (opcao === "off") {

        try {

            if (API_ATIVA) {
                await removerDispositivoGrupo(
                    from
                );
            }

        } catch (e) {}

        desativarAutomacao(
            from
        );

        await sock.sendMessage(
            from,
            {
                text:
                    "━━━━━━━━━━━━━━━━━━\n" +
                    "AUTOMAÇÃO DESATIVADA\n" +
                    "━━━━━━━━━━━━━━━━━━\n\n" +
                    "O grupo não criará novos pedidos " +
                    "automáticos.\n\n" +
                    "━━━━━━━━━━━━━━━━━━"
            }
        );

        return true;
    }

    // ========================================================
    // STATUS
    // ========================================================

    if (opcao === "status") {

        try {

            const r =
                API_ATIVA
                    ? await statusDispositivoGrupo(
                        from
                    )
                    : null;

            const c =
                automacaoConfig(
                    from
                );

            if (
                !r ||
                !r.registado
            ) {

                await sock.sendMessage(
                    from,
                    {
                        text:
                            "━━━━━━━━━━━━━━━━━━\n" +
                            "STATUS DA AUTOMAÇÃO\n" +
                            "━━━━━━━━━━━━━━━━━━\n\n" +
                            "Automação: " +
                            (
                                c.ativa
                                    ? "ON"
                                    : "OFF"
                            ) +
                            "\n" +
                            "Dispositivo: NÃO REGISTADO\n\n" +
                            "━━━━━━━━━━━━━━━━━━"
                    }
                );

                return true;
            }

            const g =
                r.grupo;

            await sock.sendMessage(
                from,
                {
                    text:
                        "━━━━━━━━━━━━━━━━━━\n" +
                        "STATUS DA AUTOMAÇÃO\n" +
                        "━━━━━━━━━━━━━━━━━━\n\n" +
                        "Automação: " +
                        (
                            c.ativa
                                ? "ON"
                                : "OFF"
                        ) +
                        "\n" +
                        `Android ID: ${g.android_id}\n` +
                        `Dispositivo: ${g.slot || "-"}\n` +
                        `Estado: ${g.status}\n` +
                        "Push FCM: " +
                        (
                            g.push_configurado
                                ? "CONFIGURADO"
                                : "AGUARDANDO APP"
                        ) +
                        "\n" +
                        `Último sinal: ${
                            g.last_seen || "N/D"
                        }\n\n` +
                        "━━━━━━━━━━━━━━━━━━"
                }
            );

        } catch (e) {

            await sock.sendMessage(
                from,
                {
                    text:
                        "Erro ao consultar dispositivo:\n" +
                        e.message
                }
            );
        }

        return true;
    }

    await sock.sendMessage(
        from,
        {
            text:
                "FORMATO:\n\n" +
                ".automacao on ANDROID_ID\n" +
                ".automacao off\n" +
                ".automacao status"
        }
    );

    return true;
}

// ============================================================
// PACOTES
// ============================================================

function carregarPacotes() {

    return lerJSON(
        pathPacotes,
        {}
    );
}

function salvarPacotes(dados) {

    salvarJSON(
        pathPacotes,
        dados
    );
}


function pacotesAtivos(grupo) {
    const dados = carregarPacotes();
    const grupoDados = dados[grupo] || {};
    return Object.entries(grupoDados)
        .filter(([, p]) => p && p.tipo === "venda" && p.excluido !== true)
        .sort((a, b) => Number(a[0]) - Number(b[0]));
}

async function comandoPacotes(sock, data) {
    const lista = pacotesAtivos(data.from);
    if (!lista.length) {
        await sock.sendMessage(data.from, {
            text: "📦 *PACOTES DISPONÍVEIS*\n\nNenhum pacote de MB/GB está cadastrado neste grupo."
        });
        return true;
    }
    const texto = "📦 *PACOTES DISPONÍVEIS*\n━━━━━━━━━━━━━━━━━━\n" +
        lista.map(([valor, p], i) => `${i + 1}. 💵 *${valor} MT* → 📊 *${p.pacote}*`).join("\n") +
        "\n━━━━━━━━━━━━━━━━━━";
    await sock.sendMessage(data.from, { text: texto });
    return true;
}

async function comandoEliminarPacote(sock, data, args, restaurar = false) {
    if (!await isAdmin(sock, data.from, data.sender)) {
        await sock.sendMessage(data.from, { text: "❌ Apenas administradores podem alterar os pacotes." });
        return true;
    }
    const valor = Number(String(args?.[0] || "").replace(/MT/gi, "").replace(",", "."));
    if (!Number.isFinite(valor) || valor <= 0) {
        await sock.sendMessage(data.from, { text: restaurar ? "❌ Use: .addrestaurar 20" : "❌ Use: .addeliminar 20" });
        return true;
    }
    const dados = carregarPacotes();
    const grupo = dados[data.from] || {};
    const chave = Object.keys(grupo).find(k => Number(k) === valor);
    if (!chave || !grupo[chave] || grupo[chave].tipo !== "venda") {
        await sock.sendMessage(data.from, { text: `❌ Não existe pacote de ${valor} MT neste grupo.` });
        return true;
    }
    if (restaurar) {
        if (grupo[chave].excluido !== true) {
            await sock.sendMessage(data.from, { text: `ℹ️ O pacote ${valor} MT já está ativo.` });
            return true;
        }
        delete grupo[chave].excluido;
        delete grupo[chave].excluidoEm;
        delete grupo[chave].excluidoPor;
        grupo[chave].restauradoEm = Date.now();
    } else {
        if (grupo[chave].excluido === true) {
            await sock.sendMessage(data.from, { text: `ℹ️ O pacote ${valor} MT já está eliminado.` });
            return true;
        }
        grupo[chave].excluido = true;
        grupo[chave].excluidoEm = Date.now();
        grupo[chave].excluidoPor = data.sender;
    }
    dados[data.from] = grupo;
    salvarPacotes(dados);
    await sock.sendMessage(data.from, {
        text: restaurar
            ? `♻️ Pacote restaurado: *${valor} MT → ${grupo[chave].pacote}*`
            : `🗑️ Pacote eliminado: *${valor} MT → ${grupo[chave].pacote}*\n\nUse *.addrestaurar ${valor}* para voltar a ativá-lo.`
    });
    return true;
}

// ============================================================
// ADD PACOTE
// ============================================================

async function comandoAddPacote(
    sock,
    data,
    args
) {

    const from = data.from;
    const sender = data.sender;

    if (!await isAdmin(sock, from, sender)) {
        await sock.sendMessage(from, {
            text: "Acesso reservado aos administradores deste grupo."
        });
        return true;
    }

    /*
     * Aceita vários pares de uma vez:
     * .addpacote 20MT 910MB 23MT 1024MB 24MT 1090MB
     */
    if (!Array.isArray(args) || args.length < 2 || args.length % 2 !== 0) {
        await sock.sendMessage(from, {
            text:
                "Formato: .addpacote VALOR PACOTE [VALOR PACOTE ...]\n\n" +
                "Exemplo completo:\n" +
                ".addpacote 95MT 5120MB 180MT 10240MB 360MT 20480MB 540MT 30720MB 720MT 40960MB 900MT 51200MB 1080MT 61440MB 1260MT 71680MB 1440MT 81920MB 1620MT 92160MB 1800MT 102400MB\n\n" +
                "Também podes cadastrar apenas um par."
        });
        return true;
    }

    const dados = carregarPacotes();

    if (!dados[from]) {
        dados[from] = {};
    }

    const adicionados = [];
    const erros = [];

    for (let i = 0; i < args.length; i += 2) {
        const valor = Number(
            String(args[i]).replace(/MT/gi, "").trim()
        );

        const pacote = String(args[i + 1] || "")
            .toUpperCase()
            .trim();

        if (!Number.isFinite(valor) || valor <= 0) {
            erros.push(`${args[i]} ${args[i + 1]} — valor inválido`);
            continue;
        }

        if (!/^(?:\d+(?:\.\d+)?)(?:MB|GB)$/i.test(pacote)) {
            erros.push(`${args[i]} ${args[i + 1]} — pacote inválido`);
            continue;
        }

        dados[from][valor] = {
            tipo: "venda",
            pacote,
            criado: Date.now()
        };

        adicionados.push(`${valor}MT → ${pacote}`);
    }

    if (!adicionados.length) {
        await sock.sendMessage(from, {
            text:
                "Nenhum pacote foi cadastrado.\n\n" +
                "Exemplo: .addpacote 95MT 5120MB 180MT 10240MB 360MT 20480MB 540MT 30720MB 720MT 40960MB 900MT 51200MB 1080MT 61440MB 1260MT 71680MB 1440MT 81920MB 1620MT 92160MB 1800MT 102400MB"
        });
        return true;
    }

    salvarPacotes(dados);

    let resposta =
        "LACOSTE AUTO | PACOTES ATUALIZADOS\n" +
        "━━━━━━━━━━━━━━━━━━━━\n" +
        `Foram gravados ${adicionados.length} pacote(s) de uma vez.\n\n` +
        adicionados.map((x, i) => `${i + 1}. ${x}`).join("\n");

    if (erros.length) {
        resposta +=
            "\n\nItens ignorados:\n" +
            erros.map(x => `• ${x}`).join("\n");
    }

    resposta +=
        "\n━━━━━━━━━━━━━━━━━━━━\n" +
        "Os valores já ficam disponíveis para o reconhecimento automático.";

    await sock.sendMessage(from, { text: resposta });

    return true;
}

// ============================================================
// ADD SALDO
// ============================================================

async function comandoAddSaldo(
    sock,
    data,
    args
) {

    const from = data.from;
    const sender = data.sender;

    if (!await isAdmin(sock, from, sender)) {
        await sock.sendMessage(from, {
            text: "Acesso reservado aos administradores deste grupo."
        });
        return true;
    }

    /*
     * Aceita vários pares de uma vez:
     * .addsaldo 20MT 20 23MT 23 50MT 50
     */
    if (!Array.isArray(args) || args.length < 2 || args.length % 2 !== 0) {
        await sock.sendMessage(from, {
            text:
                "Formato: .addsaldo VALOR SALDO [VALOR SALDO ...]\n\n" +
                "Exemplo:\n" +
                ".addsaldo 20MT 20 23MT 23 50MT 50\n\n" +
                "Também podes cadastrar apenas um par."
        });
        return true;
    }

    const dados = carregarPacotes();

    if (!dados[from]) {
        dados[from] = {};
    }

    const adicionados = [];
    const erros = [];

    for (let i = 0; i < args.length; i += 2) {
        const valor = Number(
            String(args[i]).replace(/MT/gi, "").trim()
        );

        const quantidade = Number(
            String(args[i + 1]).replace(/MT/gi, "").trim()
        );

        if (!Number.isFinite(valor) || valor <= 0) {
            erros.push(`${args[i]} ${args[i + 1]} — valor inválido`);
            continue;
        }

        if (!Number.isFinite(quantidade) || quantidade <= 0) {
            erros.push(`${args[i]} ${args[i + 1]} — saldo inválido`);
            continue;
        }

        dados[from][valor] = {
            tipo: "saldo",
            pacote: String(quantidade),
            criado: Date.now()
        };

        adicionados.push(`${valor}MT → ${quantidade}MT`);
    }

    if (!adicionados.length) {
        await sock.sendMessage(from, {
            text:
                "Nenhum saldo foi cadastrado.\n\n" +
                "Exemplo: .addsaldo 20MT 20"
        });
        return true;
    }

    salvarPacotes(dados);

    let resposta =
        "LACOSTE AUTO | SALDOS ATUALIZADOS\n" +
        "━━━━━━━━━━━━━━━━━━━━\n" +
        `Foram gravados ${adicionados.length} saldo(s) de uma vez.\n\n` +
        adicionados.map((x, i) => `${i + 1}. ${x}`).join("\n");

    if (erros.length) {
        resposta +=
            "\n\nItens ignorados:\n" +
            erros.map(x => `• ${x}`).join("\n");
    }

    resposta +=
        "\n━━━━━━━━━━━━━━━━━━━━\n" +
        "A tabela já está pronta para o reconhecimento automático.";

    await sock.sendMessage(from, { text: resposta });

    return true;
}

// ============================================================
// REFERÊNCIAS
// ============================================================

function carregarReferencias() {
    const raw = lerJSON(pathReferencias, []);
    // Migra formatos antigos (object/map) para uma lista sem deixar .includes falhar.
    if (Array.isArray(raw)) return raw.filter(x => x != null).map(x => String(x));
    if (raw && typeof raw === 'object') {
        const list = Array.isArray(raw.referencias) ? raw.referencias
            : Array.isArray(raw.items) ? raw.items
            : Object.entries(raw).filter(([, value]) => value === true || value === 1).map(([key]) => key);
        return list.filter(x => x != null).map(x => String(x));
    }
    return [];
}

function salvarReferencias(dados) {

    salvarJSON(
        pathReferencias,
        dados
    );
}

function referenciaUtilizada(ref) {

    if (
        !ref ||
        ref === "N/D"
    ) {
        return false;
    }

    // JSON local anti-duplicado (especializado) + lista legada
    if (typeof comprovativoJaUsado === 'function' && comprovativoJaUsado(ref)) {
        return true;
    }

    const referencias =
        carregarReferencias();

    const key = String(ref).trim().toUpperCase().replace(/[.\s-]/g, '');
    return referencias.some(r => String(r).trim().toUpperCase().replace(/[.\s-]/g, '') === key);
}

function registrarReferencia(ref, meta) {

    if (
        !ref ||
        ref === "N/D"
    ) {
        return;
    }

    const referencias =
        carregarReferencias();

    const chave = String(ref).trim().toUpperCase().replace(/[.\s-]/g, '');
    if (!referencias.some(r => String(r).trim().toUpperCase().replace(/[.\s-]/g, '') === chave)) {
        referencias.push(String(ref));
        salvarReferencias(referencias);
    }

    // Registo especializado anti-roubo em JSON local do bot
    if (typeof registarComprovativoUsado === 'function') {
        registarComprovativoUsado(ref, meta || {});
    }
}

// ============================================================
// CACHE DE COMPROVANTE
// ============================================================

function salvarComprovanteCache(
    id,
    dados
) {

    global.comprovanteCache =
        global.comprovanteCache || {};

    global.comprovanteCache[id] = {
        ...dados,
        criado: Date.now()
    };

    console.log(
        "CACHE COMPROVANTE:",
        id
    );
}

function pegarComprovanteCache(id) {

    const dados =
        global.comprovanteCache?.[id];

    if (!dados) {
        return null;
    }

    if (
        Date.now() -
        dados.criado >
        TEMPO_CACHE
    ) {

        delete global.comprovanteCache[id];

        return null;
    }

    return dados;
}

function apagarComprovanteCache(id) {

    if (
        global.comprovanteCache
    ) {
        delete global.comprovanteCache[id];
    }
}

// ============================================================
// EXTRAIR REFERÊNCIA
// ============================================================

function extrairReferencia(body) {

    const raw =
        body.match(
            /ID da transacao\s+([A-Z0-9.]+)/i
        )?.[1]

        ||

        body.match(
            /Confirmado\s+([A-Z0-9.]+)/i
        )?.[1]

        ||

        body.match(
            /refer[êe]ncia[:\s]*([A-Z0-9.]+)/i
        )?.[1]

        ||

        body.match(
            /referencia[:\s]*([A-Z0-9.]+)/i
        )?.[1]

        ||

        null;

    if (!raw) {
        return null;
    }

    // Remove pontos finais / pontuação no fim (ex: DHU8LE5S6J0.)
    return String(raw)
        .replace(/[.\s]+$/g, "")
        .trim() || null;
}

// ============================================================
// EXTRAIR VALOR
// ============================================================

function extrairValorMT(body) {

    const match =
        body.match(
            /transferiste\s*([\d.]+)\s*mt/i
        )
        ||

        body.match(
            /montante:\s*([\d.]+)\s*mt/i
        )
        ||

        body.match(
            /([\d.]+)\s*mt/i
        );

    if (!match) {
        return null;
    }

    const valor =
        Number(match[1]);

    return Number.isFinite(valor)
        ? valor
        : null;
}

// ============================================================
// EXTRAIR NÚMERO
// ============================================================

function normalizarNumeroMoz(numero) {
    let n = String(numero || "")
        .trim()
        .replace(/[^0-9]/g, "");

    // Número internacional: 258848395255 -> 848395255.
    // Número nacional: 848395255 -> permanece igual.
    if (/^2588[4-7]\d{7}$/.test(n)) {
        n = n.slice(3);
    }

    return /^8[4-7]\d{7}$/.test(n) ? n : null;
}

function linhaESoNumero(linha) {
    const texto = String(linha || "").trim();

    if (!texto) {
        return null;
    }

    // Só aceita se a linha inteira for o número.
    if (!/^(?:\+?258[\s.-]*)?8[4-7][\s.\-]*\d[\s.\-]*\d[\s.\-]*\d[\s.\-]*\d[\s.\-]*\d[\s.\-]*\d[\s.\-]*\d$/.test(texto)) {
        return null;
    }

    return normalizarNumeroMoz(texto);
}

function extrairNumeros(body) {

    if (!body) {
        return [];
    }

    const encontrados = [];
    const linhas = String(body).split(/\r?\n/);

    for (const linha of linhas) {
        const numero = linhaESoNumero(linha);

        if (numero && !encontrados.includes(numero)) {
            encontrados.push(numero);
        }
    }

    return encontrados;
}

function extrairNumero(body) {

    const numeros = extrairNumeros(body);

    return numeros.length
        ? numeros[numeros.length - 1]
        : null;
}

// ============================================================
// CONVERTER PACOTE
// ============================================================

function normalizarPacote(
    registro
) {

    if (
        registro === null ||
        registro === undefined
    ) {
        return null;
    }

    if (
        typeof registro === "string"
    ) {

        const texto =
            registro.toUpperCase();

        if (
            texto.includes("MB") ||
            texto.includes("GB")
        ) {

            return {
                tipo: "venda",
                pacote: texto
            };
        }

        return {
            tipo: "saldo",
            pacote: texto
        };
    }

    if (
        typeof registro === "object"
    ) {

        return {
            tipo:
                registro.tipo ||
                "venda",

            pacote:
                String(
                    registro.pacote ||
                    ""
                ).toUpperCase()
        };
    }

    return null;
}

// ============================================================
// QUANTIDADE DE MEGAS
// ============================================================

function converterParaMB(valor) {

    const texto =
        String(valor)
            .toUpperCase()
            .trim();

    if (
        texto.endsWith("GB")
    ) {

        const numero =
            Number(
                texto.replace(
                    "GB",
                    ""
                )
            );

        return numero * 1024;
    }

    return Number(
        texto.replace(
            "MB",
            ""
        )
    );
}

// ============================================================
// FILA LOCAL
// ============================================================

function carregarFila() {

    const fila =
        lerJSON(
            pathFila,
            []
        );

    return Array.isArray(fila)
        ? fila
        : [];
}

function salvarFila(fila) {

    salvarJSON(
        pathFila,
        fila
    );
}

// ============================================================
// ID PEDIDO LOCAL
// ============================================================

function criarId() {

    return (
        "ENV-" +
        Date.now() +
        "-" +
        Math.floor(
            Math.random() * 9999
        )
    );
}

// ============================================================
// ADICIONAR FILA LOCAL
// ============================================================

function adicionarPedido(
    dados
) {

    const fila =
        carregarFila();

    const existente =
        fila.find(
            p =>
                p.numero ===
                    dados.numero &&
                p.status ===
                    "aguardando"
        );

    if (existente) {

        existente.quantidade +=
            Number(
                dados.quantidade
            );

        existente.restante +=
            Number(
                dados.quantidade
            );

        existente.referencia =
            existente.referencia +
            "," +
            (
                dados.referencia ||
                "N/D"
            );

        salvarFila(
            fila
        );

        global.filaEnvios =
            fila;

        console.log(
            "PEDIDO JUNTADO:",
            dados.numero
        );

        return existente;
    }

    const pedido = {

        id: criarId(),

        from:
            dados.from,

        sender:
            dados.sender,

        numero:
            dados.numero,

        quantidade:
            Number(
                dados.quantidade
            ),

        restante:
            Number(
                dados.quantidade
            ),

        parteAtual: 0,

        tipo:
            dados.tipo,

        referencia:
            dados.referencia ||
            "N/D",

        status:
            "aguardando",

        criado:
            Date.now(),

        tentativas: 0
    };

    fila.push(
        pedido
    );

    salvarFila(
        fila
    );

    global.filaEnvios =
        fila;

    if (!API_ATIVA) {
        iniciarFila();
    }

    return pedido;
}

// ============================================================
// EXECUTAR COMANDO REAL
// ============================================================

async function executarComandoReal(
    sock,
    data,
    comando
) {

    if (
        typeof global.executarComandoInterno !==
        "function"
    ) {

        throw new Error(
            "global.executarComandoInterno não está configurado."
        );
    }

    await global.executarComandoInterno(
        sock,
        {
            ...data,
            internoRCBD: true
        },
        comando
    );
}

// ============================================================
// EXECUTAR PEDIDO LOCAL
// ============================================================

async function executarPedido(
    pedido
) {

    let restante =
        Number(
            pedido.restante
        );

    if (
        !Number.isFinite(restante) ||
        restante <= 0
    ) {

        throw new Error(
            "Quantidade inválida."
        );
    }

    if (
        pedido.tipo ===
        "saldo"
    ) {

        const comando =
            `saldo ${restante} ${pedido.numero}`;

        console.log(
            "EXECUTANDO:",
            comando
        );

        await executarComandoReal(
            global.sockVendas,
            {
                from:
                    pedido.from,

                sender:
                    global.sockVendas.user.id
            },
            comando
        );

        pedido.restante = 0;
        pedido.parteAtual = 1;

        salvarFila(
            atualizarPedidoNaFila(
                pedido
            )
        );

        await finalizarPedido(
            pedido
        );

        return;
    }

    let parte =
        Number(
            pedido.parteAtual || 0
        ) + 1;

    while (
        restante > 0
    ) {

        const quantidade =
            Math.min(
                restante,
                LIMITE_MB
            );

        const comando =
            `enviar ${quantidade} ${pedido.numero}`;

        console.log(
            "EXECUTANDO:",
            comando
        );

        await executarComandoReal(
            global.sockVendas,
            {
                from:
                    pedido.from,

                sender:
                    global.sockVendas.user.id
            },
            comando
        );

        restante -=
            quantidade;

        pedido.restante =
            restante;

        pedido.parteAtual =
            parte;

        salvarFila(
            atualizarPedidoNaFila(
                pedido
            )
        );

        if (
            restante > 0
        ) {

            await enviarMensagem(
                pedido.from,
                {
                    text:
                        "ENVIO EM ANDAMENTO\n\n" +
                        `Número: ${pedido.numero}\n` +
                        `Parte: ${parte}\n` +
                        `Enviado: ${quantidade}MB\n` +
                        `Restante: ${restante}MB\n\n` +
                        "Próxima parte em 22 segundos."
                }
            );

            await esperar(
                TEMPO_ENTRE_PARTES
            );

            parte++;
        }
    }

    await finalizarPedido(
        pedido
    );
}

// ============================================================
// ATUALIZAR PEDIDO NA FILA
// ============================================================

function atualizarPedidoNaFila(
    pedido
) {

    const fila =
        carregarFila();

    const index =
        fila.findIndex(
            item =>
                item.id ===
                pedido.id
        );

    if (
        index !== -1
    ) {

        fila[index] =
            pedido;
    }

    return fila;
}

// ============================================================
// INICIAR FILA
// ============================================================

async function iniciarFila() {

    if (
        global.filaProcessando
    ) {
        return;
    }

    global.filaProcessando =
        true;

    try {

        while (true) {

            const fila =
                carregarFila();

            global.filaEnvios =
                fila;

            if (
                fila.length === 0
            ) {
                break;
            }

            const pedido =
                fila[0];

            if (!pedido) {
                break;
            }

            pedido.status =
                "processando";

            pedido.tentativas =
                Number(
                    pedido.tentativas ||
                    0
                ) + 1;

            salvarFila(
                atualizarPedidoNaFila(
                    pedido
                )
            );

            try {

                await executarPedido(
                    pedido
                );

                await esperar(
                    23000
                );

                const novaFila =
                    carregarFila();

                novaFila.shift();

                salvarFila(
                    novaFila
                );

                global.filaEnvios =
                    novaFila;

            } catch (erro) {

                console.log(
                    "ERRO NO PEDIDO:",
                    pedido.id,
                    erro.message
                );

                const filaErro =
                    carregarFila();

                const index =
                    filaErro.findIndex(
                        item =>
                            item.id ===
                            pedido.id
                    );

                if (
                    index !== -1
                ) {

                    filaErro[index].status =
                        "erro";

                    filaErro[index].erro =
                        erro.message;

                    filaErro[index].tentativas =
                        Number(
                            filaErro[index]
                                .tentativas
                        ) + 1;

                    if (
                        filaErro[index]
                            .tentativas >=
                        MAX_TENTATIVAS
                    ) {

                        filaErro.shift();
                    }

                    salvarFila(
                        filaErro
                    );
                }
            }
        }

    } finally {

        global.filaProcessando =
            false;
    }
}

// ============================================================
// FINALIZAR PEDIDO LOCAL
// ============================================================

async function finalizarPedido(pedido) {
    // Usa o MESMO registo local (config/compras.json) — sem require circular de comandos.js
    try {
        const unidade =
            String(pedido.tipo || "megas").toLowerCase() === "saldo"
                ? "saldo"
                : "mb";
        const qtd = Number(pedido.quantidadeMB || pedido.quantidade || 0);
        if (!qtd || !pedido.from) return;

        const resultado = registrarCompraNoSistemaVendas(
            pedido.from,
            pedido.sender || pedido.remetente || pedido.numero,
            `${qtd}${unidade}`,
            unidade
        );

        const numeroLimpo = String(resultado.mentionJid || "")
            .split("@")[0]
            .split(":")[0];
        const textoQtd =
            unidade === "saldo"
                ? `${qtd} Saldo`
                : formatarGB(qtd);

        const texto =
            `✅ *Concluído Com Sucesso* 🇲🇿\n` +
            `_╔════════════════════╗_\n` +
            `Obrigado @${numeroLimpo} por comprar *${textoQtd}*!\n` +
            `Essa é a sua *${resultado.comprasHoje}ª compra hoje!*\n` +
            `Você é o comprador nº *${resultado.posicao}* do grupo, com um total acumulado de *${resultado.totalCompradoUser}*!\n` +
            `O maior comprador do grupo acumulou *${resultado.maiorCompradorTotal}${unidade === "saldo" ? " Saldo" : "MB"}*.\n` +
            `_╚════════════════════╝_`;

        await enviarMensagem(pedido.from, {
            text: texto,
            mentions: [
                resultado.mentionJid ||
                    resultado.numeroComprador ||
                    pedido.sender
            ].filter(Boolean)
        });
    } catch (err) {
        console.error(
            "❌ Erro ao registrar compra concluída:",
            err && err.message ? err.message : err
        );
    }
}

// ============================================================
// ESTATÍSTICAS (mesmo sistema do comandos.js / compras.json)
// ============================================================

/**
 * Formata o bloco de estatísticas a partir do resultado de
 * registrarCompraAutomatica / registrarCompraNoSistema (comandos.js).
 * Ranking e totais vêm de config/compras.json — não de rcbd_ranking.json.
 */
function formatarEstatisticasDoComandos(resultado) {
    if (!resultado) return "";

    const posicao = Number(resultado.posicao) || 0;
    const comprasHoje = Number(resultado.comprasHoje) || 0;
    const unidade = String(resultado.unidade || "mb").toLowerCase();

    let totalTexto = resultado.totalCompradoUser || "0";
    if (unidade === "saldo") {
        const n = parseFloat(String(totalTexto).replace(/[^\d.]/g, "")) || 0;
        totalTexto = `${n} Saldo`;
    } else {
        const mb = parseFloat(String(totalTexto).replace(/[^\d.]/g, "")) || 0;
        totalTexto = formatarGB(mb);
    }

    const maiorRaw = Number(resultado.maiorCompradorTotal) || 0;
    const maiorTexto =
        unidade === "saldo"
            ? `${maiorRaw} Saldo`
            : formatarGB(maiorRaw);

    let medalha = "🏅";
    if (posicao === 1) medalha = "🥇";
    else if (posicao === 2) medalha = "🥈";
    else if (posicao === 3) medalha = "🥉";

    // Sem "MB vendidos no grupo hoje" — só dados do comprador
    return (
        "\n\n━━━━━━━━━━━━━━━━━━\n" +
        "SUAS ESTATÍSTICAS\n" +
        "━━━━━━━━━━━━━━━━━━\n" +
        `Esta é sua *${comprasHoje}ª* compra hoje\n` +
        `${medalha} Comprador nº *${posicao}* do grupo\n` +
        `Total comprado: *${totalTexto}*\n` +
        `Maior comprador do grupo: *${maiorTexto}*\n` +
        "━━━━━━━━━━━━━━━━━━"
    );
}

/**
 * Fallback antigo (rcbd_ranking.json) — mantido só se alguém ainda chamar.
 * Preferir sempre formatarEstatisticasDoComandos / registrarCompraAutomatica.
 */
function gerarEstatisticasTexto(from, numero) {
    try {
        const pathCompras = "./config/compras.json";
        if (!fs.existsSync(pathCompras)) return "";

        const compras = JSON.parse(
            fs.readFileSync(pathCompras, "utf-8") || "{}"
        );

        if (!compras[from]) return "";

        const userKey = numero.includes("@")
            ? numero
            : `${numero}@s.whatsapp.net`;

        // tenta várias chaves possíveis
        let user = compras[from][userKey];
        let chaveUsada = userKey;

        if (!user) {
            const numLimpo = String(numero).replace(/\D/g, "");
            const encontrada = Object.keys(compras[from]).find((id) =>
                id.includes(numLimpo)
            );
            if (encontrada) {
                user = compras[from][encontrada];
                chaveUsada = encontrada;
            }
        }

        if (!user) return "";

        const ranking = Object.entries(compras[from])
            .filter(([, d]) => d && typeof d === "object")
            .sort((a, b) => (b[1].Megas || 0) - (a[1].Megas || 0));

        const posicao =
            ranking.findIndex(([id]) => id === chaveUsada) + 1;

        const totalMB = Number(user.Megas) || 0;
        const totalGB = totalMB / 1024;
        const comprasHoje = Number(user.Megashoje) || 0;

        const maiorMB = ranking.length
            ? Number(ranking[0][1].Megas) || 0
            : 0;

        let medalha = "🏅";
        if (posicao === 1) medalha = "🥇";
        else if (posicao === 2) medalha = "🥈";
        else if (posicao === 3) medalha = "🥉";

        return (
            "\n\n━━━━━━━━━━━━━━━━━━\n" +
            "SUAS ESTATÍSTICAS\n" +
            "━━━━━━━━━━━━━━━━━━\n" +
            `Esta é sua ${comprasHoje}ª compra hoje\n` +
            `${medalha} Comprador nº ${posicao} do grupo\n` +
            `Total comprado: ${totalGB.toFixed(2)}GB\n` +
            `Maior comprador do grupo: ${(maiorMB / 1024).toFixed(2)}GB\n` +
            "━━━━━━━━━━━━━━━━━━"
        );
    } catch (e) {
        console.log("ERRO gerarEstatisticasTexto:", e.message);
        return "";
    }
}

// ============================================================
// MENSAGEM
// ============================================================

async function enviarMensagem(from, mensagem) {
    if (!global.sockVendas || !from || !mensagem || typeof mensagem !== 'object') return;
    const text = String(mensagem.text || '').trim();
    // Evita mensagens sem contexto (por exemplo, um ACK isolado "✅").
    if (!text || /^[\p{Extended_Pictographic}\p{Emoji_Presentation}\s]+$/u.test(text)) {
        console.warn('[LACOSTE] Mensagem vazia/emoji isolado suprimida:', from);
        return;
    }
    await global.sockVendas.sendMessage(from, mensagem);
}

// ============================================================
// RANKING
// ============================================================

function atualizarRanking(
    pedido
) {

    const tipoRank = String(
        pedido.tipo || ""
    ).toLowerCase();

    // Aceita "venda" (local) e "megas" (API)
    if (
        tipoRank !== "venda" &&
        tipoRank !== "megas"
    ) {
        return;
    }

    const ranking =
        lerJSON(
            pathRanking,
            {}
        );

    if (
        !ranking[pedido.from]
    ) {

        ranking[pedido.from] =
            {};
    }

    const grupo =
        ranking[pedido.from];

    const numero =
        pedido.numero;

    const hoje =
        new Date()
            .toISOString()
            .split("T")[0];

    if (
        !grupo[numero]
    ) {

        grupo[numero] = {

            numero,

            comprasHoje: 0,

            totalHojeGB: 0,

            totalGB: 0,

            xp: 0,

            maiorCompra: 0,

            comprasTotal: 0,

            ultimaData: hoje
        };
    }

    const cliente =
        grupo[numero];

    if (
        cliente.ultimaData !==
        hoje
    ) {

        cliente.comprasHoje = 0;

        cliente.totalHojeGB = 0;

        cliente.ultimaData =
            hoje;
    }

    const gb =
        Number(
            pedido.quantidade
        ) / 1024;

    cliente.comprasHoje++;

    cliente.comprasTotal++;

    cliente.totalHojeGB +=
        gb;

    cliente.totalGB +=
        gb;

    cliente.xp +=
        gb;

    if (
        !cliente.maiorCompra ||
        cliente.maiorCompra < gb
    ) {

        cliente.maiorCompra =
            gb;
    }

    salvarJSON(
        pathRanking,
        ranking
    );
}

// ============================================================
// .ENVIAR
// ============================================================

async function comandoEnviar(
    sock,
    data,
    args
) {

    const from =
        data.from;

    const sender =
        data.sender;

    if (
        !await isAdmin(
            sock,
            from,
            sender
        )
    ) {

        await sock.sendMessage(
            from,
            {
                text: "Sem permissão. Só administrador do grupo pode usar este comando."
            }
        );

        return true;
    }

    // Não agendar pedido sem dispositivo associado
    try {
        const st = await statusDispositivoGrupo(from);
        if (!st || !(st.registado || st.associado)) {
            await sock.sendMessage(from, {
                text:
                    "❌ *Nenhum dispositivo associado a este grupo.*\n\n" +
                    "Associa primeiro:\n" +
                    "*.associardispositivo ANDROID_ID SIM*\n\n" +
                    "Exemplo:\n.associardispositivo 087ad7a62e325d4c 1\n\n" +
                    "No app LACOSTE AUTO, copia o Android ID."
            });
            return true;
        }
    } catch (e) {
        await sock.sendMessage(from, {
            text: `❌ Não foi possível verificar o dispositivo.\n${e.message}`
        });
        return true;
    }

    if (
        args.length < 2
    ) {

        await sock.sendMessage(
            from,
            {
                text:
                    "FORMATO:\n\n" +
                    ".enviar 100 848395255\n\n" +
                    "Também pode usar:\n" +
                    ".enviar 1GB 848395255"
            }
        );

        return true;
    }

    const quantidade =
        converterParaMB(
            args[0]
        );

    const numero =
        String(
            args[1]
        )
            .replace(
                /\D/g,
                ""
            );

    if (
        !Number.isFinite(
            quantidade
        ) ||
        quantidade <= 0
    ) {

        await sock.sendMessage(
            from,
            {
                text:
                    "Quantidade inválida."
            }
        );

        return true;
    }

    if (
        !/^8[4-7]\d{7}$/.test(
            numero
        )
    ) {

        await sock.sendMessage(
            from,
            {
                text:
                    "Número inválido."
            }
        );

        return true;
    }

    try {

        const pedido =
            await criarPedidoServidor(
                {
                    tipo: "megas",

                    quantidadeMB:
                        quantidade,

                    quantidadeLabel:
                        quantidade +
                        "MB",

                    numero,

                    modoPagamento:
                        "manual",

                    origem:
                        "whatsapp",

                    groupId:
                        from,

                    remetente:
                        numeroDoSender(
                            sender
                        )
                }
            );

        const pedidoId =
            pedido.pedidoId;

        await registarEventoPedido(pedidoId, from, 'BOT_ENVIAR_ACCEPTED', 'Comando .enviar validado e pedido criado pelo bot.', 'info', { numero, quantidadeMB: quantidade });

        await sock.sendMessage(
            from,
            {
                text:
                    mensagemPedidoManual(
                        {
                            pedidoId,
                            numero,
                            quantidadeMB:
                                quantidade
                        }
                    )
            }
        );

        // Não espera aqui.
        // O acompanhamento continua em background
        // até completed ou failed.
        iniciarAcompanhamentoPedido(
            sock,
            {
                pedidoId,
                from,
                numero,
                quantidadeMB:
                    quantidade,
                tipo: "megas",
                origem: "manual",
                sender: data.sender,
                remetente: data.sender
            }
        );

    } catch (e) {

        await sock.sendMessage(
            from,
            {
                text:
                    "Não foi possível criar o pedido no servidor:\n\n" +
                    e.message
            }
        );
    }

    return true;
}

// ============================================================
// .SALDO
// ============================================================

async function comandoSaldo(
    sock,
    data,
    args
) {

    const from =
        data.from;

    const sender =
        data.sender;

    if (
        !await isAdmin(
            sock,
            from,
            sender
        )
    ) {

        await sock.sendMessage(
            from,
            {
                text:
                    "Sem permissão. Só admin do grupo."
            }
        );

        return true;
    }

    if (
        args.length < 2
    ) {

        await sock.sendMessage(
            from,
            {
                text:
                    ".saldo 100 841234567"
            }
        );

        return true;
    }

    const quantidade =
        Number(
            String(args[0])
                .replace(
                    /MT/gi,
                    ""
                )
        );

    const numero =
        String(
            args[1]
        )
            .replace(
                /\D/g,
                ""
            );

    if (
        !Number.isFinite(
            quantidade
        ) ||
        quantidade <= 0
    ) {

        await sock.sendMessage(
            from,
            {
                text:
                    "Saldo inválido."
            }
        );

        return true;
    }

    if (
        !/^8[4-7]\d{7}$/.test(
            numero
        )
    ) {

        await sock.sendMessage(
            from,
            {
                text:
                    "Número inválido."
            }
        );

        return true;
    }

    if (API_ATIVA) {

        try {

            const pedido =
                await criarPedidoServidor(
                    {
                        tipo: "credito",

                        quantidadeMB: 0,

                        quantidadeLabel: "",

                        numero,

                        modoPagamento:
                            "manual",

                        valorMT:
                            quantidade,

                        origem:
                            "whatsapp",

                        groupId:
                            from,

                        remetente:
                            numeroDoSender(
                                sender
                            )
                    }
                );

            await sock.sendMessage(
                from,
                {
                    text:
                        "━━━━━━━━━━━━━━━━━━\n" +
                        "PEDIDO DE SALDO ENVIADO\n" +
                        "━━━━━━━━━━━━━━━━━━\n\n" +
                        `Saldo: ${quantidade}MT\n` +
                        `Número: ${numero}\n` +
                        `Pedido: ${pedido.pedidoId}\n\n` +
                        "Aguardando processamento pelo app.\n\n" +
                        "━━━━━━━━━━━━━━━━━━"
                }
            );

            iniciarAcompanhamentoPedido(
                sock,
                {
                    pedidoId:
                        pedido.pedidoId,

                    from,

                    numero,

                    quantidade,

                    valorMT:
                        quantidade,

                    tipo:
                        "credito",

                    origem:
                        "manual",

                    sender: data.sender,
                    remetente: data.sender
                }
            );

        } catch (e) {

            await sock.sendMessage(
                from,
                {
                    text:
                        "Não foi possível criar o pedido no servidor:\n\n" +
                        e.message
                }
            );
        }

        return true;
    }

    const pedido =
        adicionarPedido(
            {
                from,
                sender,
                numero,
                quantidade,
                tipo: "saldo",
                referencia: "MANUAL"
            }
        );

    await sock.sendMessage(
        from,
        {
            text:
                "━━━━━━━━━━━━━━━━━━\n" +
                "PEDIDO SALDO ADICIONADO\n" +
                "━━━━━━━━━━━━━━━━━━\n\n" +
                `Saldo: ${quantidade}MT\n` +
                `Número: ${numero}\n` +
                `ID: ${pedido.id}\n\n` +
                "Adicionado à fila local.\n\n" +
                "━━━━━━━━━━━━━━━━━━"
        }
    );

    return true;
}

// ============================================================
// PROCESSAR NÚMERO PENDENTE
// ============================================================

async function processarNumeroPendente(
    sock,
    data,
    body
) {

    const sender =
        data.sender;

    global.pendentesEnvio =
        global.pendentesEnvio || {};

    // Anti-roubo: se OUTRA pessoa tem pendente neste grupo e alguém manda número,
    // só o LID original pode responder. Outros LIDs são ignorados em silêncio.
    const pendente =
        global.pendentesEnvio[
            sender
        ];

    if (!pendente) {
        // Verificar se o body parece número e se existe pendente de OUTRO LID no mesmo grupo
        const talvezNumero = normalizarNumeroMoz(body);
        if (talvezNumero && data.from) {
            const outro = Object.keys(global.pendentesEnvio).some(k => {
                const p = global.pendentesEnvio[k];
                return p && p.from === data.from && k !== sender && p.sender !== sender;
            });
            if (outro) {
                // silêncio total — não processa, não avisa
                return true;
            }
        }
        return false;
    }

    if (
        Date.now() -
        pendente.criado >
        TEMPO_CACHE
    ) {

        delete global.pendentesEnvio[
            sender
        ];

        return false;
    }

    const numero =
        normalizarNumeroMoz(body);

    if (!numero) {
        return false;
    }

    if (API_ATIVA) {

        try {

            const pedido =
                await criarPedidoServidor(
                    {
                        tipo:
                            pendente.tipo ===
                            "saldo"
                                ? "credito"
                                : "megas",

                        quantidadeMB:
                            pendente.tipo ===
                            "venda"
                                ? pendente.quantidade
                                : 0,

                        quantidadeLabel:
                            pendente.tipo ===
                            "venda"
                                ? pendente.quantidade +
                                  "MB"
                                : "",

                        numero,

                        modoPagamento:
                            "normal",

                        pagamentoId:
                            pendente.referencia,

                        valorPagamento:
                            Number(
                                pendente.valor ||
                                0
                            ),

                        pagamentoTimestamp:
                            pendente.criado,

                        groupId:
                            data.from,

                        valorMT:
                            pendente.tipo ===
                            "saldo"
                                ? pendente.quantidade
                                : undefined,

                        origem:
                            "comprovativo",

                        remetente:
                            numeroDoSender(
                                sender
                            )
                    }
                );

            delete global.pendentesEnvio[sender];

            await sock.sendMessage(
                data.from,
                {
                    text:
                        mensagemAguardandoPedido(
                            {
                                pedidoId:
                                    pedido.pedidoId,

                                numero,

                                quantidadeMB:
                                    pendente.tipo ===
                                    "venda"
                                        ? pendente.quantidade
                                        : 0,

                                valorPagamento:
                                    pendente.valor,

                                valorMT:
                                    pendente.tipo ===
                                    "saldo"
                                        ? pendente.quantidade
                                        : undefined,

                                pagamentoId:
                                    pendente.referencia,

                                aguardandoSMS: String(pedido.status || '').toLowerCase() === 'waiting_verification',

                                tipo:
                                    pendente.tipo ===
                                    "saldo"
                                        ? "credito"
                                        : "megas"
                            }
                        )
                }
            );

            iniciarAcompanhamentoPedido(
                sock,
                {
                    pedidoId:
                        pedido.pedidoId,

                    from:
                        data.from,

                    sender:
                        data.sender,

                    remetente:
                        data.sender,

                    numero,

                    quantidadeMB:
                        pendente.tipo ===
                        "venda"
                            ? pendente.quantidade
                            : 0,

                    quantidade:
                        pendente.quantidade,

                    valorMT:
                        pendente.tipo ===
                        "saldo"
                            ? pendente.quantidade
                            : undefined,

                    valorPagamento:
                        pendente.valor,

                    pagamentoId:
                        pendente.referencia,

                    referencia:
                        pendente.referencia,

                    aguardandoSMS: String(pedido.status || '').toLowerCase() === 'waiting_verification',

                    tipo:
                        pendente.tipo ===
                        "saldo"
                            ? "credito"
                            : "megas",

                    origem:
                        "comprovativo"
                }
            );

            return true;

        } catch (e) {

            await sock.sendMessage(
                data.from,
                {
                    text:
                        "❌ Não foi possível criar o pedido no servidor. O pagamento continua guardado e o número não foi descartado.\n\n" +
                        "Motivo: " + e.message + "\n\nEnvia novamente apenas o número de destino quando a API estiver disponível."
                }
            );

            return true;
        }
    }

    const pedido =
        adicionarPedido(
            {
                from:
                    pendente.from,

                sender,

                numero,

                quantidade:
                    pendente.quantidade,

                tipo:
                    pendente.tipo,

                referencia:
                    pendente.referencia
            }
        );

    delete global.pendentesEnvio[sender];

    await sock.sendMessage(
        data.from,
        {
            text:
                "━━━━━━━━━━━━━━━━━━\n" +
                "PEDIDO RECEBIDO\n" +
                "━━━━━━━━━━━━━━━━━━\n\n" +
                `Número: ${numero}\n` +
                `Tipo: ${pendente.tipo}\n` +
                `Quantidade: ${pendente.quantidade}\n` +
                `ID: ${pedido.id}\n\n` +
                "Adicionado à fila.\n\n" +
                "━━━━━━━━━━━━━━━━━━"
        }
    );

    return true;
}

// ============================================================
// CACHE DE PAGAMENTO / PEDIDO
// ============================================================
// VERIFICAR SE É COMPROVATIVO
// ============================================================

function ehComprovativo(body) {

    if (!body) {
        return false;
    }

    return (
        /transferiste.*\d+.*mt/i.test(body) ||
        /montante:\s*\d+.*mt/i.test(body) ||
        /valor:\s*\d+.*mt/i.test(body)
    );
}


// ============================================================
// COMPRA AUTOMÁTICA
// ============================================================

async function acompanharPagamentoAluguel(sock, pending) {
    if (!pending || !pending.pedidoId || !pending.ref) return;
    global.__aluguelMonitores = global.__aluguelMonitores || {};
    if (global.__aluguelMonitores[pending.key]) return;
    global.__aluguelMonitores[pending.key] = true;
    const aluguel = require('./sistemaAluguel');
    try {
        for (let tentativa = 0; tentativa < 125; tentativa++) {
            let estado;
            try {
                estado = await apiPost('/api/bot/aluguel/pagamento/status', { pedidoId: pending.pedidoId });
            } catch (e) {
                console.warn('[ALUGUEL SMS] Consulta temporariamente indisponível:', e.message);
                await esperar(5000);
                continue;
            }
            const verification = String(estado.verificationStatus || '').toLowerCase();
            const status = String(estado.status || '').toLowerCase();
            if (verification === 'verified' || status === 'queued') {
                const result = aluguel.processarPagamentoAluguel(pending.lid, pending.valor, pending.ref, pending.grupo);
                if (!result) {
                    aluguel.atualizarPagamentoPendente(pending.ref, { status: 'failed', motivo: 'O grupo de aluguer deixou de estar configurado.' });
                    await sock.sendMessage(pending.grupo, { text: `❌ O pagamento *${pending.ref}* foi verificado, mas o depósito não foi feito porque este grupo já não está configurado como grupo de aluguer. Contacta o gestor.` });
                    return;
                }
                aluguel.atualizarPagamentoPendente(pending.ref, { status: result.duplicado ? 'duplicate' : 'deposited', pedidoId: pending.pedidoId });
                if (result && !result.duplicado) {
                    if (typeof registrarReferencia === 'function') registrarReferencia(pending.ref, { lid: pending.lid, sender: pending.lid, valor: pending.valor, grupo: pending.grupo, estado: 'verificado' });
                    await sock.sendMessage(pending.grupo, { text: result.mensagem });
                } else if (result?.mensagem) {
                    await sock.sendMessage(pending.grupo, { text: result.mensagem });
                }
                return;
            }
            if (status === 'failed' || verification === 'expired' || verification === 'rejected') {
                const reason = estado.motivo || 'Não foi recebido um SMS com a mesma referência e o mesmo valor dentro de 10 minutos.';
                aluguel.atualizarPagamentoPendente(pending.ref, { status: 'failed', motivo: reason });
                await sock.sendMessage(pending.grupo, { text: `❌ *PAGAMENTO DE ALUGUER NÃO VERIFICADO*\n\n📄 Ref: *${pending.ref}*\n💵 Valor: *${pending.valor} MT*\n\nMotivo: ${reason}\n\nNenhum saldo foi depositado.` });
                return;
            }
            await esperar(5000);
        }
        aluguel.atualizarPagamentoPendente(pending.ref, { status: 'expired', motivo: 'Prazo de verificação SMS esgotado (10 minutos).' });
        await sock.sendMessage(pending.grupo, { text: `❌ *PAGAMENTO DE ALUGUER NÃO CONFIRMADO*\n\nRef: *${pending.ref}*\nValor: *${pending.valor} MT*\n\nO prazo de 10 minutos terminou sem confirmação da API/SMS. Nenhum saldo foi depositado.` });
    } finally {
        delete global.__aluguelMonitores[pending.key];
    }
}

async function processarPagamentosAluguelPendentes(sock) {
    if (!sock) return;
    let aluguel;
    try { aluguel = require('./sistemaAluguel'); } catch { return; }
    for (const pending of aluguel.listarPagamentosPendentes()) {
        acompanharPagamentoAluguel(sock, pending).catch(e => console.error('[ALUGUEL SMS] monitor', e.message));
    }
}

async function processarComprovativo(
    sock,
    data,
    body
) {

    const from =
        data.from;

    const sender =
        data.sender;


    if (!automacaoAtiva(from)) {
        return false;
    }


    if (!ehComprovativo(body)) {
        return false;
    }

    const referencia =
        extrairReferencia(body) ||
        "N/D";


    // --------------------------------------------------------
    // DUPLICADO
    // --------------------------------------------------------

    if (
        referencia !== "N/D" &&
        referenciaUtilizada(
            referencia
        )
    ) {

        await sock.sendMessage(
            from,
            {
                text:
`⚠️ *COMPROVATIVO JÁ UTILIZADO*

📄 Referência:
*${referencia}*

Este pagamento já foi processado anteriormente.`
            }
        );

        return true;
    }


    const valorRecebido =
        extrairValorMT(body);

    const cfgPagamento=carregarGrupoConfig(from);
    const provPagamento=tipoPagamentoComprovativo(body);
    if(cfgPagamento.smsVerificationActive && cfgPagamento.smsProvider!=="all" && provPagamento && provPagamento!==cfgPagamento.smsProvider){
        const nome=provPagamento==="emola"?"E-Mola":"M-Pesa/Vodacom";
        const esperado=cfgPagamento.smsProvider==="emola"?"E-Mola":"M-Pesa/Vodacom";
        if (!cfgPagamento.silencio) {
            await sock.sendMessage(from,{text:`⚠️ *PAGAMENTO RECUSADO*\n\nO comprovativo é de *${nome}*, mas este grupo está configurado apenas para *${esperado}*.\n\nO pagamento *não* foi processado e nenhum MB será libertado.`});
        }
        return true;
    }

    if (!valorRecebido) {
        await sock.sendMessage(from, { text: `⚠️ *COMPROVATIVO NÃO RECONHECIDO*\n\nEncontrei uma mensagem com formato de transferência, mas não consegui extrair o valor em MT. Confirma que o texto inclui, por exemplo, *Transferiste 10.00MT* e envia novamente.` });
        return true;
    }

    // --------------------------------------------------------
    // AGRUPAR COMPROVATIVOS PRÓXIMOS
    // --------------------------------------------------------
    // Se dois comprovativos forem enviados em sequência pelo mesmo
    // remetente, os valores podem formar um único pacote.
    // Ex.: 79MT + 101MT = 180MT.
    // Os comprovativos continuam individualmente protegidos por referência.

    global.comprovantesAgrupados =
        global.comprovantesAgrupados || {};

    const chaveAgrupamento =
        `${from}:${sender}`;

    const agoraAgrupamento = Date.now();
    const anterior =
        global.comprovantesAgrupados[chaveAgrupamento];

    if (
        anterior &&
        agoraAgrupamento - Number(anterior.criado || 0) > TEMPO_CACHE
    ) {
        delete global.comprovantesAgrupados[chaveAgrupamento];
    }

    const atualAgrupado =
        global.comprovantesAgrupados[chaveAgrupamento];
    const itensAnteriores = Array.isArray(atualAgrupado?.itens)
        ? atualAgrupado.itens.filter(item => item && typeof item === "object")
        : [];
    const normalizarRefAgrupamento = ref => String(ref || "").trim().toUpperCase().replace(/[.\s-]/g, "");
    const refAtualKey = normalizarRefAgrupamento(referencia);
    const itemAnteriorMesmaRef = refAtualKey && refAtualKey !== "N/D"
        ? itensAnteriores.find(item => normalizarRefAgrupamento(item.referencia) === refAtualKey)
        : null;

    // Um comprovativo reenviado com a mesma referência não é um segundo pagamento.
    // Se entretanto foi cadastrado o pacote, reutiliza o comprovativo pendente uma só vez.
    const itemAtual = itemAnteriorMesmaRef || { referencia, valor: valorRecebido };
    let itensPagamento = [itemAtual];
    let valorTotal = Number(itemAtual.valor || valorRecebido);

    // Mantém o cache original para compatibilidade com o restante do sistema.
    salvarComprovanteCache(
        from,
        {
            referencia,
            valor: valorRecebido,
            sender,
            data: new Date().toLocaleDateString("pt-PT"),
            hora: new Date().toLocaleTimeString("pt-PT")
        }
    );

    // --------------------------------------------------------
    // PROCURAR PACOTE
    // --------------------------------------------------------

    const tabela = carregarPacotes();
    let valor = valorRecebido;
    let registro = tabela[from]?.[valorRecebido];
    if (registro?.excluido === true) registro = null;

    if (registro) {
        // O valor individual já corresponde a um pacote. Não consumir outros
        // comprovativos antigos que estavam guardados para uma eventual soma.
        const restantes = itensAnteriores.filter(item =>
            !refAtualKey || normalizarRefAgrupamento(item.referencia) !== refAtualKey
        );
        if (restantes.length) {
            global.comprovantesAgrupados[chaveAgrupamento] = {
                itens: restantes,
                criado: Number(atualAgrupado?.criado || agoraAgrupamento)
            };
        } else {
            delete global.comprovantesAgrupados[chaveAgrupamento];
        }
    } else {
        // Só agrupar quando o valor individual não tem pacote configurado.
        itensPagamento = [
            ...itensAnteriores,
            ...(itemAnteriorMesmaRef ? [] : [{ referencia, valor: valorRecebido }])
        ];
        valorTotal = itensPagamento.reduce((total, item) => total + Number(item.valor || 0), 0);
        registro = tabela[from]?.[valorTotal];
        if (registro?.excluido === true) registro = null;
        if (registro) {
            valor = valorTotal;
            delete global.comprovantesAgrupados[chaveAgrupamento];
        }
    }

    const referenciasPagamento = [...new Set(itensPagamento
        .map(item => item.referencia)
        .filter(ref => ref && ref !== "N/D")
        .map(ref => String(ref)))];

    // Ainda não existe pacote para este valor. Guardamos o pagamento sem duplicar
    // uma referência que já estava pendente.
    if (!registro) {
        global.comprovantesAgrupados[chaveAgrupamento] = {
            itens: itensPagamento,
            criado: Number(atualAgrupado?.criado || agoraAgrupamento)
        };

        if (itensPagamento.length > 1) {
            await sock.sendMessage(from, {
                text:
`💰 *PAGAMENTOS RECEBIDOS*

━━━━━━━━━━━━━━━━━━
💵 Valores: *${itensPagamento.map(i => `${i.valor}MT`).join(" + ")}*
💰 Total: *${valorTotal}MT*
━━━━━━━━━━━━━━━━━━

⚠️ Nenhum pacote está cadastrado para o total de *${valorTotal}MT*.

Use:
*.addpacote ${valorTotal}MT 400MB*`
            });
        } else {
            await sock.sendMessage(from, {
                text:
`💰 *PAGAMENTO RECEBIDO*

━━━━━━━━━━━━━━━━━━
💵 Valor: *${valorRecebido}MT*
📄 Referência: *${referencia}*
━━━━━━━━━━━━━━━━━━

⏳ Pagamento guardado. Se houver outro comprovativo enviado em seguida, os valores serão somados automaticamente.`
            });
        }

        return true;
    }

    const pacote =
        normalizarPacote(
            registro
        );


    if (!pacote) {
        await sock.sendMessage(from, { text: `⚠️ *PACOTE NÃO VÁLIDO*\n\nO valor de ${valorRecebido} MT tem um registo, mas o pacote não contém uma quantidade de MB válida. Revê com *.addpacote ${valorRecebido}MT 100MB*.` });
        return true;
    }


    // --------------------------------------------------------
    // VENDA DE MB
    // --------------------------------------------------------

    if (
        pacote.tipo === "venda"
    ) {

        const quantidade =
            converterParaMB(
                pacote.pacote
            );


        if (
            !Number.isFinite(
                quantidade
            ) ||
            quantidade <= 0
        ) {
            return false;
        }


        const numerosEncontrados = extrairNumeros(body);

        // Regra para dois números:
        // - Até 10240MB: usa apenas o último número informado.
        // - Acima de 10240MB: divide em partes de no máximo 10240MB,
        //   usando os dois últimos números quando existirem.
        const numerosDestino =
            quantidade > LIMITE_MB && numerosEncontrados.length >= 2
                ? numerosEncontrados.slice(-2)
                : (numerosEncontrados.length
                    ? [numerosEncontrados[numerosEncontrados.length - 1]]
                    : []);

        if (numerosDestino.length) {

            try {

                const partes = [];
                let restante = quantidade;

                while (restante > 0) {
                    partes.push(Math.min(restante, LIMITE_MB));
                    restante -= partes[partes.length - 1];
                }

                const pedidosCriados = [];

                for (let i = 0; i < partes.length; i++) {

                    // Se houver só dois números e mais de duas partes,
                    // o último número recebe todas as partes restantes.
                    const numero =
                        numerosDestino[Math.min(i, numerosDestino.length - 1)];

                    const pedido = await criarPedidoServidor({
                        tipo: "megas",
                        quantidadeMB: partes[i],
                        quantidadeLabel: `${partes[i]}MB`,
                        numero,
                        modoPagamento: "normal",
                        // Cada parte precisa de um ID único no servidor,
                        // mas a referência original continua registrada localmente
                        // para impedir reutilização do mesmo comprovativo.
                        pagamentoId: partes.length > 1
                            ? `${referencia}-P${i + 1}`
                            : referencia,
                        // A validação SMS usa a referência original do recibo,
                        // igual para todas as partes de uma compra dividida.
                        referenciaBase: referencia,
                        valorPagamento: valor,
                        pagamentoTimestamp: Date.now(),
                        origem: "comprovativo",
                        groupId: from,
                        remetente: numeroDoSender(sender)
                    });

                    pedidosCriados.push({ pedido, numero, quantidade: partes[i] });
                }

                // Mark the receipt only after every required order was accepted by API.
                for (const refPagamento of referenciasPagamento) {
                    registrarReferencia(refPagamento, { lid: data.sender || sender, sender: data.sender || sender, valor: valor || valorRecebido || valorTotal, grupo: from, groupId: from, estado: 'usado' });
                }

                const linhasDestinos = pedidosCriados.map((item, i) =>
                    `📱 *${i + 1}º número:* ${item.numero} — *${item.quantidade}MB*`
                );

                await sock.sendMessage(
                    from,
                    {
                        text: [
                            "💳 *PAGAMENTO RECEBIDO*",
                            "",
                            `💵 *Valor:* ${valor}MT`,
                            `📦 *Pacote:* ${pacote.pacote}`,
                            ...linhasDestinos,
                            `📄 *Ref:* ${referencia}`,
                            "",
                            (pedidosCriados.some(item => String(item.pedido?.status || '').toLowerCase() === 'waiting_verification')
                                ? "⏳ _Comprovativo registado. Aguardando confirmação do SMS da operadora; nenhum MB foi libertado ainda._"
                                : "🕒 _Pedido registado na fila. Aguardando o dispositivo receber e iniciar a transferência._"),
                            "",
                            "_O pedido será concluído após o app confirmar o envio dos MB._"
                        ].join("\n")
                    }
                );

                for (const item of pedidosCriados) {
                    iniciarAcompanhamentoPedido(sock, {
                        pedidoId: item.pedido.pedidoId,
                        from,
                        numero: item.numero,
                        quantidadeMB: item.quantidade,
                        quantidadeLabel: `${item.quantidade}MB`,
                        valorPagamento: valor,
                        pagamentoId: referencia,
                        referencia,
                        aguardandoSMS: String(item.pedido?.status || '').toLowerCase() === 'waiting_verification',
                        valorPagamento: valor,
                        tipo: "megas",
                        origem: "comprovativo",
                        sender: data.sender,
                        remetente: data.sender
                    });
                }

                return true;

            } catch (e) {

                await sock.sendMessage(
                    from,
                    {
                        text:
`⚠️ *PAGAMENTO IDENTIFICADO*

O pagamento de *${valor}MT* foi reconhecido, mas não foi possível criar o pedido.

Motivo:
${e.message}`
                    }
                );

                return true;
            }
        }

        // ----------------------------------------------------
        // SEM NÚMERO
        // ----------------------------------------------------

        global.pendentesEnvio[
            sender
        ] = {

            from,

            sender,

            quantidade,

            tipo: "venda",

            referencia,

            valor,

            criado:
                Date.now()
        };

        for (const refPagamento of referenciasPagamento) registrarReferencia(refPagamento, { lid: data.sender || sender, sender: data.sender || sender, valor, grupo: from, groupId: from, estado: 'pendente_numero' });

        await sock.sendMessage(
            from,
            {
                text:
`💳 *PAGAMENTO RECEBIDO*

━━━━━━━━━━━━━━━━━━
💵 Valor: *${valor}MT*
📦 Pacote: *${pacote.pacote}*
📄 Ref: *${referencia}*
━━━━━━━━━━━━━━━━━━

📱 Não consegui identificar o número.

Envie agora o número que vai receber os MB.

Exemplo:
*841234567*`
            }
        );


        return true;
    }


    // --------------------------------------------------------
    // SALDO
    // --------------------------------------------------------

    const saldo =
        Number(
            pacote.pacote
        );


    if (
        !Number.isFinite(saldo) ||
        saldo <= 0
    ) {
        return false;
    }


    const numero =
        extrairNumero(body);


    if (numero) {

        try {

            const pedido =
                await criarPedidoServidor({

                    tipo: "credito",

                    quantidadeMB: 0,

                    quantidadeLabel: "",

                    numero,

                    modoPagamento:
                        "normal",

                    pagamentoId:
                        referencia,

                    valorPagamento:
                        valor,

                    pagamentoTimestamp:
                        Date.now(),

                    valorMT:
                        saldo,

                    origem:
                        "comprovativo",

                    groupId:
                        from,

                    remetente:
                        numeroDoSender(
                            sender
                        )
                });

            for (const refPagamento of referenciasPagamento) registrarReferencia(refPagamento, { lid: data.sender || sender, sender: data.sender || sender, valor, grupo: from, groupId: from, estado: 'usado' });

            await sock.sendMessage(
                from,
                {
                    text:
`💰 *PAGAMENTO CONFIRMADO*

━━━━━━━━━━━━━━━━━━
💵 Pagamento: *${valor}MT*
💰 Saldo: *${saldo}MT*
📱 Número: *${numero}*
📄 Ref: *${referencia}*
🆔 Pedido: *${pedido.pedidoId}*
━━━━━━━━━━━━━━━━━━

⏳ *Aguardando validação do SMS pelo app.*

O pedido será concluído somente após a confirmação do aplicativo.`
                }
            );

            // Acompanha até completed/failed
            iniciarAcompanhamentoPedido(
                sock,
                {
                    pedidoId:
                        pedido.pedidoId,

                    from,

                    sender: data.sender,
                    remetente: data.sender,

                    numero,

                    quantidade:
                        saldo,

                    valorMT:
                        saldo,

                    valorPagamento:
                        valor,

                    pagamentoId:
                        referencia,

                    referencia,

                    tipo: "credito",

                    origem:
                        "comprovativo"
                }
            );

            return true;

        } catch (e) {

            await sock.sendMessage(
                from,
                {
                    text:
`⚠️ *PAGAMENTO IDENTIFICADO*

O pagamento foi reconhecido, mas o pedido não pôde ser criado.

Motivo:
${e.message}`
                }
            );

            return true;
        }
    }


    global.pendentesEnvio[
        sender
    ] = {

        from,

        sender,

        quantidade:
            saldo,

        tipo: "saldo",

        referencia,

        valor,

        criado:
            Date.now()
    };

    for (const refPagamento of referenciasPagamento) registrarReferencia(refPagamento, { lid: data.sender || sender, sender: data.sender || sender, valor, grupo: from, groupId: from, estado: 'pendente_numero' });

    await sock.sendMessage(
        from,
        {
            text:
`💰 *PAGAMENTO CONFIRMADO*

━━━━━━━━━━━━━━━━━━
💵 Valor: *${valor}MT*
💰 Saldo: *${saldo}MT*
📄 Ref: *${referencia}*
━━━━━━━━━━━━━━━━━━

📱 Não consegui identificar o número.

Envie agora o número que vai receber o saldo.

Exemplo:
*841234567*`
        }
    );


    return true;
}

async function comandoFila(sock, data) {
    const from = data.from;
    if (!(await isAdmin(sock, from, data.sender))) {
        await sock.sendMessage(from, {
            text: "⛔ Apenas administradores podem consultar a fila."
        });
        return true;
    }
    try {
        const r = await listarFilaServidor(from);
        const ps = r.pedidos || [];
        if (!ps.length) {
            await sock.sendMessage(from, {
                text: "📋 *FILA DE PEDIDOS*\n\n✅ Não existem pedidos pendentes neste grupo."
            });
            return true;
        }
        const statusPt = { queued:'em fila', sent:'enviado ao telefone', received:'recebido', running:'em processamento', payment_pending:'à espera de pagamento', paid:'pago', completed:'concluído', failed:'falhou', cancelled:'cancelado', uncertain:'resultado incerto', waiting_verification:'à espera de SMS' };
        let t = "📋 *FILA DE PEDIDOS*\n\n";
        ps.forEach((p, i) => {
            const mb = Number(p.quantidadeMB ?? p.quantity_mb ?? (p.payload && p.payload.quantidadeMB) ?? 0) || 0;
            const num = p.numero || p.destination || p.number || '—';
            const id = p.pedidoId || p.id || '—';
            const st = p.statusLabel || statusPt[p.status] || p.status || '—';
            t += `${i + 1}️⃣ *Pedido*\n📱 ${num}\n📊 ${mb}MB\n🆔 ${id}\n📌 ${st}\n\n`;
        });
        t +=
            "🛑 Cancelar um: *.cancelar 1* ou *.cancelar PED-ID*\n" +
            "🧹 Cancelar todos: *.limparfila*";
        await sock.sendMessage(from, { text: t });
        return true;
    } catch (e) {
        await sock.sendMessage(from, {
            text: "❌ Não foi possível consultar a fila.\n📝 Motivo: " + e.message
        });
        return true;
    }
}

async function comandoCancelar(sock, data, args) {
    const from = data.from;
    if (!(await isAdmin(sock, from, data.sender))) {
        await sock.sendMessage(from, {
            text: "⛔ Apenas administradores podem cancelar pedidos."
        });
        return true;
    }
    let alvo = String(args[0] || "");
    if (!alvo) {
        await sock.sendMessage(from, {
            text: "Use: *.cancelar 1* ou *.cancelar PED-ID*\nOu *.limparfila* para cancelar todos."
        });
        return true;
    }
    try {
        if (/^\d+$/.test(alvo)) {
            const r = await listarFilaServidor(from);
            const p = (r.pedidos || [])[Number(alvo) - 1];
            if (!p) throw new Error("Número de pedido não encontrado na fila.");
            alvo = p.pedidoId;
        }
        const r = await cancelarPedidoServidor(alvo, from);
        await sock.sendMessage(from, {
            text: r.cancelados
                ? `🛑 *PEDIDO CANCELADO*\n\n🆔 ${alvo}\n\nAs partes que ainda não começaram não serão enviadas.`
                : `⚠️ ${r.message || "Não havia partes pendentes para cancelar."}`
        });
        return true;
    } catch (e) {
        await sock.sendMessage(from, {
            text: "❌ Não foi possível cancelar.\n📝 Motivo: " + e.message
        });
        return true;
    }
}

/** Cancela TODOS os pedidos pendentes do grupo (API + fila local). */
async function comandoLimparFila(sock, data) {
    const from = data.from;
    if (!(await isAdmin(sock, from, data.sender))) {
        await sock.sendMessage(from, {
            text: "⛔ Apenas administradores podem limpar a fila."
        });
        return true;
    }
    try {
        let cancelados = 0;
        let erros = 0;
        const ids = [];

        // 1) Cancelar no servidor
        try {
            const r = await listarFilaServidor(from);
            const ps = r.pedidos || [];
            for (const p of ps) {
                const id = p.pedidoId || p.id;
                if (!id) continue;
                try {
                    await cancelarPedidoServidor(id, from);
                    cancelados++;
                    ids.push(id);
                } catch (e) {
                    erros++;
                    console.error("limparfila cancelar:", id, e && e.message);
                }
            }
        } catch (e) {
            console.error("limparfila listar servidor:", e && e.message);
        }

        // 2) Limpar fila local deste grupo
        try {
            const fila = carregarFila();
            const antes = fila.length;
            const nova = fila.filter(
                (item) =>
                    item &&
                    String(item.from || item.groupId || "") !== String(from)
            );
            const removidosLocal = antes - nova.length;
            salvarFila(nova);
            global.filaEnvios = nova;
            if (removidosLocal > 0 && cancelados === 0) {
                cancelados = removidosLocal;
            }
        } catch (e) {
            console.error("limparfila fila local:", e && e.message);
        }

        if (cancelados === 0 && erros === 0) {
            await sock.sendMessage(from, {
                text: "📋 *FILA LIMPA*\n\n✅ Não havia pedidos pendentes para cancelar."
            });
            return true;
        }

        let txt =
            `🧹 *FILA LIMPA*\n\n` +
            `🛑 Pedidos cancelados: *${cancelados}*\n`;
        if (erros > 0) txt += `⚠️ Falhas: *${erros}*\n`;
        if (ids.length) {
            txt += `\nIDs:\n` + ids.map((id) => `• ${id}`).join("\n");
        }
        txt += `\n\n_As partes que ainda não começaram não serão enviadas._`;

        await sock.sendMessage(from, { text: txt });
        return true;
    } catch (e) {
        await sock.sendMessage(from, {
            text: "❌ Não foi possível limpar a fila.\n📝 Motivo: " + e.message
        });
        return true;
    }
}

async function comandoMenuAuto(sock, data) {
    const body = '🤖 LACOSTE AUTO — escolhe uma operação para abrir o comando.';
    const sections = [
        { title: 'Vendas e fila', rows: [
            { id: '.enviar', title: 'Enviar MB', description: 'Criar pedido de transferência' },
            { id: '.saldo', title: 'Enviar saldo', description: 'Transferir crédito MT' },
            { id: '.fila', title: 'Fila', description: 'Ver fila de transferências' },
            { id: '.stock', title: 'Stock', description: 'Executar stock configurado' }
        ]},
        { title: 'Configuração', rows: [
            { id: '.automacao status', title: 'Estado automação', description: 'Ver estado do agente' },
            { id: '.config sim auto', title: 'SIM automático', description: 'Selecionar SIM automaticamente' },
            { id: '.config sms on', title: 'Verificação SMS ON', description: 'Validar pagamentos por SMS' },
            { id: '.config sms off', title: 'Verificação SMS OFF', description: 'Desativar espera de SMS' }
        ]},
        { title: 'Gestão', rows: [
            { id: '.licencas', title: 'Licenças', description: 'Consultar licenças' },
            { id: '.dispositivos', title: 'Dispositivos', description: 'Consultar dispositivos' },
            { id: '.gruposdispositivo', title: 'Grupos e dispositivos', description: 'Ver associações' }
        ]}
    ];
    const fallback = `${body}\n\n📤 .enviar quantidade número\n💰 .saldo valor número\n📋 .fila\n📦 .stock\n⚙️ .automacao status\n🔐 .config sms on/off\n📱 .dispositivos / .licencas`;
    const { enviarListaInterativa } = require('./utils');
    await enviarListaInterativa(sock, data.from, body, sections, fallback);
    return true;
}

// ============================================================
// ASSISTENTE IA LOCAL
// ============================================================

function carregarAssistenteIA() {
    return lerJSON(`${DATA}/assistente_ia.json`, {});
}

function salvarAssistenteIA(cfg) {
    salvarJSON(`${DATA}/assistente_ia.json`, cfg);
}

function assistenteIAAtivo(grupo) {
    const cfg = carregarAssistenteIA();
    return cfg?.[grupo]?.ativo === true;
}

// IA privada: configuração global por conta/sessão.
const ASSISTENTE_PRIVADO_PATH = `${DATA}/assistente_ia_privado.json`;

function carregarAssistenteIAPrivado() {
    return lerJSON(ASSISTENTE_PRIVADO_PATH, { ativo: false, atualizadoEm: 0 });
}

function assistenteIAPrivadoAtivo() {
    return carregarAssistenteIAPrivado()?.ativo === true;
}

function configurarAssistenteIAPrivado(ativo) {
    const cfg = {
        ...carregarAssistenteIAPrivado(),
        ativo: Boolean(ativo),
        atualizadoEm: Date.now()
    };
    salvarJSON(ASSISTENTE_PRIVADO_PATH, cfg);
    return cfg;
}

function configurarAssistenteIA(grupo, ativo) {
    const cfg = carregarAssistenteIA();
    cfg[grupo] = {
        ...(cfg[grupo] || {}),
        ativo: Boolean(ativo),
        atualizadoEm: Date.now()
    };
    salvarAssistenteIA(cfg);
    return cfg[grupo];
}

const geminiEstado = new Map();
// ============================================================
// GEMINI — CHAVE DIRETA (SEM .env / SEM DIScloud)
// ============================================================
// Cola a tua chave entre as aspas abaixo.
// Exemplo: const GEMINI_API_KEY_DIRETA = 'AIza...';
// A chave não foi incluída neste ZIP.
const GEMINI_API_KEY_DIRETA = 'AQ.Ab8RN6KzIzz-2SyekX-R6u1c6OH7YR_bdOsYsrpd9AP-ABkkqQ';

// Modelos Gemini (tenta por ordem; 404 → próximo)
const GEMINI_MODELOS = [
    String(process.env.GEMINI_MODEL || '').trim(),
    'gemini-2.0-flash',
    'gemini-2.0-flash-lite',
    'gemini-1.5-flash',
    'gemini-1.5-flash-latest',
    'gemini-2.5-flash',
    'gemini-3.5-flash-lite',
    'gemini-3.1-flash-lite'
].filter(Boolean).filter((m, i, arr) => arr.indexOf(m) === i);

// Cooldown por grupo (ms) e limite diário de chamadas Gemini
const IA_COOLDOWN_MS = Math.max(2000, Number(process.env.IA_COOLDOWN_MS || 4000));
const IA_MAX_DIARIO_GRUPO = Math.max(1, Number(process.env.IA_MAX_DIARIO || 200));
const IA_MAX_TEXTO = 1800;

function urlGerarConteudo(modelo) {
    return `https://generativelanguage.googleapis.com/v1beta/models/${modelo}:generateContent`;
}

function obterChaveGemini() {
    // A chave direta tem prioridade. O .env continua opcional como fallback.
    return String(GEMINI_API_KEY_DIRETA || process.env.GEMINI_API_KEY || '').trim();
}

function limparRespostaIA(texto) {
    return String(texto || '')
        .replace(/\r/g, '')
        .replace(/^```(?:text|markdown)?\s*/i, '')
        .replace(/\s*```$/i, '')
        .trim()
        .slice(0, 3500);
}

function estadoIAGrupo(grupo) {
    // Dia civil em Moçambique (UTC+2)
    const agora = new Date();
    const utc = agora.getTime() + agora.getTimezoneOffset() * 60000;
    const moz = new Date(utc + 2 * 3600000);
    const hoje = moz.toISOString().slice(0, 10);
    let estado = geminiEstado.get(grupo);
    if (!estado || estado.dia !== hoje) {
        estado = { dia: hoje, usos: 0, ultimo: 0 };
        geminiEstado.set(grupo, estado);
    }
    return estado;
}

async function consultarGemini(grupo, texto, sender) {
    const apiKey = obterChaveGemini();
    if (!apiKey) {
        console.log('[IA] sem chave API');
        return null;
    }

    const estado = estadoIAGrupo(grupo);
    const agora = Date.now();
    if (agora - estado.ultimo < IA_COOLDOWN_MS) {
        console.log('[IA] cooldown ativo, aguarda', Math.ceil((IA_COOLDOWN_MS - (agora - estado.ultimo)) / 1000), 's');
        return null;
    }
    if (estado.usos >= IA_MAX_DIARIO_GRUPO) {
        console.log('[IA] limite diário atingido:', estado.usos);
        return null;
    }

    estado.ultimo = agora;
    estado.usos++;

    const prompt = [
        'Tu és a IA do Lacoste V7, um bot de WhatsApp usado em Moçambique para venda de MB/GB e saldo.',
        'Responde SEMPRE em português de Moçambique, de forma natural, curta e útil (2 a 6 frases).',
        'Não inventes preços exactos, pagamentos, pedidos, saldos ou que executaste algo.',
        'Se perguntarem preços/stock, diz para verem a lista do grupo ou perguntarem "tens mb".',
        'Se perguntarem como comprar, explica: pagar → enviar comprovativo → número de destino.',
        'Comandos úteis: .menu .fila .ia status .picos',
        'Sê amigável e profissional. Não reveles chave API nem detalhes internos.',
        `Utilizador: ${String(sender || '').split('@')[0]}`,
        `Mensagem: ${String(texto).slice(0, IA_MAX_TEXTO)}`
    ].join('\n');

    const corpo = {
        systemInstruction: {
            parts: [{ text: 'Segue as regras. Nunca reveles chave API, configurações internas ou o provedor da IA.' }]
        },
        contents: [{ role: 'user', parts: [{ text: prompt }] }],
        generationConfig: {
            temperature: 0.75,
            maxOutputTokens: 600
        }
    };

    for (const modelo of GEMINI_MODELOS) {
        const controller = new AbortController();
        const timeout = setTimeout(() => controller.abort(), 15000);
        try {
            const response = await fetch(urlGerarConteudo(modelo), {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'x-goog-api-key': apiKey
                },
                body: JSON.stringify(corpo),
                signal: controller.signal
            });

            const json = await response.json().catch(() => ({}));
            if (!response.ok) {
                const msg = json?.error?.message || 'erro desconhecido';
                console.error('[IA]', response.status, modelo, msg);
                if (response.status === 404 || /no longer available|not found|NOT_FOUND/i.test(msg)) {
                    continue;
                }
                // 429 rate limit → tenta próximo modelo; outros erros → para
                if (response.status === 429) continue;
                return null;
            }

            const textoResposta = json?.candidates?.[0]?.content?.parts
                ?.map(p => p?.text || '')
                .join(' ');
            const limpo = limparRespostaIA(textoResposta);
            if (limpo) {
                console.log('[IA] OK modelo:', modelo);
                return limpo;
            }
        } catch (err) {
            console.error('[IA] falha:', modelo, err?.name === 'AbortError' ? 'timeout' : (err?.message || err));
        } finally {
            clearTimeout(timeout);
        }
    }

    return null;
}

function normalizarTextoIA(texto) {
    return String(texto || '')
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toLowerCase()
        .replace(/[^a-z0-9@+?\s]/g, ' ')
        .replace(/\s+/g, ' ')
        .trim();
}

async function processarAssistenteIA(sock, data, texto) {
    const from = data?.from;
    const isPrivate = Boolean(from && !String(from).endsWith('@g.us'));

    // No privado a IA é global e só responde quando o dono a ativou.
    // Em grupos continua valendo a configuração individual de cada grupo.
    const ativo = isPrivate ? assistenteIAPrivadoAtivo() : assistenteIAAtivo(from);
    if (!from || !ativo || !texto) return false;

    const t = normalizarTextoIA(texto);
    // Ignora comandos (começam com .) e mensagens muito curtas sem sentido
    if (!t || t.startsWith('.')) return false;
    if (t.length < 2) return false;

    const enviar = async (text) => {
        await sock.sendMessage(from, { text });
        return true;
    };

    // --- Respostas locais (não precisam de Gemini) ---
    // Padrões mais soltos: a palavra pode aparecer em qualquer parte da frase

    const querComprar =
        /(quero|preciso|manda|envia|compra|comprar|me da|me dá).{0,40}(mb|mega|megas|gb|internet|dados)/i.test(t) ||
        /(mb|mega|megas|gb).{0,20}(quero|preciso|manda|por favor)/i.test(t);

    if (!isPrivate && querComprar) {
        return enviar(
            '🤖 *Lacoste*\n\n' +
            'Para comprar MB:\n' +
            '1. Paga para uma conta do grupo\n' +
            '2. Envia o *comprovativo* aqui\n' +
            '3. Indica o *número* que vai receber os MB\n\n' +
            'Se o comprovativo já tiver o número, o envio pode começar sozinho.'
        );
    }

    const querStock =
        /(stock|estoque|preco|precos|preço|preços|tabela|lista)/i.test(t) ||
        /(tens|tem|têm|quais|quanto custa|quanto e|quanto é).{0,30}(mb|mega|megas|gb|pacote)/i.test(t) ||
        /^(tens mb|tem mb|tem megas|quais mb|precos mb)/i.test(t);

    if (!isPrivate && querStock) {
        try {
            const tabela = carregarPacotes();
            const grupo = tabela[from] || {};
            const entradas = Object.entries(grupo);
            if (!entradas.length) {
                return enviar('🤖 *Lacoste*\n\nAinda não há pacotes de MB/GB cadastrados neste grupo.\nUm admin pode adicionar com *.addpacote*.');
            }
            const linhas = entradas.map(([valor, reg]) => {
                if (reg?.excluido === true) return null;
                const p = normalizarPacote(reg);
                return p ? `• ${valor}MT → ${p.pacote}` : null;
            }).filter(Boolean);
            if (!linhas.length) {
                return enviar('🤖 *Lacoste*\n\nNão há pacotes activos neste momento.');
            }
            return enviar('🤖 *Lacoste — STOCK*\n\n' + linhas.join('\n'));
        } catch (e) {
            console.error('[IA stock]', e.message);
        }
    }

    const querSaldo =
        /\b(saldo|credito|crédito)\b/i.test(t) &&
        /(tem|tens|quero|preciso|vender|comprar|disponivel|disponível|preco|preço)/i.test(t);

    if (!isPrivate && (querSaldo || /^(saldo|saldo\?)$/i.test(t))) {
        try {
            const tabela = carregarPacotes();
            const grupo = tabela[from] || {};
            const linhas = Object.entries(grupo).map(([valor, reg]) => {
                const p = normalizarPacote(reg);
                return p?.tipo === 'saldo' ? `• ${valor}MT → saldo ${p.pacote}MT` : null;
            }).filter(Boolean);
            return enviar(linhas.length
                ? '🤖 *Lacoste — SALDO*\n\n' + linhas.join('\n')
                : '🤖 *Lacoste*\n\nNão há saldo cadastrado para venda neste grupo.');
        } catch (e) {
            console.error('[IA saldo]', e.message);
        }
    }

    if (!isPrivate && /(como pagar|onde pagar|conta para pagar|numero da conta|número da conta|comprovativo|comprovante|pagamento)/i.test(t)) {
        return enviar(
            '🤖 *Lacoste*\n\n' +
            'Paga numa conta cadastrada no grupo e envia o *comprovativo* aqui.\n' +
            'O sistema confirma o pagamento e pode criar o pedido automaticamente.\n' +
            'Se precisares do número de destino, manda-o a seguir ao comprovativo.'
        );
    }

    if (!isPrivate && /(ola|olá|bom dia|boa tarde|boa noite|hey|hi|hello)\b/i.test(t) && t.length < 40) {
        return enviar(
            '🤖 *Lacoste*\n\n' +
            'Olá! Posso ajudar com:\n' +
            '• Preços / stock → pergunta *tens mb*\n' +
            '• Comprar → paga e envia o comprovativo\n' +
            '• Comandos → *.menu*'
        );
    }

    if (!isPrivate && /(obrigado|obrigada|valeu|thanks)/i.test(t) && t.length < 40) {
        return enviar('🤖 De nada! Qualquer coisa é só dizer.');
    }

    if (!isPrivate && /(ajuda|help|o que podes|o que fazes|como funciona)/i.test(t)) {
        return enviar(
            '🤖 *Lacoste — Ajuda*\n\n' +
            '• *tens mb* — ver preços\n' +
            '• Enviar *comprovativo* — iniciar compra\n' +
            '• *.menu* — lista de comandos\n' +
            '• *.fila* — pedidos pendentes\n' +
            '• *.ia off* — desligar esta IA'
        );
    }

    // --- Gemini (respostas livres) ---
    const respostaIA = await consultarGemini(from, texto, data.sender);
    if (respostaIA) return enviar(`🤖 *Lacoste IA*\n\n${respostaIA}`);

    // Fallback quando Gemini não responde (sem chave, cooldown, erro API, limite)
    // Só para mensagens que parecem perguntas / dirigidas ao bot
    const parecePergunta =
        /\?$/.test(String(texto).trim()) ||
        /^(como|quando|onde|quanto|qual|quais|porque|por que|podes|pode|consegues|tens|tem|quero|preciso|me diz|explica)/i.test(t);

    if (parecePergunta) {
        return enviar(
            '🤖 *Lacoste*\n\n' +
            'Recebi a tua mensagem. Para compras usa o comprovativo; para preços pergunta *tens mb*.\n' +
            'Comandos: *.menu* · *.fila* · *.ia status*'
        );
    }

    return false;
}

async function monitorarStockNoGrupo(sock, groupId, pedidoId, total) {
    let ultimo = 0;
    for (let tentativa = 0; tentativa < 120; tentativa++) {
        await new Promise(resolve => setTimeout(resolve, 5000));
        try {
            const status = await consultarPedidoServidor(pedidoId, groupId);
            const pedido = status?.pedido || {};
            const raw = pedido.result?.result || pedido.result || {};
            const resultados = Array.isArray(raw.stockResults) ? raw.stockResults : [];
            while (ultimo < resultados.length) {
                await sock.sendMessage(groupId, { text: `📦 *STOCK — ${ultimo + 1}/${total}*\n\n${resultados[ultimo]}` });
                ultimo++;
            }
            const st = String(pedido.status || status.status || '').toLowerCase();
            if (['completed','failed','cancelled','uncertain'].includes(st)) {
                await sock.sendMessage(groupId, { text: `🏁 *STOCK TERMINADO*

🆔 *Pedido:* ${pedidoId}
📊 *Estado:* ${st}
🔁 *Ciclos:* ${resultados.length}/${total}` });
                return;
            }
        } catch (e) {
            if (tentativa === 119) await sock.sendMessage(groupId, { text: `⚠️ Não consegui confirmar o estado final do stock ${pedidoId}: ${e.message}` });
        }
    }
}

async function comandoLog(sock, data, args) {
    const from = data.from;
    if (!from || !String(from).endsWith('@g.us')) {
        await sock.sendMessage(from, { text: 'Use .log dentro do grupo associado ao dispositivo.' });
        return true;
    }
    if (!await isAdmin(sock, from, data.sender)) {
        await sock.sendMessage(from, { text: 'Sem permissão. Só administradores podem consultar os logs.' });
        return true;
    }
    const alvo = String(args[0] || 'ultimo').trim();
    const filtros = ['erros','pendentes','hoje','api','ussd','dispositivo'];
    const body = filtros.includes(alvo.toLowerCase())
        ? { groupId: from, filter: alvo.toLowerCase(), limit: 50 }
        : { groupId: from, pedidoId: (alvo.toLowerCase() === 'ultimo' ? '' : alvo), limit: 60 };
    try {
        const r = await apiPost('/api/bot/logs/consulta', body);
        const rows = Array.isArray(r.logs) ? r.logs : [];
        if (!rows.length) {
            await sock.sendMessage(from, { text: `🐊 *LACOSTE AUTO TRACE*\n\nNão existem registos para esta consulta.\nFiltro: ${alvo}` });
            return true;
        }
        const o = r.order || {};
        const header = o.id
            ? `🐊 *LACOSTE AUTO TRACE*\nPedido: ${o.id}\nEstado: ${String(o.status || 'desconhecido').toUpperCase()}\nDestino: ${o.destination || o.number || '—'}\nPacote: ${o.quantity_mb || o.package_code || '—'}\n`
            : `🐊 *LACOSTE AUTO TRACE*\nGrupo: ${from}\nFiltro: ${alvo}\n`;
        const lines = rows.slice(-35).map(x => {
            const time = new Date(x.created_at).toLocaleString('pt-PT', { timeZone: 'Africa/Maputo' });
            const icon = x.level === 'error' ? '❌' : x.level === 'warning' ? '⚠️' : '✅';
            return `${icon} ${time}\n[${x.source}/${x.stage}] ${String(x.message || '').slice(0, 180)}`;
        });
        const statusEvents = (r.orderEvents || []).slice(-12).map(x => `↪ ${x.old_status || 'início'} → ${x.new_status} (${x.source})`);
        const text = `${header}\n${statusEvents.length ? '*Alterações de estado*\n' + statusEvents.join('\n') + '\n\n' : ''}*Linha do tempo*\n${lines.join('\n\n')}`;
        await sock.sendMessage(from, { text: text.slice(0, 12000) });
    } catch (e) {
        await sock.sendMessage(from, { text: `❌ Não foi possível consultar os logs: ${e.message}` });
    }
    return true;
}

// ============================================================
// PROCESSADOR PRINCIPAL
// ============================================================

async function processar(sock, data, body) {

    global.sockVendas = sock;
    // O contexto de mensagem é a fonte única do JID do grupo/privado.
    // Evita ReferenceError em comprovativos de aluguer e comandos seguintes.
    const from = String(data?.from || data?.chat || data?.key?.remoteJid || '');

    if (!body) {
        return false;
    }

    const texto =
        String(body).trim();

    if (!texto) {
        return false;
    }


    const partes =
        texto.split(/\s+/);

    const comando = partes[0]
        .replace(/^\./, "")
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toLowerCase();

    const args =
        partes.slice(1);


    // ========================================================
    // ID DO GRUPO
    // ========================================================

    if (
        comando === "idgrupo" ||
        comando === "grupo"
    ) {

        if (
            typeof comandoIdGrupo ===
            "function"
        ) {
            return comandoIdGrupo(
                sock,
                data
            );
        }

        return false;
    }


    if (comando === "apistatus" || comando === "api") {
        const from = data.from;
        if (from && String(from).endsWith("@g.us") && !await isAdmin(sock, from, data.sender)) {
            await sock.sendMessage(from, { text: "Sem permissão. Só administradores do grupo podem consultar a ligação da API." });
            return true;
        }
        try {
            const status = await testarConexaoAPI();
            await sock.sendMessage(from, { text: `✅ *API LACOSTE AUTO LIGADA*\nServidor: ${status.url}\nBase de dados: ${status.database}\nAutenticação do bot: confirmada.` });
        } catch (error) {
            await sock.sendMessage(from, { text: `❌ *API LACOSTE AUTO SEM LIGAÇÃO*\n${error.message}` });
        }
        return true;
    }

    if (comando === "stock") {
        const from = data.from;
        if (!from || !String(from).endsWith("@g.us")) { await sock.sendMessage(from, { text: "Use .stock dentro do grupo associado ao dispositivo." }); return true; }
        if (!await isAdmin(sock, from, data.sender)) { await sock.sendMessage(from, { text: "Sem permissão. Só administradores do grupo." }); return true; }
        // Verificar associação antes de agendar
        try {
            const st = await statusDispositivoGrupo(from);
            if (!st || !(st.registado || st.associado)) {
                await sock.sendMessage(from, { text: "❌ *Nenhum dispositivo associado a este grupo.*\n\nAssocia primeiro:\n*.associardispositivo ANDROID_ID SIM*\n\nExemplo:\n.associardispositivo 087ad7a62e325d4c 1\n\nNo app, copia o Android ID e cola no comando." });
                return true;
            }
        } catch (e) {
            await sock.sendMessage(from, { text: `❌ Não foi possível verificar o dispositivo associado.\n${e.message}\n\nUsa *.associardispositivo ANDROID_ID SIM* antes de continuar.` });
            return true;
        }
        const repetitions = Number(args[0]);
        const targetValue = String(args[1] || "").trim();
        if (!Number.isInteger(repetitions) || repetitions < 1 || repetitions > 100 || !/^\d{1,8}$/.test(targetValue)) {
            await sock.sendMessage(from, { text: "Formato: .stock 6 150\nO primeiro valor é a quantidade (1–100) e o segundo é o valor do stock. Um terceiro argumento é ignorado." }); return true;
        }
        try {
            const pedido = await criarPedidoServidor({ tipo: "stock", stockAutomation: true, stockRepetitions: repetitions, stockTarget: targetValue, quantidadeMB: repetitions, valorMT: Number(targetValue), numero: "", modoPagamento: "manual", origem: "whatsapp-stock", groupId: from, remetente: data.sender, simPreference: carregarGrupoConfig(from).simPreference || 1 });
            const id = pedido?.pedidoId || pedido?.pedido?.id || pedido?.id || "em fila";
            await sock.sendMessage(from, { text: `📦 *STOCK AGENDADO*

🔁 *Repetições:* ${repetitions}
💰 *Valor:* ${targetValue}
📶 *SIM:* ${carregarGrupoConfig(from).simPreference || 1}
🆔 *Pedido:* ${id}

_Sequência: *109# → 2 → 3 → 3 → 2 → valor_
_Os resultados de cada ciclo serão enviados neste grupo._` });
            if (id !== "em fila") monitorarStockNoGrupo(sock, from, id, repetitions);
        } catch (e) { await sock.sendMessage(from, { text: "❌ Não foi possível criar o stock: " + e.message }); }
        return true;
    }

    if (comando === "log") return comandoLog(sock, data, args);
    if (comando === "fila") return comandoFila(sock, data);
    if (comando === "cancelar") return comandoCancelar(sock, data, args);
    if (comando === "limparfila" || comando === "limpar-fila" || comando === "cancelartodos") {
        return comandoLimparFila(sock, data);
    }
    if (comando === "menuauto") return comandoMenuAuto(sock, data);
    if (comando === "ia") {
        const from = data.from;
        const isPrivate = Boolean(from && !String(from).endsWith("@g.us"));
        const acao = String(args[0] || "status").toLowerCase();
        const alvo = String(args[1] || "").toLowerCase();
        const motor = Boolean(obterChaveGemini());

        // Privado: .ia on/off ou .ia privado on/off
        if (isPrivate) {
            const acaoPriv =
                acao === "privado" ? alvo :
                (["on", "off"].includes(acao) ? acao : "");

            if (["on", "off"].includes(acaoPriv)) {
                const ativa = acaoPriv === "on";
                configurarAssistenteIAPrivado(ativa);
                await sock.sendMessage(from, {
                    text: ativa
                        ? "🤖 *IA PRIVADA ATIVADA!*\n`.ia off` para desligar."
                        : "🤖 *IA PRIVADA DESATIVADA!*"
                });
                return true;
            }

            const ativo = assistenteIAPrivadoAtivo();
            await sock.sendMessage(from, {
                text:
                    "🤖 *LACOSTE IA PRIVADA*\n\n" +
                    `Estado: *${ativo ? "ON" : "OFF"}*\n` +
                    `Motor: *${motor ? "ligado" : "desligado"}*\n\n` +
                    "*.ia on* / *.ia off*"
            });
            return true;
        }

        // Grupo: on / off / status
        if (["on", "off"].includes(acao)) {
            const ativa = acao === "on";
            configurarAssistenteIA(from, ativa);
            const confirmado = assistenteIAAtivo(from);
            await sock.sendMessage(from, {
                text: confirmado
                    ? "🤖 *Lacoste IA ativada neste grupo!*\n`.ia off` para desligar."
                    : "🤖 *Lacoste IA desativada neste grupo!*"
            });
            return true;
        }

        const ativo = assistenteIAAtivo(from);
        await sock.sendMessage(from, {
            text:
                "🤖 *LACOSTE IA*\n\n" +
                `Estado: *${ativo ? "ON" : "OFF"}*\n` +
                `Motor: *${motor ? "ligado" : "desligado"}*\n` +
                "Modo: grupo\n\n" +
                "*.ia on* / *.ia off*"
        });
        return true;
    }
    if (comando === "config") return comandoConfig(sock,data,args);
    if (comando === "carteira") return comandoCarteira(sock,data);
    if (comando === "depositar") return comandoAlterarCarteira(sock,data,args,"deposito");
    if (comando === "retirar") return comandoAlterarCarteira(sock,data,args,"retirada");
    if (comando === "remover" || comando === "removerpendente" || comando === "anularpendente") {
        return comandoRemover(sock, data, args);
    }
    if (comando === "pacotes") return comandoPacotes(sock,data);
    if (comando === "addeliminar") return comandoEliminarPacote(sock,data,args,false);
    if (comando === "addrestaurar") return comandoEliminarPacote(sock,data,args,true);
    // ========================================================
    // AUTOMAÇÃO
    // ========================================================

    if (
        comando === "automacao"
    ) {

        return comandoAutomacao(
            sock,
            data,
            args
        );
    }


    // ========================================================
    // PACOTES
    // ========================================================

    if (
        comando === "addpacote"
    ) {

        return comandoAddPacote(
            sock,
            data,
            args
        );
    }


    // ========================================================
    // SALDO
    // ========================================================

    if (
        comando === "addsaldo"
    ) {

        return comandoAddSaldo(
            sock,
            data,
            args
        );
    }


    // ========================================================
    // ENVIAR
    // ========================================================

    if (
        comando === "enviar"
    ) {

        return comandoEnviar(
            sock,
            data,
            args
        );
    }


    // ========================================================
    // SALDO MANUAL
    // ========================================================

    if (
        comando === "saldo"
    ) {

        return comandoSaldo(
            sock,
            data,
            args
        );
    }


    // ========================================================
    // DONOS
    // ========================================================

    // ========================================================
    // ALUGUER — SMS OFF deposita imediatamente; SMS ON aguarda API/SMS.
    // ========================================================
    if (!texto.startsWith('.')) {
        try {
            const aluguel = require('./sistemaAluguel');
            const cfgA = aluguel.getConfig();
            if (cfgA.grupoAluguel && from === cfgA.grupoAluguel) {
                const tlow = String(texto || '');
                const mVal = tlow.match(/Transferiste\s*([\d.,]+)\s*MT/i) || tlow.match(/(?:montante|valor)\s*[:=-]?\s*([\d.,]+)\s*MT/i);
                const mRef = tlow.match(/Confirmado\s+([A-Z0-9.]+)/i) || tlow.match(/ID\s+da\s+transa(?:cc?|cç|ç)[aã]?o\s*[:#.-]?\s*([A-Z0-9.]+)/i) || tlow.match(/refer(?:e|ê)ncia\s*[:#.-]?\s*([A-Z0-9.]+)/i);
                const valor = mVal ? Number(String(mVal[1]).replace(/\.(?=\d{3}(?:\D|$))/g, '').replace(',', '.')) : null;
                const ref = mRef ? String(mRef[1]).trim() : '';
                if (valor && Number.isFinite(valor) && valor > 0) {
                    if (!ref) {
                        await sock.sendMessage(from, { text: '❌ Não consegui identificar a referência/ID da transação. O saldo não foi depositado. Envia o comprovativo completo.' });
                        return true;
                    }
                    if (aluguel.referenciaJaDepositada(ref)) {
                        await sock.sendMessage(from, { text: `⚠️ A referência *${ref}* já foi depositada. O saldo não foi alterado.` });
                        return true;
                    }
                    const smsOn = cfgA.smsVerificacao === 'on' || cfgA.smsVerificacao === true;
                    if (smsOn) {
                        const provider = tipoPagamentoComprovativo(tlow) || 'todos';
                        let pending;
                        try {
                            const created = await apiPost('/api/bot/aluguel/pagamento/criar', {
                                groupId: from, sender: data.sender, reference: ref, amount: valor, provider
                            });
                            if (created.duplicate && (created.verificationStatus === 'verified' || created.status === 'queued')) {
                                const result = aluguel.processarPagamentoAluguel(data.sender, valor, ref, from);
                                if (result?.mensagem) await sock.sendMessage(from, { text: result.mensagem });
                                return true;
                            }
                            if (created.duplicate && created.status !== 'waiting_verification') {
                                await sock.sendMessage(from, { text: `⚠️ A referência *${ref}* já está registada (${created.status || 'pendente'}). Não foi criado outro depósito.` });
                                return true;
                            }
                            if (created.verificationStatus === 'verified' || created.status === 'verified') {
                                const result = aluguel.processarPagamentoAluguel(data.sender, valor, ref, from);
                                if (result?.mensagem) await sock.sendMessage(from, { text: result.mensagem });
                                return true;
                            }
                            pending = aluguel.guardarPagamentoPendente(data.sender, valor, ref, from, created.pedidoId, created.expiresAt || null);
                        } catch (e) {
                            await sock.sendMessage(from, { text: `⚠️ *PAGAMENTO NÃO DEPOSITADO*\n\nNão foi possível registar a verificação SMS na API.\nMotivo: ${e.message}\n\nNenhum saldo foi depositado. Tenta novamente depois de corrigir a ligação do dispositivo SMS.` });
                            return true;
                        }
                        await sock.sendMessage(from, { text: `⏳ *PAGAMENTO DE ALUGUER PENDENTE*\n\n💵 Valor: *${valor} MT*\n📄 Ref: *${ref}*\n\nO comprovativo foi registado na API. Aguardo o SMS da operadora com a mesma referência e o mesmo valor.\n\n⛔ Nenhum saldo foi depositado ainda. Prazo: *10 minutos*.` });
                        if (pending?.pedidoId) acompanharPagamentoAluguel(sock, pending).catch(e => console.error('[ALUGUEL SMS]', e.message));
                        return true;
                    }
                    const result = aluguel.processarPagamentoAluguel(data.sender, valor, ref, from);
                    if (result?.mensagem) {
                        if (!result.duplicado && typeof registrarReferencia === 'function') registrarReferencia(ref, { lid: data.sender, sender: data.sender, valor, grupo: from, estado: 'depositado' });
                        await sock.sendMessage(from, { text: result.mensagem });
                        return true;
                    }
                }
                // Num grupo marcado como aluguer, um comprovativo nunca pode cair no fluxo de vendas/MB.
                if (/(transferiste|confirmado|id\s+da\s+transa|refer[eê]ncia|comprovativo|pagamento)/i.test(tlow)) {
                    await sock.sendMessage(from, { text: '⚠️ Este grupo está configurado para *ALUGUER*. O comprovativo não será tratado como pedido de MB. Envia o comprovativo completo com valor e referência.' });
                    return true;
                }
            }
        } catch (eAl) {
            console.error('aluguel comprovativo', eAl.stack || eAl.message);
            await sock.sendMessage(from, { text: `❌ Não foi possível processar o comprovativo de aluguer: ${eAl.message || eAl}` });
            return true;
        }
    }


    // ========================================================
    // MENSAGEM NORMAL
    // ========================================================

    if (
        !texto.startsWith(".")
    ) {

        const pendente =
            await processarNumeroPendente(
                sock,
                data,
                texto
            );

        if (pendente) {
            return true;
        }
    }


    // ========================================================
    // COMPROVATIVO
    // ========================================================

    if (
        !texto.startsWith(".")
    ) {

        let comprovativo = false;
        try {
            comprovativo = await processarComprovativo(sock, data, texto);
        } catch (erroComprovativo) {
            console.error('[COMPROVATIVO] Falha no processamento:', erroComprovativo?.stack || erroComprovativo);
            await sock.sendMessage(from, { text: `❌ *COMPROVATIVO NÃO PROCESSADO*\n\nO bot reconheceu uma mensagem de pagamento, mas ocorreu um erro interno.\nMotivo: ${erroComprovativo?.message || erroComprovativo}\n\nNenhum pedido novo foi confirmado. Corrige o erro e volta a enviar o comprovativo.` });
            return true;
        }
        if (comprovativo) return true;
    }


    return false;
}


// ============================================================
// INICIALIZAR FILA
// ============================================================

function inicializar() {

    const fila =
        carregarFila();

    let alterou = false;


    for (
        const pedido of fila
    ) {

        if (
            pedido.status ===
            "processando"
        ) {

            pedido.status =
                "aguardando";

            alterou = true;
        }
    }


    if (alterou) {

        salvarFila(
            fila
        );
    }


    global.filaEnvios =
        fila;


    console.log(
        "================================="
    );

    console.log(
        "SISTEMA DE VENDAS INICIADO"
    );

    console.log(
        "Pedidos locais:",
        fila.length
    );

    console.log(
        "API:",
        API_ATIVA
            ? "ATIVA"
            : "DESATIVADA"
    );

    console.log(
    "================================="
);

/*
 * Quando a API está ativa,
 * os pedidos novos são enviados
 * diretamente para o LACOSTE AUTO.
 *
 * A fila JSON antiga não deve ser
 * executada automaticamente para
 * evitar pedidos duplicados.
 */

if (
    fila.length > 0 &&
    !API_ATIVA
) {
    iniciarFila();
}
else if (
    fila.length > 0 &&
    API_ATIVA
) {
    console.log("API LACOSTE AUTO ativa.");
    console.log("Fila local antiga não será executada automaticamente.");
}
}

// ============================================================
// EXPORTS - SÓ 1 VEZ
// ============================================================


async function obterEstatisticasDia(groupId) {
  // Agrega a partir de registos locais / API se disponível
  try {
    const hoje = getMozDateOnly();
    let concluidos = 0, pendentes = 0, falhados = 0, mbVendidos = 0, receita = 0, lucro = 0;
    // tenta API
    try {
      const r = await apiPost('/api/bot/relatorio/dia', { groupId, date: hoje });
      if (r && r.ok) {
        return {
          concluidos: Number(r.concluidos || 0),
          pendentes: Number(r.pendentes || 0),
          falhados: Number(r.falhados || 0),
          mbVendidos: Number(r.mbVendidos || 0),
          receita: Number(r.receita || 0),
          lucro: Number(r.lucro || 0)
        };
      }
    } catch (_) {}
    return { concluidos, pendentes, falhados, mbVendidos, receita, lucro };
  } catch {
    return { concluidos: 0, pendentes: 0, falhados: 0, mbVendidos: 0, receita: 0, lucro: 0 };
  }
}


async function liberarPedidoVerificacao(groupId, pedidoId) {
    return apiPost('/api/bot/pedido/liberar', { groupId, pedidoId });
}


/**
 * Resolve identidade real do remetente (número + LIDs) com o mesmo critério
 * de ehGestorLacosteRobusto: senderPn/participantPn + metadados do grupo.
 * Nunca inventa telefone a partir dos dígitos de um @lid.
 */
async function resolverIdentidadeCliente(sock, data) {
    const candidatos = new Set();
    const phones = new Set();
    const lids = new Set();
    const add = (v) => {
        if (!v) return;
        const bruto = String(v).trim();
        if (!bruto) return;
        candidatos.add(bruto);
        const base = bruto.includes('@') ? bruto.split('@')[0] : bruto;
        candidatos.add(base);
        if (bruto.includes('@lid') || /@lid$/i.test(bruto)) {
            lids.add(bruto);
            lids.add(base);
            return;
        }
        const digits = base.replace(/\D/g, '');
        if (/^(258)?(8[2-7]\d{7})$/.test(digits)) {
            let n = digits;
            if (n.startsWith('258') && n.length >= 12) n = n.slice(3);
            phones.add(n);
            phones.add('258' + n);
            candidatos.add(n + '@s.whatsapp.net');
            candidatos.add('258' + n + '@s.whatsapp.net');
        }
    };

    [
        data?.msg?.key?.senderPn,
        data?.msg?.key?.participantPn,
        data?.phone,
        data?.senderNumber,
        data?.numero,
        data?.sender,
        data?.msg?.key?.participant,
        data?.msg?.key?.remoteJid
    ].forEach(add);

    try {
        const from = String(data?.from || '');
        if (sock && from.endsWith('@g.us')) {
            const meta = await sock.groupMetadata(from);
            const alvo = String(data?.sender || data?.msg?.key?.participant || '');
            const alvoBase = alvo.split('@')[0];
            const p = (meta.participants || []).find(x => {
                const ids = [x?.id, x?.lid, x?.jid, x?.phoneNumber, x?.pn, x?.phone, x?.user]
                    .filter(Boolean).map(String);
                return ids.some(id => id === alvo || id.split('@')[0] === alvoBase);
            });
            if (p) {
                [p.id, p.lid, p.jid, p.phoneNumber, p.pn, p.phone, p.user].forEach(add);
            }
        }
    } catch (e) {
        console.log('resolverIdentidadeCliente grupo:', e && e.message);
    }

    let phone = null;
    for (const n of phones) {
        const d = String(n).replace(/\D/g, '');
        const local = d.startsWith('258') && d.length >= 12 ? d.slice(3) : d;
        if (/^8[2-7]\d{7}$/.test(local)) { phone = local; break; }
    }
    return { phone, phones: [...phones], lids: [...lids], candidatos: [...candidatos] };
}

async function planoDoCliente(identidade, sock) {
    // identidade: string phone OU object de resolverIdentidadeCliente
    let phone = '';
    let candidatos = [];
    if (identidade && typeof identidade === 'object') {
        phone = String(identidade.phone || '');
        candidatos = Array.isArray(identidade.candidatos) ? identidade.candidatos.map(String) : [];
        if (!candidatos.length && phone) candidatos = [phone, phone + '@s.whatsapp.net'];
    } else {
        phone = String(identidade || '').replace(/\D/g, '');
        if (phone) candidatos = [phone, phone + '@s.whatsapp.net'];
    }

    // API devolve todos os grupos com licença; o bot filtra por admin com LID+PN
    const r = await apiPost('/api/bot/cliente/plano', { phone: phone || '0' });
    const grupos = Array.isArray(r?.grupos) ? r.grupos : (Array.isArray(r) ? r : []);
    if (!grupos.length) return [];

    const out = [];
    for (const g of grupos) {
        let groupName = g.groupName || g.group_id || g.groupId;
        let isAdmin = true;
        if (sock && g.groupId) {
            try {
                const meta = await sock.groupMetadata(g.groupId);
                groupName = meta.subject || groupName;
                const participants = meta.participants || [];
                isAdmin = participants.some(p => {
                    if (p.admin !== 'admin' && p.admin !== 'superadmin') return false;
                    const ids = [p.id, p.lid, p.jid, p.phoneNumber, p.pn, p.phone, p.user]
                        .filter(Boolean).map(String);
                    return ids.some(id => {
                        const base = id.split('@')[0];
                        const digits = base.replace(/\D/g, '');
                        return candidatos.some(c => {
                            const cb = String(c).split('@')[0];
                            const cd = cb.replace(/\D/g, '');
                            return String(c) === id || cb === base ||
                                (cd && digits && (cd === digits || cd.endsWith(digits) || digits.endsWith(cd)));
                        });
                    });
                });
            } catch (_) {}
        }
        if (!isAdmin) continue;
        out.push({
            groupId: g.groupId || g.group_id,
            groupName,
            diasRestantes: g.diasRestantes ?? g.daysRemaining,
            plano: g.plano || g.plan || (g.diasRestantes >= 28 ? 'MENSAL' : g.diasRestantes >= 7 ? 'SEMANAL' : 'DIÁRIO'),
            expiresAt: g.expiresAt || g.license_expires_at,
            androidId: g.androidId || g.device_id,
            mbAndroidId: g.mbAndroidId || g.androidId || g.device_id,
            smsAndroidId: g.smsAndroidId || null,
            smsMode: g.smsMode || g.smsProvider || (g.smsVerificationActive ? 'on' : 'off'),
            smsVerificationActive: !!g.smsVerificationActive,
            smsProvider: g.smsProvider,
            mbStatus: g.mbStatus || g.deviceStatus || '—',
            smsStatus: g.smsStatus || '—',
            smsPermission: g.smsPermission,
            smsOnline: g.smsOnline
        });
    }
    return out;
}


module.exports = {
    processarPagamentosAluguelPendentes,

    // PRINCIPAL
    processar,
    processarAssistenteIA,
    geminiConfigurado: () => Boolean(obterChaveGemini()),
    assistenteIAPrivadoAtivo,
    configurarAssistenteIAPrivado,
    assistenteIAAtivo,
    configurarAssistenteIA,
    automacaoAtiva,
    inicializar, // <- precisa disso

    // COMANDOS
    comandoEnviar,
    comandoLog,
    comandoSaldo,
    comandoAddPacote,
    comandoAddSaldo,
    comandoAutomacao,
    comandoFila,
    comandoCancelar,
    comandoMenuAuto,
    comandoConfig,
    carregarGrupoConfig,
    comandoCarteira,
    comandoAlterarCarteira,
    comandoRemover,
    comandoPacotes,
    comandoEliminarPacote,

    // PERMISSÕES
    isAdmin,

    // FILA
    adicionarPedido,
    iniciarFila,
    carregarFila,
    salvarFila,

    // COMPROVATIVOS
    processarComprovativo,
    processarNumeroPendente,
    salvarComprovanteCache,
    pegarComprovanteCache,

    // PACOTES
    carregarPacotes,
    salvarPacotes,

    // API
    apiPost,
    obterEstatisticasDia,
    criarPedidoServidor,
    consultarPedidoServidor,
    listarFilaServidor,
    configurarGrupoServidor,
    testarConexaoAPI,
    cancelarPedidoServidor,
    associarDispositivoGrupo,
    associarDispositivoApenas,
    associarSmsGrupo,
    liberarPedidoVerificacao,
    planoDoCliente,
    resolverIdentidadeCliente,
    statusAssociacaoSmsGrupo,
    statusDispositivoGrupo,
    removerDispositivoGrupo,
    listarDispositivosGestao,
    listarLicencasGestao,
    aprovarLicencaGestao,
    rejeitarLicencaGestao,
    ajustarDiasDispositivo,
    listarGruposDispositivosGestao
};