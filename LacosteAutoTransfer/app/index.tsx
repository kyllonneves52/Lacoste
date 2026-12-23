import React, { useCallback, useEffect, useRef } from 'react';
import { BackHandler, PermissionsAndroid, Platform, ToastAndroid, Linking } from 'react-native';
import { WebView, WebViewMessageEvent } from 'react-native-webview';
import { requireNativeModule } from 'expo-modules-core';
import * as Application from 'expo-application';
import * as Clipboard from 'expo-clipboard';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { api, API_BASE_URL } from '../src/api';
import { INDEX_HTML } from '../src/indexHtml';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

type BridgeMessage = { id: string; method: string; args?: any[] };

export default function AppHome() {
  const web = useRef<WebView>(null);
  const sessionTimer = useRef<ReturnType<typeof setInterval> | null>(null);
  const sessionMode = useRef<'balance' | 'transfer' | 'credit' | 'stock' | null>(null);
  const recordedSession = useRef<string>('');

  const sendResult = useCallback((id: string, ok: boolean, value: any) => {
    const js = `window.__nativeResponse && window.__nativeResponse(${JSON.stringify(id)},${ok ? 'true' : 'false'},${JSON.stringify(value)}); true;`;
    web.current?.injectJavaScript(js);
  }, []);

  const requireNative = () => {
    if (!Native) throw new Error('Módulo nativo MozUssd não carregado. Instale o dev build Android; Expo Go não suporta este módulo.');
    return Native;
  };

  // O Android ID é obtido diretamente de Settings.Secure pelo módulo nativo,
  // tal como no layout.zip (ApiClient.obterAndroidId). O valor do Expo fica
  // apenas como fallback para ambientes de desenvolvimento.
  const readAndroidId = async (): Promise<string> => {
    const candidates: string[] = [];
    try {
      const value = await requireNative().getAndroidId();
      const id = String(value || '').trim();
      if (id) candidates.push(id);
    } catch {}
    try {
      const expoId = String(Application.androidId || '').trim();
      if (expoId) candidates.push(expoId);
    } catch {}
    try {
      const stored = String((await AsyncStorage.getItem('device_id')) || '').trim();
      if (stored) candidates.push(stored);
    } catch {}
    const id = candidates.find(x => x.length >= 8) || '';
    if (id) {
      try { await AsyncStorage.setItem('device_id', id); } catch {}
    }
    return id;
  };

  const requestPermissions = async (permissions: string[]) => {
    if (Platform.OS !== 'android') throw new Error('Esta permissão só está disponível no Android.');
    const result = await PermissionsAndroid.requestMultiple(permissions as any);
    return Object.values(result).every(v => v === PermissionsAndroid.RESULTS.GRANTED);
  };

  const watchSession = (mode: 'balance' | 'transfer' | 'credit' | 'stock') => {
    if (sessionTimer.current) clearInterval(sessionTimer.current);
    sessionMode.current = mode;
    const started = Date.now();
    sessionTimer.current = setInterval(async () => {
      try {
        const status = await requireNative().getStatus();
        const session = status?.session || {};
        if (session.active) {
          if (mode === 'stock') { const progress='Repetição '+(session.stockCurrent||1)+' de '+(session.stockTotal||'?')+'\n'+(session.stockResults||[]).join('\n')+'\n'+(session.lastContent||''); web.current?.injectJavaScript(`if(window.stockSessionProgress) stockSessionProgress(${JSON.stringify(progress)}); true;`); }
          if (Date.now() - started > 150000) {
            const warning = 'A sessão USSD continua aberta. Verifique o menu da operadora; a aplicação continua a aguardar o estado final.';
            if (mode === 'credit') web.current?.injectJavaScript(`document.getElementById('creditStatus').textContent=${JSON.stringify(warning)}; true;`);
            else if (mode === 'transfer') web.current?.injectJavaScript(`setOperacaoStatus(${JSON.stringify(warning)},false); true;`);
          }
          return;
        }
        const state = String(session.state || 'UNKNOWN');
        if (!['SUCCESS', 'COMPLETED', 'FAILED', 'UNKNOWN', 'CANCELLED'].includes(state)) return;
        if (sessionTimer.current) clearInterval(sessionTimer.current);
        sessionTimer.current = null;
        const content = String(session.lastContent || '');
        web.current?.injectJavaScript('if(window.releaseTransferButtons) releaseTransferButtons(); true;');
        if (mode === 'stock') {
          const detail = (session.stockResults || []).join('\n') || session.error || session.lastContent || state;
          web.current?.injectJavaScript(`if(window.stockSessionFinished) stockSessionFinished(${JSON.stringify(detail)},${JSON.stringify(state)}); true;`);
        } else if (mode === 'balance') {
          const match = content.match(/([0-9][0-9.,]*)\s*(?:MB|MEGAS|MEGABYTES)/i);
          if (match) {
            const balance = match[1].replace(',', '.');
            const sim = Number(session.slot || 0) + 1;
            await requireNative().setBalance(sim, balance);
            web.current?.injectJavaScript(`setSaldos(${sim === 1 ? JSON.stringify(balance) : "null"},${sim === 2 ? JSON.stringify(balance) : "null"}); setOperacaoStatus(${JSON.stringify('Saldo lido do SIM ' + sim + ': ' + balance + ' MB')},true); true;`);
          } else {
            web.current?.injectJavaScript(`setOperacaoStatus(${JSON.stringify('USSD terminou sem um valor MB reconhecível. Resposta: ' + content)},false); true;`);
          }
        } else {
          if (state === 'SUCCESS' || state === 'COMPLETED') {
            const sim = Number(session.slot || 0) + 1;
            if (mode === 'transfer') {
              const key = String(session.finishedAt || session.startedAt || '');
              if (key && key !== recordedSession.current) { recordedSession.current = key; await requireNative().recordTransferSuccess(sim); }
              web.current?.injectJavaScript(`setOperacaoStatus('Operadora confirmou a transferência de MB no SIM ${sim}.',true); true;`);
            } else {
              web.current?.injectJavaScript(`document.getElementById('creditStatus').textContent=${JSON.stringify('Saldo consultado: ')}+${JSON.stringify(session.creditBalance>=0?session.creditBalance+' MT. ':'') }+${JSON.stringify('Operadora confirmou a transferência de crédito no SIM ' + sim + '.')}; true;`);
            }
          } else {
            const message = (mode === 'credit' ? 'Saldo lido: '+(session.creditBalance>=0?session.creditBalance+' MT. ':'')+'Crédito não confirmado: ' : 'Transferência não confirmada: ') + (session.error || state);
            if (mode === 'credit') web.current?.injectJavaScript(`document.getElementById('creditStatus').textContent=${JSON.stringify(message)}; true;`);
            else web.current?.injectJavaScript(`setOperacaoStatus(${JSON.stringify(message)},false); true;`);
          }
        }
        sessionMode.current = null;
      } catch (e: any) {
        if (sessionTimer.current) clearInterval(sessionTimer.current);
        sessionTimer.current = null;
        web.current?.injectJavaScript(`setOperacaoStatus(${JSON.stringify(e?.message || String(e))},false); true;`);
      }
    }, 1200);
  };

  const handle = async (method: string, args: any[]) => {
    const native = requireNative();
    switch (method) {
      case 'onUiReady': {
        const [base] = await AsyncStorage.multiGet(['api_url']);
        await AsyncStorage.setItem('api_url', API_BASE_URL);
        const idBoot = await readAndroidId();
        if (idBoot) await AsyncStorage.setItem('device_id', idBoot);
        const token = await AsyncStorage.getItem('device_token');
        const id = await readAndroidId();
        if (token && id) {
          await AsyncStorage.setItem('api_url', API_BASE_URL);
          try { await api.heartbeat(); } catch {}
          try { await native.configureRemote(JSON.stringify({ enabled: true, baseUrl: API_BASE_URL, deviceId: id, deviceToken: token, pullUrl: API_BASE_URL + '/devices/' + id + '/pull', resultUrl: API_BASE_URL + '/devices/' + id + '/result', apiMode: true })); await native.startBackgroundMonitor(); } catch {}
        }
        return { ready: true, apiConfigured: true, apiBase: API_BASE_URL, deviceId: id };
      }
      case 'getAndroidId': return await readAndroidId();
      case 'health': return api.health();
      case 'searchReceiptById': return api.searchReceipt(String(args[0]||'').replace(/\s+/g,''));
      case 'openNotificationSettings': await Linking.openSettings(); return true;
      case 'getApiBase': return API_BASE_URL;
      case 'setApiBase': return API_BASE_URL;
      case 'requestBotPairing': {
        const id = await readAndroidId();
        if (!id) throw new Error('Android ID indisponível.');
        const enrolled = await api.enrollDevice(id);
        return { deviceId: id, message: 'ID registado. No grupo WhatsApp, um gestor deve executar: .associardispositivo ' + id + ' 7. Depois cole o token enviado pelo bot na página Licença.' , status: enrolled.status };
      }
      case 'activateDevice': {
        const token = String(args[0] || '').trim();
        if (!token) throw new Error('Cole o token enviado pelo bot.');
        const id = await readAndroidId();
        if (!id) throw new Error('ID Android não encontrado. Fecha e abre a app, ou reinicia o telefone, e tenta de novo.');
        // Token novo substitui o antigo localmente antes de qualquer chamada
        try { await AsyncStorage.multiRemove(['device_token', 'sms_token']); } catch {}
        await AsyncStorage.multiSet([['device_id', id], ['api_url', API_BASE_URL]]);
        // enroll em paralelo sem bloquear a activação (não pode impedir token novo)
        const enrollP = api.enrollDevice(id).catch(() => null);
        const status = await api.activateDevice(token, id);
        try { await enrollP; } catch {}
        const apiBase = (api as any).getPreferredBase ? (api as any).getPreferredBase() : API_BASE_URL;
        try {
          await native.configureRemote(JSON.stringify({
            enabled: true,
            baseUrl: apiBase,
            deviceId: id,
            deviceToken: token,
            pullUrl: apiBase + '/devices/' + id + '/pull',
            resultUrl: apiBase + '/devices/' + id + '/result',
            apiMode: true,
          }));
          try { if (typeof native.syncFcm === 'function') await native.syncFcm(); } catch (e) { console.log('syncFcm', e); }
          await native.startBackgroundMonitor();
        } catch (e: any) {
          console.log('configureRemote', e?.message || e);
        }
        return { ok: true, status, deviceId: id, message: status?.message || 'Dispositivo autorizado e agente remoto configurado.', apiBase };
      }
      case 'getStatus': return native.getStatus();
      case 'getServiceStatus': return native.getServiceStatus();
      case 'getPermissionStatus': {
        const p = await native.getPermissionStatus();
        const phone = await PermissionsAndroid.check(PermissionsAndroid.PERMISSIONS.CALL_PHONE) && await PermissionsAndroid.check(PermissionsAndroid.PERMISSIONS.READ_PHONE_STATE);
        const sms = await PermissionsAndroid.check(PermissionsAndroid.PERMISSIONS.RECEIVE_SMS);
        const notifications = Platform.Version < 33 || await PermissionsAndroid.check('android.permission.POST_NOTIFICATIONS' as any);
        return { ...p, phone, sms, notifications };
      }
      case 'requestPhonePermission': return requestPermissions([PermissionsAndroid.PERMISSIONS.CALL_PHONE, PermissionsAndroid.PERMISSIONS.READ_PHONE_STATE]);
      case 'requestSmsPermissions': return requestPermissions([PermissionsAndroid.PERMISSIONS.RECEIVE_SMS, PermissionsAndroid.PERMISSIONS.SEND_SMS]);
      case 'requestNotificationPermission': return Platform.Version < 33 ? true : requestPermissions(['android.permission.POST_NOTIFICATIONS']);
      case 'openAccessibilitySettings': return native.openAccessibilitySettings();
      case 'requestBatteryOptimizationExemption': return native.openBatteryOptimizationSettings();
      case 'openBackgroundSettings': return native.openBackgroundSettings();
      case 'startBackgroundMonitor': return native.startBackgroundMonitor();
      case 'stopBackgroundMonitor': return native.stopBackgroundMonitor();
      case 'resetDailyLimit': return native.resetDailyLimit(Number(args[0]));
      case 'resetAllDailyLimits': return native.resetAllDailyLimits();
      case 'setFixedNumber': return native.setFixedNumber(Number(args[0]), String(args[1] || ''));
      case 'setCreditSimPreference': return native.setCreditSimPreference(Number(args[0]));
      case 'startStock': { const repetitions=Number(args[0]); const value=String(args[1]||'').trim(); const sim=Number(args[2]||1); const result=await native.startStock(repetitions,value,sim); watchSession('stock'); return result; }
      case 'sendCreditTransfer': {
        const value = String(args[0] || '').trim();
        const number = String(args[1] || '').replace(/\D/g, '');
        const sim = Number(args[2] || 1);
        const result = await native.sendCreditTransfer(value, number, sim);
        watchSession('credit');
        return result;
      }
      case 'sendManualTransfer': {
        const mb = Number(String(args[0] || '').replace(/\D/g, ''));
        const number = String(args[1] || '').replace(/\D/g, '');
        const sim = Number(args[2] || 1);
        const result = await native.sendManualTransfer(mb, number, sim);
        watchSession('transfer');
        return result;
      }
      case 'consultBalance': {
        const sim = Number(args[0]);
        const result = await native.consultBalance(sim);
        watchSession('balance');
        return result;
      }
      case 'executeDeviceCommand': {
        const command = String(args[0] || '').toLowerCase();
        if (command === 'resetar') { await native.resetAllDailyLimits(); return { message: 'Limites locais dos dois SIM resetados.' }; }
        if (command === 'limites') { const st = await native.getStatus(); return { message: 'SIM1: ' + st.transferenciasRestantesSim1 + ' · SIM2: ' + st.transferenciasRestantesSim2 }; }
        if (command === 'consultar') { const r = await native.consultBalance(1); watchSession('balance'); return r; }
        if (command === 'libertar') return api.orders();
        throw new Error('Comando não reconhecido: ' + command);
      }
      case 'saveProfit': return api.saveProfit(Number(args[0]), Number(args[1]));
      case 'getProfits': return api.profits();
      case 'listOrders': return api.orders();
      case 'copyText': await Clipboard.setStringAsync(String(args[0] || '')); return true;
      case 'getDiagnostics': return { current: await native.getDiagnostics(), history: await native.getUssdHistory() };
      case 'clearDiagnostics': return native.clearDiagnostics();
      case 'getSmsConfig': return native.getSmsConfig();
      case 'getSmsHistory': return native.getSmsHistory();
      case 'configureSms': return native.configureSms(String(args[0] || '{}'));
      case 'clearSmsHistory': return native.clearSmsHistory();
      case 'kickSmsQueue': return native.kickSmsQueue();
      case 'registerSmsDevice': {
        const result = await api.registerSmsDevice();
        const base = (await AsyncStorage.getItem('api_url')) || '';
        await native.configureSms(JSON.stringify({ url: base.replace(/\/$/, '') + '/api/recibo', apiKey: result.token, paymentEnabled: false, enabled: false, backgroundEnabled: true, wakeOnSms: true, wakeOnWebhook: true, consentVersion: 1 }));
        return result;
      }
      case 'closeApp': BackHandler.exitApp(); return true;
      default: throw new Error('Ação ainda não implementada no bridge: ' + method);
    }
  };

  const onMessage = async (event: WebViewMessageEvent) => {
    let msg: BridgeMessage;
    try { msg = JSON.parse(event.nativeEvent.data); } catch { return; }
    if (!msg?.id || !msg.method) return;
    try { const result = await handle(msg.method, msg.args || []); sendResult(msg.id, true, result ?? null); }
    catch (e: any) { sendResult(msg.id, false, e?.message || String(e)); }
  };

  useEffect(() => () => { if (sessionTimer.current) clearInterval(sessionTimer.current); }, []);

  return (
    <WebView
      ref={web}
      originWhitelist={['*']}
      source={{ html: INDEX_HTML, baseUrl: 'https://lacoste.local' }}
      onMessage={onMessage}
      javaScriptEnabled
      domStorageEnabled
      mixedContentMode="never"
      setSupportMultipleWindows={false}
      onError={(e) => ToastAndroid.show('Erro ao abrir painel: ' + e.nativeEvent.description, ToastAndroid.LONG)}
      style={{ flex: 1, backgroundColor: '#050708' }}
    />
  );
}
