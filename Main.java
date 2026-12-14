package akilliev;

import akilliev.exceptions.SmartHomeException;
import akilliev.service.DataStore;
import akilliev.service.HomeFactory;
import akilliev.service.SmartHome;
import akilliev.ui.LoginFrame;
import akilliev.ui.Theme;
import akilliev.ui.dialogs.Dialogs;

import javax.swing.SwingUtilities;

/**
 * AKILLI EV OTOMASYON SİSTEMİ — Uygulamanın giriş noktası.
 *
 * IntelliJ IDEA'da: bu dosyayı açıp main metodunun yanındaki yeşil ▶ butonuna basın.
 * Demo hesaplar: admin / 1234 (Yönetici) • aile / 1111 (Aile Üyesi) • misafir / 0000 (Misafir)
 */
public final class Main {

    private static boolean showingCrashDialog;

    private Main() {
    }

    public static void main(String[] args) {
        // Beklenmeyen bir hata olursa program kapanmaz; kullanıcıya mesaj gösterilir.
        Thread.setDefaultUncaughtExceptionHandler((thread, ex) -> {
            ex.printStackTrace();
            SwingUtilities.invokeLater(() -> {
                if (showingCrashDialog) {
                    return;
                }
                showingCrashDialog = true;
                try {
                    Dialogs.error(null, "Beklenmeyen Hata", "Bir hata oluştu ancak uygulama çalışmaya devam ediyor.\n"
                            + ex.getClass().getSimpleName() + (ex.getMessage() == null ? "" : ": " + ex.getMessage()));
                } finally {
                    showingCrashDialog = false;
                }
            });
        });

        SwingUtilities.invokeLater(() -> {
            Theme.install();
            DataStore store = new DataStore();
            SmartHome home = null;
            String notice = null;
            try {
                home = store.load();
            } catch (SmartHomeException e) {
                notice = e.getMessage();
            }
            if (home == null) {
                home = HomeFactory.createDefaultHome();
            }
            showLogin(home, store, notice);
        });
    }

    public static void showLogin(SmartHome home, DataStore store, String notice) {
        new LoginFrame(home, store, notice).setVisible(true);
    }
}
