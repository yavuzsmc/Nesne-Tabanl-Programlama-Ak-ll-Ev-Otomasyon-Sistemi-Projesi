package akilliev.model.devices;

import akilliev.exceptions.DeviceOfflineException;
import akilliev.exceptions.InvalidValueException;
import akilliev.model.Device;
import akilliev.model.Environment;
import akilliev.model.LogLevel;

import java.time.LocalDateTime;

/**
 * Tüm sensörlerin SOYUT üst sınıfı (iki seviyeli kalıtım: Device -> Sensor -> SmokeDetector).
 * Ortak davranış (tetiklenme, pil takibi) burada; alarm mesajı ve kritiklik alt sınıflarda.
 */
public abstract class Sensor extends Device {
    private static final long serialVersionUID = 1L;

    private boolean triggered;
    private LocalDateTime lastTriggeredAt;
    private int batteryLevel = 100;
    private int minutesSinceBatteryDrop;
    private int minutesSinceTrigger;
    private boolean lowBatteryWarned;

    protected Sensor(String id, String name, String roomName) throws InvalidValueException {
        super(id, name, roomName);
        turnOn();
    }

    /** Sensöre özgü alarm mesajı. */
    public abstract String getAlarmMessage();

    /** Kritik sensörler (ör. duman) güvenlik modu ne olursa olsun alarm verir. */
    public abstract boolean isCritical();

    /** Tetiklenen sensörün kaç dakika sonra kendiliğinden normale döneceği (0 = elle sıfırlanır). */
    protected abstract int getAutoResetMinutes();

    /** Sensörü tetikler ve ortamı (alarm sistemini) bilgilendirir. */
    public void trigger(Environment env) throws DeviceOfflineException {
        if (!isOn()) {
            throw new DeviceOfflineException(getName());
        }
        triggered = true;
        minutesSinceTrigger = 0;
        lastTriggeredAt = env.getTime();
        env.reportSensorTrigger(this);
    }

    public void reset() {
        triggered = false;
        minutesSinceTrigger = 0;
    }

    public boolean isTriggered() {
        return triggered;
    }

    public LocalDateTime getLastTriggeredAt() {
        return lastTriggeredAt;
    }

    public int getBatteryLevel() {
        return batteryLevel;
    }

    public void replaceBattery() {
        batteryLevel = 100;
        lowBatteryWarned = false;
    }

    @Override
    public void turnOff() {
        super.turnOff();
        reset();
    }

    @Override
    protected final void onSimulateMinute(Environment env) {
        if (!isOn()) {
            return;
        }
        // Pil her 6 saatte %1 azalır.
        minutesSinceBatteryDrop++;
        if (minutesSinceBatteryDrop >= 360 && batteryLevel > 0) {
            batteryLevel--;
            minutesSinceBatteryDrop = 0;
        }
        if (batteryLevel <= 15 && !lowBatteryWarned) {
            lowBatteryWarned = true;
            env.log(LogLevel.WARNING, getName() + ": pil seviyesi düşük (%" + batteryLevel + ").");
        }
        if (triggered && getAutoResetMinutes() > 0) {
            minutesSinceTrigger++;
            if (minutesSinceTrigger >= getAutoResetMinutes()) {
                reset();
            }
        }
        onSensorMinute(env);
    }

    /** Alt sınıfların sensöre özgü dakikalık davranışı. */
    protected void onSensorMinute(Environment env) {
        // varsayılan: ek davranış yok
    }

    @Override
    public String getStatusText() {
        if (!isOn()) {
            return "Devre dışı";
        }
        if (triggered) {
            return "TETİKLENDİ!";
        }
        return "Normal • Pil %" + batteryLevel;
    }

    @Override
    public double getPowerUsage() {
        return isOn() ? 0.2 : 0;
    }
}
