import test from 'node:test';
import assert from 'node:assert/strict';
import { matchesPayment, parseReceipt } from '../src/sms.js';

function simulation({ smsOn = true, proofFirst = true, proof, sms }) {
  const state = { status: 'new', inbox: [], deposited: 0, reference: proof.reference, amount: proof.amount };
  const verify = (receipt) => matchesPayment(
    { reference: state.reference, amount: state.amount, provider: 'voda' },
    receipt
  );
  const addProof = () => {
    if (!smsOn) { state.status = 'deposited'; state.deposited = 1; return; }
    state.status = 'waiting_verification';
    const index = state.inbox.findIndex(verify);
    if (index >= 0) { state.inbox.splice(index, 1); state.status = 'verified'; state.deposited = 1; }
  };
  const addSms = (receipt) => {
    if (!smsOn) return;
    if (state.status === 'waiting_verification' && verify(receipt)) {
      state.status = 'verified'; state.deposited = 1;
    } else if (state.status !== 'verified') state.inbox.push(receipt);
  };
  if (proofFirst) { addProof(); if (sms) addSms(sms); }
  else { if (sms) addSms(sms); addProof(); }
  return state;
}

test('simulação ponta-a-ponta: SMS on, comprovativo X/10MT e SMS X/10MT deposita uma vez em qualquer ordem', () => {
  const proof = { reference: 'X', amount: 10 };
  const sms = parseReceipt('Recebeste 10.00 MT de 841234567. Confirmado X');
  for (const proofFirst of [true, false]) {
    const result = simulation({ smsOn: true, proofFirst, proof, sms });
    assert.equal(result.status, 'verified');
    assert.equal(result.deposited, 1);
  }
});

test('simulação: SMS on sem SMS ou com valor/referência diferente não deposita', () => {
  const proof = { reference: 'X', amount: 10 };
  const noSms = simulation({ smsOn: true, proofFirst: true, proof, sms: null });
  const wrongAmount = simulation({ smsOn: true, proofFirst: true, proof, sms: parseReceipt('Recebeste 11.00 MT de 841234567. Confirmado X') });
  const wrongRef = simulation({ smsOn: true, proofFirst: true, proof, sms: parseReceipt('Recebeste 10.00 MT de 841234567. Confirmado Y') });
  assert.equal(noSms.deposited, 0);
  assert.equal(wrongAmount.deposited, 0);
  assert.equal(wrongRef.deposited, 0);
});

test('simulação: SMS off deposita imediatamente sem esperar SMS', () => {
  const result = simulation({ smsOn: false, proofFirst: true, proof: { reference: 'X', amount: 10 }, sms: null });
  assert.equal(result.status, 'deposited');
  assert.equal(result.deposited, 1);
});
