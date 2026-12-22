# VENDA AUTO — integração do INDEX e mapa dos fluxos

## Base usada

- Projeto mãe: `LacosteAutoTransfer`.
- Base nativa: `LACOSTE-AUTO-MOZUSSD-CORRIGIDO-BASE` (não foi retomado o ZIP original).
- Interface: apenas o HTML final `INDEX-LACOSTE-AUTO-NOVO.html`, com a ponte adaptada para mensagens assíncronas React Native WebView.
- API e bot: pastas `api/` e `bot/` fornecidas em `LACOSTE_AUTO_UNICO.zip`.
- Nenhuma classe Java/Kotlin, Manifest, Gradle ou Activity do ZIP `layout.zip` foi importada.

## Arquitetura

```text
INDEX HTML
  -> app/index.tsx (React Native WebView bridge)
      -> MozUssdModule.kt (API Expo)
          -> MozUssdFacade.java
              -> UssdSession.java / UssdRemoteAgent.java / SMS nativo
      -> src/api.ts
          -> API PostgreSQL (api/src/server.js)
              -> bot (bot/src/sistemaVendas.js e bot/src/comandos.js)
```

A ponte WebView é assíncrona: cada chamada recebe um `id`; o React Native devolve o resultado para `window.__nativeResponse`. Não se usa `WebAppInterface` do projeto visual.

## Fluxos principais

### Consultar saldo

1. O botão `Consultar SIM1` ou `Consultar SIM2` chama `consultBalance(sim)` no HTML.
2. `app/index.tsx` recebe a mensagem e chama `MozUssd.consultBalance(sim)`.
3. `MozUssdModule.kt` encaminha para `MozUssdFacade.consultBalance`.
4. `MozUssdFacade` inicia `UssdSession` com `*162#`, SIM selecionado e passos `7`, `2` (Internet → Transferir megas, conforme o fluxo presente no layout de referência).
5. `UssdAccessibilityService`/`UssdModalRecognizer` observam o diálogo; `UssdSession` executa os passos e guarda o texto final.
6. A ponte acompanha o estado e tenta extrair o número de MB da resposta da operadora. Se não conseguir, mostra a resposta bruta/erro; não inventa saldo.

### Transferência manual de MB

1. `Enviar transferência` chama `sendManualTransfer(mb, numero)`.
2. O bridge valida os argumentos e chama `MozUssd.sendManualTransfer`.
3. `MozUssdFacade` valida número, intervalo de 100–10240 MB, limite local diário e sessão ativa.
4. `UssdSession` abre `*162#` no SIM1 e percorre `7 → 2 → quantidade MB → número`.
5. Antes de enviar a quantidade, `UssdSession` tenta ler o saldo MB apresentado pela operadora. Se não consegue ler ou o saldo é insuficiente, interrompe a operação.
6. A confirmação final é classificada por `UssdCarrierConfirmation`; a tela recebe sucesso ou erro. Só sucesso incrementa o contador local.

### Pedidos e lucros

- `listOrders` → `src/api.ts: api.orders()` → `GET /v1/device/orders`.
- `getProfits` → `src/api.ts: api.profits()` → `GET /v1/device/profits`.
- `saveProfit` → `src/api.ts: api.saveProfit()` → `POST /v1/device/profit-config`.
- Quando uma tarefa remota termina como sucesso, a API regista a margem em `profit_entries` se existir uma regra para aquele pacote.

### Associação ao bot

O bot atual não possui um endpoint de “código de pareamento” para o painel. O fluxo que existe é:
1. O app regista o Android ID em `POST /v1/device/enroll`.
2. O painel mostra o ID.
3. Um gestor executa no grupo WhatsApp: `.associardispositivo ANDROID_ID 7`.
4. O bot responde com `deviceToken`.
5. O utilizador cola o token na página Licença; o app valida via `/v1/device/license/status`, guarda o token e configura o agente remoto.

O botão foi adaptado para preparar esta associação real; não finge gerar um código de WhatsApp.

### SMS e pagamentos

1. `IncomingSmsReceiver` recebe o SMS Android.
2. `SmsStore` guarda o evento local e deduplica.
3. `SmsForwarder` encaminha para `/api/recibo` usando token SMS.
4. A API valida se é comprovativo de recebimento, referência, operador e valor.
5. A API associa ao pedido pendente, marca a verificação e só então permite avançar o pedido; o estado aparece no histórico SMS nativo e no painel de pedidos.
6. Falhas HTTP/validação ficam como estado/erro do SMS; não devem bloquear a UI.

## Botões → função → arquivo

