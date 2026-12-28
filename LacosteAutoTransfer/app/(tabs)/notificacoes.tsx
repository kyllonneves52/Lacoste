import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Application from 'expo-application';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import { API_BASE_URL } from '../../src/api';
import { humanValue } from '../../src/format';

export default function Notificacoes() {
  const [items, setItems] = useState<any[]>([]);
  const [msg, setMsg] = useState('');

  async function atualizar() {
    setMsg('A carregar…');
    try {
      const token = await AsyncStorage.getItem('device_token');
      const id = String(Application.androidId || '');
      const r = await fetch(API_BASE_URL + '/v1/device/novidades', {
        headers: { Authorization: `Bearer ${token || ''}`, 'x-android-id': id },
      });
      const j = await r.json();
      setItems(Array.isArray(j?.items) ? j.items : []);
      setMsg('Atualizado');
    } catch (e: any) { setMsg(e?.message || String(e)); }
  }
  useEffect(() => { atualizar(); }, []);

  return (
    <View style={L.root}>
      <Header subtitle="Notificações" />
      <ScrollView contentContainerStyle={L.scroll}>
        <MoreMenu />
        <Text style={L.h1}>Notificações</Text>
        <Pressable style={L.btnPrimary} onPress={atualizar}><Text style={L.btnPrimaryT}>ATUALIZAR NOTIFICAÇÕES</Text></Pressable>
        {items.length === 0 ? (
          <View style={L.card}><Text style={L.kvL}>Sem notificações.</Text></View>
        ) : items.map((n, i) => (
          <View key={String(n.id || i)} style={L.card}>
            <Text style={{ color: '#fff', fontSize: 13 }}>{n.message || n.text || humanValue(n)}</Text>
            {n.created_at ? <Text style={L.kvL}>{n.created_at}</Text> : null}
          </View>
        ))}
        {msg ? <Text style={L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
