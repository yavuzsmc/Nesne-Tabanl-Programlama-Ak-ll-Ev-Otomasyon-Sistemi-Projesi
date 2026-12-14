package akilliev.exceptions;

/** Kapalı (çevrimdışı) bir cihaz üzerinde işlem yapılmak istendiğinde fırlatılır. */
public class DeviceOfflineException extends SmartHomeException {
    private static final long serialVersionUID = 1L;

    public DeviceOfflineException(String deviceName) {
        super("\"" + deviceName + "\" şu anda kapalı. Önce cihazı açmalısınız.");
    }
}
