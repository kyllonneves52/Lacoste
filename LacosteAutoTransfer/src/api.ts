import AsyncStorage from '@react-native-async-storage/async-storage';

// Host e IP respondem ambos 200 em /health. Preferimos o host; IP é fallback.
export const API_BASE_URL = 'http://fi19.bot-hosting.cloud:25544';
export const API_IP_FALLBACK = 'http://65.21.16.214:25544';
const API_TIMEOUT_MS = 15000;

let preferredBase: string | null = null;

async function config() {
  const [url, token, id] = await AsyncStorage.multiGet(['api_url', 'device_token', 'device_id']);
  const base = preferredBase || url[1] || API_BASE_URL;
  return { base, token: token[1] || '', id: id[1] || '' };
}

function networkMessage(error: any, url: string) {
  const cause = error?.cause || error;
  const detail = cause?.code || cause?.message || error?.message || 'erro de rede desconhecido';
  return `Não foi possível contactar a API (${url}). Detalhe: ${detail}. Confirma internet e se a API está ativa na porta 25544 (HTTP permitido no app).`;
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
  const bases: string[] = [];
  if (preferredBase) bases.push(preferredBase);
  for (const b of [API_BASE_URL, API_IP_FALLBACK]) {
    if (!bases.includes(b)) bases.push(b);
  }
  // Também tenta o que estiver guardado
  try {
    const stored = await AsyncStorage.getItem('api_url');
    if (stored && !bases.includes(stored)) bases.unshift(stored);
  } catch {}

  let lastError: any = null;
  for (const base of bases) {
    try {
      const r = await fetchOne(base.replace(/\/$/, '') + path, init);
      preferredBase = base.replace(/\/$/, '');
      try { await AsyncStorage.setItem('api_url', preferredBase); } catch {}
      return r;
    } catch (error) {
      lastError = error;
    }
  }
  throw lastError || new Error('API indisponível nos endereços configurados.');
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
  if (!r.ok) throw new Error(data.message || data.error || `API respondeu HTTP ${r.status}`);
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
    await AsyncStorage.multiSet([
      ['device_id', id],
      ['device_token', tok],
      ['api_url', preferredBase || API_BASE_URL],
    ]);

    // Confirma autorização: heartbeat com o token
    try {
      const r = await fetchApi('/v1/device/heartbeat', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${tok}`,
          'X-Device-ID': id,
          'X-Android-ID': id,
        },
        body: JSON.stringify({ device_id: id }),
      });
      const d = await r.json().catch(() => ({}));
      if (!r.ok) {
        // fallback: license status
        const st = await fetchApi('/v1/device/license/status?device_id=' + encodeURIComponent(id), {
          method: 'GET',
          headers: {
            Authorization: `Bearer ${tok}`,
            'X-Device-ID': id,
            'X-Android-ID': id,
          },
        });
        const sd = await st.json().catch(() => ({}));
        if (!st.ok) {
          await AsyncStorage.removeItem('device_token');
          throw new Error(d.message || sd.message || `Token rejeitado (HTTP ${r.status}). Volta a associar no bot.`);
        }
        return { ok: true, deviceId: id, license: sd, message: 'Token guardado. Licença verificada.' };
      }
      return { ok: true, deviceId: id, heartbeat: d, message: 'Dispositivo autorizado e ligado ao servidor.' };
    } catch (e: any) {
      // Mantém token se a falha for só de rede — evita apagar token válido offline
      const msg = String(e?.message || e);
      if (/Não foi possível contactar|Network request|API indisponível/i.test(msg)) {
        return { ok: true, deviceId: id, offline: true, message: 'Token guardado localmente. Sem ligação à API agora; tenta de novo quando a rede responder.' };
      }
      await AsyncStorage.removeItem('device_token');
      throw e;
    }
  },

  health: async () => {
    const r = await fetchApi('/health', { method: 'GET', headers: { Accept: 'application/json' } });
    const d = await r.json().catch(() => ({}));
    if (!r.ok || d.ok === false) throw new Error(d.message || `API respondeu HTTP ${r.status}`);
    return { ...d, base: preferredBase || API_BASE_URL };
  },

  saveDeviceConfig: async (id: string, token: string, _base?: string) => {
    await AsyncStorage.multiSet([
      ['device_id', id.trim()],
      ['device_token', token.trim()],
      ['api_url', preferredBase || API_BASE_URL],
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
    return request('/v1/device/heartbeat', 'POST', { device_id: c.id });
  },

  profile: async () => {
    const c = await config();
    return request('/v1/device/profile?device_id=' + encodeURIComponent(c.id));
  },

  orders: async () => {
    const c = await config();
    return request(`/v1/device/orders?device_id=${encodeURIComponent(c.id)}`);
  },

  devices: async () => api.profile(),
  createOrder: (body: any) => request('/v1/app/orders', 'POST', body),
  history: async (phone: string) => request(`/v1/device/history/${encodeURIComponent(phone)}`),
  nextTask: async () => {
    const c = await config();
    return request(`/v1/tasks/next?device_id=${encodeURIComponent(c.id)}`);
  },
  submitResult: async (id: string, status: string, result: any) => {
    const c = await config();
    return request(`/v1/tasks/${encodeURIComponent(id)}/result`, 'POST', { status, result, device_id: c.id });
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
  searchReceipt: async (reference: string) => request('/v1/device/receipts/' + encodeURIComponent(reference)),
  getPreferredBase: () => preferredBase || API_BASE_URL,
};
