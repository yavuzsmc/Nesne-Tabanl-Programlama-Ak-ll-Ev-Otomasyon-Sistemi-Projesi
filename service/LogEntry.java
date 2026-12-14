package akilliev.service;

import akilliev.model.LogLevel;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Olay günlüğündeki tek bir kayıt (değiştirilemez / immutable nesne). */
public final class LogEntry implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("HH:mm");

    private final LocalDateTime time;
    private final LogLevel level;
    private final String message;

    public LogEntry(LocalDateTime time, LogLevel level, String message) {
        this.time = time;
        this.level = level == null ? LogLevel.INFO : level;
        this.message = message == null ? "" : message;
    }

    public LocalDateTime getTime() {
        return time;
    }

    public LogLevel getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }

    public String getFormattedTime() {
        return time.format(FORMAT);
    }

    public String getShortTime() {
        return time.format(SHORT);
    }

    @Override
    public String toString() {
        return "[" + getFormattedTime() + "] [" + level.getDisplayName() + "] " + message;
    }
}
