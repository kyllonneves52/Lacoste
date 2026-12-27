import React from 'react';
import { View, Text, ScrollView, Pressable, Linking } from 'react-native';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';

export default function Sobre() {
  return (
    <View style={L.root}>
      <Header subtitle="Sobre o sistema" />
      <ScrollView contentContainerStyle={L.scroll}>
        <MoreMenu />
        <Text style={L.h1}>Sobre</Text>
        <View style={L.card}>
          <Text style={L.cardTitle}>LACOSTE AUTO</Text>
          <Text style={L.kvL}>Transferência automática de megas · Moçambique</Text>
          <View style={[L.kv, { marginTop: 10 }]}><Text style={L.kvL}>Versão</Text><Text style={L.kvV}>1.0</Text></View>
        </View>
        <Text style={L.section}>Contacto suporte</Text>
        <View style={L.card}>
          <View style={L.kv}><Text style={L.kvL}>WhatsApp</Text><Text style={L.kvV}>848395255</Text></View>
          <Pressable style={L.btnPrimary} onPress={() => Linking.openURL('https://wa.me/258848395255')}>
            <Text style={L.btnPrimaryT}>ABRIR WHATSAPP</Text>
          </Pressable>
        </View>
      </ScrollView>
    </View>
  );
}
