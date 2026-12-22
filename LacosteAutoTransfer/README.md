# VENDA AUTO / LACOSTE AUTO — projeto integrado

Esta é a base de desenvolvimento do projeto mãe Expo/React Native. A primeira tela é o novo `INDEX` HTML dentro de um React Native WebView com ponte assíncrona para o módulo nativo `MozUssd`.

## Estrutura

- `app/index.tsx` — WebView principal e bridge de ações.
- `assets/index-source.html` — HTML de referência integrado.
- `src/indexHtml.ts` — HTML empacotado para abrir imediatamente no Android.
- `src/api.ts` — cliente da API PostgreSQL.
- `modules/mozussd/` — motor nativo USSD, SMS, automação, acessibilidade e serviços.
- `api/` — API Express/PostgreSQL, migrations e compatibilidade bot.
- `bot/` — bot WhatsApp e `sistemaVendas.js`.
- `docs/INTEGRACAO_VENDA_AUTO_INDEX_E_FLUXOS.md` — mapa de botões, arquivos e fluxos.

## Configuração da API

O endereço base é guardado na página **Licença**. Introduz o endereço HTTPS da API (ex.: raiz do servidor, sem `/api/recibo`). O app regista o Android ID, o gestor executa `.associardispositivo ANDROID_ID 7` no grupo e o token devolvido pelo bot é colado no campo de ativação.

No servidor, configura as variáveis de `api/.env.example`. No bot, configura `LACOSTE_API_URL` e `LACOSTE_API_TOKEN` com a raiz da API e o mesmo valor de `BOT_TOKEN`.

## Build Android

```bash
npm install --legacy-peer-deps
npx expo prebuild --platform android --no-install
cd android
./gradlew assembleDebug
```

Também existe workflow GitHub Actions em `.github/workflows/build-venda-auto.yml` (Java 17 / Node 20).

## Verificações

```bash
bash scripts/verify-mozussd-source.sh
cd api && npm test
cd ../bot && npm run check
```

A validação estática não substitui compilação Gradle nem testes físicos. Confirmar USSD nos SIM reais, SMS com token válido, acessibilidade e FCM num dispositivo Android antes de usar em produção.
