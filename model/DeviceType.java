package akilliev.model;

/** Sistemin desteklediği cihaz tipleri. Her tipin kimlik ön eki ve açıklaması vardır. */
public enum DeviceType {
    LIGHT("Akıllı Lamba", "LMB", "Parlaklığı ve rengi ayarlanabilen LED aydınlatma"),
    THERMOSTAT("Termostat", "TRM", "Isıtma / soğutma kontrolü ve sıcaklık takibi"),
    CAMERA("Güvenlik Kamerası", "KAM", "Canlı görüntü, kayıt, gece görüşü ve hareket algılama"),
    LOCK("Akıllı Kilit", "KLT", "PIN korumalı, otomatik kilitlenen kapı kilidi"),
    CURTAIN("Akıllı Perde", "PRD", "Açıklık oranı ayarlanabilen motorlu perde"),
    PLUG("Akıllı Priz", "PRZ", "Bağlı cihazı uzaktan açıp kapatan, zamanlayıcılı priz"),
    SMOKE_DETECTOR("Duman Dedektörü", "DMN", "Yangın anında alarm ve acil durum senaryosu"),
    MOTION_SENSOR("Hareket Sensörü", "HRK", "Hareket algılayınca güvenlik moduna göre tepki verir"),
    ROBOT_VACUUM("Robot Süpürge", "SPR", "Otomatik temizlik, pil ve şarj yönetimi");

    private final String displayName;
    private final String idPrefix;
    private final String description;

    DeviceType(String displayName, String idPrefix, String description) {
        this.displayName = displayName;
        this.idPrefix = idPrefix;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getIdPrefix() {
        return idPrefix;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
