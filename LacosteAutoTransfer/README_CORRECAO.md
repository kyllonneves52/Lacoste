# LACOSTE AUTO — base de correção MozUssd

Esta entrega parte do `LacosteAutoTransfer.zip` original. Não incorpora o projeto `layout.zip` nem substitui o layout da aplicação.

## Correções nesta etapa

- Retirada a chamada reflexiva `Class.forName("expo.modules.mozussd.UssdSession")` do caminho principal de USSD; a fachada usa referência direta a `UssdSession.INSTANCE`.
- Adicionadas regras R8/ProGuard de preservação para `UssdSession` e classes relacionadas com a ponte Expo.
- `getRemoteConfig()` e `configureRemote()` passam a devolver mapas compatíveis com Expo Modules, nunca `JSONObject`.
- Configuração SMS também é convertida para mapas/listas antes de ser exposta ao JavaScript.
- Ecrã de automação fica pausado e informa claramente que o fluxo remoto ainda não está validado para produção.
- Incluído mapa de responsabilidades dos ficheiros e documento técnico com causas, correções e testes pendentes.

## Verificação estática

Executar na raiz do projeto:

```bash
bash scripts/verify-mozussd-source.sh
```

A verificação estática passou nesta entrega. Ainda não foi possível afirmar que o APK compila ou que o USSD funciona num telefone físico: o projeto Android é gerado pelo Expo Prebuild e precisa de build/dev build novo para incluir as classes nativas corrigidas.

## Build Android limpo

```bash
npm install --legacy-peer-deps
npx expo prebuild --clean --platform android
cd android
./gradlew assembleDebug
```

Instalar o APK recém-gerado. Um APK/dev build antigo não recebe alterações nativas só por atualizar os ficheiros Java/Kotlin.

## Documentação

- `docs/CORRECAO_ERROS_NATIVOS_E_ESTADO.md`
- `docs/MAPA_DE_ARQUIVOS_E_RESPONSABILIDADES.md`
