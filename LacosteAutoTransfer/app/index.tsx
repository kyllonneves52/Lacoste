import { useEffect } from 'react';
import { View, ActivityIndicator } from 'react-native';
import { useRouter } from 'expo-router';
import AsyncStorage from '@react-native-async-storage/async-storage';

/**
 * Entrada nativa (SEM WebView/HTML).
 * Redireciona: sessão válida → tabs; senão → ativacao.
 */
export default function Index() {
  const router = useRouter();

  useEffect(() => {
    (async () => {
      try {
        const [sess, token, exp] = await AsyncStorage.multiGet([
          'session_active',
          'device_token',
          'license_expires_at',
        ]);
        const tok = (token[1] || '').trim();
        const expOk = !exp[1] || new Date(exp[1]) > new Date();
        const ok = sess[1] === '1' && tok.length >= 8 && expOk;
        router.replace(ok ? '/(tabs)' : '/ativacao');
      } catch {
        router.replace('/ativacao');
      }
    })();
  }, [router]);

  return (
    <View style={{ flex: 1, backgroundColor: '#000', justifyContent: 'center', alignItems: 'center' }}>
      <ActivityIndicator color="#e53935" size="large" />
    </View>
  );
}
