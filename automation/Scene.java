package akilliev.automation;

import akilliev.exceptions.InvalidValueException;
import akilliev.exceptions.SmartHomeException;
import akilliev.model.Validator;
import akilliev.service.SmartHome;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tek tuşla birden fazla cihazı aynı anda yöneten senaryo (ör. "İyi Geceler").
 * Bir eylem hata verse bile diğer eylemler çalışmaya devam eder (her eylem ayrı try-catch).
 */
public class Scene implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final int MAX_ACTIONS = 30;

    /** Senaryo çalıştırma sonucu. */
    public static class Result {
        private final int successCount;
        private final List<String> errors;

        Result(int successCount, List<String> errors) {
            this.successCount = successCount;
            this.errors = errors;
        }

        public int getSuccessCount() {
            return successCount;
        }

        public List<String> getErrors() {
            return Collections.unmodifiableList(errors);
        }
    }

    private String name;
    private String description;
    private final String iconKey;
    private final boolean builtIn;
    private final List<HomeAction> actions = new ArrayList<>();
    private int activationCount;
    private LocalDateTime lastActivatedAt;

    public Scene(String name, String description, String iconKey, boolean builtIn) throws InvalidValueException {
        this.name = Validator.requireText(name, "Senaryo adı", 30);
        this.description = description == null || description.trim().isEmpty() ? "Özel senaryo" : description.trim();
        this.iconKey = iconKey == null ? "SCENE" : iconKey;
        this.builtIn = builtIn;
    }

    public void addAction(HomeAction action) throws InvalidValueException {
        if (action == null) {
            throw new InvalidValueException("Boş eylem eklenemez.");
        }
        if (actions.size() >= MAX_ACTIONS) {
            throw new InvalidValueException("Bir senaryoya en fazla " + MAX_ACTIONS + " eylem eklenebilir.");
        }
        actions.add(action);
    }

    /** Senaryodaki tüm eylemleri sırayla çalıştırır. */
    public Result activate(SmartHome home, LocalDateTime now) {
        int success = 0;
        List<String> errors = new ArrayList<>();
        for (HomeAction action : actions) {
            try {
                action.execute(home);
                success++;
            } catch (SmartHomeException e) {
                errors.add(e.getMessage());
            }
        }
        activationCount++;
        lastActivatedAt = now;
        return new Result(success, errors);
    }

    /** Silinen bir cihazı hedefleyen eylemleri temizler. Kaç eylemin silindiğini döndürür. */
    public int removeActionsForDevice(String deviceId) {
        int before = actions.size();
        actions.removeIf(a -> a.targetsDevice(deviceId));
        return before - actions.size();
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getIconKey() {
        return iconKey;
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public List<HomeAction> getActions() {
        return Collections.unmodifiableList(actions);
    }

    public int getActivationCount() {
        return activationCount;
    }

    public LocalDateTime getLastActivatedAt() {
        return lastActivatedAt;
    }

    @Override
    public String toString() {
        return name;
    }
}
