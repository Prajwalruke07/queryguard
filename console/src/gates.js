export const GATES = [
  { name: 'One statement', hint: 'No stacked queries' },
  { name: 'Read only', hint: 'SELECT and nothing else' },
  { name: 'Known functions', hint: 'Allow list' },
  { name: 'Allowed schema', hint: 'Shop tables only' },
  { name: 'Database', hint: 'Restricted user, masked data' },
];

/** Turns a server result into one state per gate: passed, failed or skipped. */
export function gateStates(result) {
  const byName = new Map(result.checks.map((c) => [c.name, c]));
  const states = GATES.slice(0, -1).map((g) => {
    const check = byName.get(g.name);
    if (!check) return { state: 'skipped', detail: g.hint };
    return { state: check.passed ? 'passed' : 'failed', detail: check.detail };
  });
  if (!result.allowed) states.push({ state: 'skipped', detail: 'Never reached' });
  else if (result.executedSql && result.message.startsWith('The database rejected'))
    states.push({ state: 'failed', detail: result.message });
  else states.push({ state: 'passed', detail: result.message });
  return states;
}
