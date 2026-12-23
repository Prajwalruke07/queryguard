import { useRef, useState } from 'react';

export default function Connect() {
  const dialog = useRef(null);
  const [copied, setCopied] = useState(false);
  const command = `claude mcp add --transport http queryguard ${location.protocol}//127.0.0.1:${location.port === '5173' ? 8085 : location.port}/mcp`;
  return (
    <>
      <button className="primary" onClick={() => { setCopied(false); dialog.current.showModal(); }}>Connect an assistant</button>
      <dialog ref={dialog} aria-labelledby="connect-title" onClick={(e) => e.target === dialog.current && dialog.current.close()}>
        <div>
          <h2 id="connect-title">Connect an assistant</h2>
          <p>QueryGuard is an MCP server. Any MCP client can use its three tools: list tables, run a query and explain a query. In Claude Code:</p>
          <pre>{command}</pre>
          <div className="row">
            <button className="primary" onClick={() => navigator.clipboard.writeText(command).then(() => setCopied(true))}>{copied ? 'Copied' : 'Copy command'}</button>
            <button onClick={() => dialog.current.close()}>Close</button>
          </div>
        </div>
      </dialog>
    </>
  );
}
