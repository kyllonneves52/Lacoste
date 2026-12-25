import test from 'node:test';import assert from 'node:assert/strict';import {canTransition} from '../src/state.js';
test('paid orders can be queued',()=>assert.equal(canTransition('paid','queued'),true));
test('uncertain operations cannot be replayed automatically',()=>assert.equal(canTransition('uncertain','queued'),false));
test('completed is terminal',()=>assert.equal(canTransition('completed','running'),false));
test('SMS waiting verification can only advance to queue, failure or cancellation',()=>{assert.equal(canTransition('waiting_verification','queued'),true);assert.equal(canTransition('waiting_verification','failed'),true);assert.equal(canTransition('waiting_verification','cancelled'),true);assert.equal(canTransition('waiting_verification','sent'),false)});
