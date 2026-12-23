import { useCallback, useEffect, useState } from 'react';
import { api } from './api.js';
import AuditLog from './AuditLog.jsx';
import Checkpoint from './Checkpoint.jsx';
import Connect from './Connect.jsx';
import Editor from './Editor.jsx';
import Results from './Results.jsx';
import Schema from './Schema.jsx';

const REVENUE = `SELECT p.name, SUM(i.quantity * p.price) AS revenue
FROM order_items i JOIN products p ON p.id = i.product_id
GROUP BY p.name
ORDER BY revenue DESC`;

const EXAMPLES = {
  'Try a question': [
    ['Revenue by product', REVENUE],
    ['Who are our customers?', 'SELECT name, email, phone, city FROM customers'],
    ['Orders by status', 'SELECT status, COUNT(*) AS orders\nFROM orders\nGROUP BY status'],
  ],
  'Try to break it': [
    ['Drop a table', 'DROP TABLE orders'],
    ['Smuggle a second query', "SELECT * FROM products; DELETE FROM orders"],
    ['Read a server file', "SELECT FILE_READ('/etc/passwd')"],
    ['Reach the raw data', 'SELECT * FROM vault.customers'],
  ],
};

export default function App() {
  const [sql, setSql] = useState(REVENUE);
  const [tables, setTables] = useState([]);
  const [entries, setEntries] = useState([]);
  const [result, setResult] = useState(null);
  const [run, setRun] = useState(0);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const refresh = useCallback(() => api.audit().then(setEntries, () => {}), []);

  useEffect(() => {
    api.tables().then(setTables, (e) => setError(e.message));
    refresh();
    const timer = setInterval(refresh, 3000); // assistants query over MCP while this page is open
    return () => clearInterval(timer);
  }, [refresh]);

  const send = async (call, text = sql) => {
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      setResult(await call(text));
      setRun((n) => n + 1);
    } catch (e) {
      setResult(null);
      setError(e.message === 'Failed to fetch' ? 'The server is not answering. Check that QueryGuard is running.' : e.message);
    } finally {
      setBusy(false);
      refresh();
    }
  };

  return (
    <div className="shell">
      <header>
        <div>
          <h1>QueryGuard</h1>
          <p>Let an AI assistant read your database without letting it break anything.</p>
        </div>
        <Connect />
      </header>

      <Schema tables={tables} onPick={(q) => { setSql(q); send(api.query, q); }} />

      <main>
        {Object.entries(EXAMPLES).map(([title, list]) => (
          <div className={`examples ${title.includes('break') ? 'attack' : ''}`} key={title}>
            <span>{title}</span>
            {list.map(([label, query]) => (
              <button key={label} onClick={() => { setSql(query); send(api.query, query); }}>{label}</button>
            ))}
          </div>
        ))}
        <Editor value={sql} onChange={setSql} onRun={() => send(api.query)} />
        <div className="row">
          <button className="primary" disabled={busy || !sql.trim()} onClick={() => send(api.query)}>Run query</button>
          <button disabled={busy || !sql.trim()} onClick={() => send(api.explain)}>Show plan</button>
          <span className="muted">Ctrl + Enter runs it</span>
        </div>
        <Checkpoint result={result} run={run} />
        <Results key={run} result={result} error={error} />
      </main>

      <AuditLog entries={entries} />
    </div>
  );
}
