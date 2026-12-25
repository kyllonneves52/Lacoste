import React from 'react';
import Screen from '../../src/Screen';
import { api } from '../../src/api';
import { requireNativeModule } from 'expo-modules-core';

const Native = requireNativeModule('MozUssd');

export default function LogsPage() {
  return <Screen
    title={'LACOSTE AUTO TRACE'}
    description={'Consulta os eventos guardados na API e o diagnóstico local do Android. Introduz um ID para filtrar um pedido; deixa vazio para ver o histórico recente do dispositivo.'}
    fields={[{ key: 'orderId', label: 'ID do pedido (opcional)', placeholder: 'UUID do pedido' }]}
    actionLabel={'Consultar logs completos'}
    onAction={async (values: any) => {
      const orderId = String(values.orderId || '').trim();
      const [remote, executor, history, local] = await Promise.all([
        api.traceLogs(orderId || undefined),
        Native.getOrderExecutorStatus(),
        Native.getOrderExecutorHistory(),
        Native.getLocalExecutionLog(),
      ]);
      return { remote, executor, localHistory: history, localLog: local };
    }}
  />;
}
