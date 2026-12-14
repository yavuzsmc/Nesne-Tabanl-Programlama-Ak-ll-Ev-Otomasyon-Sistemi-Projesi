package akilliev.model.devices;

import akilliev.exceptions.DeviceOfflineException;
import akilliev.exceptions.InvalidValueException;
import akilliev.model.DeviceType;
import akilliev.model.Environment;
import akilliev.model.SecurityMode;

/** Hareket sensörü: tepkisi güvenlik moduna göre değişir (bkz. SmartHome.reportSensorTrigger). */
public class MotionSensor extends Sensor {
    private static final long serialVersionUID = 1L;

    public MotionSensor(String id, String name, String roomName) throws InvalidValueException {
        super(id, name, roomName);
    }

    @Override
    public String getAlarmMessage() {
        return "İZİNSİZ GİRİŞ: " + getRoomName() + " bölgesinde hareket algılandı!";
    }

    @Override
    public boolean isCritical() {
        return false;
    }

    @Override
    protected int getAutoResetMinutes() {
        return 2;
    }

    @Override
    protected void onSensorMinute(Environment env) {
        // Ev sakinleri gün içinde dolaşır: "Dışarıda" modunda değilsek ara sıra hareket algılanır.
        int hour = env.getTime().getHour();
        boolean awakeHours = hour >= 7 && hour < 23;
        if (!isTriggered() && awakeHours && env.getSecurityMode() != SecurityMode.DISARIDA
                && env.nextRandom() < 0.006) {
            try {
                trigger(env);
            } catch (DeviceOfflineException e) {
                // Sensör kapalıysa tetiklenmez; yapılacak başka bir şey yok.
            }
        }
    }

    @Override
    public DeviceType getType() {
        return DeviceType.MOTION_SENSOR;
    }
}
