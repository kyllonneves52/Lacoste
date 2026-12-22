# LACOSTE AUTO — correção dos erros nativos e estado real

## Âmbito desta revisão

Esta revisão atua sobre a base Expo/React Native Android do `LacosteAutoTransfer.zip` e no módulo local `modules/mozussd`. Não altera o layout visual, não injeta um novo HTML e não tenta recuperar o layout Hermes antigo. O objetivo é corrigir a ponte nativa e tornar explícito o estado incompleto da automação remota.

## Erro 1 — `ClassNotFoundException: expo.modules.mozussd.UssdSession`

### Evidência encontrada

A classe existe no código-fonte em:

`modules/mozussd/android/src/main/java/expo/modules/mozussd/UssdSession.java`

O pacote declarado no início do ficheiro é `expo.modules.mozussd`, e a classe expõe `public static final UssdSession INSTANCE`.

O caminho anterior de execução passava por `MozUssdFacade.instance("UssdSession")`, que utilizava `Class.forName(...)`. Isso tornava a ligação dependente de pesquisa por nome em runtime e escondia erros de inclusão/otimização da classe.

### Correção aplicada

- `MozUssdFacade` passou a referenciar `UssdSession.INSTANCE` diretamente nas operações críticas: arranque, estado, recuperação, cancelamento e diagnóstico.
- `startSession` deixou de procurar a classe por reflexão.
- A conversão dos passos JSON passou a chamar diretamente `MozUssdModuleKt.parseSteps(...)`.
- Foi adicionado `consumer-rules.pro` com regras keep para `UssdSession`, classes internas, `MozUssdModule` e `MozUssdModuleKt`.
- `build.gradle` do módulo declara as regras através de `consumerProguardFiles`.

A referência direta obriga o compilador a resolver a classe durante a compilação. Se o ficheiro estiver fora do source set ou tiver package incorreto, o build deverá falhar de forma explícita em vez de a aplicação só descobrir o problema ao clicar em EXECUTAR USSD.

## Erro 2 — `Unknown type: class org.json.JSONObject`

### Causa encontrada

O método `UssdRemoteAgent.config()` já devolve `Map<String, Object>`, mas o fallback de `MozUssdFacade.remoteConfig()` devolvia `new JSONObject()` quando ocorria uma exceção. O Expo Modules tenta converter o valor devolvido para JavaScript e não suporta `org.json.JSONObject` como tipo público do bridge.

Também havia um risco equivalente em `SmsSettings.view()` e `SmsSettings.configure()`, que devolvem `JSONObject` internamente.

### Correção aplicada

- `remoteConfig()` devolve sempre `Map<String, Object>`; o fallback é `new HashMap<>()`.
- `configureRemote()` devolve sempre um mapa.
- `smsConfig()` e `configureSms()` convertem o JSON nativo para mapas/listas Java compatíveis com o bridge.
- Foi incluída conversão recursiva de `JSONObject` e `JSONArray` para `Map` e `List`.
- Os objetos `JSONObject` continuam permitidos internamente no código Android; não são devolvidos diretamente ao JavaScript.

## Estado da automação remota — NÃO pronta para produção

A tela de automação estava a apresentar um fluxo como se estivesse completo, mas a inspeção do código encontrou pontos pendentes:

1. O ecrã guarda `baseUrl`, `deviceId` e `deviceToken`, mas o agente nativo procura `pullUrl` e `resultUrl` para recolher trabalhos e enviar resultados.
2. O fluxo de reserva, execução, confirmação final e entrega de resultado ainda não foi validado de ponta a ponta contra a API atualmente usada pelo projeto.
3. A mensagem da interface dizia que a consulta ocorria a cada 3 segundos, enquanto o agente nativo usa um intervalo de 15 segundos.
4. A existência de classes e métodos não prova que o ciclo remoto completo esteja operacional.

Por isso, a tela agora abre com automação pausada e informa claramente que a ativação está bloqueada nesta versão até o contrato dos endpoints e o ciclo completo serem implementados e testados. Esta alteração não declara a automação concluída e evita ativação acidental para transferências reais.

## O que esta revisão NÃO prova

- Não prova que o USSD funciona em todos os fabricantes/operadoras.
- Não prova que a seleção SIM 1/SIM 2 está correta em todos os aparelhos dual-SIM. O código de discagem ainda usa extras de slot e precisa de teste físico por modelo.
- Não prova que o serviço de Acessibilidade reconhece todos os menus das operadoras.
- Não prova que o agente remoto consegue reservar e concluir pedidos na API.
- Não é uma compilação APK concluída: a pasta `android/` é gerada pelo Expo Prebuild e não existe como projeto Gradle pronto nesta cópia.

## Teste obrigatório antes de considerar corrigido

1. Executar `npm install --legacy-peer-deps`.
2. Executar `npx expo prebuild --clean --platform android`.
3. Executar `cd android && ./gradlew :mozussd:assembleDebug` se o nome do projeto Gradle gerado for `:mozussd`; caso contrário, usar `./gradlew assembleDebug` para compilar a aplicação inteira.
4. Confirmar que `UssdSession` aparece no DEX do APK gerado.
5. Instalar o APK num Android físico com SIM e testar `*162#` primeiro sem transferir dinheiro/dados.
6. Testar `getRemoteConfig()` com automação pausada e confirmar que o JavaScript recebe um objeto simples, sem rejeição `Unknown type`.
7. Só depois testar menus de operadora, passos e confirmação de sessão.

## Critério de aceitação dos dois erros

- `startSession` não pode produzir `ClassNotFoundException`; a classe tem de estar compilada e incluída no DEX.
- `getRemoteConfig` tem de resolver para objeto JavaScript (mapa), inclusive quando a configuração nativa falha ou está vazia.
- Nenhuma função pública do Expo Module pode devolver `JSONObject` ou `JSONArray` diretamente.
