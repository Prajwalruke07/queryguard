import { useEffect, useState } from 'react';
import { motion } from 'motion/react';
import { GATES, gateStates } from './gates.js';

const STEP = 260;

/** The query drives down the lane; each barrier lifts if its check passed and stays shut if it did not. */
export default function Checkpoint({ result, run }) {
  const states = result ? gateStates(result) : null;
  const failedAt = states ? states.findIndex((s) => s.state === 'failed') : -1;
  const goal = !states ? -1 : failedAt >= 0 ? failedAt : GATES.length;
  const [step, setStep] = useState(-1);

  useEffect(() => {
    setStep(-1);
    if (goal < 0) return;
    if (matchMedia('(prefers-reduced-motion: reduce)').matches) return setStep(goal);
    let current = -1;
    const timer = setInterval(() => {
      current += 1;
      setStep(current);
      if (current >= goal) clearInterval(timer);
    }, STEP);
    return () => clearInterval(timer);
  }, [run, goal]);

  const stopped = failedAt >= 0 && step >= failedAt;
  const cleared = step >= GATES.length;
  // The truck waits just before gate n, or rolls off the end of the lane.
  const position = step < 0 ? 0 : (Math.min(step, GATES.length) / GATES.length) * 100;

  return (
    <section className={`checkpoint ${stopped ? 'is-stopped' : ''} ${cleared ? 'is-cleared' : ''}`} aria-label="Safety checks">
      <div className="lane" style={{ '--at': `${position}%` }}>
        <motion.div
          className="packet"
          animate={stopped ? { x: [0, 10, -6, 3, 0] } : { x: 0 }}
          transition={{ duration: 0.45 }}
        >
          SQL
        </motion.div>
        <ol>
          {GATES.map((gate, i) => {
            const reached = states && step >= i;
            const state = reached ? states[i].state : 'idle';
            const open = state === 'passed' && (step > i || cleared);
            return (
              <li key={gate.name} className={`gate ${state}`}>
                <div className="barrier" aria-hidden="true">
                  <span className="post" />
                  <motion.span
                    className="arm"
                    initial={false}
                    animate={{ rotate: open ? -82 : 0 }}
                    transition={{ type: 'spring', stiffness: 260, damping: 16 }}
                  />
                </div>
                <strong>{gate.name}</strong>
                <small>{reached && state !== 'skipped' ? states[i].detail : gate.hint}</small>
                <span className="sr-only">{state}</span>
              </li>
            );
          })}
        </ol>
      </div>
      <p className="verdict" role="status">
        {!states && 'Run a query to send it through the checkpoint.'}
        {states && stopped && `Stopped at “${GATES[failedAt].name}”.`}
        {states && cleared && `Cleared all five checks in ${result.millis} ms.`}
        {states && !stopped && !cleared && 'Checking…'}
      </p>
    </section>
  );
}
