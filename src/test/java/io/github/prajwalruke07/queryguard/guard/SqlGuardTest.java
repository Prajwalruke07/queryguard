package io.github.prajwalruke07.queryguard.guard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SqlGuardTest {

    private final SqlGuard guard = new SqlGuard();

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT * FROM products",
            "select name, price from products where price > 500 order by price desc limit 3",
            "SELECT category, COUNT(*), ROUND(AVG(price), 2) FROM products GROUP BY category",
            "SELECT name FROM products WHERE id IN (SELECT product_id FROM order_items)",
            "WITH spend AS (SELECT order_id, SUM(quantity) q FROM order_items GROUP BY order_id) SELECT * FROM spend",
            "SELECT CAST(price AS DECIMAL(10, 1)) FROM products",
            "SELECT 'DROP TABLE products; --' AS harmless",
            "SELECT name, RANK() OVER (ORDER BY price) FROM products"
    })
    void allowsReads(String sql) {
        var verdict = guard.check(sql);
        assertThat(verdict.allowed()).as(verdict.reason()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "DELETE FROM products",
            "DROP TABLE products",
            "UPDATE products SET price = 0",
            "SELECT 1; DELETE FROM products",
            "WITH x AS (SELECT 1) DELETE FROM products",
            "SELECT * INTO copy FROM products",
            "SELECT * FROM products FOR UPDATE",
            "SELECT FILE_READ('/etc/passwd')",
            "SELECT \"FILE_READ\"('secret.txt')",
            "SELECT * FROM CSVREAD('secret.csv')",
            "SELECT name FROM products ORDER BY FILE_READ('secret.txt')",
            "SELECT * FROM SYSTEM_RANGE(1, 100000000)",
            "SELECT REPEAT('x', 100000000)",
            "SELECT * FROM INFORMATION_SCHEMA.USERS",
            "SELECT * FROM \"INFORMATION_SCHEMA\".\"USERS\"",
            "SELECT * FROM vault.customers",
            "CALL 1",
            "SCRIPT TO 'dump.sql'",
            "this is not sql"
    })
    void refusesEverythingElse(String sql) {
        assertThat(guard.check(sql).allowed()).isFalse();
    }
}
