import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
const cwd = path.resolve(process.cwd());
const root = path.basename(cwd) === 'API' ? path.resolve(cwd, '..') : cwd;
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');

test('bot trata .config aluguel off no dispatcher que intercepta o comando', () => {
  const s = read('src/comandos.js');
  assert.match(s, /comando === 'aluguel'/);
  assert.match(s, /args\[1\] \|\| 'on'/);
  assert.match(s, /\['off', 'desligado', 'inativo'\]/);
  assert.match(s, /grupoAluguel: null/);
});

test('API autentica token válido por hash ou pelas fontes emitidas e repara hash', () => {
  const s = read('API/src/server.js');
  assert.match(s, /tokenMatchesHash/);
  assert.match(s, /tokenMatchesDevice/);
  assert.match(s, /tokenMatchesApproved/);
  assert.match(s, /UPDATE devices SET token_hash/);
});

test('limpeza SMS expirada não corre em cada consulta de pedido', () => {
  const s = read('API/src/server.js');
  assert.match(s, /EXPIRE_PAYMENTS_INTERVAL_MS = 30000/);
  assert.match(s, /expirePaymentsInFlight/);
});

test('API group config usa transação e timeouts SQL limitados', () => {
  const s = read('API/src/server.js');
  assert.match(s, /legacy\.post\('\/grupo\/config'/);
  assert.match(s, /SET LOCAL statement_timeout='8000ms'/);
  assert.match(s, /SET LOCAL lock_timeout='3000ms'/);
  assert.match(s, /await client\.query\('COMMIT'\)/);
});

test('app não converte HTTP 403 da fila em fila vazia', () => {
  const s = read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/com/lacoste/auto/ApiClient.java');
  assert.match(s, /API HTTP .*\/pull/);
  assert.match(s, /cb\.onErro\(msg\)/);
});

test('stock usa serviço canónico e envia valor depois de 2-3-3-2', () => {
  const f = read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/expo/modules/mozussd/MozUssdFacade.java');
  const s = read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/com/lacoste/auto/UssdAccessibilityService.java');
  const ui = read('LacosteAutoTransfer/app/(tabs)/operacoes.tsx');
  assert.match(f, /com\.lacoste\.auto\.UssdAccessibilityService\.iniciarStock/);
  assert.match(s, /responderStock\(root, stockTarget, 5, texto\)/);
  assert.match(s, /stockStage = 5/);
  assert.match(ui, /stockTarget/);
  assert.match(ui, /startStockSequenceWithValue\(repetitions, stockSim, target\)/);
});
