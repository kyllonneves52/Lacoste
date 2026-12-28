import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable } from 'react-native';
import { requireNativeModule } from 'expo-modules-core';
import * as Application from 'expo-application';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import { API_BASE_URL } from '../../src/api';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Pedidos() {
  const [filtro, setFiltro] = useState<'Todos' | 'Pendentes' | 'Em Andamento' | 'Concluídos'>('Todos');
  const [lista, setLista] = useState<any[]>([]);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(false);

  async function carregar() {
    setMsg('A carregar pedidos…'); setErr(false);
    try {
      const token = await AsyncStorage.getItem('device_token');
      const id = String((Native?.getAndroidId ? await Native.getAndroidId() : null) || Application.androidId || '');
      if (!token || !id) throw new Error('Dispositivo não ativado');
      const r = await fetch(API_BASE_URL + '/v1/device/orders?device_id=' + encodeURIComponent(id), {
        method: 'GET',
        headers: { 'x-android-id': id, 'x-app-token': token, Accept: 'application/json' },
      });
      const j = await r.json().catch(() => ({}));
      if (!r.ok) throw new Error(j.message || j.error || 'Não foi possível carregar pedidos da API.');
      const items = Array.isArray(j) ? j : (j.orders || j.pedidos || j.items || []);
      setLista(items);
      setMsg(items.length ? items.length + ' pedido(s)' : 'Sem pedidos na fila');
    } catch (e: any) {
      // fallback histórico nativo
      try {
        if (Native?.getOrderHistory) {
          const h = await Native.getOrderHistory();
          const items = Array.isArray(h) ? h : (h?.items || []);
          setLista(items);
          setMsg('Histórico local: ' + items.length);
          return;
        }
      } catch {}
      setErr(true); setMsg(e?.message || String(e));
    }
  }

  useEffect(() => { carregar(); }, []);

  const filtered = lista.filter((p) => {
    const st = String(p.status || p.state || '').toLowerCase();
    if (filtro === 'Todos') return true;
    if (filtro === 'Pendentes') return /pend|queue|paid|queued/.test(st);
    if (filtro === 'Em Andamento') return /run|progress|sent|process/.test(st);
    if (filtro === 'Concluídos') return /done|ok|success|complete|fail/.test(st);
    return true;
  });

  return (
    <View style={L.root}>
      <Header subtitle="Pedidos remotos" />
      <ScrollView contentContainerStyle={L.scroll}>
        <MoreMenu />
        <Text style={L.h1}>Pedidos</Text>
        <View style={[L.row, { flexWrap: 'wrap', marginBottom: 10 }]}>
          {(['Todos', 'Pendentes', 'Em Andamento', 'Concluídos'] as const).map((f) => (
            <Pressable key={f} style={[L.chip, filtro === f && L.chipOn]} onPress={() => setFiltro(f)}>
              <Text style={[L.chipT, filtro === f && L.chipTOn]}>{f}</Text>
            </Pressable>
          ))}
        </View>
        <Pressable style={L.btnPrimary} onPress={carregar}><Text style={L.btnPrimaryT}>ATUALIZAR PEDIDOS</Text></Pressable>
        {filtered.map((p, i) => (
          <View key={String(p.id || p.pedId || i)} style={L.card}>
            <Text style={L.cardTitle}>{p.pedId || p.id || 'Pedido'}</Text>
            <View style={L.kv}><Text style={L.kvL}>Estado</Text><Text style={L.kvV}>{p.status || p.state || '—'}</Text></View>
            <View style={L.kv}><Text style={L.kvL}>MB</Text><Text style={L.kvV}>{String(p.mb || p.megas || p.quantity || '—')}</Text></View>
            <View style={L.kv}><Text style={L.kvL}>Número</Text><Text style={L.kvV}>{String(p.number || p.phone || p.destino || '—')}</Text></View>
          </View>
        ))}
        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
