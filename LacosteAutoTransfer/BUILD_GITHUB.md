# Compilar VENDA AUTO no GitHub Actions

O projeto mãe é Expo SDK 54 / React Native. A pasta `android/` é gerada pelo Expo Prebuild. O novo painel HTML é a primeira tela (`app/index.tsx`) e não deve ser substituído pelo bundle Hermes antigo.

## Build

1. Coloque o conteúdo da pasta `LacosteAutoTransfer` na raiz do repositório GitHub.
2. Abra **Actions → Build VENDA AUTO Android → Run workflow**.
3. O workflow instala Node dependencies, executa `expo prebuild`, valida API/bot e compila `assembleDebug` com Java 17.
4. O APK fica no artefacto `VENDA-AUTO-debug-apk`.

## Build manual

```bash
npm install --legacy-peer-deps
npx expo prebuild --platform android --no-install
cd android && ./gradlew assembleDebug
```

Não execute `scripts/use-original-bundle.sh` nem o plugin antigo `withOriginalHermesBundle`: o bundle Hermes antigo contém a interface anterior e substituiria o novo INDEX. O ficheiro Hermes permanece no projeto apenas como cópia de recuperação.
