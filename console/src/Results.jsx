import { motion } from 'motion/react';

/** Numeric columns get a bar behind each value, scaled to the largest in the column. */
function peaks(result) {
  return result.columns.map((name, i) =>
    /(^|_)id$/i.test(name) ? 0 : Math.max(0, ...result.rows.map((r) => (typeof r[i] === 'number' ? r[i] : 0))));
}

export default function Results({ result, error }) {
  if (error) return <p className="refusal" role="alert">{error}</p>;
  if (!result) return null;
  if (!result.allowed || result.message.startsWith('The database rejected')) {
    return (
      <div className="refusal" role="alert">
        <strong>Nothing was read.</strong>
        <p>{result.message}</p>
      </div>
    );
  }
  if (result.plan) return <pre className="plan">{result.plan}</pre>;
  const max = peaks(result);
  return (
    <div className="results">
      <div className="scroll">
        <table>
          <thead>
            <tr>{result.columns.map((c, i) => <th key={i}>{c.toLowerCase()}</th>)}</tr>
          </thead>
          <tbody>
            {result.rows.map((row, r) => (
              <motion.tr key={r} initial={{ opacity: 0, x: -8 }} animate={{ opacity: 1, x: 0 }} transition={{ delay: Math.min(r, 14) * 0.025 }}>
                {row.map((cell, i) => (
                  <td key={i} className={typeof cell === 'number' ? 'num' : ''}>
                    {typeof cell === 'number' && max[i] > 0 && <i style={{ width: `${(Math.max(cell, 0) / max[i]) * 100}%` }} />}
                    <span>{cell === null ? 'null' : String(cell)}</span>
                  </td>
                ))}
              </motion.tr>
            ))}
          </tbody>
        </table>
      </div>
      <p className="muted">{result.message}</p>
    </div>
  );
}
