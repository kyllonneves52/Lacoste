import React from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, Linking, Image } from 'react-native';
import { Header } from '../../src/ui';

const SUPORTE_WA = '848395255';

export default function Sobre() {
  const abrirSuporte = () => {
    Linking.openURL(`https://wa.me/258${SUPORTE_WA}`).catch(() => {
      Linking.openURL(`whatsapp://send?phone=258${SUPORTE_WA}`);
    });
  };

  return (
    <View style={s.root}>
      <Header />
      <Text style={s.title}>Sobre</Text>
      <ScrollView contentContainerStyle={s.content}>
        <View style={[s.card, { alignItems: 'center', paddingVertical: 24 }]}>
          <Image
            source={require('../../assets/icons/icon-192.png')}
            style={{ width: 80, height: 80, borderRadius: 16, marginBottom: 12 }}
            resizeMode="contain"
          />
          <Text style={s.name}>LACOSTE AUTO</Text>
          <Text style={s.ver}>v0.9.4 · Lacoste Auto Transfer</Text>
          <View style={s.badge}><Text style={s.badgeT}>Automação USSD + WhatsApp</Text></View>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>O que é o bot?</Text>
          <Text style={s.desc}>
            O Lacoste Auto é um sistema completo de venda automática de pacotes de internet (MB) via USSD,
            ligado a um bot WhatsApp. O app no telefone executa as transferências; o bot recebe pedidos,
            valida pagamentos e envia tokens de ativação.
          </Text>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Como funciona</Text>
          <Text style={s.desc}>
            1. Gestor associa o dispositivo no grupo WhatsApp.{'\n'}
            2. O app valida o token e fica ativo.{'\n'}
            3. Clientes pedem MB no grupo; o bot cria o pedido.{'\n'}
            4. O app executa o USSD e confirma o envio.{'\n'}
            5. Lucro e relatórios são contabilizados automaticamente.
          </Text>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Como alugar</Text>
          <Text style={s.desc}>
            1. Entre no grupo de aluguer do dono.{'\n'}
            2. Pague o valor do plano e envie o comprovativo.{'\n'}
            3. Use .meuid no seu grupo e depois .sacar no grupo de aluguer.{'\n'}
            4. Receba o token e cole no app.
          </Text>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Como renovar</Text>
          <Text style={s.desc}>
            Pague novamente no grupo de aluguer, envie o comprovativo e use .sacar com o valor desejado.
            O saldo restante fica guardado para próximas renovações.
          </Text>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>⚠️ Aviso importante</Text>
          <Text style={[s.desc, { color: '#ffab91' }]}>
            Nunca partilhe o seu token com ninguém. Quem tiver o token pode controlar o dispositivo.
            O token é pessoal e ligado ao Android ID deste telefone.
          </Text>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Suporte / Contacto do dono</Text>
          <Text style={s.desc}>WhatsApp: +258 {SUPORTE_WA}</Text>
          <Pressable style={s.btnPrimary} onPress={abrirSuporte}>
            <Text style={s.btnPrimaryT}>💬 ABRIR CONVERSA NO WHATSAPP</Text>
          </Pressable>
        </View>

        <View style={s.card}>
          <View style={s.row}><Text style={s.rowL}>App</Text><Text style={s.rowV}>LACOSTE AUTO</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Package</Text><Text style={s.rowV}>com.lacoste.auto</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Versão</Text><Text style={s.rowV}>0.9.4 (24)</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Módulo nativo</Text><Text style={s.rowV}>mozussd</Text></View>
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
  name: { color: '#fff', fontSize: 20, fontWeight: '800' },
  ver: { color: '#888', fontSize: 13, marginTop: 4, marginBottom: 10 },
  badge: { backgroundColor: '#153d15', paddingHorizontal: 10, paddingVertical: 4, borderRadius: 20 },
  badgeT: { color: '#a5d6a7', fontSize: 11, fontWeight: '700' },
  cardTitle: { color: '#fff', fontSize: 16, fontWeight: '700', marginBottom: 8 },
  desc: { color: '#bbb', fontSize: 14, lineHeight: 22 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 11 },
  rowL: { color: '#ccc', fontSize: 14 },
  rowV: { color: '#888', fontSize: 12 },
  div: { height: 1, backgroundColor: '#222' },
  btnPrimary: { marginTop: 12, backgroundColor: '#25D366', borderRadius: 12, padding: 14, alignItems: 'center' },
  btnPrimaryT: { color: '#fff', fontWeight: '700', fontSize: 14 },
});
