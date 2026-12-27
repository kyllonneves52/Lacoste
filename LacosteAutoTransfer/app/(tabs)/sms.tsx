import React, { useState } from 'react';
import { View, Text, ScrollView, Pressable, TextInput } from 'react-native';
import { requireNativeModule } from 'expo-modules-core';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function SmsScreen() {
  const [mode, setMode] = useState('todos');
  const [receiptId, setReceiptId] = useState('');
  const [result, setResult] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(false);
  const fb = (t: string, e = false) => { setMsg(t); setErr(e); };

  return (
    <View style={L.root}>
      <Header subtitle="SMS e pagamentos" />
      <ScrollView contentContainerStyle={L.scroll} keyboardShouldPersistTaps="handled">
        <MoreMenu />
        <Text style={L.h1}>SMS e verificação de pagamentos</Text>
        <View style={L.card}>
          <View style={[L.row, { flexWrap: 'wrap' }]}>
            {['off', 'voda', 'mov', 'todos'].map((m) => (
              <Pressable key={m} style={[L.chip, mode === m && L.chipOn]} onPress={() => setMode(m)}>
                <Text style={[L.chipT, mode === m && L.chipTOn]}>{m.toUpperCase()}</Text>
              </Pressable>
            ))}
          </View>
          <Pressable style={[L.btnPrimary, { marginTop: 8 }]} onPress={async () => {
            try { await Native?.configureSms?.(JSON.stringify({ mode, enabled: mode !== 'off' })); fb('Config SMS guardada'); }
            catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnPrimaryT}>GUARDAR CONFIGURAÇÃO SMS</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try { await Native?.registerSmsDevice?.(); fb('Dispositivo SMS registado'); }
            catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>REGISTAR DISPOSITIVO SMS NA API</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try { await Native?.kickSmsQueue?.(); fb('Fila processada'); }
            catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>PROCESSAR FILA PENDENTE</Text></Pressable>
        </View>
        <Text style={L.section}>Pesquisar comprovativo por ID</Text>
        <View style={L.card}>
          <TextInput style={L.input} value={receiptId} onChangeText={setReceiptId} placeholder="ID comprovativo" placeholderTextColor="#555" />
          <Pressable style={L.btnPrimary} onPress={async () => {
            try {
              if (!Native?.searchReceiptById) throw new Error('searchReceiptById indisponível');
              const r = await Native.searchReceiptById(receiptId.trim());
              setResult(JSON.stringify(r, null, 2));
              fb('Pesquisa concluída');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnPrimaryT}>PESQUISAR</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={() => { setReceiptId(''); setResult(''); }}><Text style={L.btnT}>LIMPAR PESQUISA</Text></Pressable>
          {result ? <Text style={{ color: '#9e9e9e', fontSize: 11, marginTop: 8 }} selectable>{result}</Text> : null}
        </View>
        <Pressable style={L.btn} onPress={async () => {
          try { await Native?.clearSmsHistory?.(); fb('Histórico limpo'); }
          catch (e: any) { fb(e?.message || String(e), true); }
        }}><Text style={L.btnT}>LIMPAR HISTÓRICO CONCLUÍDO</Text></Pressable>
        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
