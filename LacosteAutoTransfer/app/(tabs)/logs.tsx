import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable } from 'react-native';
import { copyText } from '../../src/clipboard';
import { requireNativeModule } from 'expo-modules-core';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();
const TYPES = ['Operações', 'USSD', 'SMS', 'API', 'Android', 'Pagamentos'] as const;

export default function Logs() {
  const [tipo, setTipo] = useState<typeof TYPES[number]>('Operações');
  const [text, setText] = useState('—');
  const [msg, setMsg] = useState('');

  async function atualizar() {
    setMsg('A carregar…');
    try {
      let data: any = null;
      if (tipo === 'USSD' && Native?.getUssdHistory) data = await Native.getUssdHistory();
      else if (tipo === 'SMS' && Native?.getSmsHistory) data = await Native.getSmsHistory();
      else if (tipo === 'Operações' && Native?.getLocalExecutionLog) data = await Native.getLocalExecutionLog();
      else if (Native?.getDiagnostics) data = await Native.getDiagnostics();
      else if (Native?.getOrderExecutorHistory) data = await Native.getOrderExecutorHistory();
      setText(JSON.stringify(data ?? { empty: true, tipo }, null, 2));
      setMsg('Atualizado');
    } catch (e: any) { setText(String(e?.message || e)); setMsg('Erro'); }
  }

  useEffect(() => { atualizar(); }, [tipo]);

  return (
    <View style={L.root}>
      <Header subtitle="Logs do sistema" />
      <ScrollView contentContainerStyle={L.scroll}>
        <MoreMenu />
        <Text style={L.h1}>Logs do sistema</Text>
        <View style={[L.row, { flexWrap: 'wrap' }]}>
          {TYPES.map((t) => (
            <Pressable key={t} style={[L.chip, tipo === t && L.chipOn]} onPress={() => setTipo(t)}>
              <Text style={[L.chipT, tipo === t && L.chipTOn]}>{t}</Text>
            </Pressable>
          ))}
        </View>
        <Pressable style={L.btnPrimary} onPress={atualizar}><Text style={L.btnPrimaryT}>ATUALIZAR LOGS</Text></Pressable>
        <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await copyText(text); setMsg('Copiado'); } catch (e: any) { setMsg(e?.message || 'Falha ao copiar.'); } }}><Text style={L.btnT}>COPIAR JSON</Text></Pressable>
        <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
          try { await Native?.clearDiagnostics?.(); await Native?.clearSmsHistory?.(); setText('—'); setMsg('Logs locais limpos'); }
          catch (e: any) { setMsg(e?.message || String(e)); }
        }}><Text style={L.btnT}>LIMPAR LOGS LOCAIS</Text></Pressable>
        <View style={[L.card, { marginTop: 12 }]}><Text style={{ color: '#9e9e9e', fontSize: 11, fontFamily: 'monospace' }} selectable>{text}</Text></View>
        {msg ? <Text style={L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
