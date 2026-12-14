package akilliev.model.devices;

import akilliev.exceptions.InvalidValueException;
import akilliev.model.DeviceType;

/** Duman dedektörü: kritik sensördür, tetiklenince acil durum senaryosu çalışır. */
public class SmokeDetector extends Sensor {
    private static final long serialVersionUID = 1L;

    public SmokeDetector(String id, String name, String roomName) throws InvalidValueException {
        super(id, name, roomName);
    }

    @Override
    public String getAlarmMessage() {
        return "YANGIN ALARMI: " + getRoomName() + " bölgesinde duman algılandı!";
    }

    @Override
    public boolean isCritical() {
        return true;
    }

    @Override
    protected int getAutoResetMinutes() {
        return 0; // Yangın alarmı yalnızca elle sıfırlanır.
    }

    @Override
    public DeviceType getType() {
        return DeviceType.SMOKE_DETECTOR;
    }
}
