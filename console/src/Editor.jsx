import { useRef } from 'react';
import { highlight } from './sql.js';

export default function Editor({ value, onChange, onRun }) {
  const paint = useRef(null);
  return (
    <div className="editor">
      <pre ref={paint} aria-hidden="true">
        {highlight(value).map(([kind, text], i) => <span key={i} className={`t-${kind}`}>{text}</span>)}
        {'\n'}
      </pre>
      <textarea
        aria-label="SQL query"
        spellCheck="false"
        value={value}
        placeholder="SELECT name, price FROM products"
        onChange={(e) => onChange(e.target.value)}
        onScroll={(e) => { paint.current.scrollTop = e.target.scrollTop; }}
        onKeyDown={(e) => {
          if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) { e.preventDefault(); onRun(); }
        }}
      />
    </div>
  );
}
