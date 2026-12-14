package akilliev.model;

/** Olay günlüğündeki kayıtların önem seviyeleri. */
public enum LogLevel {
    INFO("Bilgi"),
    SUCCESS("Başarılı"),
    WARNING("Uyarı"),
    ALARM("Alarm");

    private final String displayName;

    LogLevel(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
