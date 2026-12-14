package akilliev.model.devices;

import akilliev.exceptions.InvalidValueException;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.Environment;
import akilliev.model.LogLevel;
import akilliev.model.Validator;

/**
 * Bağlı bir cihazı uzaktan açıp kapatan akıllı priz.
 * 16A sigorta sınırı (3680 W) aşılırsa yük kabul edilmez.
 * Zamanlayıcı kurulursa süre dolunca priz kendini kapatır.
 */
public class SmartPlug extends Device {
    private static final long serialVersionUID = 1L;

    public static final int MAX_LOAD_WATT = 3680;

    private String applianceName;
    private int loadWatts;
    private int timerMinutesLeft;

    public SmartPlug(String id, String name, String roomName, String applianceName, int loadWatts) throws InvalidValueException {
        super(id, name, roomName);
        setApplianceName(applianceName);
        setLoadWatts(loadWatts);
    }

    public String getApplianceName() {
        return applianceName;
    }

    public void setApplianceName(String applianceName) throws InvalidValueException {
        this.applianceName = Validator.requireText(applianceName, "Bağlı cihaz adı", 25);
    }

    public int getLoadWatts() {
        return loadWatts;
    }

    public void setLoadWatts(int loadWatts) throws InvalidValueException {
        if (loadWatts > MAX_LOAD_WATT) {
            throw new InvalidValueException("Aşırı yük! Priz en fazla " + MAX_LOAD_WATT
                    + " W taşıyabilir. (Girilen: " + loadWatts + " W)");
        }
        this.loadWatts = Validator.requireRange(loadWatts, 1, MAX_LOAD_WATT, "Cihaz gücü (W)");
    }

    public int getTimerMinutesLeft() {
        return timerMinutesLeft;
    }

    /** Prizi belirtilen dakika sonra kapanacak şekilde ayarlar. 0 = zamanlayıcıyı iptal et. */
    public void setTimer(int minutes) throws InvalidValueException {
        this.timerMinutesLeft = Validator.requireRange(minutes, 0, 720, "Zamanlayıcı (dakika)");
        if (minutes > 0) {
            turnOn();
        }
    }

    @Override
    public void turnOff() {
        super.turnOff();
        timerMinutesLeft = 0;
    }

    @Override
    protected void onSimulateMinute(Environment env) {
        if (timerMinutesLeft > 0 && isOn()) {
            timerMinutesLeft--;
            if (timerMinutesLeft == 0) {
                turnOff();
                env.log(LogLevel.INFO, getName() + ": zamanlayıcı doldu, " + applianceName + " kapatıldı.");
            }
        }
    }

    @Override
    public DeviceType getType() {
        return DeviceType.PLUG;
    }

    @Override
    public String getStatusText() {
        if (!isOn()) {
            return "Kapalı • " + applianceName;
        }
        String text = applianceName + " • " + loadWatts + " W";
        if (timerMinutesLeft > 0) {
            text += " • " + timerMinutesLeft + " dk kaldı";
        }
        return text;
    }

    @Override
    public double getPowerUsage() {
        return isOn() ? loadWatts : 0.3;
    }
}
