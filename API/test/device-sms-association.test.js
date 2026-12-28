import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const api = fs.readFileSync(path.join(root, 'API/src/server.js'), 'utf8');
const bot = fs.readFileSync(path.join(root, 'src/comandos.js'), 'utf8');
const sales = fs.readFileSync(path.join(root, 'src/sistemaVendas.js'), 'utf8');
const smsScreen = fs.readFileSync(path.join(root, 'LacosteAutoTransfer/app/(tabs)/sms.tsx'), 'utf8');
test('associardispositivo regista também SMS_DEVICE com o mesmo ID e token', () => {
  assert.match(api, /sameDeviceSmsId='SMS-'\+deviceId/);
  assert.match(api, /INSERT INTO sms_devices\(id,device_id,token,mb_android_id,status,last_seen\)/);
  assert.match(api, /smsDeviceBound:true/);
});
test('.associarsms tem comando bot, endpoint autenticado e consulta da associação', () => {
  assert.match(bot, /if \(comando === 'associarsms'\)/);
  assert.match(sales, /apiPost\('\/api\/bot\/grupo\/dispositivo\/associarsms'/);
  assert.match(api, /legacy\.post\('\/grupo\/dispositivo\/associarsms'/);
  assert.match(api, /legacy\.post\('\/grupo\/dispositivo\/associarsms\/status'/);
});
test('o verificador SMS é ligado ao MB Android ID A, não ao próprio B', () => {
  assert.match(api, /VALUES\(\$1,\$2,\$3,\$4,'active',now\(\)\)/);
  assert.match(api, /\[smsDeviceKey,sms\.rows\[0\]\.id,hash,mb\.rows\[0\]\.id\]/);
  assert.match(api, /device_role=CASE WHEN id=\$4 THEN 'transfer' ELSE 'sms' END/);
});
test('o app aceita o token partilhado no celular verificador sem criar associação SMS concorrente', () => {
  assert.match(smsScreen, /GUARDAR TOKEN SMS NESTE CELULAR/);
  assert.match(smsScreen, /apiKey: smsToken\.trim\(\)/);
  assert.doesNotMatch(smsScreen, /api\.registerSmsDevice\(\)/);
});
