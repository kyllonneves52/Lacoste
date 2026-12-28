import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

const cwd = path.resolve(process.cwd());
const root = path.basename(cwd) === 'API' ? path.resolve(cwd, '..') : cwd;
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');

test('SMS default, stored settings and SSE all use FI19 Lacoste API', () => {
  const policy = read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/expo/modules/mozussd/SmsDeliveryPolicy.java');
  const settings = read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/expo/modules/mozussd/SmsSettings.java');
  const sse = read('LacosteAutoTransfer/modules/mozussd/android/src/main/kotlin/expo/modules/mozussd/NativeNotifications.kt');
  assert.ok(policy.includes('http://fi19.bot-hosting.cloud:25544') && policy.includes('/api/recibo'));
  assert.match(settings, /cur\.put\("url", SmsDeliveryPolicy\.DEFAULT_URL\)/);
  assert.match(settings, /cfg\.put\("url", SmsDeliveryPolicy\.DEFAULT_URL\)/);
  assert.match(sse, /http:\/\/fi19\.bot-hosting\.cloud:25544\/api\/mobile\/sse/);
  assert.match(policy, /DEFAULT_URL = API_BASE \+ \"\/api\/recibo\"/);
  assert.doesNotMatch(sse, /automacao\.mozchats\.com/);
});

test('STOCK is handled by the registered com.lacoste accessibility service and MonitorService', () => {
  const service = read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/com/lacoste/auto/UssdAccessibilityService.java');
  const monitor = read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/com/lacoste/auto/MonitorService.java');
  const plugin = read('LacosteAutoTransfer/plugins/withMozUssdAndroid.js');
  assert.match(service, /iniciarStock\(Context ctx, int repetitions/);
  assert.match(service, /new String\[\]\{\"2\", \"3\", \"3\", \"2\"\}/);
  assert.match(service, /processarEcraStock/);
  assert.match(monitor, /processarPedidoStock/);
  assert.match(plugin, /com\.lacoste\.auto\.UssdAccessibilityService/);
});

test('secondary UssdRemoteAgent no longer consumes the order queue', () => {
  const agent = read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/expo/modules/mozussd/UssdRemoteAgent.java');
  assert.doesNotMatch(agent, /LacosteOrderExecutor\.INSTANCE\.tick\(/);
  assert.match(agent, /LacosteOrderExecutor\.INSTANCE\.pause/);
});

test('FCM token retrieval is single-flight and backs off after FIS auth errors', () => {
  const fcm = read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/expo/modules/mozussd/LacostePushService.java');
  const api = read('LacosteAutoTransfer/modules/mozussd/android/src/main/java/com/lacoste/auto/ApiClient.java');
  assert.match(fcm, /AtomicBoolean SYNCING/);
  assert.match(fcm, /nextSyncAt/);
  assert.match(fcm, /FIS_AUTH_ERROR/);
  assert.match(api, /LacostePushService\.sync/);
  const syncMethod = api.slice(api.indexOf('public static void sincronizarFcmAgora'), api.indexOf('public static void registarTokenPush'));
  assert.match(syncMethod, /LacostePushService\.sync/);
  assert.doesNotMatch(syncMethod, /FirebaseMessaging\.getInstance\(\)\.getToken/);
});

test('payment reference is marked used only after order creation; pending number survives API failure', () => {
  const bot = read('src/sistemaVendas.js');
  const create = bot.indexOf('const pedido =\n                await criarPedidoServidor');
  const mark = bot.indexOf("estado: 'usado'", create);
  assert.ok(create >= 0 && mark > create);
  assert.match(bot, /O pagamento continua guardado e o número não foi descartado/);
});

test('comprovativo repetido com a mesma referência não soma duas vezes nem consome outros pagamentos pendentes', () => {
  const bot = read('src/sistemaVendas.js');
  assert.match(bot, /itemAnteriorMesmaRef = refAtualKey/);
  assert.match(bot, /Só agrupar quando o valor individual não tem pacote configurado/);
  assert.match(bot, /const restantes = itensAnteriores\.filter/);
  assert.match(bot, /new Set\(itensPagamento/);
});
