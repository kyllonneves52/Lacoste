import AsyncStorage from '@react-native-async-storage/async-storage';

// URL pública da API. Aceita HTTP e HTTPS porque alguns alojamentos fornecem
// endereço direto HTTP (host:porta). Definir EXPO_PUBLIC_API_URL antes de compilar.
// Exemplo: EXPO_PUBLIC_API_URL=http://HOST-DA-API:PORTA
const RAW_API_BASE_URL = String(
  process.env.EXPO_PUBLIC_API_URL ||
  process.env.LACOSTE_API_URL ||
  'http://fi19.bot-hosting.cloud:25544'
).trim();

function normalizeApiBaseUrl(value: string): string {
  const raw = String(value || '').trim();
  if (!/^https?:\/\//i.test(raw)) {
    throw new Error('URL da API inválida. Usa http:// ou https:// e o endereço/porta fornecido pelo alojamento.');
  }
  let parsed: URL;
  try { parsed = new URL(raw); }
  catch { throw new Error('URL da API inválida. Confirma o endereço HTTP/HTTPS fornecido pelo alojamento.'); }
  if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') {
    throw new Error('Protocolo inválido: a API só aceita HTTP ou HTTPS.');
  }
  if (parsed.username || parsed.password || parsed.search || parsed.hash) {
    throw new Error('URL da API não deve conter credenciais, parâmetros ou fragmentos.');
  }
  return parsed.toString().replace(/\/+$/, '');
}

export const API_BASE_URL = normalizeApiBaseUrl(RAW_API_BASE_URL);
// Timeout único: evita que o teste de saúde falhe prematuramente em redes móveis lentas.
const API_TIMEOUT_MS = 30000;
const API_TIMEOUT_ACTIVATE_MS = 25000;

let preferredBase: string | null = null;

async function config() {
  const [url, token, id] = await AsyncStorage.multiGet(['api_url', 'device_token', 'device_id']);
  // Migra automaticamente instalações que ainda tinham um IP/URL antigo guardado.
  if (url[1] !== API_BASE_URL) {
    try { await AsyncStorage.setItem('api_url', API_BASE_URL); } catch {}
  }
  preferredBase = API_BASE_URL;
  return { base: API_BASE_URL, token: token[1] || '', id: id[1] || '' };
}

function networkMessage(error: any, url: string) {
  const name = String(error?.name || '');
  const msg = String(error?.message || error || '');
  if (name === 'AbortError' || /aborted|abort|timeout|esgotado/i.test(msg)) {
    return `Tempo esgotado ao contactar a API (${url}). A rede está lenta ou o servidor não respondeu a tempo. Tenta de novo.`;
  }
  const cause = error?.cause || error;
  const detail = cause?.code || cause?.message || error?.message || 'erro de rede desconhecido';
  return `Não foi possível contactar a API (${url}). Detalhe: ${detail}. Confirma internet e se a API está ativa na porta 25544 (HTTP permitido no app).`;
}

async function fetchOne(url: string, init: RequestInit = {}, timeoutMs = API_TIMEOUT_MS) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, { ...init, signal: controller.signal });
  } catch (error: any) {
    throw new Error(networkMessage(error, url));
  } finally {
    clearTimeout(timer);
  }
}

async function listBases(): Promise<string[]> {
  // A app usa exclusivamente o hostname público configurado no bot.
  preferredBase = API_BASE_URL;
  try {
    const stored = await AsyncStorage.getItem('api_url');
    if (stored !== API_BASE_URL) await AsyncStorage.setItem('api_url', API_BASE_URL);
  } catch {}
  return [API_BASE_URL];
}

/** Todas as chamadas são encaminhadas exclusivamente ao hostname oficial. */
async function fetchApi(path: string, init: RequestInit = {}, timeoutMs = API_TIMEOUT_MS) {
  const base = API_BASE_URL;
  const r = await fetchOne(base + path, init, timeoutMs);
  preferredBase = API_BASE_URL;
  try { await AsyncStorage.setItem('api_url', API_BASE_URL); } catch {}
  return r;
}

