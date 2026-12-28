import { Tabs } from 'expo-router';
import { Text, View, StyleSheet } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

function TabIcon({ label, focused }: { label: string; focused: boolean }) {
  const icons: Record<string, string> = {
    Painel: '▦',
    Operações: '⇄',
    Pedidos: '▣',
    Config: '⚙',
    Preços: '🏷',
    Sobre: 'ⓘ',
  };
  return (
    <View style={s.iconWrap}>
      <Text style={[s.icon, focused && s.active]}>{icons[label] || '•'}</Text>
      <Text style={[s.label, focused && s.active]} numberOfLines={1}>{label}</Text>
    </View>
  );
}

export default function TabsLayout() {
  const insets = useSafeAreaInsets();
  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarStyle: [s.tabBar, { height: 58 + insets.bottom, paddingBottom: Math.max(6, insets.bottom), paddingTop: 6 }],
        tabBarShowLabel: false,
        tabBarActiveTintColor: '#e53935',
        tabBarInactiveTintColor: '#666',
      }}
    >
      <Tabs.Screen name="index" options={{ title: 'Painel', tabBarIcon: ({ focused }) => <TabIcon label="Painel" focused={focused} /> }} />
      <Tabs.Screen name="operacoes" options={{ title: 'Operações', tabBarIcon: ({ focused }) => <TabIcon label="Operações" focused={focused} /> }} />
      <Tabs.Screen name="pedidos" options={{ title: 'Pedidos', tabBarIcon: ({ focused }) => <TabIcon label="Pedidos" focused={focused} /> }} />
      <Tabs.Screen name="config" options={{ title: 'Config', tabBarIcon: ({ focused }) => <TabIcon label="Config" focused={focused} /> }} />
      <Tabs.Screen name="precos" options={{ title: 'Preços', tabBarIcon: ({ focused }) => <TabIcon label="Preços" focused={focused} /> }} />
      <Tabs.Screen name="sobre" options={{ title: 'Sobre', tabBarIcon: ({ focused }) => <TabIcon label="Sobre" focused={focused} /> }} />
      {/* ecrãs extra (drawer/navegação interna) — ocultos da tab bar */}
      <Tabs.Screen name="logs" options={{ href: null }} />
      <Tabs.Screen name="sms" options={{ href: null }} />
      <Tabs.Screen name="pagamentos" options={{ href: null }} />
      <Tabs.Screen name="associar" options={{ href: null }} />
      <Tabs.Screen name="sistema" options={{ href: null }} />
      <Tabs.Screen name="diagnostico" options={{ href: null }} />
      <Tabs.Screen name="notificacoes" options={{ href: null }} />
    </Tabs>
  );
}

const s = StyleSheet.create({
  tabBar: {
    backgroundColor: '#0a0a0a',
    borderTopColor: '#222',
    borderTopWidth: 1,
    height: 58,
    paddingBottom: 6,
    paddingTop: 6,
  },
  iconWrap: { alignItems: 'center', justifyContent: 'center', minWidth: 56 },
  icon: { color: '#666', fontSize: 16 },
  label: { color: '#666', fontSize: 9, marginTop: 2, fontWeight: '700' },
  active: { color: '#e53935' },
});
