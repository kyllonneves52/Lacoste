import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const read = (p) => fs.readFile(path.join(root, p), 'utf8');

test('sistemaVendas define from a partir do contexto antes de tratar comprovativos', async () => {
  const s = await read('src/sistemaVendas.js');
  assert.match(s, /const from = String\(data\?\.from \|\| data\?\.chat/);
  assert.match(s, /grupo está configurado para \*ALUGUER\*/);
});

test('pedidos são consultados apenas dentro do app, diretamente na API, com filtros e atualização automática', async () => {
  const bot = await read('src/sistemaVendas.js');
  const commands = await read('src/comandos.js');
  const screen = await read('LacosteAutoTransfer/app/(tabs)/pedidos.tsx');
  const apiClient = await read('LacosteAutoTransfer/src/api.ts');
  const api = await read('API/src/server.js');
  assert.doesNotMatch(bot, /comando\s*===\s*[\"']pedidos[\"']/);
  assert.doesNotMatch(commands, /\.pedidos/);
  assert.match(screen, /api\.orders\(\)/);
  assert.match(screen, /setInterval\(\(\) => carregar\(true\), 20000\)/);
  assert.match(screen, /'Pendentes'.*'Em Andamento'.*'Concluídos'.*'Falhados'.*'Cancelados'/s);
  assert.match(apiClient, /request\(`\/v1\/device\/orders\?device_id=/);
  assert.match(api, /app\.get\('\/v1\/device\/orders',deviceScoped/);
});

test('Firebase default é inicializado antes de pedir FCM token no ApiClient', async () => {
  const s = await read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/com/lacoste/auto/ApiClient.java');
  assert.match(s, /FirebaseConfig\.inicializar\(ctx\.getApplicationContext\(\)\)/);
});

test('pagamentos e SMS usam as rotas reais da API, não os stubs nativos', async () => {
  const pay = await read('LacosteAutoTransfer/app/(tabs)/pagamentos.tsx');
  const sms = await read('LacosteAutoTransfer/app/(tabs)/sms.tsx');
  assert.match(pay, /api\.registerSmsDevice\(\)/);
  assert.match(pay, /Authorization: `Bearer \$\{token\}`/);
  assert.match(pay, /api\.searchReceipt\(/);
  assert.match(sms, /api\.searchReceipt\(/);
  assert.match(sms, /Authorization: `Bearer \$\{token\}`/);
  assert.doesNotMatch(sms, /if \(!Native\?\.searchReceiptById\)/);
});

test('token de ativação emitido para associação e aprovação começa pelo Android ID', async () => {
  const api = await read('API/src/server.js');
  assert.match(api, /const token=`\$\{deviceId\}-\$\{crypto\.randomBytes\(24\)/);
  assert.match(api, /const token=`\$\{String\(r\.android_id\)\}-\$\{crypto\.randomBytes\(24\)/);
});

test('ecrãs SMS e Pagamentos não silenciam falhas de funções nativas e logs copiam JSON pelo ClipboardManager', async () => {
  const pay = await read('LacosteAutoTransfer/app/(tabs)/pagamentos.tsx');
  const sms = await read('LacosteAutoTransfer/app/(tabs)/sms.tsx');
  const logs = await read('LacosteAutoTransfer/app/(tabs)/logs.tsx');
  assert.match(pay, /function nativeCall\(name: string/);
  assert.match(pay, /nativeCall\('configureSms'/);
  assert.match(pay, /nativeCall\('kickSmsQueue'/);
  assert.match(sms, /function nativeCall\(name: string/);
  assert.match(sms, /nativeCall\('configureSms'/);
  assert.match(sms, /nativeCall\('kickSmsQueue'/);
  assert.match(logs, /import \{ copyText \} from '\.\.\/\.\.\/src\/clipboard'/);
  assert.match(logs, /await copyText\(String\(text \|\| ''\)\)/);
  assert.doesNotMatch(pay, /import \{ API_BASE_URL \} from '\.\.\/\.\.\/src\/api'/);
});

test('dashboard, lucros e notificações usam o esquema de autenticação exigido por deviceScoped', async () => {
  const dashboard = await read('LacosteAutoTransfer/app/(tabs)/index.tsx');
  const prices = await read('LacosteAutoTransfer/app/(tabs)/precos.tsx');
  const notices = await read('LacosteAutoTransfer/app/(tabs)/notificacoes.tsx');
  for (const source of [dashboard, prices, notices]) {
    assert.match(source, /Authorization: `Bearer \$\{token/);
    assert.doesNotMatch(source, /'x-app-token'/);
  }
});
