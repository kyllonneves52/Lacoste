import React from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, Alert } from 'react-native';
import { Header } from '../../src/ui';

export default function Precos() {
  return (
    <View style={s.root}>
      <Header />
      <Text style={s.title}>Preços</Text>
      <ScrollView contentContainerStyle={s.content}>
        <View style={s.card}>
          <Text style={s.cardTitle}>Tabela de preços</Text>
          <Text style={s.sub}>Os preços são sincronizados com o Painel quando a conta estiver ligada.</Text>
          <View style={s.empty}><Text style={s.emptyBig}>🏷</Text><Text style={s.emptyT}>Nenhum preço carregado.</Text></View>
          <Pressable style={s.btn} onPress={() => Alert.alert('Preços', 'Sincronização disponível após ligar a conta no Painel.')}>
            <Text style={s.btnT}>SINCRONIZAR PREÇOS</Text>
          </Pressable>
        </View>
        <View style={s.card}>
          <Text style={s.cardTitle}>Pacotes</Text>
          {['Diário', 'Semanal', 'Mensal'].map((p) => (
            <View key={p} style={s.listItem}>
              <Text style={s.listIcon}>📦</Text>
              <View style={{ flex: 1 }}><Text style={s.listT}>{p}</Text><Text style={s.listS}>Exemplo de pacote</Text></View>
              <Text style={s.badge}>— MT</Text>
            </View>
          ))}
        </View>
      </ScrollView>
    </View>
  );
}

const s = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  title: { color: '#fff', fontSize: 26, fontWeight: '800', paddingHorizontal: 16, paddingBottom: 10 },
  content: { paddingHorizontal: 16, paddingBottom: 30, gap: 12 },
  card: { backgroundColor: '#111', borderWidth: 1, borderColor: '#222', borderRadius: 16, padding: 16 },
  cardTitle: { color: '#fff', fontSize: 16, fontWeight: '700', marginBottom: 8 },
  sub: { color: '#999', fontSize: 13, lineHeight: 19, marginBottom: 10 },
  btn: { marginTop: 10, backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#333', borderRadius: 12, padding: 13, alignItems: 'center' },
  btnT: { color: '#fff', fontWeight: '700', fontSize: 13 },
  empty: { alignItems: 'center', paddingVertical: 24 },
  emptyBig: { fontSize: 36, marginBottom: 8 },
  emptyT: { color: '#888', fontSize: 13 },
  listItem: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 12, borderBottomWidth: 1, borderBottomColor: '#222' },
  listIcon: { fontSize: 18 },
  listT: { color: '#fff', fontSize: 14, fontWeight: '600' },
  listS: { color: '#888', fontSize: 12 },
  badge: { color: '#888', fontSize: 12 },
});
