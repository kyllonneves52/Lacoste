import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable } from 'react-native';
import { copyText } from '../../src/clipboard';
import { requireNativeModule } from 'expo-modules-core';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import { humanValue } from '../../src/format';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Diagnostico() {
  const [text, setText] = useState('—');
  const [msg, setMsg] = useState('');

  async function atualizar() {
    try {
      const d = await Native?.getDiagnostics?.();
      setText(humanValue(d ?? {}));
      setMsg('Diagnóstico atualizado');
    } catch (e: any) { setText(String(e?.message || e)); setMsg('Erro'); }
  }

  useEffect(() => { atualizar(); }, []);

  return (
    <View style={L.root}>
      <Header subtitle="Diagnóstico USSD" />
      <ScrollView contentContainerStyle={L.scroll}>
        <MoreMenu />
        <Text style={L.h1}>Diagnóstico</Text>
        <Pressable style={L.btnPrimary} onPress={atualizar}><Text style={L.btnPrimaryT}>ATUALIZAR DIAGNÓSTICO</Text></Pressable>
        <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await copyText(text); setMsg('Copiado'); } catch (e: any) { setMsg(e?.message || 'Falha ao copiar.'); } }}><Text style={L.btnT}>COPIAR DIAGNÓSTICO</Text></Pressable>
        <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await Native?.clearDiagnostics?.(); setText('—'); setMsg('Limpo'); } catch (e: any) { setMsg(e?.message || String(e)); } }}><Text style={L.btnT}>LIMPAR DIAGNÓSTICO</Text></Pressable>
        <View style={[L.card, { marginTop: 12 }]}><Text style={{ color: '#9e9e9e', fontSize: 11 }} selectable>{text}</Text></View>
        {msg ? <Text style={L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
