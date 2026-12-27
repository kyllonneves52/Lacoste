import React, { useCallback, useRef } from 'react';
import { BackHandler, Platform, ToastAndroid, Linking, View } from 'react-native';
import { WebView, WebViewMessageEvent } from 'react-native-webview';
import { requireNativeModule } from 'expo-modules-core';
import * as Application from 'expo-application';
import * as Clipboard from 'expo-clipboard';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { API_BASE_URL } from '../src/api';
import { INDEX_HTML } from '../src/indexHtml';

const Native: any = (() => {
  try { return requireNativeModule('MozUssd'); } catch { return null; }
})();

let _cachedAndroidId = '';

async function resolveAndroidId(): Promise<string> {
  if (_cachedAndroidId && _cachedAndroidId.length >= 8) return _cachedAndroidId;
  // 1) Módulo nativo Settings.Secure.ANDROID_ID
  try {
    if (Native && typeof Native.getAndroidId === 'function') {
      const v = await Native.getAndroidId();
      const s = String(v ?? '').trim();
      if (s.length >= 8) { _cachedAndroidId = s; return s; }
    }
  } catch {}
  // 2) Expo Application.androidId
  try {
    const s = String((Application as any).androidId || '').trim();
    if (s.length >= 8) { _cachedAndroidId = s; return s; }
  } catch {}
  // 3) AsyncStorage estável (mesma instalação)
  try {
    const key = 'stable_android_id';
    let s = String((await AsyncStorage.getItem(key)) || '').trim();
    if (s.length >= 8) { _cachedAndroidId = s; return s; }
    s = ('loc' + Date.now().toString(36) + Math.random().toString(36).slice(2)).slice(0, 16);
    await AsyncStorage.setItem(key, s);
    _cachedAndroidId = s;
    return s;
  } catch {}
  return _cachedAndroidId || '';
}



type Msg = { id: string; method: string; args?: any[] };

async function authHeaders() {
  const token = (await AsyncStorage.getItem('device_token')) || '';
  const id = await resolveAndroidId();
  return {
    Authorization: `Bearer ${token}`,
    'X-App-Token': token,
    'X-Device-ID': id,
    'X-Android-Id': id,
    'Content-Type': 'application/json',
  };
}

async function apiGet(path: string) {
  const h = await authHeaders();
  const r = await fetch(`${API_BASE_URL}${path}`, { headers: h });
  const j = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(j.message || j.error || `HTTP ${r.status}`);
  return j;
}

async function apiPost(path: string, body: any) {
  const h = await authHeaders();
  const r = await fetch(`${API_BASE_URL}${path}`, { method: 'POST', headers: h, body: JSON.stringify(body) });
  const j = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(j.message || j.error || `HTTP ${r.status}`);
  return j;
}

