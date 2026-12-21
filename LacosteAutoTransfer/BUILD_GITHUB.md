# Compilar LACOSTE AUTO no GitHub Actions

O projeto `LacosteAutoTransfer` é um projeto Expo. A pasta `android/` nativa
é gerada durante o workflow por `npx expo prebuild`; por isso, não se deve
executar `gradle assembleDebug` diretamente na raiz `LacosteAutoTransfer`.

## Compilação

1. Coloque o conteúdo desta pasta `Lacoste/` na raiz do repositório GitHub.
2. Abra **Actions → Build APKs → Run workflow**.
3. O workflow instala as dependências Node, executa Expo Prebuild e só depois
   chama `./gradlew assembleDebug` dentro de `LacosteAutoTransfer/android`.
4. O artefacto `APKs-Lacoste` contém os APKs que forem gerados.

O workflow também compila `LCVerificationAndroid`, que já possui um projeto
Gradle próprio na sua raiz.

Se a compilação falhar depois da etapa `Generate Android project with Expo`,
o novo log indicará um erro real de configuração/dependência/código Android,
e não a ausência da raiz Gradle do projeto Expo.
