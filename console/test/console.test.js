import test from 'node:test';
import assert from 'node:assert/strict';
import { gateStates } from '../src/gates.js';
import { highlight } from '../src/sql.js';

test('highlighting never loses a character', () => {
  const sql = "SELECT count(*) FROM orders -- note\nWHERE status = 'PLACED";
  assert.equal(highlight(sql).map(([, text]) => text).join(''), sql);
});

test('a refused query stops at the failed gate', () => {
  const states = gateStates({
    allowed: false,
    checks: [{ name: 'One statement', passed: true }, { name: 'Read only', passed: false, detail: 'no' }],
  });
  assert.deepEqual(states.map((s) => s.state), ['passed', 'failed', 'skipped', 'skipped', 'skipped']);
});
