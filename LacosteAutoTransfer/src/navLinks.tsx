import React from 'react';
import { View, Text, Pressable, StyleSheet, ScrollView } from 'react-native';
import { useRouter } from 'expo-router';

const LINKS: { route: string; label: string }[] = [
  { route: '/(tabs)', label: '▦ Painel' },
  { route: '/(tabs)/operacoes', label: '⇄ Operações' },
  { route: '/(tabs)/pedidos', label: '▣ Pedidos' },
  { route: '/(tabs)/precos', label: '🏷 Preços' },
  { route: '/(tabs)/config', label: '⚙ Config' },
  { route: '/(tabs)/associar', label: '🔗 Associar' },
  { route: '/(tabs)/sistema', label: '📲 Sistema/SIM' },
  { route: '/(tabs)/diagnostico', label: '🧪 Diagnóstico' },
  { route: '/(tabs)/sms', label: '✉ SMS' },
  { route: '/(tabs)/pagamentos', label: '💳 Pagamentos' },
  { route: '/(tabs)/logs', label: '≋ Logs' },
  { route: '/(tabs)/notificacoes', label: '🔔 Notificações' },
  { route: '/(tabs)/sobre', label: 'ⓘ Sobre' },
];

export function MoreMenu() {
  const router = useRouter();
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} style={s.wrap} contentContainerStyle={s.row}>
      {LINKS.map((l) => (
        <Pressable key={l.route} style={s.chip} onPress={() => router.push(l.route as any)}>
          <Text style={s.t}>{l.label}</Text>
        </Pressable>
      ))}
    </ScrollView>
  );
}

const s = StyleSheet.create({
  wrap: { maxHeight: 44, marginBottom: 8 },
  row: { gap: 6, paddingVertical: 4 },
  chip: {
    backgroundColor: '#1a1a1a',
    borderWidth: 1,
    borderColor: '#333',
    borderRadius: 20,
    paddingHorizontal: 12,
    paddingVertical: 7,
  },
  t: { color: '#ccc', fontSize: 11, fontWeight: '700' },
});
