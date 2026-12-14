package akilliev.service;

/**
 * Gözlemci (Observer) deseni: Arayüz bu arayüzü uygulayarak evdeki değişikliklerden haberdar olur.
 * Model katmanı arayüz (Swing) sınıflarını hiç tanımaz.
 */
public interface HomeListener {
    /** Cihaz durumları değişti (açık/kapalı, sıcaklık, saat...). */
    default void onStateChanged() {
    }

    /** Cihaz, oda, senaryo veya kural eklendi / silindi. */
    default void onStructureChanged() {
    }

    /** Olay günlüğüne yeni kayıt eklendi. */
    default void onLogAdded(LogEntry entry) {
    }
}
