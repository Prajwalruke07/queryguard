package io.github.prajwalruke07.queryguard.mcp;

import io.github.prajwalruke07.queryguard.query.QueryService;
import io.github.prajwalruke07.queryguard.data.ReadOnlyDatabase;
import java.util.List;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class McpTools {

    private final QueryService queries;
    private final ReadOnlyDatabase database;

    McpTools(QueryService queries, ReadOnlyDatabase database) {
        this.queries = queries;
        this.database = database;
    }

    @McpTool(name = "list_tables", description = "List the readable tables and their columns. Call this before writing SQL.")
    public List<ReadOnlyDatabase.Table> listTables() {
        return database.tables();
    }

    @McpTool(name = "run_query", description = "Run one read-only SELECT (H2 SQL). Writes, multiple statements and unknown functions are refused.")
    public QueryService.Result runQuery(
            @McpToolParam(description = "The SELECT statement", required = true) String sql,
            @McpToolParam(description = "Maximum rows to return", required = false) Integer limit) {
        return queries.run("mcp", sql, limit);
    }

    @McpTool(name = "explain_query", description = "Show the execution plan of a SELECT without returning its rows.")
    public QueryService.Result explainQuery(@McpToolParam(description = "The SELECT statement", required = true) String sql) {
        return queries.explain("mcp", sql);
    }
}
