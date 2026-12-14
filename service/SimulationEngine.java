package akilliev.service;

import akilliev.exceptions.SmartHomeException;
import akilliev.model.LogLevel;

import javax.swing.Timer;
import java.time.LocalDateTime;

/**
 * Simülasyon motoru: Gerçek zamanda her saniye çalışır ve seçilen hıza göre
 * ev saatini ilerletir. Böylece "saat 07:30'da perdeleri aç" gibi kurallar
 * sunum sırasında birkaç saniyede gözlemlenebilir.
 */
public class SimulationEngine {

    /** Simülasyon hızları: gerçek 1 saniyede kaç simülasyon saniyesi geçer. */
    public enum Speed {
        GERCEK(1, "1x  (gerçek zaman)"),
        HIZLI(60, "60x  (1 sn = 1 dk)"),
        COK_HIZLI(300, "300x  (1 sn = 5 dk)"),
        TURBO(900, "900x  (1 sn = 15 dk)"),
        MAKSIMUM(3600, "3600x  (1 sn = 1 saat)");

        private final int factor;
        private final String label;

        Speed(int factor, String label) {
            this.factor = factor;
            this.label = label;
        }

        public int getFactor() {
            return factor;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final int AUTOSAVE_EVERY_TICKS = 30;

    private final SmartHome home;
    private final DataStore store;
    private final Timer timer;
    private Speed speed = Speed.HIZLI;
    private boolean paused;
    private int secondAccumulator;
    private int ticksSinceSave;

    public SimulationEngine(SmartHome home, DataStore store) {
        this.home = home;
        this.store = store;
        this.timer = new Timer(1000, e -> tick());
        this.timer.setInitialDelay(1000);
    }

    public void start() {
        timer.start();
    }

    public void stop() {
        timer.stop();
    }

    private void tick() {
        if (!paused) {
            secondAccumulator += speed.getFactor();
            // Biriken her 60 saniye için evi 1 dakika ilerlet (hiçbir dakika atlanmaz).
            while (secondAccumulator >= 60) {
                secondAccumulator -= 60;
                home.advanceMinute();
            }
        }
        home.fireStateChanged();

        ticksSinceSave++;
        if (ticksSinceSave >= AUTOSAVE_EVERY_TICKS) {
            ticksSinceSave = 0;
            try {
                store.save(home);
            } catch (SmartHomeException e) {
                home.log(LogLevel.WARNING, "Otomatik kayıt başarısız: " + e.getMessage());
            }
        }
    }

    /** Ekranda gösterilecek saat (saniye hassasiyetinde). */
    public LocalDateTime getDisplayTime() {
        return home.getSimTime().plusSeconds(secondAccumulator);
    }

    public Speed getSpeed() {
        return speed;
    }

    public void setSpeed(Speed speed) {
        if (speed != null && speed != this.speed) {
            this.speed = speed;
            home.log(LogLevel.INFO, "Simülasyon hızı: " + speed);
        }
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
        home.log(LogLevel.INFO, paused ? "Simülasyon duraklatıldı." : "Simülasyon devam ediyor.");
        home.fireStateChanged();
    }
}
