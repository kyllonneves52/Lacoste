import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable, TextInput } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Application from 'expo-application';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import { API_BASE_URL } from '../../src/api';

export default function Precos() {
  const [lucroHoje, setLucroHoje] = useState('— MT');
  const [margens, setMargens] = useState<any[]>([]);
  const [pkg, setPkg] = useState('');
  const [margem, setMargem] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(false);

  async function load() {
    try {
      const token = await AsyncStorage.getItem('device_token');
      const id = String(Application.androidId || '');
      const h = { Authorization: `Bearer ${token || ''}`, 'x-android-id': id, Accept: 'application/json' };
      try {
        const r = await fetch(API_BASE_URL + '/v1/device/dashboard', { headers: h });
        const j = await r.json();
        const lu = j.lucro ?? j.profit ?? '—';
        setLucroHoje(String(lu) + (String(lu).includes('MT') ? '' : ' MT'));
      } catch {}
      try {
        const r = await fetch(API_BASE_URL + '/v1/device/profits', { headers: h });
        const j = await r.json();
        setMargens(Array.isArray(j) ? j : (j.packages || j.items || j.margins || []));
      } catch {}
    } catch {}
  }
  useEffect(() => { load(); }, []);

  async function guardarMargem() {
    setErr(false); setMsg('A guardar margem…');
    try {
      const token = await AsyncStorage.getItem('device_token');
      const id = String(Application.androidId || '');
      const r = await fetch(API_BASE_URL + '/v1/device/profit-config', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token || ''}`, 'x-android-id': id },
        body: JSON.stringify({ mb: Number(pkg), profitMt: Number(margem) }),
      });
      const j = await r.json().catch(() => ({}));
      if (!r.ok || j.ok === false) throw new Error(j.message || 'Falha ao guardar margem.');
      setMsg('Margem guardada');
      load();
    } catch (e: any) { setErr(true); setMsg(e?.message || String(e)); }
  }

  return (
    <View style={L.root}>
      <Header subtitle="Preços e lucros" />
      <ScrollView contentContainerStyle={L.scroll} keyboardShouldPersistTaps="handled">
        <MoreMenu />
        <Text style={L.h1}>Preços</Text>
        <Text style={L.section}>Lucro de hoje</Text>
        <View style={L.card}><Text style={L.statN}>{lucroHoje}</Text></View>
        <Text style={L.section}>Margens por pacote</Text>
        {margens.length === 0 ? (
          <View style={L.card}><Text style={L.kvL}>Sem margens na API ainda.</Text></View>
        ) : margens.map((m, i) => (
          <View key={i} style={L.card}>
            <View style={L.kv}><Text style={L.kvL}>{String(m.package || m.name || m.mb || 'Pacote')}</Text><Text style={L.kvV}>{String(m.margin ?? m.margem ?? '—')} MT</Text></View>
          </View>
        ))}
        <Text style={L.section}>Nova margem</Text>
        <View style={L.card}>
          <Text style={L.label}>Pacote (MB)</Text>
          <TextInput style={L.input} value={pkg} onChangeText={setPkg} placeholder="1024" placeholderTextColor="#555" />
          <Text style={L.label}>Margem (MT)</Text>
          <TextInput style={L.input} value={margem} onChangeText={setMargem} keyboardType="decimal-pad" placeholder="5" placeholderTextColor="#555" />
          <Pressable style={L.btnPrimary} onPress={guardarMargem}><Text style={L.btnPrimaryT}>GUARDAR MARGEM</Text></Pressable>
        </View>
        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
