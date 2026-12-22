# LACOSTE AUTO — aplicação Android

A configuração (nome, package, versão) permanece **LACOSTE AUTO**.

## UI original (Hermes) — carregamento automático

O plugin `withOriginalHermesBundle` está ativo.

Em **todo** `npx expo prebuild` e em **todo** build Gradle o ficheiro

```
assets/index.android.bundle.hermes
```

é copiado automaticamente para

```
android/app/src/main/assets/index.android.bundle
```

Assim a app carrega o layout visual completo original (o da segunda imagem + todos os ecrãs do APK antigo).

### Compilar

```bash
cd LacosteAutoTransfer
npm install --legacy-peer-deps
npx expo prebuild --platform android --no-install
cd android && ./gradlew assembleDebug
```

Não é preciso correr scripts extra. O Hermes original é injetado automaticamente.

### Ficheiro Hermes

- Localização: `assets/index.android.bundle.hermes`
- Contém a UI completa do Venda Auto (botões, temas, ecrãs)
- Não altera o nome da app nem o package (`com.lacoste.auto`)
