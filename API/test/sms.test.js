import test from 'node:test';
import assert from 'node:assert/strict';
import {
  normProvider, parseReceipt, incomingSms,
  parseOutgoingReceipt, detectOutgoingPaymentProvider,
  extractIncomingPaymentId, extractPayerNumber, matchesPayment
} from '../src/sms.js';

test('normaliza operadores SMS', () => {
  assert.equal(normProvider('Vodacom'), 'voda');
  assert.equal(normProvider('e-mola'), 'emola');
  assert.equal(normProvider('todos'), 'todos');
  assert.equal(normProvider('off'), 'off');
});

test('aceita SMS de recebimento M-Pesa com referência e montante', () => {
  assert.deepEqual(parseReceipt('Recebeste 100.00 MT de 841234567. Confirmado ABC123'), {
    reference: 'ABC123', amount: 100, provider: 'voda'
  });
});

test('aceita variantes e-Mola de ID de transação', () => {
  for (const phrase of ['ID da transacao EM123456', 'ID da transação EM123456', 'ID da transaccao EM123456', 'ID da transacção EM123456']) {
    const parsed = parseReceipt(`Recebeste 50.00 MT. ${phrase}`);
    assert.deepEqual(parsed, { reference: 'EM123456', amount: 50, provider: 'emola' });
  }
});

test('aceita identificadores alternativos conhecidos', () => {
  assert.equal(extractIncomingPaymentId('Recebeste 20 MT. Ref: PP123456.1234.ABC'), 'PP123456.1234.ABC');
  assert.equal(extractIncomingPaymentId('Recebeste 20 MT. Transaction ID: CI123456.1234.XYZ'), 'CI123456.1234.XYZ');
});

test('separa comprovativo de saída do SMS de entrada', () => {
  const outgoing = 'Confirmado DLQ2R3CZJI. Transferiste 10.00MT e a taxa foi de 0.00MT para 258846019672 - Mauro aos 26/12/26 as 6:17 PM.';
  assert.equal(incomingSms(outgoing), false);
  assert.equal(parseReceipt(outgoing), null);
  assert.deepEqual(parseOutgoingReceipt(outgoing), { reference: 'DLQ2R3CZJI', amount: 10, provider: 'voda' });
  assert.equal(detectOutgoingPaymentProvider(outgoing), 'voda');
});

test('rejeita recebimento sem referência ou operador', () => {
  assert.equal(parseReceipt('Recebeste 100.00 MT'), null);
});


test('cenário de 10 MT: extrai referência e valor exatos do SMS de recebimento', () => {
  assert.deepEqual(parseReceipt('Recebeste 10.00 MT de 841234567. Confirmado X'), {
    reference: 'X', amount: 10, provider: 'voda'
  });
});

test('valor e referência diferentes continuam diferentes e não podem casar por igualdade', () => {
  const expected = { reference: 'X', amount: 10 };
  const wrongAmount = parseReceipt('Recebeste 11.00 MT de 841234567. Confirmado X');
  const wrongReference = parseReceipt('Recebeste 10.00 MT de 841234567. Confirmado Y');
  assert.equal(wrongAmount.amount === expected.amount && wrongAmount.reference === expected.reference, false);
  assert.equal(wrongReference.amount === expected.amount && wrongReference.reference === expected.reference, false);
});


test('extrai número do pagador quando o SMS da operadora o inclui', () => {
  assert.equal(extractPayerNumber('Recebeste 10 MT de 841234567. Confirmado X'), '841234567');
  assert.equal(extractPayerNumber('Recebeste 10 MT. Confirmado X'), '');
});


test('correspondência exige a mesma referência e valor e compara o número quando ambos existem', () => {
  const expected = { reference: 'X', amount: 10, provider: 'voda', payerNumber: '841234567' };
  assert.equal(matchesPayment(expected, { reference: 'X', amount: 10, provider: 'voda', payerNumber: '258841234567' }), true);
  assert.equal(matchesPayment(expected, { reference: 'X', amount: 11, provider: 'voda', payerNumber: '841234567' }), false);
  assert.equal(matchesPayment(expected, { reference: 'Y', amount: 10, provider: 'voda', payerNumber: '841234567' }), false);
  assert.equal(matchesPayment(expected, { reference: 'X', amount: 10, provider: 'voda', payerNumber: '841111111' }), false);
  assert.equal(matchesPayment({ reference: 'X', amount: 10, provider: 'voda' }, { reference: 'X', amount: 10, provider: 'voda' }), true);
});
