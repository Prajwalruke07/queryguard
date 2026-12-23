package io.github.prajwalruke07.queryguard.audit;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.List;

import org.springframework.stereotype.Component;

/** The last 200 requests, allowed or not. Held in memory; a real deployment would ship these elsewhere. */
@Component
public class AuditLog {

    public record Entry(Instant at, String source, String sql, boolean allowed, String outcome, long millis) {}

    private static final int KEPT = 200;
    private final ArrayDeque<Entry> entries = new ArrayDeque<>();

    public synchronized void add(String source, String sql, boolean allowed, String outcome, long millis) {
        String text = sql == null ? "" : sql.length() > 500 ? sql.substring(0, 500) + "…" : sql;
        entries.addFirst(new Entry(Instant.now(), source, text, allowed, outcome, millis));
        while (entries.size() > KEPT) entries.removeLast();
    }

    public synchronized List<Entry> recent() {
        return List.copyOf(entries);
    }
}
