#!/bin/bash
# Backup manual (o plugin já faz isto automaticamente no prebuild)
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SRC="$ROOT/assets/index.android.bundle.hermes"
ANDROID_ASSETS="$ROOT/android/app/src/main/assets"
if [ ! -f "$SRC" ]; then echo "ERRO: $SRC não encontrado"; exit 1; fi
if [ ! -d "$ROOT/android" ]; then echo "Execute primeiro: npx expo prebuild --platform android"; exit 1; fi
mkdir -p "$ANDROID_ASSETS"
cp -f "$SRC" "$ANDROID_ASSETS/index.android.bundle"
echo "✓ Bundle Hermes original copiado manualmente."
