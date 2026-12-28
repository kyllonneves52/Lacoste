import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { View, Text, ScrollView, Pressable, ActivityIndicator } from 'react-native';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import { api } from '../../src/api';

type Filter = 'Todos' | 'Pendentes' | 'Em Andamento' | 'Concluídos' | 'Falhados' | 'Cancelados';
const FILTERS: Filter[] = ['Todos', 'Pendentes', 'Em Andamento', 'Concluídos', 'Falhados', 'Cancelados'];
const STATUS: Record<string, string> = {
  pending: 'Pendente', queued: 'Na fila', paid: 'Pago', pending_payment: 'À espera de pagamento',
  payment_pending: 'À espera de pagamento', waiting_verification: 'À espera de SMS',
  sent: 'Enviado ao telefone', received: 'Recebido', running: 'Em andamento', processing: 'Em andamento',
  in_progress: 'Em andamento', completed: 'Concluído', success: 'Concluído', done: 'Concluído',
  failed: 'Falhou', error: 'Falhou', uncertain: 'Resultado incerto', cancelled: 'Cancelado', canceled: 'Cancelado'
};
function statusGroup(raw: unknown): Filter {
  const s = String(raw || '').toLowerCase();
  if (['pending','queued','paid','pending_payment','payment_pending','waiting_verification'].includes(s)) return 'Pendentes';
  if (['sent','received','running','processing','in_progress'].includes(s)) return 'Em Andamento';
  if (['completed','success','done'].includes(s)) return 'Concluídos';
  if (['failed','error','uncertain'].includes(s)) return 'Falhados';
  if (['cancelled','canceled'].includes(s)) return 'Cancelados';
  return 'Pendentes';
}

export default function Pedidos() {
  const [filtro, setFiltro] = useState<Filter>('Todos');
  const [lista, setLista] = useState<any[]>([]);
  const [msg, setMsg] = useState('A carregar pedidos da API…');
  const [erro, setErro] = useState(false);
  const [busy, setBusy] = useState(false);
  const [atualizado, setAtualizado] = useState<Date | null>(null);

  const carregar = useCallback(async (silent = false) => {
    if (!silent) setBusy(true);
    setErro(false);
    try {
      const result: any = await api.orders();
      const items = Array.isArray(result) ? result : (result?.orders || result?.pedidos || result?.items || []);
      if (!Array.isArray(items)) throw new Error('A API respondeu, mas não devolveu uma lista de pedidos válida.');
      const sorted = [...items].sort((a, b) => new Date(b.created_at || b.createdAt || 0).getTime() - new Date(a.created_at || a.createdAt || 0).getTime());
      setLista(sorted);
      setAtualizado(new Date());
      setMsg(sorted.length ? `${sorted.length} pedido(s) recebidos da API.` : 'A API respondeu corretamente, mas ainda não existem pedidos associados a este dispositivo.');
    } catch (e: any) {
      setErro(true);
      setMsg(e?.message || String(e));
    } finally {
      if (!silent) setBusy(false);
    }
  }, []);

  useEffect(() => {
    carregar();
    const timer = setInterval(() => carregar(true), 20000);
    return () => clearInterval(timer);
  }, [carregar]);

  const filtered = useMemo(() => filtro === 'Todos' ? lista : lista.filter(p => statusGroup(p.status || p.state) === filtro), [lista, filtro]);

  return (
    <View style={L.root}>
      <Header subtitle="Pedidos sincronizados com a API" />
      <ScrollView contentContainerStyle={L.scroll}>
        <MoreMenu />
        <Text style={L.h1}>Pedidos</Text>
        <Text style={L.status}>A lista é obtida diretamente da API e atualiza automaticamente a cada 20 segundos.</Text>
        <View style={[L.row, { flexWrap: 'wrap', marginBottom: 10 }]}>
          {FILTERS.map(f => <Pressable key={f} style={[L.chip, filtro === f && L.chipOn]} onPress={() => setFiltro(f)}><Text style={[L.chipT, filtro === f && L.chipTOn]}>{f} ({f === 'Todos' ? lista.length : lista.filter(p => statusGroup(p.status || p.state) === f).length})</Text></Pressable>)}
        </View>
        <Pressable style={L.btnPrimary} onPress={() => carregar()} disabled={busy}>
          <Text style={L.btnPrimaryT}>{busy ? 'A CONSULTAR API…' : 'ATUALIZAR PEDIDOS'}</Text>
        </Pressable>
        {busy && !lista.length ? <ActivityIndicator /> : null}
        {filtered.map((p, i) => {
          const id = p.id || p.pedidoId || p.order_id || `pedido-${i}`;
          const state = String(p.status || p.state || '').toLowerCase();
          const quantity = p.quantity_mb ?? p.quantidadeMB ?? p.mb ?? p.megas;
          const number = p.destination || p.number || p.numero || p.phone || '—';
          const date = p.created_at || p.createdAt;
          return <View key={String(id)} style={L.card}>
            <Text style={L.cardTitle}>{String(id)}</Text>
            <View style={L.kv}><Text style={L.kvL}>Estado</Text><Text style={L.kvV}>{STATUS[state] || p.statusLabel || p.status || '—'}</Text></View>
            <View style={L.kv}><Text style={L.kvL}>Número</Text><Text style={L.kvV}>{String(number)}</Text></View>
            <View style={L.kv}><Text style={L.kvL}>Quantidade</Text><Text style={L.kvV}>{quantity == null ? '—' : `${quantity} MB`}</Text></View>
            <View style={L.kv}><Text style={L.kvL}>Pacote</Text><Text style={L.kvV}>{String(p.package_code || p.tipo || p.type || '—')}</Text></View>
            <View style={L.kv}><Text style={L.kvL}>Data</Text><Text style={L.kvV}>{date ? new Date(date).toLocaleString() : '—'}</Text></View>
            {p.fail_reason ? <Text style={L.statusErr}>Motivo: {String(p.fail_reason)}</Text> : null}
          </View>;
        })}
        {!filtered.length && !busy ? <View style={L.card}><Text style={L.cardTitle}>{erro ? 'Não foi possível carregar os pedidos' : 'Nenhum pedido nesta categoria'}</Text><Text style={erro ? L.statusErr : L.status}>{msg}</Text></View> : null}
        {filtered.length > 0 ? <Text style={erro ? L.statusErr : L.status}>{msg}</Text> : null}
        {atualizado ? <Text style={L.status}>Última atualização: {atualizado.toLocaleTimeString()}</Text> : null}
      </ScrollView>
    </View>
  );
}
