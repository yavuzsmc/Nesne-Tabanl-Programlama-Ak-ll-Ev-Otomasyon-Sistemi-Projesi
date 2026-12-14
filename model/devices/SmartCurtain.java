package akilliev.model.devices;

import akilliev.exceptions.InvalidValueException;
import akilliev.model.Adjustable;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.Validator;

/** Açıklık oranı (%0 kapalı - %100 tam açık) ayarlanabilen motorlu perde. */
public class SmartCurtain extends Device implements Adjustable {
    private static final long serialVersionUID = 1L;

    private int position;

    public SmartCurtain(String id, String name, String roomName) throws InvalidValueException {
        super(id, name, roomName);
        turnOn();
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) throws InvalidValueException {
        this.position = Validator.requireRange(position, 0, 100, "Perde açıklığı");
    }

    public void open() {
        position = 100;
    }

    public void close() {
        position = 0;
    }

    @Override
    public DeviceType getType() {
        return DeviceType.CURTAIN;
    }

    @Override
    public String getStatusText() {
        String state;
        if (position == 0) {
            state = "Kapalı";
        } else if (position == 100) {
            state = "Tamamen açık";
        } else {
            state = "%" + position + " açık";
        }
        return isOn() ? state : state + " • Motor kapalı";
    }

    @Override
    public double getPowerUsage() {
        return isOn() ? 0.5 : 0;
    }

    @Override
    public int getLevel() {
        return position;
    }

    @Override
    public void setLevel(int level) throws InvalidValueException {
        setPosition(level);
    }

    @Override
    public int getMinLevel() {
        return 0;
    }

    @Override
    public int getMaxLevel() {
        return 100;
    }

    @Override
    public String getLevelLabel() {
        return "Açıklık";
    }

    @Override
    public String getLevelUnit() {
        return "%";
    }
}
