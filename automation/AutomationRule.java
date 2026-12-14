package akilliev.automation;

import akilliev.exceptions.InvalidValueException;
import akilliev.exceptions.SmartHomeException;
import akilliev.model.Validator;
import akilliev.service.SmartHome;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Otomasyon kurallarının SOYUT üst sınıfı: "EĞER (koşul) İSE (eylem)".
 * Kural, koşul yanlıştan doğruya döndüğü anda (kenar tetikleme) bir kez çalışır;
 * böylece koşul doğru kaldığı sürece her dakika tekrar tekrar çalışmaz.
 */
public abstract class AutomationRule implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final HomeAction action;
    private String name;
    private boolean enabled = true;
    private boolean lastConditionState;
    private int triggerCount;
    private LocalDateTime lastTriggeredAt;

    protected AutomationRule(int id, String name, HomeAction action) throws InvalidValueException {
        if (action == null) {
            throw new InvalidValueException("Kural için bir eylem seçilmelidir.");
        }
        this.id = id;
        this.name = Validator.requireText(name, "Kural adı", 40);
        this.action = action;
    }

    /** Koşul şu an sağlanıyor mu? (Alt sınıflar kendi koşulunu yazar.) */
    protected abstract boolean checkCondition(SmartHome home, LocalDateTime now);

    /** Tetikleyicinin okunabilir açıklaması (ör. "Her gün 07:30"). */
    public abstract String getTriggerDescription();

    /** Kural türünün adı. */
    public abstract String getTypeName();

    /** Bu dakikada kural çalışmalı mı? */
    public final boolean shouldFire(SmartHome home, LocalDateTime now) {
        boolean condition = checkCondition(home, now);
        boolean fire = enabled && condition && !lastConditionState;
        lastConditionState = condition;
        return fire;
    }

    /** Kuralın eylemini çalıştırır. */
    public final void fire(SmartHome home, LocalDateTime now) throws SmartHomeException {
        triggerCount++;
        lastTriggeredAt = now;
        action.execute(home);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public HomeAction getAction() {
        return action;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getTriggerCount() {
        return triggerCount;
    }

    public LocalDateTime getLastTriggeredAt() {
        return lastTriggeredAt;
    }
}
