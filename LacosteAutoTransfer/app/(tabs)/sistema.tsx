import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable, Linking } from 'react-native';
import { requireNativeModule } from 'expo-modules-core';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Sistema() {
  const [st, setSt] = useState<any>(null);
  const [msg, setMsg] = useState('');

  async function atualizar() {
    try {
      const s = Native?.getServiceStatus ? await Native.getServiceStatus() : await Native?.getStatus?.();
      setSt(s);
      setMsg('Atualizado');
    } catch (e: any) { setMsg(e?.message || String(e)); }
  }
  useEffect(() => { atualizar(); }, []);

  return (
    <View style={L.root}>
      <Header subtitle="Sistema nativo / SIM" />
      <ScrollView contentContainerStyle={L.scroll}>
        <MoreMenu />
        <Text style={L.h1}>Sistema nativo / SIM</Text>
        <View style={L.card}>
          <View style={L.kv}><Text style={L.kvL}>Acessibilidade</Text><Text style={L.kvV}>{st?.accessibility ? 'ON' : 'OFF'}</Text></View>
          <View style={L.kv}><Text style={L.kvL}>Telefone</Text><Text style={L.kvV}>{st?.phonePermission ? 'OK' : '—'}</Text></View>
          <View style={L.kv}><Text style={L.kvL}>Monitor</Text><Text style={L.kvV}>{st?.monitorRunning ? 'Ativo' : 'Parado'}</Text></View>
          <Pressable style={L.btnPrimary} onPress={atualizar}><Text style={L.btnPrimaryT}>ATUALIZAR SISTEMA</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await Native?.openAccessibilitySettings?.(); } catch { Linking.openSettings(); } }}><Text style={L.btnT}>ACESSIBILIDADE</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await Native?.openBatteryOptimizationSettings?.(); } catch {} }}><Text style={L.btnT}>BATERIA / OTIMIZAÇÃO</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await Native?.openBackgroundSettings?.(); } catch {} }}><Text style={L.btnT}>SEGUNDO PLANO</Text></Pressable>
        </View>
        {msg ? <Text style={L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
