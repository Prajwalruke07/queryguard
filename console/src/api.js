async function request(path, body) {
  const response = await fetch(path, body && {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
  const data = await response.json().catch(() => null);
  if (!response.ok) throw new Error(data?.detail ?? `The server answered ${response.status}.`);
  return data;
}

export const api = {
  tables: () => request('/api/tables'),
  audit: () => request('/api/audit'),
  query: (sql) => request('/api/query', { sql }),
  explain: (sql) => request('/api/explain', { sql }),
};
