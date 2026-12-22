import React from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, Alert, Linking } from 'react-native';
import { Header } from '../../src/ui';

export default function Sobre() {
  return (
    <View style={s.root}>
      <Header />
      <Text style={s.title}>Sobre</Text>
      <ScrollView contentContainerStyle={s.content}>
        <View style={[s.card, { alignItems: 'center', paddingVertical: 24 }]}>
          <View style={s.logoBox}><Text style={s.logoV}>V</Text><View style={s.logoDot} /></View>
          <Text style={s.name}>Venda Auto</Text>
          <Text style={s.ver}>v0.9.1 · 20</Text>
          <View style={s.badge}><Text style={s.badgeT}>UI restaurada do Hermes</Text></View>
        </View>

        <View style={s.card}>
          <View style={s.row}><Text style={s.rowL}>App (config)</Text><Text style={s.rowV}>LACOSTE AUTO</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Package</Text><Text style={s.rowV}>com.lacoste.auto</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Motor JS original</Text><Text style={s.rowV}>Hermes v96</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Módulo nativo</Text><Text style={s.rowV}>mozussd</Text></View>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Funcionalidades</Text>
          {[
            ['⇄', 'Automação USSD', 'Acessibilidade + passos'],
            ['💬', 'SMS nativo', 'Envio e encaminhamento'],
            ['🔔', 'Notificações', 'Vendas e cartão'],
            ['🔗', 'API central', 'Registo e tarefas'],
          ].map(([icon, t, sub]) => (
            <View key={t} style={s.listItem}>
              <Text style={s.listIcon}>{icon}</Text>
              <View style={{ flex: 1 }}><Text style={s.listT}>{t}</Text><Text style={s.listS}>{sub}</Text></View>
            </View>
          ))}
        </View>

        <View style={s.card}>
          <Pressable style={s.btn} onPress={() => Alert.alert('Ajuda', 'Use Operações para USSD e Configurações para API/token.')}>
            <Text style={s.btnT}>AJUDA RÁPIDA</Text>
          </Pressable>
          <Pressable style={s.btn} onPress={() => Linking.openSettings()}>
            <Text style={s.btnT}>DEFINIÇÕES DO ANDROID</Text>
          </Pressable>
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
  logoBox: { width: 48, height: 48, justifyContent: 'center', alignItems: 'center', marginBottom: 10 },
  logoV: { color: '#fff', fontSize: 36, fontWeight: '900' },
  logoDot: { position: 'absolute', right: 0, bottom: 4, width: 10, height: 10, borderRadius: 5, backgroundColor: '#e53935' },
  name: { color: '#fff', fontSize: 20, fontWeight: '800' },
  ver: { color: '#888', fontSize: 13, marginTop: 4, marginBottom: 10 },
  badge: { backgroundColor: '#153d15', paddingHorizontal: 10, paddingVertical: 4, borderRadius: 20 },
  badgeT: { color: '#a5d6a7', fontSize: 11, fontWeight: '700' },
  cardTitle: { color: '#fff', fontSize: 16, fontWeight: '700', marginBottom: 8 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 11 },
  rowL: { color: '#ccc', fontSize: 14 },
  rowV: { color: '#888', fontSize: 12 },
  div: { height: 1, backgroundColor: '#222' },
  listItem: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 10 },
  listIcon: { fontSize: 18, width: 28, textAlign: 'center' },
  listT: { color: '#fff', fontSize: 14, fontWeight: '600' },
  listS: { color: '#888', fontSize: 12 },
  btn: { marginTop: 10, backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#333', borderRadius: 12, padding: 13, alignItems: 'center' },
  btnT: { color: '#fff', fontWeight: '700', fontSize: 13 },
});
