# Fix para logs_17 (compileDebugKotlin FAILED)

## Erros do log
Kotlin: Unresolved reference UssdSession, AutomationService, SmsSettings, SmsStore, SmsHttpResult, etc.

## Causa real
1. Dependência circular Java↔Kotlin (`SmsForwarder` em Kotlin, chamado a partir de Java)
2. Resíduos de descompilação que impediam o javac de produzir classes visíveis ao kotlinc
3. Constantes mal mapeadas (`DataPersistorKt.EXPIRE_KEY`)
4. `PackageFlowPolicy` com `findAll`/`replace` inválidos
5. `SmsDeliveryPolicy` sem `DEFAULT_URL`/`destination`
6. `build.gradle` com sourceSets misturados

## Correções
- SmsForwarder portado para Java (Kotlin removido)
- PackageFlowPolicy, ClientesMbAgent.request, build.gradle
- DEFAULT_URL, destination, DataPersistorKt → "expire"
- ReceiptVoiceSettings r4, SmsDeliveryJob Runnable
