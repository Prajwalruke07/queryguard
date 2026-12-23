package io.github.prajwalruke07.queryguard.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.github.prajwalruke07.queryguard.query.QueryService;
import io.github.prajwalruke07.queryguard.data.ReadOnlyDatabase;
import io.github.prajwalruke07.queryguard.audit.AuditLog;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ApiController {

    public record QueryRequest(
            @NotBlank(message = "Write a query first.") @Size(max = 4000, message = "A query can be at most 4000 characters.") String sql,
            @Min(value = 1, message = "The row limit starts at 1.") Integer limit) {}

    private final QueryService queries;
    private final ReadOnlyDatabase database;
    private final AuditLog audit;

    ApiController(QueryService queries, ReadOnlyDatabase database, AuditLog audit) {
        this.queries = queries;
        this.database = database;
        this.audit = audit;
    }

    @GetMapping("/tables")
    List<ReadOnlyDatabase.Table> tables() {
        return database.tables();
    }

    @PostMapping("/query")
    QueryService.Result query(@Valid @RequestBody QueryRequest request) {
        return queries.run("console", request.sql(), request.limit());
    }

    @PostMapping("/explain")
    QueryService.Result explain(@Valid @RequestBody QueryRequest request) {
        return queries.explain("console", request.sql());
    }

    @GetMapping("/audit")
    List<AuditLog.Entry> audit() {
        return audit.recent();
    }
}
