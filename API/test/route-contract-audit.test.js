import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'../..');
const bot=fs.readFileSync(path.join(root,'src/sistemaVendas.js'),'utf8');
const apiClient=fs.readFileSync(path.join(root,'LacosteAutoTransfer/src/api.ts'),'utf8');
const server=fs.readFileSync(path.join(root,'API/src/server.js'),'utf8');
const native=fs.readFileSync(path.join(root,'LacosteAutoTransfer/modules/mozussd/android/src/main/java/com/lacoste/auto/ApiClient.java'),'utf8');

test('rotas usadas pelo bot existem na API Express',()=>{
  const routes=[...new Set(bot.match(/['\"]\/api\/bot\/[^'\"]+/g)||[])].map(x=>x.slice(1));
  const missing=routes.filter(route=>{const suffix=route.replace(/^\/api\/bot/,'');return !server.includes(`legacy.post('${suffix}'`)&&!server.includes(`legacy.get('${suffix}'`)&&!server.includes(`'${route}'`);});
  assert.deepEqual(missing,[]);
});

test('rotas de polling e resultado do app apontam para o agente remoto real',()=>{
  assert.match(apiClient,/request\(`\/devices\/\$\{encodeURIComponent\(c\.id\)\}\/pull`, 'POST'/);
  assert.match(apiClient,/request\(`\/devices\/\$\{encodeURIComponent\(c\.id\)\}\/result`, 'POST'/);
  assert.match(server,/app\.post\('\/devices\/:deviceId\/pull',deviceScoped/);
  assert.match(server,/app\.post\('\/devices\/:deviceId\/result',deviceScoped/);
});

test('rotas chamadas pelo cliente nativo de Android existem ou têm endpoint explícito',()=>{
  assert.match(server,/app\.post\('\/autosistema\/dispositivo\/command-result', deviceScoped/);
  for(const route of ['/v1/device/register','/autosistema/dispositivo/push','/v1/device/fcm','/v1/device/profile','/devices/:deviceId/pull','/autosistema/pedido/concluir','/autosistema/pedido/falhou','/autosistema/dispositivo/heartbeat']) assert.ok(server.includes(route),`missing ${route}`);
});

test('SMS app e fila têm rotas reais e os erros identificam o caminho',()=>{
  for(const route of ["/v1/device/sms/register","/v1/device/payment-queue","/v1/device/receipts/:reference","/api/recibo"]) assert.ok(server.includes(route),`missing ${route}`);
  assert.match(apiClient,/rota: \$\{method\} \$\{path\}/);
});

test('comando .automação com acento é normalizado para automacao',()=>{
  assert.ok(bot.includes(".normalize('NFD')"));
  assert.ok(bot.includes(".replace(/[\\u0300-\\u036f]/g, '')"));
});
