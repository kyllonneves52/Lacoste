import { useEffect, useState } from 'react';
import { Stack, useRouter, useSegments } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { View, ActivityIndicator } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { requireNativeModule } from 'expo-modules-core';

const Native = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

async function sessaoValida(): Promise<boolean> {
  try {
    const vals = await AsyncStorage.multiGet(['session_active', 'device_token', 'license_expires_at']);
    const active = vals[0][1] === '1';
    const token = vals[1][1];
    const exp = vals[2][1];
    if (!active || !token || token.length < 16) return false;
    if (exp && new Date(exp) <= new Date()) {
      // Expirado: bloquear e parar executor
      await AsyncStorage.setItem('session_active', '0');
      try { if (Native?.stopBackgroundMonitor) await Native.stopBackgroundMonitor(); } catch {}
      return false;
    }
    return true;
  } catch {
    return false;
  }
}

export default function RootLayout() {
  const [ready, setReady] = useState(false);
  const [ok, setOk] = useState(false);
  const segments = useSegments();
  const router = useRouter();

  useEffect(() => {
    (async () => {
      const v = await sessaoValida();
      setOk(v);
      setReady(true);
    })();
    // Revalidar periodicamente (token a expirar durante o uso)
    const t = setInterval(async () => {
      const v = await sessaoValida();
      setOk(v);
    }, 60000);
    return () => clearInterval(t);
  }, []);

  useEffect(() => {
    if (!ready) return;
    const onAtivacao = segments[0] === 'ativacao';
    if (!ok && !onAtivacao) {
      router.replace('/ativacao');
    } else if (ok && onAtivacao) {
      router.replace('/(tabs)');
    }
  }, [ready, ok, segments]);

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
