import { useEffect, useState } from 'react';
import { Stack, useRouter, useSegments } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { View, ActivityIndicator } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { requireNativeModule } from 'expo-modules-core';

const Native = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

/**
 * Layout oficial: WebView (index) com HTML completo (inclui bloqueio).
 * A sessão é validada no bridge activateDevice / getSessionStatus.
 * Se expirar, limpa sessão; o HTML volta ao lock.
 */
export default function RootLayout() {
  const [ready, setReady] = useState(false);
  const router = useRouter();
  const segments = useSegments();

  useEffect(() => {
    (async () => {
      try {
        const exp = await AsyncStorage.getItem('license_expires_at');
        if (exp && new Date(exp) <= new Date()) {
          await AsyncStorage.setItem('session_active', '0');
          try { if (Native?.stopBackgroundMonitor) await Native.stopBackgroundMonitor(); } catch {}
        }
      } catch {}
      setReady(true);
    })();
  }, []);

  useEffect(() => {
    if (!ready) return;
    // Evita ficar preso em rotas antigas (tabs/ativacao) — interface oficial é index WebView
    const first = segments[0];
    if (first && first !== 'index' && first !== undefined) {
      // permite deep links só se necessário; default index
      if (['(tabs)', 'ativacao', 'automation', 'balance', 'orders', 'settings'].includes(String(first))) {
        router.replace('/');
      }
    }
  }, [ready, segments]);

  if (!ready) {
    return (
      <View style={{ flex: 1, backgroundColor: '#000', justifyContent: 'center', alignItems: 'center' }}>
        <ActivityIndicator color="#e53935" size="large" />
      </View>
    );
  }

  return (
    <>
      <StatusBar style="light" />
      <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: '#000' } }} />
    </>
  );
}
