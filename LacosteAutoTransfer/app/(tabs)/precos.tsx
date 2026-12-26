import React, { useCallback, useEffect, useState } from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, TextInput, Alert, ActivityIndicator } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Header } from '../../src/ui';
import { api, API_BASE_URL } from '../../src/api';

type ProfitData = {
  lucroHoje?: number;
  receitaHoje?: number;
  mbVendidosHoje?: number;
  pedidosHoje?: { concluidos: number; pendentes: number; falhados: number };
  series?: { l: string; v: number }[];
  byPackage?: { mb: number; n: number; lucro: number }[];
  packages?: { mb: number; mt: number }[];
};

export default function Precos() {
  const [data, setData] = useState<ProfitData | null>(null);
  const [loading, setLoading] = useState(false);
  const [mb, setMb] = useState('');
  const [lucro, setLucro] = useState('');
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const token = await AsyncStorage.getItem('device_token');
      const id = await AsyncStorage.getItem('device_id');
      if (!token || !id) {
        setData(null);
        return;
      }
      const r = await fetch(`${API_BASE_URL}/v1/device/profits`, {
        headers: {
          'x-android-id': id,
          'x-app-token': token,
          Accept: 'application/json',
        },
      });
      const j = await r.json();
      if (j?.ok) setData(j);
      else setData(null);
    } catch {
      setData(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function guardarMargem() {
    const mbN = parseInt(mb, 10);
    const lucroN = parseFloat(lucro.replace(',', '.'));
    if (!Number.isInteger(mbN) || mbN <= 0 || !Number.isFinite(lucroN) || lucroN < 0) {
      Alert.alert('Dados inválidos', 'MB deve ser inteiro positivo e lucro ≥ 0.');
      return;
    }
    setSaving(true);
    try {
      const token = await AsyncStorage.getItem('device_token');
      const id = await AsyncStorage.getItem('device_id');
      if (!token || !id) throw new Error('Dispositivo não ativado. Cole o token primeiro.');
      const r = await fetch(`${API_BASE_URL}/v1/device/profit-config`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'x-android-id': id,
          'x-app-token': token,
        },
        body: JSON.stringify({ mb: mbN, profitMt: lucroN }),
      });
      const j = await r.json();
      if (!j?.ok) throw new Error(j?.message || 'Falha ao guardar');
      Alert.alert('Margem guardada', `${mbN} MB = ${lucroN} MT de lucro`);
      setMb('');
      setLucro('');
      await load();
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    } finally {
      setSaving(false);
    }
  }

  const maxSeries = Math.max(1, ...(data?.series || []).map((x) => Number(x.v) || 0));

  return (
    <View style={s.root}>
      <Header />
      <Text style={s.title}>Preços & Lucros</Text>
      <ScrollView contentContainerStyle={s.content} showsVerticalScrollIndicator={false}>
        <View style={s.card}>
          <Text style={s.cardTitle}>Hoje (dados reais)</Text>
          {loading ? <ActivityIndicator color="#e53935" /> : (
            <>
              <View style={s.row}><Text style={s.rowL}>Receita (MT entraram)</Text><Text style={s.rowV}>{data?.receitaHoje ?? 0} MT</Text></View>
              <View style={s.div} />
              <View style={s.row}><Text style={s.rowL}>Lucro configurado</Text><Text style={[s.rowV, { color: '#81c784' }]}>{data?.lucroHoje ?? 0} MT</Text></View>
              <View style={s.div} />
              <View style={s.row}><Text style={s.rowL}>MB vendidos</Text><Text style={s.rowV}>{data?.mbVendidosHoje ?? 0} MB</Text></View>
              <View style={s.div} />
              <View style={s.row}><Text style={s.rowL}>Pedidos concluídos</Text><Text style={s.rowV}>{data?.pedidosHoje?.concluidos ?? 0}</Text></View>
              <View style={s.div} />
              <View style={s.row}><Text style={s.rowL}>Pendentes</Text><Text style={s.rowV}>{data?.pedidosHoje?.pendentes ?? 0}</Text></View>
              <View style={s.div} />
              <View style={s.row}><Text style={s.rowL}>Falhados</Text><Text style={[s.rowV, { color: '#ef9a9a' }]}>{data?.pedidosHoje?.falhados ?? 0}</Text></View>
            </>
          )}
          <Pressable style={s.btn} onPress={load}><Text style={s.btnT}>ATUALIZAR</Text></Pressable>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Gráfico lucro (7 dias)</Text>
          {(data?.series || []).length === 0 ? (
            <Text style={s.sub}>Sem dados ainda. Os valores sobem quando pedidos são concluídos.</Text>
          ) : (
            <View style={{ gap: 8, marginTop: 8 }}>
              {(data?.series || []).map((x) => (
                <View key={x.l} style={{ flexDirection: 'row', alignItems: 'center', gap: 8 }}>
                  <Text style={{ color: '#888', width: 40, fontSize: 11 }}>{x.l}</Text>
                  <View style={{ flex: 1, height: 14, backgroundColor: '#1a1a1a', borderRadius: 4, overflow: 'hidden' }}>
                    <View style={{ width: `${Math.max(4, (Number(x.v) / maxSeries) * 100)}%`, height: '100%', backgroundColor: '#e53935', borderRadius: 4 }} />
                  </View>
                  <Text style={{ color: '#ccc', width: 48, fontSize: 11, textAlign: 'right' }}>{x.v}</Text>
                </View>
              ))}
            </View>
          )}
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Por pacote (hoje)</Text>
          {(data?.byPackage || []).length === 0 ? (
            <Text style={s.sub}>Nenhuma venda concluída hoje.</Text>
          ) : (
            (data?.byPackage || []).map((p) => (
              <View key={p.mb} style={s.listItem}>
                <Text style={s.listIcon}>📦</Text>
                <View style={{ flex: 1 }}>
                  <Text style={s.listT}>{p.mb} MB</Text>
                  <Text style={s.listS}>{p.n} pedido(s)</Text>
                </View>
                <Text style={s.badge}>+{p.lucro} MT</Text>
              </View>
            ))
          )}
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Margens configuradas</Text>
          <Text style={s.sub}>Quando um pedido de X MB é concluído, o lucro configurado é somado automaticamente.</Text>
          {(data?.packages || []).length === 0 ? (
            <Text style={s.sub}>Nenhuma margem definida.</Text>
          ) : (
            (data?.packages || []).map((p) => (
              <View key={p.mb} style={s.listItem}>
                <Text style={s.listIcon}>💰</Text>
                <View style={{ flex: 1 }}>
                  <Text style={s.listT}>{p.mb} MB</Text>
                  <Text style={s.listS}>lucro por venda</Text>
                </View>
                <Text style={s.badge}>{p.mt} MT</Text>
              </View>
            ))
          )}
          <Text style={s.label}>Novo: MB</Text>
          <TextInput style={s.input} value={mb} onChangeText={setMb} keyboardType="number-pad" placeholder="ex: 100" placeholderTextColor="#555" />
          <Text style={s.label}>Lucro (MT)</Text>
          <TextInput style={s.input} value={lucro} onChangeText={setLucro} keyboardType="decimal-pad" placeholder="ex: 2" placeholderTextColor="#555" />
          <Pressable style={[s.btn, s.primary]} onPress={guardarMargem} disabled={saving}>
            <Text style={s.btnT}>{saving ? 'A GUARDAR…' : 'GUARDAR MARGEM'}</Text>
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
  cardTitle: { color: '#fff', fontSize: 16, fontWeight: '700', marginBottom: 8 },
  sub: { color: '#999', fontSize: 13, lineHeight: 19, marginBottom: 10 },
  label: { color: '#999', fontSize: 12, fontWeight: '600', marginBottom: 5, marginTop: 8 },
  input: { backgroundColor: '#0d0d0d', borderWidth: 1, borderColor: '#2a2a2a', borderRadius: 10, padding: 12, color: '#fff', fontSize: 14 },
  btn: { marginTop: 10, backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#333', borderRadius: 12, padding: 13, alignItems: 'center' },
  primary: { backgroundColor: '#222', borderColor: '#444' },
  btnT: { color: '#fff', fontWeight: '700', fontSize: 13 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 10 },
  rowL: { color: '#ccc', fontSize: 14 },
  rowV: { color: '#888', fontSize: 13 },
  div: { height: 1, backgroundColor: '#222' },
  listItem: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 12, borderBottomWidth: 1, borderBottomColor: '#222' },
  listIcon: { fontSize: 18 },
  listT: { color: '#fff', fontSize: 14, fontWeight: '600' },
  listS: { color: '#888', fontSize: 12 },
  badge: { color: '#81c784', fontSize: 13, fontWeight: '700' },
});
