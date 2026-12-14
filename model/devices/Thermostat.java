package akilliev.model.devices;

import akilliev.exceptions.InvalidValueException;
import akilliev.model.Adjustable;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.Environment;
import akilliev.model.Validator;

/**
 * Oda sıcaklığını hedef değere getirmeye çalışan termostat.
 * Her simülasyon dakikasında moduna göre (switch) ısıtma / soğutma kararı verir.
 */
public class Thermostat extends Device implements Adjustable {
    private static final long serialVersionUID = 1L;

    public static final double MIN_TARGET = 5.0;
    public static final double MAX_TARGET = 35.0;
    private static final double HYSTERESIS = 0.3;

    /** Klima / kombi ünitesinin anlık çalışma durumu. */
    public enum HvacState {
        ISITIYOR("Isıtıyor"), SOGUTUYOR("Soğutuyor"), BEKLEMEDE("Beklemede");

        private final String label;

        HvacState(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private double currentTemperature;
    private double targetTemperature = 22.0;
    private ThermostatMode mode = ThermostatMode.OTOMATIK;
    private HvacState state = HvacState.BEKLEMEDE;
    private int humidity = 45;

    public Thermostat(String id, String name, String roomName, double currentTemperature) throws InvalidValueException {
        super(id, name, roomName);
        this.currentTemperature = Validator.requireRange(currentTemperature, -30, 60, "Başlangıç sıcaklığı");
    }

    public double getCurrentTemperature() {
        return currentTemperature;
    }

    public double getTargetTemperature() {
        return targetTemperature;
    }

    public void setTargetTemperature(double target) throws InvalidValueException {
        Validator.requireRange(target, MIN_TARGET, MAX_TARGET, "Hedef sıcaklık");
        this.targetTemperature = Math.round(target * 2) / 2.0; // 0.5 derecelik adımlar
    }

    public ThermostatMode getMode() {
        return mode;
    }

    public void setMode(ThermostatMode mode) throws InvalidValueException {
        if (mode == null) {
            throw new InvalidValueException("Termostat modu seçilmelidir.");
        }
        this.mode = mode;
    }

    public HvacState getState() {
        return isOn() ? state : HvacState.BEKLEMEDE;
    }

    public int getHumidity() {
        return humidity;
    }

    @Override
    public void turnOff() {
        super.turnOff();
        state = HvacState.BEKLEMEDE;
    }

    @Override
    protected void onSimulateMinute(Environment env) {
        double outdoor = env.getOutdoorTemperature();
        // Ev yalıtımlı olduğu için iç sıcaklık dışarıya çok yavaş yaklaşır.
        double passiveDrift = (outdoor + 6 - currentTemperature) * 0.004;

        if (!isOn()) {
            state = HvacState.BEKLEMEDE;
            currentTemperature += passiveDrift;
        } else {
            double heatTarget = targetTemperature;
            double coolTarget = targetTemperature;
            boolean canHeat;
            boolean canCool;
            switch (mode) {
                case ISITMA:
                    canHeat = true;
                    canCool = false;
                    break;
                case SOGUTMA:
                    canHeat = false;
                    canCool = true;
                    break;
                case EKO:
                    canHeat = true;
                    canCool = true;
                    heatTarget = targetTemperature - 1.5; // Eko modda daha az enerji harcanır
                    coolTarget = targetTemperature + 1.5;
                    break;
                case OTOMATIK:
                default:
                    canHeat = true;
                    canCool = true;
                    break;
            }

            // Histerezisli karar yapısı: cihaz sürekli aç-kapa yapmasın.
            if (canHeat && (currentTemperature < heatTarget - HYSTERESIS
                    || (state == HvacState.ISITIYOR && currentTemperature < heatTarget))) {
                state = HvacState.ISITIYOR;
            } else if (canCool && (currentTemperature > coolTarget + HYSTERESIS
                    || (state == HvacState.SOGUTUYOR && currentTemperature > coolTarget))) {
                state = HvacState.SOGUTUYOR;
            } else {
                state = HvacState.BEKLEMEDE;
            }

            double rate = mode == ThermostatMode.EKO ? 0.05 : 0.09;
            if (state == HvacState.ISITIYOR) {
                currentTemperature += rate;
            } else if (state == HvacState.SOGUTUYOR) {
                currentTemperature -= rate;
            } else {
                currentTemperature += passiveDrift / 2;
            }
        }

        // Nem değeri küçük rastgele değişimler gösterir (35 - 65 arası).
        if (env.nextRandom() < 0.1) {
            humidity += env.nextRandom() < 0.5 ? -1 : 1;
            humidity = Math.max(35, Math.min(65, humidity));
        }
    }

    @Override
    public DeviceType getType() {
        return DeviceType.THERMOSTAT;
    }

    @Override
    public String getStatusText() {
        if (!isOn()) {
            return String.format("Kapalı • Oda %.1f°C", currentTemperature);
        }
        return String.format("%.1f°C → %.1f°C • %s", currentTemperature, targetTemperature, getState().getLabel());
    }

    @Override
    public double getPowerUsage() {
        if (!isOn()) {
            return 0.5;
        }
        switch (state) {
            case ISITIYOR:
                return mode == ThermostatMode.EKO ? 1200 : 2000;
            case SOGUTUYOR:
                return mode == ThermostatMode.EKO ? 900 : 1500;
            default:
                return 8;
        }
    }

    // Adjustable --------------------------------------------------------------
    @Override
    public int getLevel() {
        return (int) Math.round(targetTemperature);
    }

    @Override
    public void setLevel(int level) throws InvalidValueException {
        setTargetTemperature(level);
    }

    @Override
    public int getMinLevel() {
        return (int) MIN_TARGET;
    }

    @Override
    public int getMaxLevel() {
        return (int) MAX_TARGET;
    }

    @Override
    public String getLevelLabel() {
        return "Hedef sıcaklık";
    }

    @Override
    public String getLevelUnit() {
        return "°C";
    }
}
