package akilliev.model;

import akilliev.exceptions.InvalidValueException;

/**
 * Kullanıcıdan gelen tüm verilerin tek bir yerden doğrulanmasını sağlayan yardımcı sınıf.
 * Hatalı veri gelirse InvalidValueException fırlatır; böylece program çökmez,
 * kullanıcıya anlaşılır bir hata mesajı gösterilir.
 */
public final class Validator {

    private Validator() {
        // Yardımcı sınıf: nesnesi oluşturulamaz.
    }

    public static String requireText(String value, String fieldName, int maxLength) throws InvalidValueException {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidValueException(fieldName + " boş bırakılamaz.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new InvalidValueException(fieldName + " en fazla " + maxLength
                    + " karakter olabilir. (Girilen: " + trimmed.length() + " karakter)");
        }
        return trimmed;
    }

    public static int requireRange(int value, int min, int max, String fieldName) throws InvalidValueException {
        if (value < min || value > max) {
            throw new InvalidValueException(String.format("%s %d ile %d arasında olmalıdır. (Girilen: %d)",
                    fieldName, min, max, value));
        }
        return value;
    }

    public static double requireRange(double value, double min, double max, String fieldName) throws InvalidValueException {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < min || value > max) {
            throw new InvalidValueException(String.format("%s %.0f ile %.0f arasında olmalıdır. (Girilen: %s)",
                    fieldName, min, max, formatNumber(value)));
        }
        return value;
    }

    public static int parseInt(String text, String fieldName) throws InvalidValueException {
        if (text == null || text.trim().isEmpty()) {
            throw new InvalidValueException(fieldName + " boş bırakılamaz.");
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidValueException(fieldName + " için geçerli bir tam sayı giriniz. (Girilen: \""
                    + text.trim() + "\")", e);
        }
    }

    public static double parseDouble(String text, String fieldName) throws InvalidValueException {
        if (text == null || text.trim().isEmpty()) {
            throw new InvalidValueException(fieldName + " boş bırakılamaz.");
        }
        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new InvalidValueException(fieldName + " için geçerli bir sayı giriniz. (Girilen: \""
                    + text.trim() + "\")", e);
        }
    }

    public static String requirePin(String pin) throws InvalidValueException {
        if (pin == null || pin.trim().isEmpty()) {
            throw new InvalidValueException("PIN kodu boş bırakılamaz.");
        }
        String trimmed = pin.trim();
        if (!trimmed.matches("\\d{4,6}")) {
            throw new InvalidValueException("PIN kodu yalnızca 4-6 haneli rakamlardan oluşmalıdır. (Girilen: \""
                    + trimmed + "\")");
        }
        return trimmed;
    }

    private static String formatNumber(double value) {
        if (Double.isNaN(value)) {
            return "geçersiz sayı";
        }
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.format("%.1f", value);
    }
}
