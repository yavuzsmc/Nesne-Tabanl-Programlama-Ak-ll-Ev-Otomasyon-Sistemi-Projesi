package akilliev.model.users;

import akilliev.exceptions.InvalidValueException;

/** Aile üyesi: cihazları ve otomasyonları yönetebilir, sistem ayarlarını değiştiremez. */
public class FamilyUser extends User {
    private static final long serialVersionUID = 1L;

    public FamilyUser(String username, String displayName, String rawPassword) throws InvalidValueException {
        super(username, displayName, rawPassword);
    }

    @Override
    public String getRoleName() {
        return "Aile Üyesi";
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
        return false;
    }
}
