package akilliev.service;

import akilliev.exceptions.InvalidValueException;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.Validator;
import akilliev.model.devices.MotionSensor;
import akilliev.model.devices.RobotVacuum;
import akilliev.model.devices.SecurityCamera;
import akilliev.model.devices.SmartCurtain;
import akilliev.model.devices.SmartLight;
import akilliev.model.devices.SmartLock;
import akilliev.model.devices.SmartPlug;
import akilliev.model.devices.SmokeDetector;
import akilliev.model.devices.Thermostat;

/**
 * Fabrika (Factory) deseni: Cihaz tipine göre doğru alt sınıfın nesnesini üretir.
 * Arayüz hangi sınıfın oluşturulacağını bilmek zorunda kalmaz.
 */
public final class DeviceFactory {

    private DeviceFactory() {
    }

    /**
     * @param extra1 Kilit için PIN, priz için bağlı cihaz adı, kamera için "dış mekan" bilgisi
     * @param extra2 Priz için cihaz gücü (W)
     */
    public static Device create(DeviceType type, String id, String name, String room,
                                String extra1, String extra2) throws InvalidValueException {
        if (type == null) {
            throw new InvalidValueException("Cihaz tipi seçilmelidir.");
        }
        switch (type) {
            case LIGHT:
                SmartLight light = new SmartLight(id, name, room);
                light.turnOn();
                return light;
            case THERMOSTAT:
                Thermostat thermostat = new Thermostat(id, name, room, 20.5);
                thermostat.turnOn();
                return thermostat;
            case CAMERA:
                SecurityCamera camera = new SecurityCamera(id, name, room, Boolean.parseBoolean(extra1));
                camera.turnOn();
                return camera;
            case LOCK:
                return new SmartLock(id, name, room, extra1);
            case CURTAIN:
                return new SmartCurtain(id, name, room);
            case PLUG:
                int watts = Validator.parseInt(extra2, "Cihaz gücü (W)");
                return new SmartPlug(id, name, room, extra1, watts);
            case SMOKE_DETECTOR:
                return new SmokeDetector(id, name, room);
            case MOTION_SENSOR:
                return new MotionSensor(id, name, room);
            case ROBOT_VACUUM:
                return new RobotVacuum(id, name, room);
            default:
                throw new InvalidValueException("Desteklenmeyen cihaz tipi: " + type);
        }
    }
}
