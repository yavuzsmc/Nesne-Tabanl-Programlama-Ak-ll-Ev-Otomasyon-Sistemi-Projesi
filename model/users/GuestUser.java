package akilliev.model.users;

import akilliev.exceptions.InvalidValueException;

/** Misafir: cihazları yalnızca açıp kapatabilir; ekleme, silme ve ayar değişikliği yapamaz. */
public class GuestUser extends User {
    private static final long serialVersionUID = 1L;

    public GuestUser(String username, String displayName, String rawPassword) throws InvalidValueException {
        super(username, displayName, rawPassword);
    }

    @Override
    public String getRoleName() {
        return "Misafir";
    }

    @Override
    public boolean canManageDevices() {
        return false;
    }

    @Override
    public boolean canManageAutomation() {
        return false;
    }

    @Override
    public boolean canChangeSettings() {
        return false;
    }
}
