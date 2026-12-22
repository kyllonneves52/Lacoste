# Mapa de ficheiros e responsabilidades — LACOSTE AUTO

Este mapa descreve o papel dos ficheiros da base atual. A documentação separa a interface React Native, a ponte Expo e a implementação Android. Não significa que todos os fluxos estejam concluídos ou testados.

## Raiz e configuração

| Ficheiro | Responsabilidade |
|---|---|
| `package.json` | Dependências Expo/React Native, módulo local `mozussd` e comandos de arranque/prebuild/build. |
| `app.config.js` | Identidade Android, permissões declaradas, plugins Expo e opções gerais da aplicação. |
| `tsconfig.json` | Configuração TypeScript e resolução de módulos. |
| `.env.example` | Exemplo de variáveis de ambiente; não substitui os valores reais de produção. |
| `plugins/withMozUssdAndroid.js` | Adiciona serviços, receivers e activities Android necessários ao módulo USSD/SMS/automação no Manifest. |
| `plugins/withOriginalHermesBundle.js` | Plugin relacionado com o bundle Hermes antigo; não é parte da correção dos dois erros e deve ser avaliado separadamente quando a fase de layout for retomada. |
| `scripts/use-original-bundle.sh` | Copia o bundle Hermes recuperado para os assets Android após o prebuild. Não é necessário para corrigir o bridge nativo. |
| `android-config/google-services.json` | Configuração Firebase Android usada na integração de notificações. |

## Interface React Native — `app/`

| Ficheiro | Responsabilidade |
|---|---|
| `app/_layout.tsx` | Layout raiz, navegação e estrutura de rotas Expo Router. |
| `app/index.tsx` | Entrada/rota inicial da aplicação. |
| `app/automation.tsx` | Configuração e diagnóstico do agente USSD remoto. Agora deixa explícito que a automação remota está bloqueada/pausada até validar os endpoints e o ciclo completo. |
| `app/balance.tsx` | Ecrã de consulta de saldo e apresentação de resultados. |
| `app/clients.tsx` | Ecrã de clientes e dados associados à API. |
| `app/devices.tsx` | Ecrã de dispositivos registados/associados. |
| `app/history.tsx` | Histórico de operações disponível para a interface. |
| `app/orders.tsx` | Consulta de pedidos e estado do agente local. |
| `app/rental.tsx` | Ativação/associação do dispositivo através do token de autorização. |
| `app/send.tsx` | Interface de envio/transferência. |
| `app/settings.tsx` | Definições gerais da aplicação. |
| `app/sims.tsx` | Consulta e seleção de cartões SIM. |
| `app/sms.tsx` | Configuração e histórico de SMS. |
| `app/(tabs)/index.tsx` | Painel principal da navegação por separadores. |
| `app/(tabs)/operacoes.tsx` | Operações USSD e chamada de `MozUssd.startSession`. |
| `app/(tabs)/config.tsx` | Configurações de API, dispositivo e integração nativa. |
| `src/Screen.tsx` | Componente de formulário/ecrã reutilizável. |
| `src/api.ts` | Cliente HTTP da API central; define os pedidos de rede usados pelos ecrãs. |
| `src/ui.tsx` | Componentes e estilos partilhados da interface. |

## Módulo Expo local — `modules/mozussd/`

| Ficheiro | Responsabilidade |
|---|---|
| `modules/mozussd/package.json` | Identifica o módulo local `mozussd` para o sistema de dependências. |
| `modules/mozussd/expo-module.config.json` | Regista `expo.modules.mozussd.MozUssdModule` para autolinking Android. |
| `modules/mozussd/index.js` | Ponto de entrada JavaScript do pacote; a implementação nativa é descoberta pelo Expo Modules. |

## Ponte e motor USSD — Android Java/Kotlin

| Ficheiro | Responsabilidade |
|---|---|
| `MozUssdModule.kt` | Declara o módulo Expo `MozUssd` e expõe funções assíncronas ao JavaScript. |
| `MozUssdFacade.java` | Fachada entre o módulo Expo e as classes Android. Corrigida para ligar `UssdSession` diretamente e devolver mapas/listas compatíveis com o bridge. |
| `MozUssdModuleKt.java` | Faz parsing dos passos JSON recebidos do JavaScript para objetos `UssdStep`. |
| `UssdSession.java` | Motor central de uma sessão USSD: valida, inicia, acompanha, termina, cancela e persiste o estado. |
| `UssdStep.kt` | Representa um passo de interação com um menu USSD, incluindo texto de entrada e expectativa opcional. |
| `UssdAccessibilityService.java` | Recebe eventos de acessibilidade do Android e encaminha os diálogos USSD para o reconhecedor/sessão. |
| `UssdModalRecognizer.java` | Interpreta a janela/modal USSD e extrai o texto e controlos relevantes. |
| `UssdPopup.java` | Modelo dos dados reconhecidos num popup USSD. |
| `ScreenNode.java` | Representa nós da árvore de acessibilidade para análise do ecrã. |
| `UssdStorage.java` | Guarda snapshot e histórico de sessões USSD em armazenamento local. |
| `UssdTestActivity.java` | Activity Android de apoio a testes manuais USSD. |
| `UssdCarrierConfirmation.java` | Classifica o resultado textual recebido da operadora. |
| `CarrierOutcome.java` | Representa a classificação do resultado da operadora. |
| `UssdCompletionTracker.java` | Acompanha a conclusão e os estados finais da sessão. |
| `UssdCompletionAction.java` | Define ações associadas ao encerramento/conclusão de uma sessão. |
| `UssdResultDeliveryPolicy.java` | Política de entrega/relato do resultado USSD. |
| `UssdFlowGate.java` | Impede ou coordena fluxos USSD concorrentes. |
| `UssdFlowPolicyKt.java` | Funções auxiliares de política de fluxo compiladas para Java. |
| `ClientesMbSessionGuard.java` | Evita colisões entre sessões USSD manuais e trabalho do fluxo Clientes MB. |
| `ClientesMbTransferPolicy.java` | Define limites/tempos e decisões de execução para transferências Clientes MB. |
| `PackageFlowPolicy.java` | Regras de sequência de passos para fluxos/pacotes. |
| `SimSelectionPolicy.java` | Regras de seleção do SIM a utilizar. |
| `SimLimitAlerts.java` | Gera/coordena alertas relacionados com limites de SIM. |

