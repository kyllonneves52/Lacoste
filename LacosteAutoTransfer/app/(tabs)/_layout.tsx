import { Tabs } from 'expo-router';
import { Text, View, StyleSheet } from 'react-native';

function TabIcon({ label, focused }: { label: string; focused: boolean }) {
  const icons: Record<string, string> = {
    Painel: '▦',
    Operações: '⇄',
    Config: '⚙',
    Preços: '🏷',
    Sobre: 'ⓘ',
    Logs: '≋',
  };
  return (
    <View style={s.iconWrap}>
      <Text style={[s.icon, focused && s.active]}>{icons[label] || '•'}</Text>
      <Text style={[s.label, focused && s.active]} numberOfLines={1}>{label}</Text>
    </View>
  );
}

export default function TabsLayout() {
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
      <Tabs.Screen name="index" options={{ title: 'Painel', tabBarIcon: ({ focused }) => <TabIcon label="Painel" focused={focused} /> }} />
      <Tabs.Screen name="operacoes" options={{ title: 'Operações', tabBarIcon: ({ focused }) => <TabIcon label="Operações" focused={focused} /> }} />
      <Tabs.Screen name="config" options={{ title: 'Config', tabBarIcon: ({ focused }) => <TabIcon label="Config" focused={focused} /> }} />
      <Tabs.Screen name="precos" options={{ title: 'Preços', tabBarIcon: ({ focused }) => <TabIcon label="Preços" focused={focused} /> }} />
      <Tabs.Screen name="sobre" options={{ title: 'Sobre', tabBarIcon: ({ focused }) => <TabIcon label="Sobre" focused={focused} /> }} />
      <Tabs.Screen name="logs" options={{ title: 'Logs', tabBarIcon: ({ focused }) => <TabIcon label="Logs" focused={focused} /> }} />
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
  iconWrap: { alignItems: 'center', justifyContent: 'center', minWidth: 64 },
  icon: { fontSize: 18, color: '#666', marginBottom: 2 },
  label: { fontSize: 10, color: '#666' },
  active: { color: '#e53935' },
});
