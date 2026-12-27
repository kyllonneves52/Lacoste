import React, { useState } from 'react';
import { View, Text, ScrollView, Pressable, TextInput } from 'react-native';
import { requireNativeModule } from 'expo-modules-core';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Pagamentos() {
  const [id, setId] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(false);
  const [hist, setHist] = useState('—');
  const fb = (t: string, e = false) => { setMsg(t); setErr(e); };

  return (
    <View style={L.root}>
      <Header subtitle="Sistema de pagamentos" />
      <ScrollView contentContainerStyle={L.scroll} keyboardShouldPersistTaps="handled">
        <MoreMenu />
        <Text style={L.h1}>Sistema de pagamentos</Text>
        <View style={L.card}>
          <Pressable style={L.btnPrimary} onPress={async () => { try { await Native?.registerSmsDevice?.(); fb('Dispositivo registado'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnPrimaryT}>REGISTAR DISPOSITIVO SMS</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await Native?.kickSmsQueue?.(); fb('Fila processada'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>PROCESSAR FILA</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try {
              const st = Native?.getServiceStatus ? await Native.getServiceStatus() : await Native?.getStatus?.();
              setHist(JSON.stringify(st, null, 2));
              fb('Estado atualizado');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>ATUALIZAR ESTADO</Text></Pressable>
        </View>
        <Text style={L.section}>Comprovativo</Text>
        <View style={L.card}>
          <TextInput style={L.input} value={id} onChangeText={setId} placeholder="ID" placeholderTextColor="#555" />
          <Pressable style={L.btnPrimary} onPress={async () => {
            try {
              const r = await Native?.searchReceiptById?.(id.trim());
              setHist(JSON.stringify(r, null, 2));
              fb('Pesquisa OK');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnPrimaryT}>PESQUISAR COMPROVATIVO</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try {
              const h = await Native?.getSmsHistory?.();
              setHist(JSON.stringify(h, null, 2));
              fb('Histórico atualizado');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>ATUALIZAR HISTÓRICO</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await Native?.clearSmsHistory?.(); setHist('—'); fb('SMS concluídos limpos'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>LIMPAR SMS CONCLUÍDOS</Text></Pressable>
          <Text style={{ color: '#9e9e9e', fontSize: 11, marginTop: 8 }} selectable>{hist}</Text>
        </View>
        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
