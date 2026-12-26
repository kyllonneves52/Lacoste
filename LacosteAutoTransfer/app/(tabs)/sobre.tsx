import React from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, Image, Linking } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

const SUPPORT = '848395255';

export default function SobreScreen() {
  return (
    <SafeAreaView style={s.root} edges={['top']}>
      <Text style={s.title}>Sobre</Text>
      <ScrollView contentContainerStyle={s.content}>
        <View style={s.card}>
          <Image source={require('../../assets/icon.png')} style={s.logo} />
          <Text style={s.name}>LACOSTE AUTO</Text>
          <Text style={s.ver}>Versão 0.9.4</Text>
          <View style={s.badge}><Text style={s.badgeT}>BOT + APP + API</Text></View>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>O que é</Text>
          <Text style={s.p}>
            Sistema de transferência automática de internet (MB) e crédito via USSD,
            controlado por bot WhatsApp e app Android.
          </Text>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Como funciona</Text>
          <Text style={s.p}>1. Associa o dispositivo no grupo{'\n'}2. Cola o token no app{'\n'}3. Ativa acessibilidade *Lacoste Auto*{'\n'}4. O bot envia pedidos (.enviar) e o telemóvel executa</Text>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Alugar / Renovar</Text>
          <Text style={s.p}>No grupo de aluguel: pague, envie comprovativo, use .meuid no seu grupo e .sacar com o valor do plano. Nunca partilhe o token.</Text>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Suporte</Text>
          <Text style={s.p}>WhatsApp do dono</Text>
          <Pressable style={s.btn} onPress={() => Linking.openURL(`https://wa.me/258${SUPPORT}`)}>
            <Text style={s.btnT}>Abrir chat · {SUPPORT}</Text>
          </Pressable>
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}

const s = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  title: { color: '#fff', fontSize: 26, fontWeight: '800', paddingHorizontal: 16, paddingBottom: 10 },
  content: { paddingHorizontal: 16, paddingBottom: 40, gap: 12 },
  card: { backgroundColor: '#111', borderWidth: 1, borderColor: '#222', borderRadius: 16, padding: 16, alignItems: 'flex-start' },
  logo: { width: 64, height: 64, borderRadius: 14, marginBottom: 10 },
  name: { color: '#fff', fontSize: 20, fontWeight: '800' },
  ver: { color: '#888', fontSize: 13, marginTop: 4, marginBottom: 8 },
  badge: { backgroundColor: '#153d15', paddingHorizontal: 10, paddingVertical: 4, borderRadius: 20 },
  badgeT: { color: '#a5d6a7', fontSize: 11, fontWeight: '700' },
  cardTitle: { color: '#fff', fontSize: 16, fontWeight: '700', marginBottom: 8 },
  p: { color: '#aaa', fontSize: 13, lineHeight: 20 },
  btn: { marginTop: 12, backgroundColor: '#e53935', borderRadius: 12, paddingVertical: 12, paddingHorizontal: 16 },
  btnT: { color: '#fff', fontWeight: '700', fontSize: 14 },
});
