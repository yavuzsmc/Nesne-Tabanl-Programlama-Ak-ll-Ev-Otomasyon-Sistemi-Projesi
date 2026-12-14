package akilliev.model.users;

import akilliev.exceptions.AuthenticationException;
import akilliev.exceptions.InvalidValueException;
import akilliev.model.Validator;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Sisteme giriş yapan kullanıcıların SOYUT üst sınıfı.
 * Şifreler düz metin olarak değil, SHA-256 özeti (hash) olarak saklanır (veri gizliliği).
 * Yetkiler alt sınıflarda farklı tanımlanır (çok biçimlilik).
 */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String username;
    private final String displayName;
    private String passwordHash;

    protected User(String username, String displayName, String rawPassword) throws InvalidValueException {
        this.username = Validator.requireText(username, "Kullanıcı adı", 20).toLowerCase();
        this.displayName = Validator.requireText(displayName, "Görünen ad", 30);
        this.passwordHash = hash(Validator.requireText(rawPassword, "Şifre", 30));
    }

    /** Rolün Türkçe adı. */
    public abstract String getRoleName();

    /** Cihaz / oda ekleyip silebilir mi? */
    public abstract boolean canManageDevices();

    /** Otomasyon kuralı ve senaryo düzenleyebilir mi? */
    public abstract boolean canManageAutomation();

    /** Sistem ayarlarını değiştirebilir mi? */
    public abstract boolean canChangeSettings();

    public boolean checkPassword(String rawPassword) {
        return rawPassword != null && passwordHash.equals(hash(rawPassword));
    }

    public void changePassword(String oldPassword, String newPassword) throws AuthenticationException, InvalidValueException {
        if (!checkPassword(oldPassword)) {
            throw new AuthenticationException("Mevcut şifre hatalı.");
        }
        String validated = Validator.requireText(newPassword, "Yeni şifre", 30);
        if (validated.length() < 4) {
            throw new InvalidValueException("Yeni şifre en az 4 karakter olmalıdır.");
        }
        this.passwordHash = hash(validated);
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** SHA-256 ile şifre özeti üretir. */
    protected static String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 her Java sürümünde bulunur; yine de olmazsa basit özet kullanılır.
            return Integer.toHexString(raw.hashCode());
        }
    }

    @Override
    public String toString() {
        return displayName + " (" + getRoleName() + ")";
    }
}
