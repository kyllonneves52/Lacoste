import { Tabs, router } from 'expo-router';
import { Text, View, StyleSheet } from 'react-native';
import { useEffect } from 'react';
import { getLocalSession } from '../../src/session';

function TabIcon({ label, focused }: { label: string; focused: boolean }) {
  const icons: Record<string, string> = {
    Início: '▦',
    Transferências: '⇄',
    Pedidos: '📋',
    Config: '⚙',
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
  useEffect(() => {
    (async () => {
      const s = await getLocalSession();
      if (!s.activated || s.daysLeft <= 0) router.replace('/activate');
    })();
  }, []);

  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarStyle: s.tabBar,
        tabBarShowLabel: false,
        tabBarActiveTintColor: '#e53935',
        tabBarInactiveTintColor: '#666',
      }}
    >
      <Tabs.Screen name="index" options={{ title: 'Início', tabBarIcon: ({ focused }) => <TabIcon label="Início" focused={focused} /> }} />
      <Tabs.Screen name="operacoes" options={{ title: 'Transferências', tabBarIcon: ({ focused }) => <TabIcon label="Transferências" focused={focused} /> }} />
      <Tabs.Screen name="precos" options={{ title: 'Pedidos', tabBarIcon: ({ focused }) => <TabIcon label="Pedidos" focused={focused} /> }} />
      <Tabs.Screen name="config" options={{ title: 'Config', tabBarIcon: ({ focused }) => <TabIcon label="Config" focused={focused} /> }} />
      <Tabs.Screen name="sobre" options={{ title: 'Sobre', tabBarIcon: ({ focused }) => <TabIcon label="Sobre" focused={focused} /> }} />
      <Tabs.Screen name="logs" options={{ href: null }} />
    </Tabs>
  );
}

const s = StyleSheet.create({
  tabBar: {
    backgroundColor: '#0a0a0a',
    borderTopColor: '#222',
    borderTopWidth: 1,
    height: 64,
    paddingBottom: 8,
    paddingTop: 6,
  },
  iconWrap: { alignItems: 'center', justifyContent: 'center', minWidth: 60 },
  icon: { fontSize: 18, color: '#666', marginBottom: 2 },
  label: { fontSize: 9, color: '#666' },
  active: { color: '#e53935' },
});