async function request(path: string, method = 'GET', body?: unknown) {
  const c = await config();
  if (!c.token) {
    throw new Error('Dispositivo ainda não autorizado: falta o token. No grupo, faz .associardispositivo ANDROID_ID 7 e cola o token no app.');
  }
  if (!c.id) {
    throw new Error('ID Android não está gravado. Abre a app, copia o Android ID e tenta de novo.');
  }
  const r = await fetchApi(path, {
    method,
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${c.token}`,
      'X-Device-ID': c.id,
      'X-Android-ID': c.id,
    },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const data = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(`${data.message || data.error || `API respondeu HTTP ${r.status}`} (rota: ${method} ${path}, HTTP ${r.status})`);
  return data;
}

export const api = {
  ensureDeviceId: async (deviceId: string) => {
    const id = String(deviceId || '').trim();
    if (!id || id.length < 8) throw new Error('Android ID inválido.');
    await AsyncStorage.setItem('device_id', id);
    return id;
  },

  enrollDevice: async (deviceId: string) => {
    const id = await api.ensureDeviceId(deviceId);
    const r = await fetchApi('/v1/device/enroll', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ device_id: id }),
    });
    const d = await r.json().catch(() => ({}));
    if (!r.ok) throw new Error(d.message || `API respondeu HTTP ${r.status}`);
    return d;
  },

  activateDevice: async (token: string, deviceId?: string) => {
    const tok = String(token || '').trim();
    if (!tok || tok.length < 16) throw new Error('Token inválido. Copia o token completo enviado pelo bot.');

    let id = String(deviceId || '').trim();
    if (!id) {
      const stored = await AsyncStorage.getItem('device_id');
      id = String(stored || '').trim();
    }
    if (!id || id.length < 8) {
      throw new Error('ID Android não encontrado. Abre o ecrã inicial, espera o ID aparecer e tenta Associar de novo.');
    }

    // Token novo substitui o antigo: limpa local antes de activar
    try {
      await AsyncStorage.multiRemove(['device_token', 'sms_token']);
    } catch {}
    await AsyncStorage.multiSet([
      ['device_id', id],
      ['device_token', tok],
      ['api_url', API_BASE_URL],
    ]);

    // Rota pública: não depende do token antigo no header
    let lastErr: any = null;
    for (let attempt = 1; attempt <= 3; attempt++) {
      try {
        const r = await fetchApi('/v1/device/activate', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ androidId: id, device_id: id, token: tok }),
        }, API_TIMEOUT_ACTIVATE_MS);
        const d = await r.json().catch(() => ({} as any));
        if (!r.ok || d.ok === false) {
          // Token errado: limpa e propaga
          await AsyncStorage.removeItem('device_token');
          throw new Error(d.message || `Activação recusada (HTTP ${r.status}).`);
        }
        // Garante token novo gravado
        await AsyncStorage.multiSet([
          ['device_id', id],
          ['device_token', tok],
          ['api_url', API_BASE_URL],
        ]);
        return {
          ok: true,
          deviceId: d.deviceId || id,
          status: d.status || 'online',
          expiresAt: d.expiresAt,
          groupId: d.groupId,
          message: d.message || 'Dispositivo activado e ligado ao servidor.',
        };
      } catch (e: any) {
        lastErr = e;
        const msg = String(e?.message || e);
        // Não repetir se for token inválido / expirado
        if (/inválido|nao ligado|não ligado|expirado|recusada|obrigatório/i.test(msg)) throw e;
        if (attempt < 3) {
          await new Promise((r) => setTimeout(r, 800 * attempt));
          continue;
        }
      }
    }
    throw lastErr || new Error('Falha ao activar dispositivo após várias tentativas.');
  },

  health: async () => {
    let lastErr: any = null;
    for (let attempt = 1; attempt <= 3; attempt++) {
      try {
        const r = await fetchApi('/health', { method: 'GET', headers: { Accept: 'application/json' } }, API_TIMEOUT_MS);
        const d = await r.json().catch(() => ({} as any));
        if (!r.ok || d.ok === false) throw new Error(d.message || `API respondeu HTTP ${r.status}`);
        return { ...d, base: API_BASE_URL };
      } catch (e: any) {
        lastErr = e;
        if (attempt < 3) await new Promise((r) => setTimeout(r, 600 * attempt));
      }
    }
    throw lastErr || new Error('API indisponível.');
  },

  saveDeviceConfig: async (id: string, token: string, _base?: string) => {
    await AsyncStorage.multiSet([
      ['device_id', id.trim()],
      ['device_token', token.trim()],
      ['api_url', API_BASE_URL],
    ]);
    return api.activateDevice(token, id);
  },

  registerDevice: async () => {
    const c = await config();
    if (!c.id) throw new Error('ID do dispositivo não configurado.');
    return request('/v1/device/register', 'POST', { id: c.id, name: 'LACOSTE AUTO ' + c.id, metadata: { platform: 'android', app: 'LACOSTE AUTO' } });
  },

  heartbeat: async () => {
    const c = await config();
    let smsPermission: boolean | undefined;
    let batteryUnrestricted: boolean | undefined;
    try {
      const { requireNativeModule } = require('expo-modules-core');
      const Native = requireNativeModule('MozUssd');
      if (Native?.getSmsConfig) {
        const st = await Native.getSmsConfig();
        smsPermission = st?.smsPermission !== false && st?.hasSmsPermission !== false;
        batteryUnrestricted = st?.batteryUnrestricted !== false;
      }
    } catch (_) {}
    return request('/v1/device/heartbeat', 'POST', {
      device_id: c.id,
      smsPermission,
      batteryUnrestricted
    });
  },

  profile: async () => {
    const c = await config();
    return request('/v1/device/profile?device_id=' + encodeURIComponent(c.id));
  },

  orders: async () => {
    const c = await config();
    return request(`/v1/device/orders?device_id=${encodeURIComponent(c.id)}`);
  },
  traceLogs: async (orderId?: string) => request('/v1/device/logs', 'POST', { orderId: orderId || '', limit: 80 }),

  devices: async () => api.profile(),
  createOrder: (body: any) => request('/v1/app/orders', 'POST', body),
  history: async (phone: string) => request(`/v1/device/history/${encodeURIComponent(phone)}`),
  nextTask: async () => {
    const c = await config();
    return request(`/devices/${encodeURIComponent(c.id)}/pull`, 'POST', { ready: true });
  },
  submitResult: async (id: string, status: string, result: any) => {
    const c = await config();
    const normalized = String(status || '').toLowerCase();
    const state = normalized === 'completed' || normalized === 'success' ? 'COMPLETED' : normalized === 'failed' ? 'FAILED' : normalized === 'cancelled' ? 'CANCELLED' : normalized === 'uncertain' ? 'UNKNOWN' : normalized === 'running' ? 'RUNNING' : normalized === 'received' ? 'RECEIVED' : 'PENDING';
    return request(`/devices/${encodeURIComponent(c.id)}/result`, 'POST', { jobId: id, state, result: result || {}, device_id: c.id });
  },
  reportSims: async (sims: any[]) => {
    const c = await config();
    return request('/v1/device/sims/report', 'POST', { device_id: c.id, sims });
  },
  requestLicense: async (licenseKey: string, model = 'Android', deviceRole = 'auto') => {
    const c = await config();
    return request('/v1/device/license/request', 'POST', { device_id: c.id, license_key: licenseKey, model, device_role: deviceRole });
  },
  licenseStatus: async () => {
    const c = await config();
    return request('/v1/device/license/status?device_id=' + encodeURIComponent(c.id));
  },
  profits: async () => request('/v1/device/profits'),
  saveProfit: async (mb: number, profitMt: number) => request('/v1/device/profit-config', 'POST', { mb, profitMt }),
  registerSmsDevice: async () => {
    const r = await request('/v1/device/sms/register', 'POST', {});
    if (r.token) await AsyncStorage.setItem('sms_token', r.token);
    return r;
  },
  searchReceipt: async (reference: string) => request('/v1/device/transactions/' + encodeURIComponent(String(reference||'').trim().toUpperCase())),
  validateToken: async (token: string) => {
    const base = API_BASE_URL;
    const res = await fetch(base.replace(/\/$/, '') + '/v1/device/token/validate', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + token },
      body: JSON.stringify({ token })
    });
    const j = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(j.message || ('HTTP ' + res.status));
    return j;
  },
  searchTransaction: async (id: string) => request('/v1/device/transactions/' + encodeURIComponent(String(id||'').trim().toUpperCase())),
  getPreferredBase: () => API_BASE_URL,
};
