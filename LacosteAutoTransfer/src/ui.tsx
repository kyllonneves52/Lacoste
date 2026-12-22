import React from 'react';
import { View, Text, StyleSheet } from 'react-native';

export function Header() {
  return (
    <View style={s.header}>
      <View style={s.brandRow}>
        <View style={s.logoBox}>
          <Text style={s.logoV}>V</Text>
          <View style={s.logoDot} />
        </View>
        <Text style={s.brand}>VENDA AUTO</Text>
      </View>
      <Text style={s.version}>v0.9.1 · 20</Text>
    </View>
  );
}

const s = StyleSheet.create({
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 16,
    paddingTop: 8,
    paddingBottom: 4,
  },
  brandRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  logoBox: { width: 28, height: 28, justifyContent: 'center', alignItems: 'center' },
  logoV: { color: '#fff', fontSize: 22, fontWeight: '900' },
  logoDot: {
    position: 'absolute',
    right: 0,
    bottom: 2,
    width: 7,
    height: 7,
    borderRadius: 4,
    backgroundColor: '#e53935',
  },
  brand: { color: '#fff', fontSize: 15, fontWeight: '700', letterSpacing: 0.4 },
  version: { color: '#888', fontSize: 12 },
});
