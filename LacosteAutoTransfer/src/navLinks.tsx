import React, { useState } from 'react';
import { View, Text, Pressable, StyleSheet, Modal, ScrollView } from 'react-native';
import { useRouter } from 'expo-router';

const LINKS: { route: string; label: string; icon: string; group: string }[] = [
  { route: '/(tabs)', label: 'Painel', icon: '▦', group: 'PRINCIPAL' },
  { route: '/(tabs)/operacoes', label: 'Operações', icon: '⇄', group: 'PRINCIPAL' },
  { route: '/(tabs)/pedidos', label: 'Pedidos', icon: '▣', group: 'PRINCIPAL' },
  { route: '/(tabs)/precos', label: 'Preços e lucros', icon: '◆', group: 'PRINCIPAL' },
  { route: '/(tabs)/pagamentos', label: 'Sistema de pagamentos', icon: '▤', group: 'PAGAMENTOS' },
  { route: '/(tabs)/sms', label: 'SMS e comprovativos', icon: '✉', group: 'PAGAMENTOS' },
  { route: '/(tabs)/associar', label: 'Associar dispositivo', icon: '⌁', group: 'DISPOSITIVO' },
  { route: '/(tabs)/sistema', label: 'Sistema nativo / SIM', icon: '▣', group: 'DISPOSITIVO' },
  { route: '/(tabs)/diagnostico', label: 'Diagnóstico USSD', icon: '⌕', group: 'DISPOSITIVO' },
  { route: '/(tabs)/config', label: 'Configurações', icon: '⚙', group: 'DISPOSITIVO' },
  { route: '/(tabs)/logs', label: 'Logs', icon: '≋', group: 'SUPORTE' },
  { route: '/(tabs)/notificacoes', label: 'Notificações', icon: '♢', group: 'MONITORIZAÇÃO' },
  { route: '/(tabs)/sobre', label: 'Sobre', icon: 'ⓘ', group: 'MONITORIZAÇÃO' },
  { route: '/ativacao', label: 'Bloqueio / Ativação', icon: '⏻', group: 'MONITORIZAÇÃO' },
];

export function MoreMenu() {
  const router = useRouter();
  const [open, setOpen] = useState(false);
  const groups = [...new Set(LINKS.map(x => x.group))];
  return (
    <>
      <View style={s.bar}>
        <Pressable accessibilityRole="button" accessibilityLabel="Abrir menu de navegação" style={s.hamb} onPress={() => setOpen(true)}>
          <Text style={s.hambText}>☰</Text>
        </Pressable>
        <Text style={s.barTitle}>LACOSTE AUTO</Text>
        <Text style={s.barHint}>MENU</Text>
      </View>
      <Modal visible={open} transparent animationType="slide" onRequestClose={() => setOpen(false)}>
        <View style={s.modalRoot}>
          <Pressable style={s.scrim} onPress={() => setOpen(false)} />
          <View style={s.drawer}>
            <View style={s.brand}>
              <View style={s.logo}><Text style={s.logoText}>L</Text></View>
              <View style={{ flex: 1 }}><Text style={s.brandTitle}>LACOSTE AUTO</Text><Text style={s.brandSub}>Transferência automática</Text></View>
              <Pressable onPress={() => setOpen(false)} style={s.close}><Text style={s.closeText}>✕</Text></Pressable>
            </View>
            <ScrollView showsVerticalScrollIndicator={false}>
              {groups.map(group => <View key={group}>
                <Text style={s.group}>{group}</Text>
                {LINKS.filter(x => x.group === group).map(link => <Pressable key={link.route} style={s.item} onPress={() => { setOpen(false); router.push(link.route as any); }}>
                  <Text style={s.itemIcon}>{link.icon}</Text><Text style={s.itemText}>{link.label}</Text><Text style={s.chevron}>›</Text>
                </Pressable>)}
              </View>)}
            </ScrollView>
          </View>
        </View>
      </Modal>
    </>
  );
}

const s = StyleSheet.create({
  bar: { height: 42, flexDirection: 'row', alignItems: 'center', marginBottom: 8, gap: 11 },
  hamb: { width: 38, height: 36, borderRadius: 9, backgroundColor: '#171717', borderWidth: 1, borderColor: '#303030', alignItems: 'center', justifyContent: 'center' },
  hambText: { color: '#fff', fontSize: 20, fontWeight: '700' },
  barTitle: { color: '#fff', fontSize: 12, fontWeight: '900', letterSpacing: .5, flex: 1 },
  barHint: { color: '#777', fontSize: 9, fontWeight: '800', letterSpacing: 1 },
  modalRoot: { flex: 1, flexDirection: 'row' },
  scrim: { ...StyleSheet.absoluteFillObject, backgroundColor: '#000B' },
  drawer: { width: '82%', maxWidth: 310, height: '100%', backgroundColor: '#090909', borderRightWidth: 1, borderRightColor: '#333', paddingHorizontal: 10, paddingTop: 18, paddingBottom: 20 },
  brand: { flexDirection: 'row', alignItems: 'center', gap: 11, paddingHorizontal: 8, paddingBottom: 17, marginBottom: 8, borderBottomWidth: 1, borderBottomColor: '#252525' },
  logo: { width: 38, height: 38, borderRadius: 11, backgroundColor: '#8f1717', borderWidth: 1, borderColor: '#e53935', alignItems: 'center', justifyContent: 'center' },
  logoText: { color: '#fff', fontSize: 19, fontWeight: '900' },
  brandTitle: { color: '#fff', fontSize: 14, fontWeight: '900' },
  brandSub: { color: '#888', fontSize: 10, marginTop: 2 },
  close: { width: 32, height: 32, alignItems: 'center', justifyContent: 'center' },
  closeText: { color: '#aaa', fontSize: 18 },
  group: { color: '#777', fontSize: 10, fontWeight: '900', letterSpacing: 1.1, marginTop: 17, marginBottom: 6, paddingHorizontal: 9 },
  item: { height: 43, flexDirection: 'row', alignItems: 'center', paddingHorizontal: 9, borderRadius: 8, gap: 12 },
  itemIcon: { color: '#e53935', fontSize: 16, width: 20, textAlign: 'center' },
  itemText: { color: '#eee', fontSize: 13, fontWeight: '600', flex: 1 },
  chevron: { color: '#666', fontSize: 22 },
});
