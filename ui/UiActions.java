package akilliev.ui;

import akilliev.exceptions.AuthenticationException;
import akilliev.exceptions.DeviceNotFoundException;
import akilliev.exceptions.DeviceOfflineException;
import akilliev.exceptions.DuplicateDeviceException;
import akilliev.exceptions.InvalidValueException;
import akilliev.exceptions.PermissionDeniedException;
import akilliev.exceptions.SmartHomeException;
import akilliev.ui.dialogs.Dialogs;

import java.awt.Component;

/**
 * Arayüzdeki TÜM kullanıcı işlemleri bu sınıf üzerinden çalıştırılır.
 * Merkezi try-catch bloğu sayesinde hatalı veri programı çökertmez;
 * istisnanın türüne göre (instanceof) uygun başlıkla kullanıcıya hata penceresi gösterilir.
 */
public final class UiActions {

    /** Hata fırlatabilen kullanıcı işlemi. */
    @FunctionalInterface
    public interface Action {
        void run() throws Exception;
    }

    private UiActions() {
    }

    /** İşlemi güvenli şekilde çalıştırır. Başarılıysa true döner. */
    public static boolean run(Component parent, Action action) {
        try {
            action.run();
            return true;
        } catch (SmartHomeException e) {
            Dialogs.error(parent, titleFor(e), e.getMessage());
        } catch (NumberFormatException e) {
            Dialogs.error(parent, "Geçersiz Sayı", "Lütfen geçerli bir sayı giriniz.");
        } catch (RuntimeException e) {
            e.printStackTrace();
            Dialogs.error(parent, "Beklenmeyen Hata", "İşlem tamamlanamadı, ancak sistem çalışmaya devam ediyor.\n"
                    + "Ayrıntı: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()));
        } catch (Exception e) {
            Dialogs.error(parent, "İşlem Başarısız", e.getMessage());
        }
        return false;
    }

    private static String titleFor(SmartHomeException e) {
        if (e instanceof InvalidValueException) {
            return "Geçersiz Değer";
        } else if (e instanceof AuthenticationException) {
            return "Doğrulama Hatası";
        } else if (e instanceof PermissionDeniedException) {
            return "Yetkiniz Yok";
        } else if (e instanceof DeviceOfflineException) {
            return "Cihaz Kapalı";
        } else if (e instanceof DeviceNotFoundException) {
            return "Cihaz Bulunamadı";
        } else if (e instanceof DuplicateDeviceException) {
            return "Kayıt Zaten Var";
        }
        return "İşlem Yapılamadı";
    }
}