| Botão / ação | Função executada | Arquivos principais |
|---|---|---|
| Início / Meu Painel | Navegação HTML e atualização de métricas | `assets/index-source.html`, `src/indexHtml.ts`, `app/index.tsx` |
| Nova transferência | Inicia operação USSD manual | `app/index.tsx`, `MozUssdModule.kt`, `MozUssdFacade.java`, `UssdSession.java` |
| Consultar SIM1/SIM2 | Consulta real `*162#` | `app/index.tsx`, `MozUssdFacade.java`, `UssdSession.java`, `UssdAccessibilityService.java` |
| Pedidos / Atualizar | Lista pedidos do dispositivo | `app/index.tsx`, `src/api.ts`, `api/src/server.js` |
| Lucro e Estatísticas | Consulta métricas e tabela | `app/index.tsx`, `src/api.ts`, `api/src/server.js`, `api/migrations/005_profit_panel.sql` |
| Guardar na tabela | Guarda margem por pacote | `src/api.ts`, `api/src/server.js`, migration 005 |
| Preparar associação no bot | Regista Android ID pendente e mostra comando de associação | `app/index.tsx`, `src/api.ts`, `api/src/server.js`, `bot/src/comandos.js`, `bot/src/sistemaVendas.js` |
| Ativar dispositivo | Valida token recebido do bot e ativa heartbeat | `app/index.tsx`, `src/api.ts`, `api/src/server.js` |
| Resetar SIM1/SIM2 | Zera contador local diário | `MozUssdModule.kt`, `MozUssdFacade.java` |
| Guardar número fixo SIM1/SIM2 | Guarda número validado em SharedPreferences | `MozUssdModule.kt`, `MozUssdFacade.java` |
| SIM preferencial para crédito | Guarda preferência 0/1/2 | `MozUssdModule.kt`, `MozUssdFacade.java` |
| Acessibilidade | Abre definições Android | `MozUssdModule.kt`, `MozUssdFacade.java` |
| Telefone/SIM | Pede permissões Android runtime | `app/index.tsx`, `app.config.js` |
| SMS | Pede RECEIVE_SMS/SEND_SMS | `app/index.tsx`, `app.config.js` |
| Bateria | Abre pedido de isenção de otimização | `MozUssdModule.kt`, `MozUssdFacade.java`, `app.config.js` |
| Notificações | Pede POST_NOTIFICATIONS | `app/index.tsx`, `app.config.js` |
| Execução em segundo plano | Inicia/para AutomationService e agente | `MozUssdFacade.java`, `AutomationService.java`, `UssdRemoteAgent.java`, `ClientesMbAgent.kt` |
| Diagnóstico USSD | Mostra histórico de sessões | `MozUssdModule.kt`, `MozUssdFacade.java`, `UssdStorage.java` |
| SMS: registar dispositivo | Gera token SMS por dispositivo | `app/index.tsx`, `src/api.ts`, `api/src/server.js` |
| SMS: guardar configuração | Configura encaminhamento local | `MozUssdModule.kt`, `MozUssdFacade.java`, `SmsSettings.java` |
| SMS: processar fila | Acorda encaminhador | `MozUssdFacade.java`, `SmsForwarder.java`, `SmsStore.java` |
| SMS: limpar histórico | Remove registos concluídos | `SmsStore.java`, `MozUssdFacade.java` |

## O que não deve ser confundido

- `resetDailyLimit` limpa o contador local do VENDA AUTO. Não altera um limite imposto pela operadora.
- A preferência `simCreditoDisponivel` é guardada, mas o INDEX atual não tem um fluxo de transferência de crédito. Não foi inventado um botão de transferência de crédito.
- O fluxo de saldo é real USSD; a extração numérica depende do texto efetivamente apresentado pela operadora.
- A associação usa `.associardispositivo` e token do bot. O código de pareamento WhatsApp de `bot/src/connect.js` é para ligar a conta WhatsApp do bot, não para associar o Android.
- A automação remota usa os endpoints `POST /devices/:deviceId/pull` e `POST /devices/:deviceId/result` da API PostgreSQL. FCM é notificação, não prova de execução.

## Verificações efetuadas

- Script estático `scripts/verify-mozussd-source.sh`: OK.
- API: 8 testes unitários passaram.
- JavaScript da API e bot: `node --check` passou em todos os ficheiros verificados.
- TypeScript/TSX: transpilation/sintaxe dos ficheiros alterados passou.
- HTML: validação de sintaxe JavaScript pendente de executar em ambiente WebView/Android.
- Gradle/APK e testes físicos de USSD/SMS/FCM: não executados neste ambiente; devem ser concluídos no GitHub Actions e num Android real.
