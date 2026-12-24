# LACOSTE AUTO — integração funcional do executor e correções

## Base
Atualização feita sobre `Lacoste_CORRIGIDO_LOGS.zip` (projeto mais recente disponível nesta conversa), com comparação de comportamento ao `exemplo.zip`. O motor `UssdSession` original foi preservado como motor principal. Não foi copiado um segundo AccessibilityService nem substituído o intervalo de varredura.

## O que estava incompleto

1. O código do exemplo tinha sido colocado no projeto em entregas anteriores, mas a presença de classes não provava que o fluxo remoto as chamava.
2. O `UssdRemoteAgent` coordenava chamadas, mas as exceções podiam ser ignoradas; uma falha de autenticação ou de rede podia deixar o pedido sem explicação visível.
3. A implementação anterior do executor iniciava transferências MB com `transport=REMOTE`. Isso contornava o ramo nativo `TRANSFER` do `UssdSession`, incluindo a verificação de saldo MB já existente.
4. A implementação anterior iniciava crédito como uma sequência genérica `*111#`, sem executar a verificação de saldo de crédito original em `*100#`.
5. O fluxo de STOCK não preservava o ID do pedido da API dentro da sessão USSD.
6. `UssdSession.start()` não guardava o `Context` atual; por isso o fecho da sessão não conseguia persistir corretamente o resultado/histórico em todos os caminhos.
7. A resposta da API para crédito não incluía um campo explícito `valorMT` para o executor iniciar o fluxo de crédito nativo.
8. A rota de STOCK não garantia o preenchimento de `device_id` quando o pedido antigo não o tinha, e a rota de resultado comparava o ID com distinção de maiúsculas/minúsculas.

## Alterações incluídas

### Android

- `modules/mozussd/android/src/main/kotlin/expo/modules/mozussd/LacosteOrderExecutor.kt` — novo executor central; lê configuração, faz pull, guarda tarefa em SharedPreferences, inicia a sessão nativa, envia resultado e mantém resultados pendentes até confirmação HTTP da API. Mostra estado, fase e último erro.
- `modules/mozussd/android/src/main/kotlin/expo/modules/mozussd/ClientesMbAgent.kt` — fachada de compatibilidade para os chamadores antigos; delega no executor.
- `modules/mozussd/android/src/main/java/expo/modules/mozussd/UssdRemoteAgent.java` — mantém o papel de scheduler/compatibilidade; chama o executor, preserva SMS e FCM e regista erros em vez de os engolir silenciosamente.
- `modules/mozussd/android/src/main/java/expo/modules/mozussd/UssdSession.java` — guarda o contexto da sessão, persiste os estados finais, mantém o ID remoto em crédito/STOCK, encaminha MB pelo fluxo `TRANSFER` original e implementa leitura/fecho automático da consulta `BALANCE`.
- `modules/mozussd/android/src/main/java/expo/modules/mozussd/MozUssdFacade.java` e `modules/mozussd/android/src/main/kotlin/expo/modules/mozussd/MozUssdModule.kt` — expõem estado e histórico do executor à interface.
- `app/automation.tsx` — mostra estado, pedido ativo, erro recente e relatórios locais.

### API

- `API/src/server.js` — inclui `valorMT` e `numero` no trabalho remoto de crédito; garante `device_id` no claim STOCK; valida o dispositivo do resultado sem sensibilidade a maiúsculas/minúsculas.
- `API/COMPATIBILIDADE_SISTEMAVENDAS.md` — atualiza o contrato real das rotas e dos payloads.

### Bot

`src/sistemaVendas.js` não foi alterado: a versão incluída no projeto já cria pedidos em `/api/bot/pedido/criar` e acompanha o estado em `/api/bot/pedido/status`, enviando a mensagem final quando a API muda para `completed`, `failed`, `cancelled` ou `uncertain`.

## Fluxo depois da correção

