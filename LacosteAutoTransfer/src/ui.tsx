import React from 'react';
import { View, Text, StyleSheet, Image } from 'react-native';

/** Cabeçalho visual alinhado ao layout HTML LACOSTE AUTO (sem WebView). */
export function Header({ subtitle = 'Transferência de megas' }: { subtitle?: string }) {
  return (
    <View style={s.header}>
      <View style={s.brandRow}>
        <Image
          source={require('../assets/icons/icon-192.png')}
          style={s.logo}
          resizeMode="cover"
        />
        <View>
          <Text style={s.brand}>LACOSTE AUTO</Text>
          <Text style={s.sub}>{subtitle}</Text>
        </View>
      </View>
    </View>
  );
}

export const colors = {
  bg: '#000',
  card: '#111',
  line: '#222',
  text: '#fff',
  muted: '#888',
  red: '#e53935',
  green: '#81c784',
  input: '#0a0a0a',
};

export const layout = StyleSheet.create({
  root: { flex: 1, width: '100%', alignSelf: 'stretch', backgroundColor: '#000' },
  scroll: { paddingHorizontal: 14, paddingTop: 12, paddingBottom: 44, width: '100%' },
  h1: { color: '#fff', fontSize: 22, fontWeight: '900', marginBottom: 12 },
  section: {
    color: '#888',
    fontSize: 11,
    fontWeight: '800',
    letterSpacing: 1,
    marginTop: 16,
    marginBottom: 8,
    textTransform: 'uppercase',
  },
  card: {
    backgroundColor: '#111',
    borderWidth: 1,
    borderColor: '#222',
    borderRadius: 13,
    padding: 13,
    marginBottom: 10,
  },
  cardTitle: { color: '#fff', fontSize: 15, fontWeight: '700', marginBottom: 10 },
  kv: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 6 },
  kvL: { color: '#888', fontSize: 13 },
  kvV: { color: '#fff', fontSize: 13, fontWeight: '600', maxWidth: '55%', textAlign: 'right' },
  row: { flexDirection: 'row', gap: 8, marginTop: 8 },
  btn: {
    flex: 1,
    backgroundColor: '#1f1f1f',
    borderWidth: 1,
    borderColor: '#333',
    borderRadius: 10,
    paddingVertical: 12,
    alignItems: 'center',
  },
  btnRed: {
    flex: 1,
    backgroundColor: '#1a0a0a',
    borderWidth: 1,
    borderColor: '#e53935',
    borderRadius: 10,
    paddingVertical: 12,
    alignItems: 'center',
  },
  btnPrimary: {
    backgroundColor: '#e53935',
    borderRadius: 12,
    paddingVertical: 14,
    alignItems: 'center',
    marginTop: 8,
  },
  btnT: { color: '#fff', fontWeight: '700', fontSize: 13 },
  btnPrimaryT: { color: '#fff', fontWeight: '900', fontSize: 14 },
  input: {
    backgroundColor: '#0a0a0a',
    borderWidth: 1,
    borderColor: '#333',
    borderRadius: 10,
    color: '#fff',
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 14,
    marginBottom: 8,
  },
  label: { color: '#aaa', fontSize: 12, fontWeight: '700', marginBottom: 6 },
  banner: {
    backgroundColor: '#1a1008',
    borderWidth: 1,
    borderColor: '#3d2a12',
    borderRadius: 12,
    padding: 12,
    marginBottom: 10,
  },
  bannerT: { color: '#ffcc80', fontSize: 13, textAlign: 'center' },
  status: { color: '#81c784', fontSize: 12, marginTop: 8, textAlign: 'center' },
  statusErr: { color: '#ef9a9a', fontSize: 12, marginTop: 8, textAlign: 'center' },
  stats: { flexDirection: 'row', gap: 8 },
  stat: {
    flex: 1,
    backgroundColor: '#111',
    borderWidth: 1,
    borderColor: '#222',
    borderRadius: 14,
    padding: 12,
    alignItems: 'center',
  },
  statN: { color: '#fff', fontSize: 18, fontWeight: '900' },
  statL: { color: '#888', fontSize: 11, marginTop: 4 },
  chip: {
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 20,
    borderWidth: 1,
    borderColor: '#333',
    backgroundColor: '#1a1a1a',
  },
  chipOn: { borderColor: '#e53935', backgroundColor: '#2a1010' },
  chipT: { color: '#ccc', fontSize: 12, fontWeight: '700' },
  chipTOn: { color: '#e53935' },
});

const s = StyleSheet.create({
  header: {
    paddingHorizontal: 14,
    paddingTop: 8,
    paddingBottom: 8,
    borderBottomWidth: 1,
    borderBottomColor: '#222',
    backgroundColor: '#0a0a0a',
  },
  brandRow: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  logo: { width: 36, height: 36, borderRadius: 10 },
  brand: { color: '#fff', fontSize: 15, fontWeight: '800', letterSpacing: 0.3 },
  sub: { color: '#888', fontSize: 11, marginTop: 1 },
});
