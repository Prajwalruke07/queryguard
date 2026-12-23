package io.github.prajwalruke07.queryguard.query;

import io.github.prajwalruke07.queryguard.guard.SqlGuard;
import io.github.prajwalruke07.queryguard.data.ReadOnlyDatabase;
import io.github.prajwalruke07.queryguard.audit.AuditLog;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

/** The single path to the data, shared by the MCP tools and the web console. */
@Service
public class QueryService {

    public record Result(boolean allowed, String message, List<SqlGuard.Check> checks, String executedSql,
                         List<String> columns, List<List<Object>> rows, boolean truncated, String plan, long millis) {}

    private final SqlGuard guard;
    private final ReadOnlyDatabase database;
    private final AuditLog audit;
    private final int maxRows;

    public QueryService(SqlGuard guard, ReadOnlyDatabase database, AuditLog audit, @Value("${queryguard.max-rows}") int maxRows) {
        this.guard = guard;
        this.database = database;
        this.audit = audit;
        this.maxRows = maxRows;
    }

    public Result run(String source, String sql, Integer limit) {
        int rows = limit == null ? maxRows : Math.clamp(limit, 1, maxRows);
        return handle(source, sql, verdict -> {
            var data = database.query(verdict.sql(), rows);
            String message = data.rows().size() + (data.rows().size() == 1 ? " row" : " rows")
                    + (data.truncated() ? ", cut off at the row limit" : "");
            return new Result(true, message, verdict.checks(), verdict.sql(), data.columns(), data.rows(),
                    data.truncated(), null, 0);
        });
    }

    public Result explain(String source, String sql) {
        return handle(source, sql, verdict -> new Result(true, "Plan only, no rows read", verdict.checks(),
                verdict.sql(), List.of(), List.of(), false, database.explain(verdict.sql()), 0));
    }

    private Result handle(String source, String sql, java.util.function.Function<SqlGuard.Verdict, Result> work) {
        long start = System.nanoTime();
        var verdict = guard.check(sql);
        if (!verdict.allowed()) {
            audit.add(source, sql, false, verdict.reason(), 0);
            return failure(false, verdict.reason(), verdict, 0);
        }
        try {
            var r = work.apply(verdict);
            long millis = (System.nanoTime() - start) / 1_000_000;
            audit.add(source, sql, true, r.message(), millis);
            return new Result(true, r.message(), r.checks(), r.executedSql(), r.columns(), r.rows(), r.truncated(), r.plan(), millis);
        } catch (DataAccessException e) {
            long millis = (System.nanoTime() - start) / 1_000_000;
            String why = "The database rejected the query: " + firstLine(e.getMostSpecificCause().getMessage());
            audit.add(source, sql, true, why, millis);
            return failure(true, why, verdict, millis);
        }
    }

    private static Result failure(boolean allowed, String message, SqlGuard.Verdict verdict, long millis) {
        return new Result(allowed, message, verdict.checks(), verdict.sql(), List.of(), List.of(), false, null, millis);
    }

    private static String firstLine(String text) {
        return text == null ? "unknown error" : text.lines().findFirst().orElse("").replaceAll("\\s*\\[\\d+-\\d+]$", "");
    }
}
