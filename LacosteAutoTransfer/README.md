# LACOSTE AUTO — aplicação Android

A aplicação comunica com a API PostgreSQL central através de `src/api.ts`.

## Configuração
1. Iniciar a API e aplicar `api/migrations/001_init.sql` (migração automática no arranque).
2. Definir `DEVICE_TOKEN` no servidor.
3. Na app abrir Configurações e preencher URL pública da API, ID único do Android e o mesmo token DEVICE.
4. Guardar/registar. A app chama `/health` e `/v1/device/register`.

## Rotas integradas
`GET /health`, `POST /v1/device/register`, `POST /v1/device/heartbeat`, `GET /v1/device/profile`, `GET /v1/device/orders`, `GET /v1/tasks/next`, `POST /v1/tasks/:id/result`, `GET /v1/device/history/:phone`.

A app está ligada à API para registo, heartbeat, perfil, fila e histórico. A execução USSD real não é simulada: ainda requer ligar e testar o bridge nativo Android antes de aceitar uma tarefa para transferência.

## Integrações nativas adicionais
- **SMS nativo LACOSTE AUTO** configura `configureSms` e encaminha SMS recebidos para `/api/recibo`.
- **Automação USSD** configura `configureRemote`; o agente nativo usa `/devices/:deviceId/pull` e `/devices/:deviceId/result`.
- A execução remota exige que o administrador configure o código USSD e os passos reais por grupo. Sem configuração, a API não entrega a tarefa ao SIM.


## APK de instalação
Usa o workflow `Build LACOSTE AUTO - Release APK` e instala apenas o artifact
Release. Não uses `assembleDebug` para gerar a APK que será instalada
normalmente: a variante Debug pode depender do Metro (porta 8081).
A build configurada é ARM64 e otimizada para reduzir o tamanho.
