import { useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';

export default function Schema({ tables, onPick }) {
  const [open, setOpen] = useState('CUSTOMERS');
  return (
    <aside className="schema">
      <h2>Tables</h2>
      {tables.map((t) => {
        const name = t.name.toLowerCase();
        const expanded = open === t.name;
        return (
          <div key={t.name}>
            <button className="table-name" aria-expanded={expanded} onClick={() => setOpen(expanded ? null : t.name)}>{name}</button>
            <AnimatePresence initial={false}>
              {expanded && (
                <motion.div className="columns" initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }} exit={{ height: 0, opacity: 0 }}>
                  <ul>
                    {t.columns.map((c) => (
                      <li key={c.name}>
                        <span>{c.name.toLowerCase()}</span>
                        <small>{c.type.toLowerCase().replace('character varying', 'text')}</small>
                      </li>
                    ))}
                  </ul>
                  <button className="link" onClick={() => onPick(`SELECT * FROM ${name}`)}>Query {name}</button>
                </motion.div>
              )}
            </AnimatePresence>
          </div>
        );
      })}
      <p className="muted">Email and phone are masked by the database itself.</p>
    </aside>
  );
}
