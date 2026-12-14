package akilliev.exceptions;

/** Sistemde bulunmayan bir cihaza erişilmeye çalışıldığında fırlatılır. */
public class DeviceNotFoundException extends SmartHomeException {
    private static final long serialVersionUID = 1L;

    public DeviceNotFoundException(String deviceId) {
        super("Cihaz bulunamadı: " + deviceId);
    }
}
