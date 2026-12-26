import test from 'node:test';
import assert from 'node:assert/strict';
import {normProvider,parseReceipt,incomingSms} from '../src/sms.js';
test('normaliza operadores SMS',()=>{assert.equal(normProvider('Vodacom'),'voda');assert.equal(normProvider('e-mola'),'emola');assert.equal(normProvider('todos'),'todos');assert.equal(normProvider('off'),'off')});
test('aceita SMS de recebimento com referência e montante',()=>{assert.deepEqual(parseReceipt('Recebeste 100.00 MT de 841234567. Confirmado ABC123'),{reference:'ABC123',amount:100,provider:'voda'})});
test('rejeita SMS de transferência enviada',()=>{assert.equal(incomingSms('Transferiste 100.00 MT. Confirmado ABC123'),false);assert.equal(parseReceipt('Transferiste 100.00 MT. Confirmado ABC123'),null)});
test('rejeita recebimento sem referência ou operador',()=>{assert.equal(parseReceipt('Recebeste 100.00 MT'),null)});
