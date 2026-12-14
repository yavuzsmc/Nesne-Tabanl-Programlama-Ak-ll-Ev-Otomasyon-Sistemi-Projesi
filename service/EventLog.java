package akilliev.service;

import akilliev.model.LogLevel;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Sistemde olan her şeyin kaydını tutan olay günlüğü. En fazla MAX_ENTRIES kayıt saklanır. */
public class EventLog implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int MAX_ENTRIES = 500;

    private final List<LogEntry> entries = new ArrayList<>();

    public void add(LogEntry entry) {
        entries.add(entry);
        // Liste sınırı aşarsa en eski kayıtlar silinir.
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(0);
        }
    }

    public List<LogEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    /** En yeni kayıtlar başta olacak şekilde son n kaydı döndürür. */
    public List<LogEntry> getRecent(int count) {
        List<LogEntry> result = new ArrayList<>();
        for (int i = entries.size() - 1; i >= 0 && result.size() < count; i--) {
            result.add(entries.get(i));
        }
        return result;
    }

    public int countByLevel(LogLevel level) {
        int count = 0;
        for (LogEntry entry : entries) {
            if (entry.getLevel() == level) {
                count++;
            }
        }
        return count;
    }

    public int size() {
        return entries.size();
    }

    public void clear() {
        entries.clear();
    }
}
