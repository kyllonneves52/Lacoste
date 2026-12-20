# Compilar LACOSTE AUTO (mobile) no GitHub Actions

## Estrutura no repo
```
repo/
  mobile/          <-- conteúdo deste pacote
  .github/workflows/android.yml
```

Se o teu repo já tem a pasta `mobile`, substitui-a por esta versão.

## Secrets (opcional)
Já vão defaults do projeto Lacoste Auto no Gradle. Se quiseres sobrescrever:
- EXPO_PUBLIC_API_URL
- LACOSTE_FIREBASE_API_KEY
- LACOSTE_FIREBASE_APP_ID
- LACOSTE_FIREBASE_PROJECT_ID
- LACOSTE_FIREBASE_SENDER_ID

## Como obter o APK
1. Push para GitHub
2. Actions → "Build LACOSTE AUTO Android" → Run workflow
3. Descarrega o artefacto `lacoste-auto-android-debug`

## FCM
Credenciais do projeto `lacoste-auto` (package `com.lacoste.auto`) estão embutidas como default no módulo nativo `mozussd`.
