package akilliev.model;

/** Ev güvenlik sisteminin çalışma modları. */
public enum SecurityMode {
    DEVRE_DISI("Devre Dışı", "Alarm kapalı. Sensörler yalnızca kayıt tutar."),
    EVDE("Evde Modu", "Gece saatlerinde hareket algılanırsa kameralar kayda başlar."),
    DISARIDA("Dışarıda Modu", "Evde kimse yok. Herhangi bir hareket alarmı tetikler.");

    private final String displayName;
    private final String description;

    SecurityMode(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
