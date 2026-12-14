package akilliev.exceptions;

/**
 * Akıllı ev sistemindeki tüm özel istisnaların temel (üst) sınıfı.
 * Kontrollü (checked) bir istisnadır; bu nedenle fırlatıldığı her yerde
 * try-catch ile yakalanması ya da throws ile bildirilmesi zorunludur.
 */
public class SmartHomeException extends Exception {
    private static final long serialVersionUID = 1L;

    public SmartHomeException(String message) {
        super(message);
    }

    public SmartHomeException(String message, Throwable cause) {
        super(message, cause);
    }
}
