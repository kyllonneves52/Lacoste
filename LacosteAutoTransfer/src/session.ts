import AsyncStorage from '@react-native-async-storage/async-storage';
import { API_BASE_URL } from './api';

const KEYS = {
  token: 'device_token',
  groupId: 'group_id',
  deviceId: 'device_id',
  activated: 'session_activated',
  expiresAt: 'license_expires_at',
  daysLeft: 'license_days_left',
  slot: 'device_slot',
};

export type SessionInfo = {
  activated: boolean;
  token: string;
  groupId: string;
  deviceId: string;
  expiresAt: string;
  daysLeft: number;
  slot: number;
  error?: string;
};

export async function getLocalSession(): Promise<SessionInfo> {
  const pairs = await AsyncStorage.multiGet([
    KEYS.token, KEYS.groupId, KEYS.deviceId, KEYS.activated, KEYS.expiresAt, KEYS.daysLeft, KEYS.slot,
  ]);
  const map = Object.fromEntries(pairs);
  const expiresAt = map[KEYS.expiresAt] || '';
  let daysLeft = Number(map[KEYS.daysLeft] || 0);
  if (expiresAt) {
    const ms = new Date(expiresAt).getTime() - Date.now();
    daysLeft = Math.max(0, Math.ceil(ms / 86400000));
  }
  const activated = map[KEYS.activated] === '1' && !!map[KEYS.token] && daysLeft > 0;
  return {
    activated,
    token: map[KEYS.token] || '',
    groupId: map[KEYS.groupId] || '',
    deviceId: map[KEYS.deviceId] || '',
    expiresAt,
    daysLeft,
    slot: Number(map[KEYS.slot] || 0),
  };
}

export async function clearSession() {
  await AsyncStorage.multiRemove([
    KEYS.token, KEYS.activated, KEYS.expiresAt, KEYS.daysLeft, KEYS.slot,
  ]);
}

export async function saveSession(data: {
  token: string;
  groupId: string;
  deviceId: string;
  expiresAt?: string;
  daysLeft?: number;
  slot?: number;
}) {
  const entries: [string, string][] = [
    [KEYS.token, data.token],
    [KEYS.groupId, data.groupId],
    [KEYS.deviceId, data.deviceId],
    [KEYS.activated, '1'],
    [KEYS.expiresAt, data.expiresAt || ''],
    [KEYS.daysLeft, String(data.daysLeft ?? 0)],
    [KEYS.slot, String(data.slot ?? 0)],
    ['api_url', API_BASE_URL],
    ['device_expires_at', data.expiresAt || ''],
  ];
  await AsyncStorage.multiSet(entries);
}

/** Valida token+grupo+androidId na API. */
export async function activateOnServer(opts: {
  groupId: string;
  token: string;
  deviceId: string;
}): Promise<SessionInfo> {
  const groupId = opts.groupId.trim();
  const token = opts.token.trim();
  const deviceId = opts.deviceId.trim();
  if (!groupId || !token || !deviceId) {
    return { activated: false, token: '', groupId, deviceId, expiresAt: '', daysLeft: 0, slot: 0, error: 'Preencha ID do grupo, token e confirme o Android ID.' };
  }
  try {
    const r = await fetch(`${API_BASE_URL}/v1/app/session/activate`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ groupId, token, androidId: deviceId, device_id: deviceId }),
    });
    const j = await r.json().catch(() => ({}));
    if (!r.ok || !j.ok) {
      return {
        activated: false, token: '', groupId, deviceId, expiresAt: '', daysLeft: 0, slot: 0,
        error: j.message || j.error || 'Token inválido, expirado ou não pertence a este grupo.',
      };
    }
    const expiresAt = j.expiresAt || j.license_expires_at || '';
    const daysLeft = Number(j.daysLeft ?? j.dias ?? 0);
    const slot = Number(j.slot || 0);
    await saveSession({ token, groupId, deviceId, expiresAt, daysLeft, slot });
    return { activated: true, token, groupId, deviceId, expiresAt, daysLeft, slot };
  } catch (e: any) {
    return {
      activated: false, token: '', groupId, deviceId, expiresAt: '', daysLeft: 0, slot: 0,
      error: e?.message || 'Não foi possível contactar a API.',
    };
  }
}

/** Recupera sessão pelo Android ID + token (após reinstall / limpar cache parcial). */
export async function recoverSession(deviceId: string, token?: string): Promise<SessionInfo> {
  const id = (deviceId || '').trim();
  if (!id) {
    return { activated: false, token: '', groupId: '', deviceId: '', expiresAt: '', daysLeft: 0, slot: 0, error: 'Android ID em falta.' };
  }
  try {
    const r = await fetch(`${API_BASE_URL}/v1/app/session/recover`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ androidId: id, token: token || undefined }),
    });
    const j = await r.json().catch(() => ({}));
    if (!r.ok || !j.ok) {
      return { activated: false, token: token || '', groupId: '', deviceId: id, expiresAt: '', daysLeft: 0, slot: 0, error: j.message || 'Sem sessão no servidor.' };
    }
    const t = j.token || token || '';
    const groupId = j.groupId || j.bot_group_id || '';
    const expiresAt = j.expiresAt || '';
    const daysLeft = Number(j.daysLeft || 0);
    const slot = Number(j.slot || 0);
    if (t && daysLeft > 0) {
      await saveSession({ token: t, groupId, deviceId: id, expiresAt, daysLeft, slot });
      return { activated: true, token: t, groupId, deviceId: id, expiresAt, daysLeft, slot };
    }
    return { activated: false, token: t, groupId, deviceId: id, expiresAt, daysLeft, slot, error: 'Licença expirada. Insira um token válido.' };
  } catch (e: any) {
    return { activated: false, token: '', groupId: '', deviceId: id, expiresAt: '', daysLeft: 0, slot: 0, error: e?.message || 'Erro de rede.' };
  }
}

export function formatExpires(expiresAt: string): string {
  if (!expiresAt) return '—';
  try {
    const d = new Date(expiresAt);
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}/${d.getFullYear()} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
  } catch {
    return expiresAt;
  }
}
