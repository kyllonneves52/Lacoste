# Auditoria estática completa — LACOSTE AUTO

## Causa raiz

Código Java descompilado a partir de Kotlin (módulo `mozussd`). O descompilador gerou:
- Métodos sintéticos `$default` invocados incorrectamente
- Referências a APIs internas do Kotlin stdlib (`StringsKt.*$default`, `Regex.findAll$default`)
- Constantes de string mapeadas para classes inexistentes (`PermissionsResponse`, `ImagesContract`)
- `Object[] x = 0` (bug clássico do descompilador)
- `throw th` fora de scope
- Blocos lambda incompletos e chaves desequilibradas (corrigidos em passes anteriores)

## Linguagem

**Mantida: Java + Kotlin + Expo Modules (Android).**  
Adequada ao domínio (USSD, AccessibilityService, SMS, FCM). Não há limitação estrutural da linguagem — apenas artefactos de descompilação.

## Relatório por ficheiro

### Módulo mozussd (crítico)

| Ficheiro | Problemas encontrados | Correção |
|----------|----------------------|----------|
| `MozUssdModuleKt.java` | `Object[] = 0`; construtor UssdStep inválido | Reescrito `parseSteps` limpo |
| `OutgoingSmsPolicy.java` | Lambda residual; chaves partidas | Reescrito completo |
| `SmsDeliveryPolicy.java` | Lambda residual; excepções checked | Reescrito completo |
| `ReceiptSpeech.java` | Lambda residual; chaves; MessageDigest checked | Bloco removido; try/catch; toHex |
| `PackageFlowPolicy.java` | `Regex.findAll$default`, `replace$default` | Substituído por API pública `.findAll()` / `.replace()` |
| `AutomationService.java` | `SmsForwarder.kick$default` | `SmsForwarder.INSTANCE.kick(ctx, null)` |
| `SmsSettings.java` | `kick$default` | Idem |
| `ClientesMbAgent.java` | `throw th` fora de scope | `RuntimeException` |
| `NativeNotifications.java` | `throw th`; `startsWith$default` | Corrigido |
| `UssdTestActivity.java` | `joinToString$default` | `TextUtils.join` |
| Vários (11 ficheiros) | `PermissionsResponse.STATUS_KEY`, `ImagesContract.URL` | Literais `"status"` / `"url"` |

### LCVerificationAndroid

| Ficheiro | Problemas | Correção |
|----------|-----------|----------|
| `VerificationApi.java` | Métodos Store incorrectos após rewrite | `setToken` / `setMbAndroidId` alinhados |
| `ic_launcher.png` | 1254×1254 em hdpi | 72×72 |

### Ficheiros com `$default` legítimos (mantidos)

Sintéticos **definidos** no mesmo ficheiro Java (padrão Kotlin data class / default args) — válidos:
`UssdSession`, `UssdStep`, `ReceiptSpeech`, `OutgoingSmsStore`, `UssdRemoteAgent`, `UssdAccessibilityService`, `ClientesMbAgent`, etc.

### Kotlin (mantido)

- `MozUssdModule.kt` — módulo Expo correcto
- `SmsForwarder.kt` — object com `kick(context, done = null)`

## Como compilar

```bash
cd LacosteAutoTransfer
npm install --legacy-peer-deps
npx expo prebuild --platform android --no-install
cp android-config/google-services.json android/app/
cd android && ./gradlew assembleDebug --stacktrace
```

Requer ≥ 8 GB RAM. Ou use GitHub Actions (`.github/workflows/android.yml`).
