package akilliev.automation;

import akilliev.exceptions.InvalidValueException;
import akilliev.exceptions.SmartHomeException;
import akilliev.model.Adjustable;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.LogLevel;
import akilliev.model.SecurityMode;
import akilliev.model.Validator;
import akilliev.model.devices.SecurityCamera;
import akilliev.model.devices.SmartLock;
import akilliev.service.SmartHome;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Senaryoların ve otomasyon kurallarının çalıştırdığı tek bir eylem.
 * Hedef tek bir cihaz (deviceId) ya da bir cihaz grubu (ör. "tüm lambalar") olabilir.
 * Nesneler yalnızca statik fabrika metotlarıyla oluşturulur (kurucu private).
 */
public class HomeAction implements Serializable {
    private static final long serialVersionUID = 1L;

    private final ActionType type;
    private final String targetDeviceId;
    private final DeviceType targetGroup;
    private final int value;
    private final String text;
    private final SecurityMode securityMode;

    private HomeAction(ActionType type, String targetDeviceId, DeviceType targetGroup, int value,
                       String text, SecurityMode securityMode) {
        this.type = type;
        this.targetDeviceId = targetDeviceId;
        this.targetGroup = targetGroup;
        this.value = value;
        this.text = text;
        this.securityMode = securityMode;
    }

    // ------------------------------------------------------------ Fabrika metotları

    public static HomeAction forDevice(ActionType type, String deviceId, int value) throws InvalidValueException {
        if (type == null || !type.needsDevice()) {
            throw new InvalidValueException("Bu eylem türü bir cihaz hedeflemez.");
        }
        Validator.requireText(deviceId, "Hedef cihaz", 20);
        return new HomeAction(type, deviceId, null, value, null, null);
    }

    public static HomeAction forGroup(ActionType type, DeviceType group, int value) throws InvalidValueException {
        if (type == null || !type.needsDevice() || group == null) {
            throw new InvalidValueException("Grup eylemi için eylem türü ve cihaz tipi seçilmelidir.");
        }
        return new HomeAction(type, null, group, value, null, null);
    }

    public static HomeAction runScene(String sceneName) throws InvalidValueException {
        return new HomeAction(ActionType.SENARYO_CALISTIR, null, null, 0,
                Validator.requireText(sceneName, "Senaryo adı", 30), null);
    }

    public static HomeAction setSecurity(SecurityMode mode) throws InvalidValueException {
        if (mode == null) {
            throw new InvalidValueException("Güvenlik modu seçilmelidir.");
        }
        return new HomeAction(ActionType.GUVENLIK_MODU, null, null, 0, null, mode);
    }

    public static HomeAction notify(String message) throws InvalidValueException {
        return new HomeAction(ActionType.BILDIRIM, null, null, 0,
                Validator.requireText(message, "Bildirim metni", 80), null);
    }

    // ------------------------------------------------------------ Çalıştırma

    /** Eylemi verilen ev üzerinde uygular. */
    public void execute(SmartHome home) throws SmartHomeException {
        switch (type) {
            case SENARYO_CALISTIR:
                home.activateScene(text);
                return;
            case GUVENLIK_MODU:
                home.setSecurityModeBySystem(securityMode);
                return;
            case BILDIRIM:
                home.log(LogLevel.WARNING, "Bildirim: " + text);
                return;
            default:
                break;
        }

        List<Device> targets = new ArrayList<>();
        if (targetDeviceId != null) {
            targets.add(home.findDevice(targetDeviceId)); // bulunamazsa DeviceNotFoundException
        } else {
            targets.addAll(home.getDevicesByType(targetGroup));
        }
        for (Device device : targets) {
            applyTo(device);
        }
    }

    private void applyTo(Device device) throws SmartHomeException {
        switch (type) {
            case CIHAZI_AC:
                device.turnOn();
                break;
            case CIHAZI_KAPAT:
                device.turnOff();
                break;
            case SEVIYE_AYARLA:
                if (device instanceof Adjustable) {
                    device.turnOn();
                    ((Adjustable) device).setLevel(value);
                } else {
                    throw new InvalidValueException(device.getName() + " seviye ayarını desteklemiyor.");
                }
                break;
            case KILITLE:
                if (device instanceof SmartLock) {
                    ((SmartLock) device).lock();
                }
                break;
            case KAYDI_BASLAT:
                if (device instanceof SecurityCamera) {
                    device.turnOn();
                    ((SecurityCamera) device).setRecording(true);
                }
                break;
            case KAYDI_DURDUR:
                if (device instanceof SecurityCamera) {
                    ((SecurityCamera) device).setRecording(false);
                }
                break;
            default:
                break;
        }
    }

    // ------------------------------------------------------------ Açıklama

    public String describe(SmartHome home) {
        switch (type) {
            case SENARYO_CALISTIR:
                return "\"" + text + "\" senaryosunu çalıştır";
            case GUVENLIK_MODU:
                return "Güvenlik modu → " + securityMode.getDisplayName();
            case BILDIRIM:
                return "Bildirim: " + text;
            default:
                break;
        }
        String target;
        if (targetDeviceId != null) {
            Device d = home == null ? null : home.findDeviceOrNull(targetDeviceId);
            target = d == null ? targetDeviceId + " (silinmiş)" : d.getName();
        } else {
            target = "Tüm " + targetGroup.getDisplayName().toLowerCase() + " cihazları";
        }
        String result = target + " → " + type.getDisplayName();
        if (type == ActionType.SEVIYE_AYARLA) {
            result += " (" + value + (targetGroup == DeviceType.THERMOSTAT || isThermostatTarget(home) ? "°C" : "%") + ")";
        }
        return result;
    }

    private boolean isThermostatTarget(SmartHome home) {
        if (targetDeviceId == null || home == null) {
            return false;
        }
        Device d = home.findDeviceOrNull(targetDeviceId);
        return d != null && d.getType() == DeviceType.THERMOSTAT;
    }

    public boolean targetsDevice(String deviceId) {
        return targetDeviceId != null && targetDeviceId.equals(deviceId);
    }

    public ActionType getType() {
        return type;
    }

    public String getTargetDeviceId() {
        return targetDeviceId;
    }

    public DeviceType getTargetGroup() {
        return targetGroup;
    }

    public int getValue() {
        return value;
    }

    public String getText() {
        return text;
    }

    public SecurityMode getSecurityMode() {
        return securityMode;
    }
}
