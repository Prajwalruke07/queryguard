import { AnimatePresence, motion } from 'motion/react';

export default function AuditLog({ entries }) {
  const refused = entries.filter((e) => !e.allowed).length;
  return (
    <aside className="audit">
      <h2>Audit log</h2>
      <div className="meter" role="img" aria-label={`${entries.length - refused} allowed, ${refused} refused`}>
        <motion.i className="ok" animate={{ flexGrow: entries.length - refused }} />
        <motion.i className="no" animate={{ flexGrow: refused }} />
      </div>
      <p className="muted">{entries.length ? `${entries.length - refused} allowed, ${refused} refused` : 'Requests from you and from AI assistants appear here.'}</p>
      <ul>
        <AnimatePresence initial={false}>
          {entries.slice(0, 30).map((e) => (
            <motion.li key={`${e.at}-${e.sql}`} layout className={e.allowed ? 'ok' : 'no'} initial={{ opacity: 0, y: -12 }} animate={{ opacity: 1, y: 0 }}>
              <code>{e.sql}</code>
              <small>
                <b>{e.source === 'mcp' ? 'AI assistant' : 'Console'}</b>
                <time dateTime={e.at}>{new Date(e.at).toLocaleTimeString()}</time>
              </small>
              <small>{e.outcome}</small>
            </motion.li>
          ))}
        </AnimatePresence>
      </ul>
    </aside>
  );
}
