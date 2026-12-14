package akilliev.model;

import akilliev.model.devices.Sensor;

import java.time.LocalDateTime;

/**
 * Cihazların simülasyon sırasında dış dünyayı (saat, hava sıcaklığı, günlük, alarm sistemi)
 * görebilmesi için kullandığı arayüz. Cihazlar SmartHome sınıfını doğrudan tanımaz,
 * yalnızca bu arayüzü bilir (gevşek bağlılık / loose coupling).
 */
public interface Environment {
    LocalDateTime getTime();

    double getOutdoorTemperature();

    SecurityMode getSecurityMode();

    double nextRandom();

    void log(LogLevel level, String message);

    void reportSensorTrigger(Sensor sensor);
}