1. Bot cria pedido na API e a API coloca-o na fila do dispositivo associado.
2. O Android, com automação ativa, faz `POST /devices/{deviceId}/pull` com `ready:true`.
3. `deviceScoped` valida `Authorization: Bearer <deviceToken>` e `X-Device-ID`.
4. O executor guarda o `jobId` localmente e inicia `UssdSession`.
5. MB usa `transport=TRANSFER`; crédito/saldo usa a rotina original de pré-verificação `*100#` e transferência `*111#`; STOCK usa `startStock` com o ID remoto.
6. A sessão recolhe o resultado da operadora e o executor envia `POST /devices/{deviceId}/result`.
7. Se a API não confirmar, o resultado fica persistido como `RESULT_PENDING` e é reenviado com espera progressiva; não se apaga o relatório pendente.
8. Quando a API confirma, o bot deteta o estado terminal e publica o relatório no grupo.

## Consulta de saldo MB e CANCELAR
A consulta nativa `BALANCE` continua a usar o código e os passos definidos pelo `MozUssdFacade.consultBalance`. Quando o saldo é reconhecido no texto USSD, o serviço tenta clicar em `CANCELAR`/`CANCEL`; se a operadora apresentar apenas um diálogo sem campo de entrada, pode usar `OK`/`Fechar` como alternativa. O saldo lido é guardado na preferência do SIM e no snapshot/histórico.

A seleção do botão depende do texto e da árvore de acessibilidade que a operadora apresenta. Não existe forma de garantir todos os rótulos possíveis sem um teste com o SIM e o modelo de telefone reais.

## Velocidade e componentes preservados

- Intervalo do scheduler remoto: 5 segundos, como no projeto atual.
- Varredura do serviço de acessibilidade: 400 ms, mantida.
- Atrasos de interação existentes em `UssdSession` (incluindo os passos de 180 ms e o intervalo de 350 ms do fluxo de crédito) não foram aumentados nem substituídos.
- Não foram alterados layout geral, FCM, SMS/LC Verification, associação, permissões, nem a lógica original de STOCK.
- O `UssdTransferManager` do exemplo não foi colocado como segundo motor paralelo: isso poderia criar dois controladores de acessibilidade a competir pela mesma janela USSD. Foram reaproveitados os comportamentos necessários no motor nativo existente.

## Aplicação

1. Fazer backup do repositório atual.
2. Extrair este patch na raiz do repositório, preservando os caminhos e substituindo os ficheiros indicados.
3. Publicar `API/src/server.js` no serviço que executa a API e manter as variáveis de ambiente/credenciais atuais. Não trocar tokens nem apagar configurações.
4. Confirmar que o app está configurado com a URL **raiz** da API, Android ID e token válido. Não acrescentar `/api` no fim da URL base usada pelo executor Android.
5. Ativar Automação USSD, Acessibilidade, permissão de chamadas e execução em segundo plano.
6. Fazer novo build Android pelo workflow existente.
7. Testar primeiro consulta de saldo MB; depois um envio MB pequeno; depois crédito e STOCK.

## Testes realizados nesta entrega

- Comparação estática das rotas e payloads entre `API/src/server.js`, `src/sistemaVendas.js` e o executor.
- Verificação das chamadas de pull/result, cabeçalhos de autenticação e estados terminais.
- Verificação de que o fluxo MB chama `UssdSession` com `TRANSFER`, o crédito usa o pré-check nativo e STOCK mantém o ID remoto.
- Verificação de sintaxe JavaScript concluída com `node --check` em `API/src/server.js`, no plugin Android e no `src/sistemaVendas.js` original (sem alterações).

## Limites

A tentativa de análise Kotlin isolada não equivale a compilação: sem Android SDK, `android.jar` e Gradle wrapper no ambiente, o compilador local só conseguiu confirmar que não encontrou erros de parsing evidentes antes de parar em referências Android/Expo não disponíveis.

Este patch não é um APK compilado. O ambiente desta sessão não tem Android SDK/Gradle wrapper configurado para compilar o projeto completo. Não foi possível testar a árvore de acessibilidade da operadora, cancelamento, chamadas USSD, FCM nem transferência com SIM real. Esses testes são obrigatórios antes de declarar o sistema operacional em produção.
