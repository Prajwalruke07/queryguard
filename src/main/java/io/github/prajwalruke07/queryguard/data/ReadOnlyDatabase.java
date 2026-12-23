package io.github.prajwalruke07.queryguard.data;

import java.security.SecureRandom;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Component;

/**
 * The second line of defence: queries run as a database user that only holds SELECT on the
 * SHOP schema. Customer contact details are reachable only through a masking view.
 */
@Component
public class ReadOnlyDatabase {

    public record Table(String name, List<Column> columns) {}

    public record Column(String name, String type) {}

    public record Rows(List<String> columns, List<List<Object>> rows, boolean truncated) {}

    private static final List<String> READABLE = List.of("CUSTOMERS", "PRODUCTS", "ORDERS", "ORDER_ITEMS");

    private final JdbcTemplate admin;
    private final String url;
    private final int timeoutSeconds;
    private volatile JdbcTemplate reader;

    public ReadOnlyDatabase(DataSource dataSource, @Value("${spring.datasource.url}") String url,
                     @Value("${queryguard.timeout-seconds}") int timeoutSeconds) {
        this.admin = new JdbcTemplate(dataSource);
        this.url = url;
        this.timeoutSeconds = timeoutSeconds;
    }

    /** Creates the restricted user after schema.sql has run. Its connection must not carry admin-only URL settings. */
    private synchronized JdbcTemplate reader() {
        if (reader == null) {
            var bytes = new byte[24];
            new SecureRandom().nextBytes(bytes);
            String password = HexFormat.of().formatHex(bytes);
            admin.execute("CREATE USER IF NOT EXISTS GUARD PASSWORD '" + password + "'");
            admin.execute("ALTER USER GUARD SET PASSWORD '" + password + "'");
            READABLE.forEach(t -> admin.execute("GRANT SELECT ON SHOP." + t + " TO GUARD"));
            reader = new JdbcTemplate(new DriverManagerDataSource(url.split(";")[0] + ";SCHEMA=SHOP", "GUARD", password));
        }
        return reader;
    }

    @EventListener(ApplicationReadyEvent.class)
    void prepare() {
        reader();
    }

    public Rows query(String sql, int limit) {
        return reader().execute((java.sql.Connection connection) -> {
            try (var statement = connection.createStatement()) {
                statement.setMaxRows(limit + 1);
                statement.setQueryTimeout(timeoutSeconds);
                try (ResultSet rs = statement.executeQuery(sql)) {
                    var meta = rs.getMetaData();
                    var columns = new ArrayList<String>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) columns.add(meta.getColumnLabel(i));
                    var rows = new ArrayList<List<Object>>();
                    while (rows.size() < limit && rs.next()) rows.add(row(rs, columns.size()));
                    return new Rows(columns, rows, rs.next());
                }
            }
        });
    }

    public String explain(String sql) {
        return reader().queryForObject("EXPLAIN " + sql, String.class);
    }

    public List<Table> tables() {
        return READABLE.stream().map(table -> new Table(table, admin.query(
                "SELECT COLUMN_NAME, DATA_TYPE FROM INFORMATION_SCHEMA.COLUMNS "
                        + "WHERE TABLE_SCHEMA = 'SHOP' AND TABLE_NAME = ? ORDER BY ORDINAL_POSITION",
                (rs, i) -> new Column(rs.getString(1), rs.getString(2)), table))).toList();
    }

    private static List<Object> row(ResultSet rs, int width) throws SQLException {
        var row = new ArrayList<>(width);
        for (int i = 1; i <= width; i++) {
            Object value = rs.getObject(i);
            row.add(value == null || value instanceof Number || value instanceof Boolean ? value : rs.getString(i));
        }
        return row;
    }
}
