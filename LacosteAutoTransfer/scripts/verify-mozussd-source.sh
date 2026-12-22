#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
JAVA="$ROOT/modules/mozussd/android/src/main/java/expo/modules/mozussd"
KOTLIN="$ROOT/modules/mozussd/android/src/main/kotlin/expo/modules/mozussd"

[[ -f "$JAVA/UssdSession.java" ]] || { echo 'ERRO: UssdSession.java ausente'; exit 1; }
grep -q '^package expo.modules.mozussd;' "$JAVA/UssdSession.java" || { echo 'ERRO: package incorreto em UssdSession.java'; exit 1; }
grep -q 'public static final UssdSession INSTANCE' "$JAVA/UssdSession.java" || { echo 'ERRO: singleton UssdSession.INSTANCE ausente'; exit 1; }
grep -q 'UssdSession.INSTANCE.start' "$JAVA/MozUssdFacade.java" || { echo 'ERRO: startSession ainda não liga diretamente a UssdSession'; exit 1; }
grep -q 'consumerProguardFiles' "$ROOT/modules/mozussd/android/build.gradle" || { echo 'ERRO: consumer rules não declaradas'; exit 1; }
grep -q 'UssdSession' "$ROOT/modules/mozussd/android/consumer-rules.pro" || { echo 'ERRO: keep rule UssdSession ausente'; exit 1; }
grep -q 'expo.modules.mozussd.MozUssdModule' "$ROOT/modules/mozussd/expo-module.config.json" || { echo 'ERRO: registo Expo do módulo ausente'; exit 1; }

if grep -Eq 'public static (Object|JSONObject|org\.json\.JSONObject) (remoteConfig|smsConfig|configureRemote|configureSms)' "$JAVA/MozUssdFacade.java"; then
  echo 'ERRO: método público de configuração ainda expõe tipo JSON/Object não tipado'; exit 1
fi

echo 'OK: estrutura-fonte MozUssd, referência direta UssdSession, registo Expo e keep rules verificados.'
echo 'NOTA: isto é uma verificação estática; não substitui Gradle, APK nem teste físico.'
