# LACOSTE AUTO

Configuração (nome/package) mantida. UI visual baseada no layout original do Hermes (Venda Auto).

## Ecrãs principais (tabs)
- Painel
- Operações (USSD, permissões, testes, SMS) — botões ligados ao módulo nativo `MozUssd`
- Configurações (API, token, automação)
- Preços
- Sobre

## Botões ligados a funções reais
| Botão | Função |
|-------|--------|
| CONCEDER PERMISSÕES | `Linking.openSettings` / openAppSettings |
| ABRIR ACESSIBILIDADE | `Native.openAccessibilitySettings` |
| EXECUTAR USSD | `Native.startSession` |
| PROCESSAR FILA SMS | `Native.kickSmsQueue` |
| GUARDAR CONFIG | AsyncStorage + `Native.configureRemote` + API |
| TESTAR LIGAÇÃO | `api.health` |
| DIAGNÓSTICO | `Native.getDiagnostics` |
| SMS nativo / Automação | rotas `app/sms.tsx` e `app/automation.tsx` |

## Compilar
```bash
npm install --legacy-peer-deps
npx expo prebuild --platform android --no-install
cd android && ./gradlew assembleDebug
```
O plugin `withOriginalHermesBundle` continua a tentar injetar o bytecode original em builds nativos.
