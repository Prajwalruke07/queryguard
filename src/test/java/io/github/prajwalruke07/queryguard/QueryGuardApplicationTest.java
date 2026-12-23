package io.github.prajwalruke07.queryguard;

import io.github.prajwalruke07.queryguard.query.QueryService;
import io.github.prajwalruke07.queryguard.data.ReadOnlyDatabase;
import io.github.prajwalruke07.queryguard.audit.AuditLog;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataAccessException;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class QueryGuardApplicationTest {

    @Autowired QueryService queries;
    @Autowired ReadOnlyDatabase database;
    @Autowired AuditLog audit;
    @LocalServerPort int port;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void contactDetailsAreMaskedEvenWhenRenamed() {
        var result = queries.run("test", "SELECT email AS e, phone AS p FROM customers WHERE id = 1", null);
        assertThat(result.rows()).singleElement().asList().containsExactly("a***@example.com", "******0101");
    }

    @Test
    void theDatabaseUserCannotWriteOrSeeRawDataEvenWithoutTheGuard() {
        assertThatThrownBy(() -> database.query("SELECT * FROM VAULT.CUSTOMERS", 10)).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> database.query("SELECT * FROM FINAL TABLE (DELETE FROM SHOP.ORDER_ITEMS)", 10))
                .isInstanceOf(DataAccessException.class);
        assertThat(database.query("SELECT COUNT(*) FROM SHOP.ORDER_ITEMS", 10).rows().get(0).get(0)).isEqualTo(20L);
    }

    @Test
    void rowLimitIsApplied() {
        var result = queries.run("test", "SELECT * FROM products", 3);
        assertThat(result.rows()).hasSize(3);
        assertThat(result.truncated()).isTrue();
    }

    @Test
    void explainReturnsAPlanAndRefusalsAreAudited() {
        assertThat(queries.explain("test", "SELECT * FROM orders WHERE id = 101").plan()).containsIgnoringCase("PRIMARY_KEY");
        assertThat(queries.run("test", "DROP TABLE orders", null).allowed()).isFalse();
        assertThat(audit.recent()).anyMatch(e -> !e.allowed() && e.sql().equals("DROP TABLE orders"));
    }

    @Test
    void mcpServerAnswersTheHandshake() throws Exception {
        var response = send("/mcp", """
                {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18",
                 "capabilities":{},"clientInfo":{"name":"test","version":"1"}}}""", null);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("queryguard");

        String session = response.headers().firstValue("Mcp-Session-Id").orElseThrow();
        var tools = send("/mcp", "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}", session);
        assertThat(tools.body()).contains("list_tables", "run_query", "explain_query");
    }

    @Test
    void requestsFromOtherSitesAreRefused() throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/tables"))
                .header("Origin", "https://example.org").build();
        assertThat(http.send(request, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(403);
    }

    @Test
    void invalidRequestsGetAProblemDetail() throws Exception {
        var response = send("/api/query", "{\"sql\":\"  \"}", null);
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("Write a query first.");
    }

    private HttpResponse<String> send(String path, String body, String session) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (session != null) request.header("Mcp-Session-Id", session);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
