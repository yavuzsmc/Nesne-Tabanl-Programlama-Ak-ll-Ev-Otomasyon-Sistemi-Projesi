package akilliev.exceptions;

/** Aynı kimliğe veya aynı odada aynı ada sahip ikinci bir kayıt eklenmeye çalışıldığında fırlatılır. */
public class DuplicateDeviceException extends SmartHomeException {
    private static final long serialVersionUID = 1L;

    public DuplicateDeviceException(String message) {
        super(message);
    }
}
