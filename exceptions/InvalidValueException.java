package akilliev.exceptions;

/** Kullanıcı geçersiz, boş ya da aralık dışı bir değer girdiğinde fırlatılır. */
public class InvalidValueException extends SmartHomeException {
    private static final long serialVersionUID = 1L;

    public InvalidValueException(String message) {
        super(message);
    }

    public InvalidValueException(String message, Throwable cause) {
        super(message, cause);
    }
}
