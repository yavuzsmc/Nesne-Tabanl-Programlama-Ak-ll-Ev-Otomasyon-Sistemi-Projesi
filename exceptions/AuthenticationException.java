package akilliev.exceptions;

/** Hatalı kullanıcı adı, şifre veya PIN girildiğinde fırlatılır. */
public class AuthenticationException extends SmartHomeException {
    private static final long serialVersionUID = 1L;

    public AuthenticationException(String message) {
        super(message);
    }
}
