package akilliev.model.devices;

import akilliev.exceptions.DeviceOfflineException;
import akilliev.exceptions.InvalidValueException;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.Environment;
import akilliev.model.LogLevel;

/**
 * Robot süpürge: pil yönetimi ve durum makinesi (state machine) örneği.
 * BEKLEMEDE -> TEMIZLIYOR -> (pil azalınca) SARJ_OLUYOR -> BEKLEMEDE
 */
public class RobotVacuum extends Device {
    private static final long serialVersionUID = 1L;

    public static final int MIN_BATTERY_TO_START = 20;

    /** Süpürgenin olası durumları. */
    public enum VacuumState {
        BEKLEMEDE("Beklemede"), TEMIZLIYOR("Temizliyor"), SARJ_OLUYOR("Şarj oluyor");

        private final String label;

        VacuumState(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private VacuumState state = VacuumState.BEKLEMEDE;
    private int battery = 100;
    private double cleanedArea;

    public RobotVacuum(String id, String name, String roomName) throws InvalidValueException {
        super(id, name, roomName);
        super.turnOn();
    }

    public void startCleaning() throws DeviceOfflineException, InvalidValueException {
        if (!isOn()) {
            throw new DeviceOfflineException(getName());
        }
        if (battery < MIN_BATTERY_TO_START) {
            throw new InvalidValueException("Pil yetersiz (%" + battery + "). Temizlik için en az %"
                    + MIN_BATTERY_TO_START + " pil gerekir.");
        }
        state = VacuumState.TEMIZLIYOR;
    }

    public void returnToDock() {
        state = VacuumState.SARJ_OLUYOR;
    }

    /** Test ve demo amaçlı pil seviyesini ayarlar. */
    public void setBatteryForTest(int battery) {
        this.battery = Math.max(0, Math.min(100, battery));
    }

    /** Otomasyon kuralları "aç" komutu gönderdiğinde pil yeterliyse temizliğe başlar. */
    @Override
    public void turnOn() {
        super.turnOn();
        if (battery >= MIN_BATTERY_TO_START && state == VacuumState.BEKLEMEDE) {
            state = VacuumState.TEMIZLIYOR;
        }
    }

    @Override
    public void turnOff() {
        super.turnOff();
        if (state == VacuumState.TEMIZLIYOR) {
            state = VacuumState.BEKLEMEDE;
        }
    }

    public VacuumState getState() {
        return state;
    }

    public int getBattery() {
        return battery;
    }

    public double getCleanedArea() {
        return cleanedArea;
    }

    @Override
    protected void onSimulateMinute(Environment env) {
        switch (state) {
            case TEMIZLIYOR:
                battery = Math.max(0, battery - 1);
                cleanedArea += 0.9;
                if (battery <= 15) {
                    state = VacuumState.SARJ_OLUYOR;
                    env.log(LogLevel.INFO, getName() + ": pil azaldı (%" + battery + "), şarj istasyonuna dönüyor.");
                }
                break;
            case SARJ_OLUYOR:
                battery = Math.min(100, battery + 2);
                if (battery >= 100) {
                    state = VacuumState.BEKLEMEDE;
                    env.log(LogLevel.SUCCESS, getName() + ": şarj tamamlandı.");
                }
                break;
            case BEKLEMEDE:
            default:
                break;
        }
    }

    @Override
    public DeviceType getType() {
        return DeviceType.ROBOT_VACUUM;
    }

    @Override
    public String getStatusText() {
        if (!isOn() && state != VacuumState.SARJ_OLUYOR) {
            return "Kapalı • Pil %" + battery;
        }
        return state.getLabel() + " • Pil %" + battery + String.format(" • %.0f m²", cleanedArea);
    }

    @Override
    public double getPowerUsage() {
        switch (state) {
            case TEMIZLIYOR:
                return 45;
            case SARJ_OLUYOR:
                return 25;
            default:
                return isOn() ? 2 : 0;
        }
    }
}
