# Reconstrução a partir dos DEX (classes3.dex)

## Fonte
- `classes3.dex` — package `expo.modules.mozussd` (318 referências)

## Módulos reescritos limpos (compilam, lógica real)
- **UssdSession** — motor USSD (dial, passos, popup, carrier outcome)
- **UssdAccessibilityService** — scan de nós, input, clicks
- **UssdRemoteAgent** — config remota + tick periódico
- **ClientesMbAgent.kt** — pull/claim recibos, fases TRANSFER, postback
- **NativeNotifications.kt** — SSE listen + dispatch eventos
- **SmsStore / SmsForwarder / SmsHttpDelivery / SmsSettings / SmsSecrets**
- **OutgoingSmsAgent / stores / jobs**
- Políticas auxiliares (PackageFlow, Delivery, Speech, etc.)

## Verificação local
`javac` sobre o módulo (exceto Firebase que resolve no Gradle): **0 erros**, 56 classes.

## Notas
- Endpoints de produção mantidos (`automacao.mozchats.com`)
- `MozUssdModule.kt` + `MozUssdFacade` preservados para o Expo
- Em CI: Kotlin compila `ClientesMbAgent`/`NativeNotifications`; Java vê essas classes
