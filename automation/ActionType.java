package akilliev.automation;

/** Senaryo ve otomasyon kurallarında kullanılabilecek eylem türleri. */
public enum ActionType {
    CIHAZI_AC("Aç", true, false),
    CIHAZI_KAPAT("Kapat", true, false),
    SEVIYE_AYARLA("Seviye ayarla", true, true),
    KILITLE("Kilitle", true, false),
    KAYDI_BASLAT("Kaydı başlat", true, false),
    KAYDI_DURDUR("Kaydı durdur", true, false),
    SENARYO_CALISTIR("Senaryo çalıştır", false, false),
    GUVENLIK_MODU("Güvenlik modunu değiştir", false, false),
    BILDIRIM("Bildirim gönder", false, false);

    private final String displayName;
    private final boolean needsDevice;
    private final boolean needsValue;

    ActionType(String displayName, boolean needsDevice, boolean needsValue) {
        this.displayName = displayName;
        this.needsDevice = needsDevice;
        this.needsValue = needsValue;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean needsDevice() {
        return needsDevice;
    }

    public boolean needsValue() {
        return needsValue;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
