import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const server = fs.readFileSync(path.join(root, 'src/server.js'), 'utf8');
const migration = fs.readFileSync(path.join(root, 'migrations/006_execution_trace.sql'), 'utf8');

test('schema de rastreamento guarda eventos ligados a pedido e dispositivo', () => {
  assert.match(migration, /CREATE TABLE IF NOT EXISTS execution_logs/);
  assert.match(migration, /order_id UUID REFERENCES orders\(id\)/);
  assert.match(migration, /device_id TEXT REFERENCES devices\(id\)/);
  assert.match(migration, /stage TEXT NOT NULL/);
  assert.match(migration, /detail JSONB NOT NULL/);
});

test('API expõe escrita autenticada de eventos Android e consulta de logs do bot', () => {
  assert.match(server, /app\.post\('\/devices\/:deviceId\/trace',deviceScoped/);
  assert.match(server, /legacy\.post\('\/trace\/event'/);
  assert.match(server, /legacy\.post\('\/logs\/consulta'/);
  assert.match(server, /app\.post\('\/v1\/device\/logs',deviceScoped/);
});

test('resultado final e reserva Android são registados na linha do tempo', () => {
  assert.match(server, /ANDROID_JOB_DELIVERED/);
  assert.match(server, /TRANSFER_CONFIRMED/);
  assert.match(server, /TRANSFER_FAILED/);
  assert.match(server, /ORDER_STATUS_CHANGED/);
});
