package akilliev.model.users;

import akilliev.exceptions.InvalidValueException;

/** Ev yöneticisi: tüm yetkilere sahiptir. */
public class AdminUser extends User {
    private static final long serialVersionUID = 1L;

    public AdminUser(String username, String displayName, String rawPassword) throws InvalidValueException {
        super(username, displayName, rawPassword);
    }

    @Override
    public String getRoleName() {
        return "Yönetici";
    }

    @Override
    public boolean canManageDevices() {
        return true;
    }

    @Override
    public boolean canManageAutomation() {
        return true;
    }

    @Override
    public boolean canChangeSettings() {
        return true;
    }
}
