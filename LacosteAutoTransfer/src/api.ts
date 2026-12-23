import AsyncStorage from '@react-native-async-storage/async-storage';

export const API_BASE_URL = 'http://fi19.bot-hosting.cloud:25544';
const API_IP_FALLBACK = 'http://65.21.16.214:25544';
const API_TIMEOUT_MS = 12000;

async function config() {
  const [, token, id] = await AsyncStorage.multiGet(['api_url', 'device_token', 'device_id']);
  // O endereço de fábrica tem prioridade sobre URLs antigas guardadas no telefone.
  return { base: API_BASE_URL, token: token[1] || '', id: id[1] || '' };
}

function networkMessage(error: any, url: string) {
  const cause = error?.cause || error;
  const detail = cause?.code || cause?.message || error?.message || 'erro de rede desconhecido';
  return `Não foi possível contactar a API (${url}). Detalhe: ${detail}. Confirma a ligação à internet e se a API está ativa na porta 25544.`;
}

async function fetchOne(url: string, init: RequestInit = {}) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), API_TIMEOUT_MS);
  try {
    return await fetch(url, { ...init, signal: controller.signal });
  } catch (error: any) {
    throw new Error(networkMessage(error, url));
  } finally {
    clearTimeout(timer);
  }
}

async function fetchApi(path: string, init: RequestInit = {}) {
  let lastError: any = null;
  for (const base of [API_BASE_URL, API_IP_FALLBACK]) {
    try {
      return await fetchOne(base + path, init);
    } catch (error) {
      lastError = error;
    }
  }
  throw lastError || new Error('API indisponível.');
}

async function request(path: string, method = 'GET', body?: unknown) {
  const c = await config();
  if (!c.token) throw new Error('Dispositivo ainda não autorizado: falta o token individual do Android. Faz a associação do Android ID no bot e introduz o token recebido.');
  const r = await fetchApi(path, {
    method,
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${c.token}`,
      'X-Device-ID': c.id,
    },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const data = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(data.message || data.error || `API respondeu HTTP ${r.status}`);
  return data;
}

export const api = {
  enrollDevice: async (deviceId: string) => {
    const r = await fetchApi('/v1/device/enroll', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ device_id: deviceId }),
    });
    const d = await r.json().catch(() => ({}));
    if (!r.ok) throw new Error(d.message || `API respondeu HTTP ${r.status}`);
    await AsyncStorage.setItem('device_id', deviceId);
    return d;
  },
  activateDevice: async (token: string) => {
    const c = await config();
    if (!c.id) throw new Error('ID Android não encontrado.');
    await AsyncStorage.setItem('device_token', token.trim());
    try {
      const status = await api.licenseStatus();
      if (status.status !== 'approved' && status.license?.status !== 'approved') throw new Error('Este token ainda não tem uma autorização ativa.');
      await api.heartbeat();
      return status;
    } catch (e) {
      await AsyncStorage.removeItem('device_token');
      throw e;
    }
  },
  health: async () => {
    const r = await fetchApi('/health', { method: 'GET', headers: { Accept: 'application/json' } });
    const d = await r.json().catch(() => ({}));
    if (!r.ok || d.ok === false) throw new Error(d.message || `API respondeu HTTP ${r.status}`);
    return d;
  },
  saveDeviceConfig: async (id: string, token: string, _base?: string) => {
    await AsyncStorage.multiSet([['device_id', id.trim()], ['device_token', token.trim()], ['api_url', API_BASE_URL]]);
    return api.licenseStatus();
  },
  registerDevice: async () => {
    const c = await config();
    if (!c.id) throw new Error('ID do dispositivo não configurado.');
    return request('/v1/device/register', 'POST', { id: c.id, name: 'VENDA AUTO ' + c.id, metadata: { platform: 'android', app: 'VENDA AUTO' } });
  },
  heartbeat: async () => { const c = await config(); return request('/v1/device/heartbeat', 'POST', { device_id: c.id }); },
  profile: async () => { const c = await config(); return request('/v1/device/profile?device_id=' + encodeURIComponent(c.id)); },
  orders: async () => { const c = await config(); return request(`/v1/device/orders?device_id=${encodeURIComponent(c.id)}`); },
  devices: async () => api.profile(),
  createOrder: (body: any) => request('/v1/app/orders', 'POST', body),
  history: async (phone: string) => request(`/v1/device/history/${encodeURIComponent(phone)}`),
  nextTask: async () => { const c = await config(); return request(`/v1/tasks/next?device_id=${encodeURIComponent(c.id)}`); },
  submitResult: async (id: string, status: string, result: any) => { const c = await config(); return request(`/v1/tasks/${encodeURIComponent(id)}/result`, 'POST', { status, result, device_id: c.id }); },
  reportSims: async (sims: any[]) => { const c = await config(); return request('/v1/device/sims/report', 'POST', { device_id: c.id, sims }); },
  requestLicense: async (licenseKey: string, model = 'Android', deviceRole = 'auto') => { const c = await config(); return request('/v1/device/license/request', 'POST', { device_id: c.id, license_key: licenseKey, model, device_role: deviceRole }); },
  licenseStatus: async () => { const c = await config(); return request('/v1/device/license/status?device_id=' + encodeURIComponent(c.id)); },
  profits: async () => request('/v1/device/profits'),
  saveProfit: async (mb: number, profitMt: number) => request('/v1/device/profit-config', 'POST', { mb, profitMt }),
  registerSmsDevice: async () => { const r = await request('/v1/device/sms/register', 'POST', {}); if (r.token) await AsyncStorage.setItem('sms_token', r.token); return r; },
  searchReceipt: async (reference: string) => request('/v1/device/receipts/' + encodeURIComponent(reference)),
};
