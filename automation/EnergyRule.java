package akilliev.automation;

import akilliev.exceptions.InvalidValueException;
import akilliev.model.Validator;
import akilliev.service.SmartHome;

import java.time.LocalDateTime;

/** Evin anlık toplam gücü belirli bir limiti aştığında çalışan kural. */
public class EnergyRule extends AutomationRule {
    private static final long serialVersionUID = 1L;

    private final int limitWatts;

    public EnergyRule(int id, String name, int limitWatts, HomeAction action) throws InvalidValueException {
        super(id, name, action);
        this.limitWatts = Validator.requireRange(limitWatts, 100, 20000, "Güç limiti (W)");
    }

    @Override
    protected boolean checkCondition(SmartHome home, LocalDateTime now) {
        return home.getTotalPower() > limitWatts;
    }

    @Override
    public String getTriggerDescription() {
        return "Anlık tüketim " + limitWatts + " W üstüne çıkarsa";
    }

    @Override
    public String getTypeName() {
        return "Enerji";
    }

    public int getLimitWatts() {
        return limitWatts;
    }
}
