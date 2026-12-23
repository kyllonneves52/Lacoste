# Compatibilidade sistemaVendas.js → API PostgreSQL

A API implementa a camada `/api/bot` que o `sistemaVendas.js` já chama. O bot deve usar `LACOSTE_API_URL` (raiz da API) e `LACOSTE_API_TOKEN` (igual a `BOT_TOKEN` do servidor).

| Chamada do bot | Estado |
|---|---|
| `/api/bot/pedido/criar` | Implementada; preserva payload comercial e devolve `pedidoId` |
| `/api/bot/pedido/status` | Implementada |
| `/api/bot/pedidos/fila` | Implementada |
| `/api/bot/pedido/cancelar` | Implementada com lock/transição |
| `/api/bot/grupo/config` | Implementada em PostgreSQL |
| `/api/bot/grupo/dispositivo/associar` | Implementada; dispositivo precisa estar registado |
| `/api/bot/grupo/dispositivo/status` | Implementada |
| `/api/bot/grupo/dispositivo/remover` | Implementada |
| `/api/bot/dispositivos/listar` | Implementada |
| `/api/bot/grupos/dispositivos` | Implementada |
| `/api/bot/licencas/listar`, aprovar/rejeitar | Ainda não migradas; devolvem aviso/501 |

O app Android autentica-se apenas com `DEVICE_TOKEN`. O ciclo de tarefa é: pedido pago → admin coloca em fila → app chama `/v1/tasks/next` → app envia resultado real para `/v1/tasks/:id/result`. Receber FCM ou obter uma tarefa não é prova de execução. Não reexecutar estado `uncertain`.
