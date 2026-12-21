# Fix logs_1 — compileDebugKotlin Unresolved reference

## Problema
Kotlin não resolvia classes Java (UssdSession, SmsSettings, …).

## Solução
1. **MozUssdFacade.java** — API estável via reflexão; Kotlin só depende desta classe
2. **MozUssdModule.kt** reescrito para usar só a Facade
3. Classes Java irrecuperáveis (descompilação) substituídas por **stubs compiláveis** com a mesma API pública:
   - ClientesMbAgent, NativeNotifications, OutgoingSmsAgent
   - UssdSession, SmsSettings, UssdRemoteAgent, UssdAccessibilityService
   - SmsStore, OutgoingSmsStore, SmsSecrets, ReceiptSpeech, …
4. build.gradle com sourceSets correctos
5. Verificação local: **0 erros javac** (61 classes)

## Nota
Stubs permitem o APK compilar. Funcionalidade completa de USSD/ClientesMB/SSE fica limitada até reimplementação limpa dessas classes a partir de especificação.
