package akilliev.ui;

import akilliev.ui.components.VectorIcon;

/** Uygulamadaki sayfalar: menü başlığı, sayfa başlığı ve açıklaması. */
public enum PageKey {
    DASHBOARD("Genel Bakış", "Evinizin anlık durumu tek ekranda", VectorIcon.Kind.HOME),
    DEVICES("Odalar & Cihazlar", "Cihaz ekleyin, kaldırın ve tek tek kontrol edin", VectorIcon.Kind.GRID),
    LIGHTING("Aydınlatma", "Işıkların parlaklığını ve rengini yönetin", VectorIcon.Kind.BULB),
    CLIMATE("İklim Kontrolü", "Termostatlar, sıcaklık ve nem takibi", VectorIcon.Kind.THERMO),
    SECURITY("Güvenlik & Kameralar", "Canlı kameralar, kilitler, sensörler ve alarm sistemi", VectorIcon.Kind.SHIELD),
    SCENES("Senaryolar", "Tek dokunuşla birden fazla cihazı yönetin", VectorIcon.Kind.SCENE),
    AUTOMATION("Otomasyon Kuralları", "Zaman, sıcaklık ve enerji tabanlı otomatik tetiklemeler", VectorIcon.Kind.AUTOMATION),
    ENERGY("Enerji Yönetimi", "Tüketim, maliyet ve tasarruf önerileri", VectorIcon.Kind.BOLT),
    LOG("Olay Günlüğü", "Sistemde gerçekleşen tüm olayların kaydı", VectorIcon.Kind.LIST),
    TESTS("Sistem Testleri", "Hatalı veri girişlerine karşı birim testleri", VectorIcon.Kind.TEST),
    SETTINGS("Ayarlar", "Ev, güvenlik, simülasyon ve hesap ayarları", VectorIcon.Kind.SETTINGS);

    private final String title;
    private final String subtitle;
    private final VectorIcon.Kind icon;

    PageKey(String title, String subtitle, VectorIcon.Kind icon) {
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public VectorIcon.Kind getIcon() {
        return icon;
    }
}
