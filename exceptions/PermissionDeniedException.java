package akilliev.exceptions;

/** Kullanıcının rolünün izin vermediği bir işlem denendiğinde fırlatılır. */
public class PermissionDeniedException extends SmartHomeException {
    private static final long serialVersionUID = 1L;

    public PermissionDeniedException(String roleName, String operation) {
        super("\"" + roleName + "\" rolündeki kullanıcılar bu işlemi yapamaz: " + operation);
    }
}
