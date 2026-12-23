const KEYWORDS = new Set(('select from where join on group by order limit offset as and or not in is null like between ' +
  'having union all distinct case when then else end with desc asc over partition delete update insert into drop table ' +
  'create alter values set exists for call').split(' '));

const TOKEN = /('(?:[^']|'')*'?|--[^\n]*|\b\d+(?:\.\d+)?\b|[A-Za-z_]\w*|\s+|.)/g;

/** Splits SQL into [kind, text] pairs for colouring. Joining the texts gives back the input. */
export function highlight(sql) {
  return (sql.match(TOKEN) ?? []).map((text, i, all) => {
    if (text.startsWith("'")) return ['string', text];
    if (text.startsWith('--')) return ['comment', text];
    if (/^\d/.test(text)) return ['number', text];
    if (KEYWORDS.has(text.toLowerCase())) return ['keyword', text];
    if (/^[A-Za-z_]/.test(text) && all[i + 1] === '(') return ['call', text];
    return ['plain', text];
  });
}
