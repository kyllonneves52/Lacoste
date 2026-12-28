import { useCallback, useEffect, useState } from 'react';
import { Stack, useRouter, useSegments, usePathname } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { View, ActivityIndicator, AppState } from 'react-native';
import { SafeAreaProvider, SafeAreaView } from 'react-native-safe-area-context';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { requireNativeModule } from 'expo-modules-core';

const Native = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

/**
 * Interface oficial: React Native nativo (SEM WebView como ecrã principal).
 * Gate: sessão válida → (tabs); senão → ativacao.
 */
export default function RootLayout() {
  const [ready, setReady] = useState(false);
  const [active, setActive] = useState(false);
  const router = useRouter();
  const segments = useSegments();
  const pathname = usePathname();

  const refreshSession = useCallback(async () => {
    try {
      const [sess, token, exp] = await AsyncStorage.multiGet([
        'session_active',
        'device_token',
        'license_expires_at',
      ]);
      const tok = (token[1] || '').trim();
      const expOk = !exp[1] || new Date(exp[1]) > new Date();
      const ok = sess[1] === '1' && tok.length >= 8 && expOk;
      if (exp[1] && !expOk) {
        await AsyncStorage.setItem('session_active', '0');
        try { if (Native?.stopBackgroundMonitor) await Native.stopBackgroundMonitor(); } catch {}
      }
      setActive(ok);
      return ok;
    } catch {
      setActive(false);
      return false;
    }
  }, []);

  useEffect(() => {
    (async () => {
      await refreshSession();
      setReady(true);
    })();
  }, [refreshSession]);

  // Revalida quando volta ao app ou muda de rota (ex.: depois de ativar)
  useEffect(() => {
    const sub = AppState.addEventListener('change', (s) => {
      if (s === 'active') refreshSession();
    });
    return () => sub.remove();
  }, [refreshSession]);

  useEffect(() => {
    if (!ready) return;
    // Sempre relê storage antes de redirecionar (ativação acabou de gravar)
    (async () => {
      const ok = await refreshSession();
      const first = String(segments[0] || '');
      if (!ok) {
        if (first !== 'ativacao') router.replace('/ativacao');
      } else {
        if (first === 'ativacao' || first === '' || first === 'index') {
          router.replace('/(tabs)');
        }
      }
    })();
  }, [ready, segments, pathname, refreshSession, router]);

  if (!ready) {
    return (
      <View style={{ flex: 1, backgroundColor: '#000', justifyContent: 'center', alignItems: 'center' }}>
        <ActivityIndicator color="#e53935" size="large" />
      </View>
    );
  }

  return (
    <SafeAreaProvider>
      <SafeAreaView edges={['top']} style={{ flex: 1, backgroundColor: '#000' }}>
        <StatusBar style="light" />
        <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: '#000' } }} />
      </SafeAreaView>
    </SafeAreaProvider>
  );
}
