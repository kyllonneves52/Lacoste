# Correções aplicadas — LACOSTE AUTO

## Causa raiz da falha de compilação

O módulo nativo `mozussd` contém código Java **descompilado a partir de bytecode Kotlin**.
O descompilador deixou resíduos de APIs internas do Kotlin (`joinToString$default`, lambdas
sintéticas, `PermissionsResponse.STATUS_KEY` mapeado incorrectamente, blocos com chaves
desequilibradas). Esses resíduos quebravam o `javac`/`kotlinc` no GitHub Actions.

## Ficheiros corrigidos

1. **OutgoingSmsPolicy.java** — reescrito: removido lixo de `joinToString`/lambda; método `hash` e `toHex` limpos.
2. **SmsDeliveryPolicy.java** — reescrito: `fingerprint`, `normalizeUrl`, `safeRedirect`, `retryDelay` limpos; excepções checked tratadas.
3. **ReceiptSpeech.java** — removido bloco residual de lambda após `toHex(digest)`; `MessageDigest` envolvido em try/catch; helper `toHex` garantido; equilíbrio de chaves restaurado.
4. **Vários .java** — `PermissionsResponse.STATUS_KEY` → `"status"`; `ImagesContract.URL` → `"url"` (constantes de string mal mapeadas pelo descompilador).
5. **ic_launcher.png** (LCVerification) — redimensionado 1254×1254 → 72×72.

## Linguagem

Java/Kotlin + Expo Modules permanece adequado: o domínio (USSD, SMS, AccessibilityService, FCM)
exige Android nativo. Migrar para outra linguagem não resolveria os erros de descompilação.

## Como compilar (máquina com ≥8 GB RAM)

```bash
cd LacosteAutoTransfer
npm install --legacy-peer-deps
npx expo prebuild --platform android --no-install
cp android-config/google-services.json android/app/
cd android && ./gradlew assembleDebug --stacktrace
```

Ou use o workflow GitHub Actions em `.github/workflows/android.yml`.

## Nota

Não foi possível validar BUILD SUCCESSFUL neste ambiente (1,2 GB RAM). As correcções
eliminam os erros estruturais identificados nos logs fornecidos.