## Automação remota e serviços Android

| Ficheiro | Responsabilidade |
|---|---|
| `UssdRemoteAgent.java` | Guarda configuração do agente remoto e coordena ciclos de polling/tick. A presença desta classe não significa que o contrato API esteja completo. |
| `ClientesMbAgent.kt` | Implementa a recolha de recibos/trabalhos, progressão de fases USSD e envio de resultado para endpoints configurados. A integração ponta a ponta continua por validar. |
| `AutomationService.java` | Serviço Android em primeiro plano para manter tarefas autorizadas em segundo plano. |
| `AutomationControlReceiver.java` | Recebe comandos Android de controlo do serviço de automação. |
| `AutomationWake.java` | Apoio ao despertar/reagendamento do agente. |
| `AutomationWakeActivity.java` | Activity transitória usada no mecanismo de despertar/retoma. |
| `NativeNotifications.kt` | Coordena notificações nativas e respetivo processamento. |
| `NativeNotificationPolicy.java` | Regras de apresentação/execução de notificações. |

## SMS e entrega de dados

| Ficheiro | Responsabilidade |
|---|---|
| `IncomingSmsReceiver.java` | Recebe broadcasts de SMS recebidos e encaminha-os ao processamento local. |
| `SmsSettings.java` | Lê, guarda e apresenta as configurações SMS. Internamente usa `JSONObject`; a fachada converte os dados antes de os expor ao JavaScript. |
| `SmsStore.java` | Armazena e consulta registos de SMS processados. |
| `SmsForwarder.java` | Coordena o envio dos eventos SMS para o destino configurado. |
| `SmsHttpDelivery.java` | Executa a entrega HTTP de eventos SMS. |
| `SmsHttpResult.java` | Modelo do resultado de uma chamada HTTP SMS. |
| `SmsDeliveryPolicy.java` | Valida e normaliza o destino de entrega SMS. |
| `SmsDeliveryJob.java` | Job Android para reexecutar/entregar SMS em segundo plano. |
| `SmsSecrets.java` | Protege/abre segredos usados na integração SMS. |
| `OutgoingSmsAgent.java` | Coordena trabalhos de SMS de saída. |
| `OutgoingSmsJob.java` | Job Android para processar SMS de saída. |
| `OutgoingSmsPolicy.java` | Regras para envio de SMS. |
| `OutgoingSmsStore.java` | Persistência/consulta de trabalhos de SMS de saída. |
| `OutgoingSmsStatusReceiver.java` | Recebe estados de entrega/envio de SMS. |

## Firebase, voz e recursos auxiliares

| Ficheiro | Responsabilidade |
|---|---|
| `LacosteFirebase.java` | Inicialização/configuração Firebase em runtime. |
| `LacostePushService.java` | Sincronização/coordenação do serviço de push. |
| `ReceiptSpeech.java` | Recursos de fala/voz relacionados com recibos. |
| `ReceiptSpeechPolicy.java` | Regras para decidir quando falar/ler recibos. |
| `ReceiptVoiceSettings.java` | Guarda as preferências de voz dos recibos. |
| `strings.xml` | Strings Android usadas pelos recursos nativos. |
| `ussd_accessibility_service.xml` | Metadados/configuração do serviço de Acessibilidade USSD. |
| `android/build.gradle` | Configura o módulo Android, source sets Java/Kotlin, SDK e dependências. |
| `android/consumer-rules.pro` | Preserva classes usadas pelo módulo e serviços, incluindo `UssdSession`, contra remoção/renomeação por R8. |

## Fluxos principais

### USSD manual

`app/(tabs)/operacoes.tsx` → `requireNativeModule('MozUssd')` → `MozUssdModule.kt` → `MozUssdFacade.startSession()` → `UssdSession.INSTANCE.start()` → discagem Android → `UssdAccessibilityService` → `UssdModalRecognizer` → `UssdSession.onPopup()` → `UssdStorage`.

### Consultar configuração da automação

`app/automation.tsx` / `app/orders.tsx` → `MozUssd.getRemoteConfig()` → `MozUssdModule.kt` → `MozUssdFacade.remoteConfig()` → `UssdRemoteAgent.config()` → mapa Java convertido pelo Expo para objeto JS.

### Automação remota pretendida (ainda não aprovada para produção)

API → endpoint pull/reserva → `ClientesMbAgent` → `UssdSession` → Acessibilidade → confirmação do resultado → endpoint result. O contrato real dos endpoints e os estados de reserva/conclusão têm de ser alinhados e testados antes de ativar.
