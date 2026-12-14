package akilliev.model.devices;

/** Termostat çalışma modları. */
public enum ThermostatMode {
    ISITMA("Isıtma"),
    SOGUTMA("Soğutma"),
    OTOMATIK("Otomatik"),
    EKO("Eko");

    private final String displayName;

    ThermostatMode(String displayName) {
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
