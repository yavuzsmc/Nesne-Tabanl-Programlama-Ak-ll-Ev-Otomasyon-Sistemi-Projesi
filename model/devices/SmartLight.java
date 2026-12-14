package akilliev.model.devices;

import akilliev.exceptions.InvalidValueException;
import akilliev.model.Adjustable;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.Validator;

/** Parlaklığı (%0-100) ve ışık rengi ayarlanabilen akıllı LED lamba. */
public class SmartLight extends Device implements Adjustable {
    private static final long serialVersionUID = 1L;

    public static final double MAX_WATT = 12.0;
    public static final double STANDBY_WATT = 0.3;

    private int brightness = 80;
    private int colorRgb = 0xFFD9A0; // sıcak beyaz

    public SmartLight(String id, String name, String roomName) throws InvalidValueException {
        super(id, name, roomName);
    }

    public SmartLight(String id, String name, String roomName, int brightness, int colorRgb) throws InvalidValueException {
        this(id, name, roomName);
        setBrightness(brightness);
        setColorRgb(colorRgb);
    }

    public int getBrightness() {
        return brightness;
    }

    public void setBrightness(int brightness) throws InvalidValueException {
        this.brightness = Validator.requireRange(brightness, 0, 100, "Parlaklık");
    }

    public int getColorRgb() {
        return colorRgb;
    }

    public void setColorRgb(int colorRgb) {
        this.colorRgb = colorRgb & 0xFFFFFF;
    }

    @Override
    public DeviceType getType() {
        return DeviceType.LIGHT;
    }

    @Override
    public String getStatusText() {
        return isOn() ? "Açık • %" + brightness + " parlaklık" : "Kapalı";
    }

    @Override
    public double getPowerUsage() {
        if (!isOn()) {
            return STANDBY_WATT;
        }
        return MAX_WATT * Math.max(brightness, 3) / 100.0;
    }

    // Adjustable --------------------------------------------------------------
    @Override
    public int getLevel() {
        return brightness;
    }

    @Override
    public void setLevel(int level) throws InvalidValueException {
        setBrightness(level);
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
        return "Parlaklık";
    }

    @Override
    public String getLevelUnit() {
        return "%";
    }
}
