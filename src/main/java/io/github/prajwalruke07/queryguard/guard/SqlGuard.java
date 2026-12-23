package io.github.prajwalruke07.queryguard.guard;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Select;
import org.springframework.stereotype.Component;

/**
 * Decides whether a piece of SQL may run. Everything is deny-by-default, and the SQL that
 * later runs is the parser's own rendering of it, so comments and parser tricks are dropped.
 */
@Component
public class SqlGuard {

    public record Check(String name, boolean passed, String detail) {}

    public record Verdict(boolean allowed, String sql, List<Check> checks) {
        public String reason() {
            return checks.stream().filter(c -> !c.passed()).map(Check::detail).findFirst().orElse("");
        }
    }

    private static final int MAX_LENGTH = 4_000;

    private static final Pattern TOKEN = Pattern.compile(
            "'(?:[^']|'')*'|\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_]*|[0-9]+(?:\\.[0-9]+)?|--|//|/\\*|\\S");

    private static final Set<String> FUNCTIONS = Set.of(
            "ABS", "AVG", "CAST", "CEIL", "CEILING", "COALESCE", "CONCAT", "COUNT", "DATEADD", "DATEDIFF",
            "DATE_TRUNC", "DENSE_RANK", "EXTRACT", "FLOOR", "LAG", "LEAD", "LENGTH", "LOWER", "MAX", "MIN",
            "MOD", "MONTH", "NULLIF", "RANK", "ROUND", "ROW_NUMBER", "SUBSTRING", "SUM", "TRIM", "UPPER", "YEAR");

    /** Words that can legitimately stand before an opening bracket without being a function call. */
    private static final Set<String> KEYWORDS = Set.of(
            "ALL", "AND", "ANY", "AS", "BETWEEN", "BY", "CASE", "DISTINCT", "ELSE", "EXCEPT", "EXISTS", "FROM",
            "HAVING", "IN", "INTERSECT", "JOIN", "LIKE", "LIMIT", "NOT", "OFFSET", "ON", "OR", "OVER", "SELECT",
            "SOME", "THEN", "UNION", "VALUES", "WHEN", "WHERE", "WITH",
            // type names inside CAST(... AS DECIMAL(10,2))
            "CHAR", "DECIMAL", "NUMERIC", "VARCHAR");

    private static final Set<String> HIDDEN_SCHEMAS = Set.of("INFORMATION_SCHEMA", "VAULT");

    public Verdict check(String input) {
        var checks = new ArrayList<Check>();
        if (input == null || input.isBlank() || input.length() > MAX_LENGTH) {
            return deny(checks, "One statement", "Send one query of at most " + MAX_LENGTH + " characters.");
        }

        Statement statement;
        try {
            var statements = CCJSqlParserUtil.parseStatements(input);
            if (statements.size() != 1) {
                return deny(checks, "One statement", "Found " + statements.size() + " statements; only one may run.");
            }
            statement = statements.get(0);
        } catch (Exception e) {
            return deny(checks, "One statement", "The SQL could not be parsed, so it will not run.");
        }
        checks.add(new Check("One statement", true, "Parsed as a single statement."));

        if (!(statement instanceof Select)) {
            return deny(checks, "Read only", "Only SELECT is allowed, not " + statement.getClass().getSimpleName().toUpperCase(Locale.ROOT) + ".");
        }
        String sql = statement.toString();
        var tokens = tokenize(sql);
        for (int i = 0; i < tokens.size(); i++) {
            String word = tokens.get(i).toUpperCase(Locale.ROOT);
            boolean locks = word.equals("FOR") && i + 1 < tokens.size() && tokens.get(i + 1).equalsIgnoreCase("UPDATE");
            if (word.equals("INTO") || locks) {
                return deny(checks, "Read only", "SELECT INTO and FOR UPDATE can change or lock data.");
            }
            if (Set.of("--", "//", "/*", "$", "&", "`").contains(word)) {
                return deny(checks, "Read only", "The character sequence " + word + " is not allowed.");
            }
        }
        checks.add(new Check("Read only", true, "A plain SELECT with no writes or locks."));

        for (int i = 1; i < tokens.size(); i++) {
            if (!tokens.get(i).equals("(")) continue;
            String before = tokens.get(i - 1);
            boolean quoted = before.startsWith("\"");
            boolean word = Character.isLetter(before.charAt(0)) || before.charAt(0) == '_';
            String name = before.toUpperCase(Locale.ROOT);
            // "WITH totals(a, b) AS" and "AS t(a, b)" name columns rather than call anything.
            boolean columnList = i >= 2 && Set.of("WITH", "AS").contains(tokens.get(i - 2).toUpperCase(Locale.ROOT))
                    && !KEYWORDS.contains(name) && !FUNCTIONS.contains(name) && columnListFollowedByAs(tokens, i);
            if (quoted || (word && !columnList && !FUNCTIONS.contains(name) && !KEYWORDS.contains(name))) {
                return deny(checks, "Known functions", "The function " + before + " is not on the allow list.");
            }
        }
        checks.add(new Check("Known functions", true, "Every function call is on the allow list."));

        for (String token : tokens) {
            String name = token.replace("\"", "").toUpperCase(Locale.ROOT);
            if (!token.startsWith("'") && HIDDEN_SCHEMAS.contains(name)) {
                return deny(checks, "Allowed schema", "The schema " + name + " is not readable.");
            }
        }
        checks.add(new Check("Allowed schema", true, "Only the SHOP schema is referenced."));
        return new Verdict(true, sql, List.copyOf(checks));
    }

    private static boolean columnListFollowedByAs(List<String> tokens, int open) {
        int close = tokens.subList(open, tokens.size()).indexOf(")") + open;
        if (close < open) return false;
        boolean onlyNames = tokens.subList(open + 1, close).stream().allMatch(t -> t.equals(",") || t.matches("[A-Za-z_]\\w*"));
        boolean namesCte = tokens.get(open - 2).equalsIgnoreCase("AS")
                || (close + 1 < tokens.size() && tokens.get(close + 1).equalsIgnoreCase("AS"));
        return onlyNames && namesCte;
    }

    private static List<String> tokenize(String sql) {
        var tokens = new ArrayList<String>();
        Matcher matcher = TOKEN.matcher(sql);
        while (matcher.find()) tokens.add(matcher.group());
        return tokens;
    }

    private static Verdict deny(List<Check> passed, String name, String why) {
        passed.add(new Check(name, false, why));
        return new Verdict(false, null, List.copyOf(passed));
    }
}
