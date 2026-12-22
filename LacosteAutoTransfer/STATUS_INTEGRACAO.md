# Estado real da integração — antes de produção

## Implementado nesta base

- O novo INDEX HTML passa a ser a rota inicial do Expo; o plugin que sobrescrevia a UI com o bytecode Hermes antigo foi retirado da lista ativa de plugins.
- Bridge assíncrona WebView → React Native → `MozUssd` / API.
- Funções nativas para permissões, limites locais, números fixos, preferência de SIM para crédito, consulta USSD, transferência manual e diagnóstico.
- Fluxo de transferência manual com seleção de SIM, validação do número/quantidade, bloqueio de sessão USSD ativa e verificação do saldo apresentado antes de enviar a quantidade.
- Agente remoto adaptado ao protocolo da API PostgreSQL: `POST /devices/:deviceId/pull` e `POST /devices/:deviceId/result`.
- Aba SMS ligada ao receiver, store, encaminhador e token individual da API.
- Rotas PostgreSQL para pedidos, lucro e configuração de margem; migration 005 adiciona as tabelas de lucros.
- Associação Android via Android ID + comando existente `.associardispositivo` do bot + token devolvido pelo bot.

## Limitações que não vou esconder

1. O bot/API não implementa geração de código WhatsApp para parear o Android. O painel usa o mecanismo que existe: registar ID, executar `.associardispositivo ANDROID_ID 7` no grupo e colar o token devolvido.
2. A preferência de SIM para crédito fica guardada. O projeto não tem atualmente um fluxo de transferência de crédito exposto neste INDEX, portanto essa preferência ainda não comanda uma transferência de crédito.
3. O saldo é obtido por USSD real e a extração automática espera um texto da operadora com quantidade seguida de `MB`. Se a operadora apresentar outro formato, a app mostra que não conseguiu interpretar em vez de inventar um número.
4. A sequência manual adaptada é `*162# → 7 → 2 → MB → número`, derivada do fluxo do layout de referência. Só um teste com os menus reais da operadora pode confirmar que os textos/opções continuam iguais no SIM utilizado.
5. A verificação SMS depende de o grupo ter a verificação configurada no bot/API e de o dispositivo SMS estar registado/associado. A aba configura o receiver e o encaminhamento; não substitui a configuração do grupo no bot.
6. As migrations da API são aplicadas automaticamente quando `api/src/server.js` inicia. O ambiente PostgreSQL precisa das variáveis reais em `api/.env` (não incluídas no ZIP).
7. O APK não foi compilado neste ambiente. Não há Gradle/Android SDK nem dependências Expo instaladas nesta execução. O workflow GitHub Actions foi adicionado para fazer essa compilação com Java 17.
8. Os testes unitários da API, a sintaxe JavaScript e as verificações estáticas do módulo passaram. Isso não equivale a teste físico de USSD, dual-SIM, SMS, permissões, FCM ou automação em segundo plano.

## Testes obrigatórios no Android antes de produção

- Instalar dev build/APK novo (não Expo Go nem APK antigo).
- Ativar CALL_PHONE, READ_PHONE_STATE, RECEIVE_SMS, SEND_SMS, POST_NOTIFICATIONS, Acessibilidade e isenção de bateria.
- Consultar saldo real nos dois SIM e guardar o texto de resposta.
- Fazer uma transferência de teste com número autorizado e confirmar o texto final da operadora.
- Confirmar que dois cliques rápidos não iniciam duas sessões.
- Associar Android ID com `.associardispositivo`, colar token e verificar heartbeat.
- Colocar um pedido de teste na fila, confirmar pull, execução e postback de resultado.
- Enviar SMS de recebimento de teste, validar referência/valor no servidor e confirmar que SMS de transferência enviada é rejeitado.
- Confirmar no servidor a aplicação da migration 005 e o registo de lucro após uma tarefa remota concluída.


## Correções adicionadas em 22/12/2026
- Motor USSD com validação do pacote de janela de telefonia, prompt esperado por passo, bloqueio da mesma captura e confirmação OK/Enviar antes de avançar.
- Trava de sessão antiga: sessão ativa com mais de 120 segundos é marcada como expirada antes de aceitar nova tentativa; sessão recente continua bloqueada.
- Cartão de transferência de crédito ligado ao bridge nativo, com pré-consulta `*100#` e sequência `*111#` baseada no fluxo do layout de referência.
- Comando `.stock` adicionado ao bot, API e agente nativo; o agente executa `*109#` e identifica dinamicamente a opção que contém o valor solicitado.
- Ainda requer validação física dos menus e textos efetivamente apresentados pela operadora.
