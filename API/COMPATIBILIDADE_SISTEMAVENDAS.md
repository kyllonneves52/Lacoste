# Compatibilidade `sistemaVendas.js` ↔ API ↔ Android

## Bot → API
O `src/sistemaVendas.js` do projeto chama a camada compatível `/api/bot`:

- `POST /api/bot/pedido/criar`
- `POST /api/bot/pedido/status`
- `POST /api/bot/pedidos/fila`
- `POST /api/bot/pedido/cancelar`
- `POST /api/bot/grupo/config`
- rotas de associação/estado de dispositivos e LC Verification.

O bot já acompanha o pedido consultando `/api/bot/pedido/status` até receber `completed`, `failed`, `cancelled` ou `uncertain`. Por isso, não foi necessário alterar `src/sistemaVendas.js` nesta correção.

## Android → API
O executor Android usa as rotas reais implementadas em `API/src/server.js`:

- `POST /devices/:deviceId/pull` — recebe o próximo pedido disponível;
- `POST /devices/:deviceId/result` — envia progresso e resultado terminal.

Ambas usam `deviceScoped`: `Authorization: Bearer <deviceToken>` e `X-Device-ID: <Android ID>`. O endereço configurado no app deve ser a **raiz** da API, sem acrescentar `/api` no fim, por exemplo `https://servidor.exemplo`.

## Formato do pedido
A rota `pull` devolve `job.jobId`, `job.type`, `job.sim`, `job.ussdCode`, `job.steps`, `job.numero` e, para crédito, `job.valorMT`. STOCK devolve `job.repetitions` e `job.targetValue`.

- `megas`: usa o fluxo nativo `UssdSession` com `transport=TRANSFER`, incluindo a verificação de saldo MB já existente;
- `credito`/`saldo`: usa o fluxo nativo de crédito `*100#` → validação do saldo → `*111#`, mantendo o ID remoto do pedido;
- `stock`: usa `UssdSession.startStock` com o ID remoto do pedido.

## Formato do resultado
O app envia `jobId`, `state`, `simSlot` e o snapshot completo da sessão em `result`. Estados terminais aceites pela API: `SUCCESS`, `COMPLETED`, `FAILED`, `UNKNOWN`, `CANCELLED`. A API converte-os para os estados que o bot acompanha.

FCM é apenas um aviso para acordar/verificar a fila; a confirmação real é a resposta terminal enviada pelo Android à API. Um pedido nunca deve ser marcado como concluído apenas por receber FCM ou por ter sido retirado da fila.
