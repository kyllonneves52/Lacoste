import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { useEffect, useState } from 'react';
import { View, ActivityIndicator } from 'react-native';
import { getLocalSession, recoverSession } from '../src/session';
import * as Application from 'expo-application';

export default function RootLayout() {
  const [ready, setReady] = useState(false);
  const [activated, setActivated] = useState(false);

  useEffect(() => {
    (async () => {
      try {
        let androidId = '';
        try { androidId = (Application as any).androidId || ''; } catch {}
        let s = await getLocalSession();
        if ((!s.activated || s.daysLeft <= 0) && androidId) {
          s = await recoverSession(androidId, s.token || undefined);
        }
        setActivated(!!s.activated && s.daysLeft > 0);
      } catch {
        setActivated(false);
      } finally {
        setReady(true);
      }
    })();
  }, []);

  if (!ready) {
    return (
      <View style={{ flex: 1, backgroundColor: '#000', alignItems: 'center', justifyContent: 'center' }}>
        <StatusBar style="light" />
        <ActivityIndicator color="#e53935" size="large" />
      </View>
    );
  }

  return (
    <>
      <StatusBar style="light" />
      <Stack
        screenOptions={{ headerShown: false, contentStyle: { backgroundColor: '#000' } }}
        initialRouteName={activated ? '(tabs)' : 'activate'}
      >
        <Stack.Screen name="activate" />
        <Stack.Screen name="(tabs)" />
      </Stack>
    </>
  );
}
