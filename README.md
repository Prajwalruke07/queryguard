# QueryGuard

Give an AI assistant read access to a database without giving it a way to break anything.

QueryGuard is an [MCP](https://modelcontextprotocol.io) server built with Spring Boot and Spring AI, with a web console that shows every query passing or failing its safety checks.

![The QueryGuard console](docs/console.jpg)

## How a query is checked

```mermaid
flowchart LR
  A[Assistant or console] --> B[One statement] --> C[Read only] --> D[Known functions] --> E[Allowed schema] --> F[(Restricted database user)]
  B & C & D & E -. refused .-> L[Audit log]
  F --> L
```

| Layer | What it does |
| --- | --- |
| SQL gate | Parses with JSqlParser and denies by default: one `SELECT`, allow-listed functions, no hidden schemas. The parser's rendering is what runs, so comments are dropped. |
| Database user | Holds `SELECT` on four objects and nothing else. A gap in the gate still cannot write. |
| Masking view | Email and phone are masked inside the database, so renaming a column does not reveal them. |
| Limits | Row cap and query timeout on every request. |
| Local only | Binds to `127.0.0.1` and refuses other hosts and origins, against DNS rebinding. |

## Run it

Needs Java 21 and Maven. The build downloads its own Node for the console.

```bash
mvn package
java -jar target/queryguard-1.0.0.jar
```

Open http://localhost:8085. Or with Docker:

```bash
docker build -t queryguard .
docker run -p 127.0.0.1:8085:8085 queryguard
```

## Connect an assistant

```bash
claude mcp add --transport http queryguard http://127.0.0.1:8085/mcp
```

Tools: `list_tables`, `run_query`, `explain_query`.

## Code map

```
guard/   decides whether SQL may run (pure Java, heavily tested)
data/    the restricted connection, row limits and schema listing
query/   the one path both entry points use
mcp/     MCP tools
web/     REST API, validation, problem details, local-only filter
audit/   request history
console/ React and Motion front end
```

## Tests

`mvn verify` runs the gate against attack inputs, checks the database permissions with the gate bypassed, speaks to the MCP endpoint over HTTP, and tests the console logic.

## What it is not

A demonstration on an in-memory H2 database with invented data. There is no authentication, and the audit log is kept in memory. Using it on a real database would need both, plus a read replica and a database role reviewed for that engine.