export default function AppHome() {
  const web = useRef<WebView>(null);

  const sendResult = useCallback((id: string, ok: boolean, value: any) => {
    const js = `window.__nativeResponse&&window.__nativeResponse(${JSON.stringify(id)},${ok ? 'true' : 'false'},${JSON.stringify(value)});true;`;
    web.current?.injectJavaScript(js);
  }, []);

  const N = () => {
    if (!Native) throw new Error('Módulo MozUssd indisponível. Use o APK compilado (não Expo Go).');
    return Native;
  };

  const handle = useCallback(async (method: string, args: any[] = []) => {
    switch (method) {
      case 'getAndroidId':
        return await resolveAndroidId();
      case 'copyText':
      case 'copy': {
        const text = String(args[0] ?? '').trim();
        if (!text) return { ok: false, error: 'vazio' };
        // expo-clipboard ~8: 1º arg = string apenas. NÃO passar 2º arg objeto/null (crash SetStringOptions).
        try {
          await Clipboard.setStringAsync(text);
        } catch (e1: any) {
          try {
            // fallback API alternativa se existir
            const anyCb: any = Clipboard;
            if (typeof anyCb.setString === 'function') anyCb.setString(text);
            else throw e1;
          } catch (e2: any) {
            return { ok: false, error: String(e2?.message || e1?.message || e2) };
          }
        }
        if (Platform.OS === 'android') ToastAndroid.show('Copiado', ToastAndroid.SHORT);
        return { ok: true };
      }
      case 'closeApp':
        BackHandler.exitApp();
        return true;
      case 'openUrl':
        await Linking.openURL(String(args[0] || ''));
        return true;
      case 'getApiBase':
        return API_BASE_URL;
      case 'getSessionStatus': {
        const vals = await AsyncStorage.multiGet(['session_active', 'device_token', 'license_expires_at']);
        const active = vals[0][1] === '1';
        const token = vals[1][1];
        const exp = vals[2][1];
        const ok = active && !!token && token.length >= 8 && (!exp || new Date(exp) > new Date());
        return { active: ok, expiresAt: exp, hasToken: !!token };
      }
      case 'activateDevice': {
        const token = String(args[0] || '').trim();
        const groupId = String(args[1] || '').trim();
        if (!token || token.length < 8) throw new Error('Token inválido (mín. 8 caracteres)');
        let androidId = '';
        try { androidId = await resolveAndroidId(); } catch {}
        if (!androidId || androidId.length < 8) {
          // última tentativa: não bloquear ativação por ID
          try { androidId = String((Application as any).androidId || '').trim(); } catch {}
        }
        if (!androidId || androidId.length < 8) {
          androidId = 'pending-' + Date.now().toString(36);
        }
        const controller = new AbortController();
        const timer = setTimeout(() => controller.abort(), 12000);
        try {
          const r = await fetch(`${API_BASE_URL}/v1/device/activate`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              androidId,
              device_id: androidId,
              token,
              group_id: groupId || undefined,
              groupId: groupId || undefined,
            }),
            signal: controller.signal,
          });
          const d = await r.json().catch(() => ({} as any));
          if (!r.ok || d.ok === false) {
            throw new Error(d.message || d.error || ('Ativação recusada HTTP ' + r.status));
          }
          const exp = d.expiresAt || d.license_expires_at || d.expires_at || '';
          await AsyncStorage.multiSet([
            ['session_active', '1'],
            ['device_token', token],
            ['license_expires_at', String(exp || '')],
            ['group_id', groupId || ''],
            ['device_id', androidId],
          ]);
          return { ok: true, ...d, deviceId: androidId, message: d.message || 'Ativado' };
        } catch (e: any) {
          if (e?.name === 'AbortError') throw new Error('Tempo esgotado ao contactar a API (12s)');
          throw new Error(e?.message || 'Falha na ativação');
        } finally {
          clearTimeout(timer);
        }
      }
      case 'consultBalance':
        return N().consultBalance?.(Number(args[0] || 1));
      case 'sendManualTransfer':
        return N().sendManualTransfer?.(Number(args[0]), String(args[1] || ''), Number(args[2] || 1));
      case 'sendCreditTransfer':
        return N().sendCreditTransfer?.(String(args[0] || ''), String(args[1] || ''), Number(args[2] || 1));
      case 'startStock':
        return N().startStock?.(Number(args[0] || 1), String(args[1] || ''), Number(args[2] || 1));
      case 'getStatus':
      case 'getServiceStatus': {
        const n = N();
        if (typeof n.getStatus === 'function') return await n.getStatus();
        if (typeof n.getServiceStatus === 'function') return await n.getServiceStatus();
        return { ok: true, engine: 'UssdTransferManager', message: 'status mínimo' };
      }
      case 'getPermissionStatus': {
        const n = N();
        if (typeof n.getPermissionStatus === 'function') return await n.getPermissionStatus();
        return { phone: false, sms: false, accessibility: false, notifications: false, batteryExempt: false, background: false };
      }
      case 'getDiagnostics': {
        const n = N();
        if (typeof n.getDiagnostics === 'function') return await n.getDiagnostics();
        return { service: 'MozUssd', message: 'diagnostics indisponível' };
      }
      case 'clearDiagnostics':
        return N().clearDiagnostics?.() ?? true;
      case 'openAccessibilitySettings':
        return N().openAccessibilitySettings?.() ?? true;
      case 'requestPhonePermission':
        return N().requestPhonePermission?.() ?? true;
      case 'requestSmsPermissions':
        return N().requestSmsPermissions?.() ?? true;
      case 'startBackgroundMonitor':
        return N().startBackgroundMonitor?.() ?? false;
      case 'stopBackgroundMonitor':
        return N().stopBackgroundMonitor?.() ?? false;
      case 'syncFcm':
        return N().syncFcm?.() ?? true;
      case 'getSmsConfig':
        return N().getSmsConfig?.() ?? {};
      case 'configureSms':
        return N().configureSms?.(String(args[0] || '{}'));
      case 'getSmsHistory':
        return N().getSmsHistory?.() ?? [];
      case 'clearSmsHistory':
        return N().clearSmsHistory?.() ?? true;
      case 'kickSmsQueue':
        return N().kickSmsQueue?.() ?? true;
      case 'registerSmsDevice':
        return N().registerSmsDevice?.() ?? {};
      case 'searchReceiptById':
        return N().searchReceiptById?.(String(args[0] || '')) ?? { receipt: {} };
      case 'resetDailyLimit':
        return N().resetDailyLimit?.(Number(args[0] || 1));
      case 'resetAllDailyLimits':
        return N().resetAllDailyLimits?.() ?? true;
      case 'setFixedNumber':
        return N().setFixedNumber?.(Number(args[0] || 1), String(args[1] || ''));
      case 'setCreditSimPreference':
        return N().setCreditSimPreference?.(Number(args[0] || 0));
      case 'setSpeechPreferences':
        await AsyncStorage.setItem('speech_prefs', String(args[0] || '{}'));
        try { return await N().setSpeechPreferences?.(String(args[0] || '{}')); } catch { return true; }
      case 'setNotificationPreferences':
        await AsyncStorage.setItem('notify_prefs', String(args[0] || '{}'));
        try { return await N().setNotificationPreferences?.(String(args[0] || '{}')); } catch { return true; }
      case 'getNotifications':
        try { return await N().getNotifications?.(); } catch {
          return { items: [], message: 'Notificações locais vazias' };
        }
      case 'requestBotPairing':
        return {
          deviceId: await resolveAndroidId(),
          id: await resolveAndroidId(),
          message: 'Use o Android ID no bot (.sacar / associar) com o grupo indicado.',
          groupId: args[0] || null,
        };
      case 'getDashboardStats':
        try { return await apiGet('/v1/device/dashboard'); }
        catch (e: any) {
          try {
            const p = await apiGet('/v1/device/profits');
            return {
              profit: p.today ?? p.profitToday ?? 0,
              revenue: p.revenueToday ?? 0,
              ordersToday: p.ordersToday ?? 0,
              mbToday: p.mbToday ?? 0,
            };
          } catch {
            return { profit: 0, revenue: 0, ordersToday: 0, mbToday: 0, error: e.message };
          }
        }
      case 'getTopSellingPackages':
      case 'getSalesStats':
        try { return await apiGet('/v1/device/top-packages'); }
        catch (e: any) { return { packages: [], error: e.message }; }
      case 'getOrders':
      case 'getOrdersFromApi':
        try {
          const j = await apiGet('/v1/device/orders');
          return j.orders || j.items || j;
        } catch (e: any) {
          return { orders: [], error: e.message };
        }
      case 'getPaymentQueue':
        try { return await apiGet('/v1/device/payment-queue'); }
        catch (e: any) { return { items: [], error: e.message }; }
      case 'getProfits':
        try { return await apiGet('/v1/device/profits'); }
        catch (e: any) { return { today: 0, series: [], packages: [], error: e.message }; }
      case 'health':
        try {
          const r = await fetch(`${API_BASE_URL}/health`);
          return await r.json();
        } catch (e: any) {
          return { ok: false, message: e.message };
        }

      case 'setAutoEnvio': {
        const hora = String(args[0] || '');
        const destino = String(args[1] || '');
        const ativo = !!args[2];
        try {
          if (typeof N().setAutoEnvio === 'function') return await N().setAutoEnvio(hora, destino, ativo);
        } catch {}
        // Persist for MonitorService via shared prefs through native setBalance-like path
        try {
          await AsyncStorage.setItem('auto_envio', JSON.stringify({ hora, destino, ativo }));
        } catch {}
        return { ok: true, hora, destino, ativo };
      }
      case 'getNovidades': {
        try { return await apiGet('/v1/device/novidades'); }
        catch (e: any) { return { items: [], error: e.message }; }
      }
      case 'savePackageMargin': {
        const mb = String(args[0] || '');
        const lucro = String(args[1] || '');
        try {
          const h = await authHeaders();
          const r = await fetch(`${API_BASE_URL}/v1/device/profit-config`, {
            method: 'POST', headers: h,
            body: JSON.stringify({ mb: Number(mb)||0, profitMt: Number(lucro)||0 }),
          });
          const j = await r.json().catch(() => ({}));
          if (!r.ok) throw new Error(j.message || 'HTTP '+r.status);
          return j;
        } catch (e: any) {
          // fallback local
          const key = 'margins';
          const raw = (await AsyncStorage.getItem(key)) || '[]';
          let arr = [];
          try { arr = JSON.parse(raw); } catch { arr = []; }
          arr.push({ mb, lucro, at: Date.now() });
          await AsyncStorage.setItem(key, JSON.stringify(arr.slice(-50)));
          return { ok: true, stored: 'local', mb, lucro };
        }
      }
      default:
        if (Native && typeof Native[method] === 'function') {
          return await Native[method](...args);
        }
        throw new Error('Método não disponível: ' + method);
    }
  }, []);

  const onMessage = useCallback(async (ev: WebViewMessageEvent) => {
    let msg: Msg;
    try { msg = JSON.parse(ev.nativeEvent.data); } catch { return; }
    if (!msg?.id || !msg?.method) return;
    try {
      const value = await handle(msg.method, msg.args || []);
      sendResult(msg.id, true, value);
    } catch (e: any) {
      sendResult(msg.id, false, { message: e?.message || String(e) });
    }
  }, [handle, sendResult]);

  const injected = `
    (function(){
      window.__lacostePending = window.__lacostePending || {};
      window.__lacosteSeq = window.__lacosteSeq || 0;
      window.__nativeResponse = function(id, ok, value) {
        var p = window.__lacostePending[id];
        if (!p) return;
        delete window.__lacostePending[id];
        if (ok) p.resolve(value); else p.reject(new Error((value && value.message) || 'Erro nativo'));
      };
      window.chamarNativo = function(method) {
        var args = Array.prototype.slice.call(arguments, 1);
        var id = 'm' + (++window.__lacosteSeq);
        return new Promise(function(resolve, reject) {
          window.__lacostePending[id] = { resolve: resolve, reject: reject };
          if (window.ReactNativeWebView && window.ReactNativeWebView.postMessage) {
            window.ReactNativeWebView.postMessage(JSON.stringify({ id: id, method: method, args: args }));
          } else {
            reject(new Error('Bridge indisponível'));
          }
        });
      };
      window.__lacosteBridge = true;
      // Compat: HTML antigo esperava LacosteNative.getStatus()
      var proxy = new Proxy({}, {
        get: function(_, prop) {
          return function() {
            return window.chamarNativo.apply(null, [prop].concat([].slice.call(arguments)));
          };
        }
      });
      window.LacosteNative = proxy;
      window.LacosteAuto = proxy;
      true;
    })();
  `;

  const pushAndroidIdToWeb = useCallback(async () => {
    try {
      const id = await resolveAndroidId();
      if (!id || id.length < 8) return;
      const safe = JSON.stringify(id);
      const js = `(function(){
        var v=${safe};
        window.__androidIdCache=v;
        ['lockAndroidId','dashboardAndroidId','pairAndroidId'].forEach(function(k){
          var el=document.getElementById(k); if(el) el.textContent=v;
        });
        true;
      })();`;
      web.current?.injectJavaScript(js);
    } catch {}
  }, []);

  // Liga BOTÕES do bloqueio no DOM (não depende só de onclick= do HTML)
  const bindLockButtons = useCallback(() => {
    const js = `
(function(){
  function msg(t, ok){
    var err=document.getElementById('lockErr');
    if(!err) return;
    err.style.color = ok ? '#81c784' : '#ef4444';
    err.textContent = t || '';
  }
  function callNative(method, args){
    return new Promise(function(resolve, reject){
      if(!window.__lacostePending) window.__lacostePending={};
      if(!window.__lacosteSeq) window.__lacosteSeq=0;
      if(typeof window.__nativeResponse!=='function'){
        window.__nativeResponse=function(rid,ok,value){
          var p=window.__lacostePending[rid];
          if(!p) return;
          delete window.__lacostePending[rid];
          try{ clearTimeout(p.timer); }catch(e){}
          if(ok) p.resolve(value); else p.reject(new Error((value&&value.message)||'Erro'));
        };
      }
      if(!(window.ReactNativeWebView&&window.ReactNativeWebView.postMessage)){
        reject(new Error('Bridge indisponível')); return;
      }
      var id='b'+(++window.__lacosteSeq);
      var timer=setTimeout(function(){
        if(window.__lacostePending[id]){ delete window.__lacostePending[id]; reject(new Error('Sem resposta (15s)')); }
      },15000);
      window.__lacostePending[id]={resolve:resolve,reject:reject,timer:timer};
      window.ReactNativeWebView.postMessage(JSON.stringify({id:id,method:method,args:args||[]}));
    });
  }

  var btn=document.getElementById('btnActivateLock');
  if(btn && !btn.__lacosteBound){
    btn.__lacosteBound=true;
    btn.addEventListener('click', function(ev){
      try{ ev.preventDefault(); }catch(e){}
      var token=String((document.getElementById('lockToken')||{}).value||'').trim();
      var group=String((document.getElementById('lockGroupId')||{}).value||'').trim();
      if(!token || token.length<8){ msg('Cola o token do .sacar (mín. 8 caracteres).', false); return; }
      btn.disabled=true; btn.textContent='A VALIDAR…';
      msg('A validar token na API…', true);
      callNative('activateDevice', [token, group]).then(function(r){
        btn.disabled=false; btn.textContent='SALVAR E CONECTAR';
        if(r && r.ok===false){ msg((r.message||r.error||'Ativação recusada'), false); return; }
        try{ localStorage.setItem('lacoste_session','1'); }catch(e){}
        msg('Ativado com sucesso.', true);
        try{ if(typeof go==='function') go('painel'); }catch(e){}
      }).catch(function(e){
        btn.disabled=false; btn.textContent='SALVAR E CONECTAR';
        msg((e&&e.message)||String(e), false);
      });
    }, true);
  }

  // Botão COPIAR ANDROID ID (primeiro .btn full dentro do lock)
  var copyBtn=document.querySelector('#s-lock button.btn.full');
  if(copyBtn && copyBtn.id!=='btnActivateLock' && !copyBtn.__lacosteBound){
    copyBtn.__lacosteBound=true;
    copyBtn.addEventListener('click', function(ev){
      try{ ev.preventDefault(); }catch(e){}
      var id=String(window.__androidIdCache||(document.getElementById('lockAndroidId')||{}).textContent||'').trim();
      if(!id || id.length<8 || /carregar/i.test(id)){
        msg('Android ID ainda a carregar…', false);
        callNative('getAndroidId', []).then(function(v){
          id=String(v||'').trim();
          if(id.length>=8){
            window.__androidIdCache=id;
            var el=document.getElementById('lockAndroidId'); if(el) el.textContent=id;
            return callNative('copyText', [id]);
          }
          throw new Error('Android ID indisponível');
        }).then(function(){ msg('Android ID copiado.', true); })
          .catch(function(e){ msg((e&&e.message)||'Falha ao copiar', false); });
        return;
      }
      callNative('copyText', [id]).then(function(){
        msg('Android ID copiado.', true);
      }).catch(function(e){ msg((e&&e.message)||'Falha ao copiar', false); });
    }, true);
  }
  true;
})();`;
    web.current?.injectJavaScript(js);
  }, []);

  return (
    <View style={{ flex: 1, backgroundColor: '#000' }}>
      <WebView
        ref={web}
        originWhitelist={['*']}
        source={{ html: INDEX_HTML }}
        onMessage={onMessage}
        onLoadEnd={() => {
          pushAndroidIdToWeb();
          bindLockButtons();
          for (let i = 1; i < 8; i++) {
            setTimeout(pushAndroidIdToWeb, 400 + (i - 1) * 150);
          }
          // Re-liga botões após o DOM estabilizar
          setTimeout(bindLockButtons, 300);
          setTimeout(bindLockButtons, 800);
          setTimeout(bindLockButtons, 1500);
        }}
        injectedJavaScriptBeforeContentLoaded={injected}
        injectedJavaScript={injected}
        javaScriptEnabled
        domStorageEnabled
        allowFileAccess
        mixedContentMode="always"
        style={{ flex: 1, backgroundColor: '#000' }}
        setSupportMultipleWindows={false}
        androidLayerType="hardware"
      />
    </View>
  );
}
