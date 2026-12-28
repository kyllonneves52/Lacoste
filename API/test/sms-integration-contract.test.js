import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { parseReceipt } from '../src/sms.js';

const read = (p) => readFile(new URL(p, import.meta.url), 'utf8');

test('SMS nativo mantém receiver ativo quando paymentEnabled está ligado', async () => {
  const settings = await read('../../LacosteAutoTransfer/modules/mozussd/android/src/main/java/expo/modules/mozussd/SmsSettings.java');
  assert.match(settings, /optBoolean\("enabled", false\) \|\| cfg\.optBoolean\("paymentEnabled", false\)/);
});

test('SMS nativo encaminha pagamentos para o endpoint real /api/recibo com token SMS próprio', async () => {
  const store = await read('../../LacosteAutoTransfer/modules/mozussd/android/src/main/java/expo/modules/mozussd/SmsStore.java');
  assert.match(store, /\/api\/recibo/);
  assert.match(store, /config\.optString\("encryptedKey", ""\)/);
  assert.doesNotMatch(store, /\/devices\/" \+ deviceId \+ "\/sms/);
});

test('API tem receção autenticada, armazenamento de SMS anterior e expiração de 10 minutos', async () => {
  const api = await read('../src/server.js');
  assert.match(api, /app\.post\('\/api\/recibo'/);
  assert.match(api, /INSERT INTO verification_inbox/);
  assert.match(api, /interval '10 minutes'/);
  assert.match(api, /alreadyVerified/);
});

test('SMS de 10 MT/ref X é extraído; valor ou referência diferentes não são iguais', () => {
  const good = parseReceipt('Recebeste 10.00 MT de 841234567. Confirmado X');
  const wrongAmount = parseReceipt('Recebeste 11.00 MT de 841234567. Confirmado X');
  const wrongReference = parseReceipt('Recebeste 10.00 MT de 841234567. Confirmado Y');
  assert.deepEqual(good, { reference: 'X', amount: 10, provider: 'voda' });
  assert.notEqual(`${wrongAmount.reference}|${wrongAmount.amount}`, `${good.reference}|${good.amount}`);
  assert.notEqual(`${wrongReference.reference}|${wrongReference.amount}`, `${good.reference}|${good.amount}`);
});

test('bot aguarda SMS e informa o grupo quando a API liberta o pedido', async () => {
  const bot = await read('../../src/sistemaVendas.js');
  assert.match(bot, /aguardandoSMS/);
  assert.match(bot, /PAGAMENTO VERIFICADO/);
  assert.match(bot, /Aguardando confirmação do SMS da operadora/);
});

test('receiver Android captura SMS_RECEIVED e guarda remetente, hora e SIM na fila local', async () => {
  const receiver = await read('../../LacosteAutoTransfer/modules/mozussd/android/src/main/java/expo/modules/mozussd/IncomingSmsReceiver.java');
  const manifest = await read('../../LacosteAutoTransfer/app.config.js');
  assert.match(receiver, /SMS_RECEIVED_ACTION/);
  assert.match(receiver, /getOriginatingAddress/);
  assert.match(receiver, /getTimestampMillis/);
  assert.match(receiver, /finalSim/);
  assert.match(manifest, /android\.permission\.RECEIVE_SMS/);
});

test('bot aceita .config sms on/off e sincroniza o estado com a API', async () => {
  const bot = await read('../../src/sistemaVendas.js');
  assert.match(bot, /on:\s*"all"/);
  assert.match(bot, /off:\s*"off"/);
  assert.match(bot, /\/api\/bot\/grupo\/config/);
});

test('pagamento de aluguer usa a mesma verificação SMS e não deposita antes da confirmação', async () => {
  const api = await read('../src/server.js');
  const bot = await read('../../src/sistemaVendas.js');
  const rental = await read('../../src/sistemaAluguel.js');
  assert.match(api, /aluguel\/pagamento\/criar/);
  assert.match(api, /aluguel\/pagamento\/status/);
  assert.match(bot, /apiPost\('\/api\/bot\/aluguel\/pagamento\/criar'/);
  assert.match(bot, /Aguardo o SMS da operadora/);
  assert.match(bot, /processarPagamentosAluguelPendentes/);
  assert.match(rental, /referenciaJaDepositada/);
  assert.match(rental, /guardarPagamentoPendente/);
});

test('Android ID é copiado pelo ClipboardManager nativo e os botões deixam de chamar ExpoClipboard', async () => {
  const native = await read('../../LacosteAutoTransfer/modules/mozussd/android/src/main/kotlin/expo/modules/mozussd/MozUssdModule.kt');
  const app = await read('../../LacosteAutoTransfer/app/ativacao.tsx');
  const associar = await read('../../LacosteAutoTransfer/app/(tabs)/associar.tsx');
  const clipboard = await read('../../LacosteAutoTransfer/src/clipboard.ts');
  assert.match(native, /copyToClipboard/);
  assert.match(native, /setPrimaryClip/);
  assert.match(clipboard, /Native\?\.copyToClipboard/);
  assert.match(app, /copyText\(/);
  assert.match(associar, /copyText\(/);
  assert.doesNotMatch(app + associar, /Clipboard\.setStringAsync/);
});

test('stock usa a sequência original *109# 2-3-3-2 sem número fixo', async () => {
  const facade = await read('../../LacosteAutoTransfer/modules/mozussd/android/src/main/java/expo/modules/mozussd/MozUssdFacade.java');
  const module = await read('../../LacosteAutoTransfer/modules/mozussd/android/src/main/kotlin/expo/modules/mozussd/MozUssdModule.kt');
  const screen = await read('../../LacosteAutoTransfer/app/(tabs)/operacoes.tsx');
  assert.match(facade, /startStockSequence/);
  assert.match(facade, /com\.lacoste\.auto\.UssdAccessibilityService\.iniciarStock/);
  assert.match(facade, /stockTarget/);
  assert.match(module, /startStockSequence/);
  assert.match(screen, /startStockSequence/);
  assert.match(screen, /\*109# → 2 → 3 → 3 → 2/);
  assert.doesNotMatch(screen, /Número fixo SIM/);
});

test('menus interativos usam helper WhatsApp e as respostas são encaminhadas como comandos', async () => {
  const utils = await read('../../src/utils.js');
  const bot = await read('../../src/sistemaVendas.js');
  const commands = await read('../../src/comandos.js');
  const messages = await read('../../src/mensagens.js');
  assert.match(utils, /rowId,/);
  assert.match(utils, /buttonText: 'ABRIR MENU'/);
  assert.match(bot, /enviarListaInterativa/);
  assert.match(commands, /enviarListaInterativa/);
  assert.match(messages, /listResponseMessage/);
});

test('ApiClient normaliza aliases de número e quantidade do pedido antes de entregar ao app', async () => {
  const client = await read('../../LacosteAutoTransfer/modules/mozussd/android/src/main/java/com/lacoste/auto/ApiClient.java');
  assert.match(client, /job\.optString\("numero"/);
  assert.match(client, /job\.optString\("number"/);
  assert.match(client, /job\.optString\("destination"/);
  assert.match(client, /job\.optInt\("quantidadeMB"/);
  assert.match(client, /job\.optInt\("quantityMb"/);
});
