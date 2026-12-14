package akilliev.model;

import akilliev.exceptions.InvalidValueException;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Tüm akıllı cihazların SOYUT (abstract) üst sınıfı.
 *
 * - Kapsülleme: Alanlar private'tır, yalnızca doğrulama yapan metotlarla değiştirilebilir.
 * - Kalıtım: SmartLight, Thermostat, SecurityCamera ... bu sınıftan türetilir.
 * - Soyutlama: getType(), getStatusText() ve getPowerUsage() her alt sınıfta farklı yazılır.
 * - Şablon metot: simulateMinute() ortak işi yapar, alt sınıfa özel kısmı onSimulateMinute() ile çağırır.
 */
public abstract class Device implements Controllable, EnergyConsumer, Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final LocalDateTime installedAt;
    private String name;
    private String roomName;
    private boolean on;
    private double totalEnergyKwh;

    protected Device(String id, String name, String roomName) throws InvalidValueException {
        if (id == null || id.trim().isEmpty()) {
            throw new InvalidValueException("Cihaz kimliği (ID) boş olamaz.");
        }
        this.id = id.trim();
        setName(name);
        setRoomName(roomName);
        this.installedAt = LocalDateTime.now();
    }

    // ---------------------------------------------------------------- Soyut metotlar

    /** Cihazın tipi (her alt sınıf kendi tipini döndürür). */
    public abstract DeviceType getType();

    /** Kullanıcıya gösterilecek kısa durum metni. */
    public abstract String getStatusText();

    /** Anlık güç tüketimi (Watt). */
    @Override
    public abstract double getPowerUsage();

    // ---------------------------------------------------------------- Simülasyon

    /**
     * Simülasyon saatinde geçen her 1 dakika için çağrılır.
     * Enerji sayacını günceller, sonra alt sınıfın kendi davranışını çalıştırır.
     */
    public final void simulateMinute(Environment env) {
        totalEnergyKwh += getPowerUsage() / 1000.0 / 60.0;
        onSimulateMinute(env);
    }

    /** Alt sınıfların isteğe bağlı olarak ezebileceği (override) simülasyon kancası. */
    protected void onSimulateMinute(Environment env) {
        // Varsayılan: ek davranış yok.
    }

    // ---------------------------------------------------------------- Controllable

    @Override
    public void turnOn() {
        on = true;
    }

    @Override
    public void turnOff() {
        on = false;
    }

    @Override
    public boolean isOn() {
        return on;
    }

    // ---------------------------------------------------------------- Getter / Setter

    public final String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) throws InvalidValueException {
        this.name = Validator.requireText(name, "Cihaz adı", 30);
    }

    public String getRoomName() {
        return roomName;
    }

    public final void setRoomName(String roomName) throws InvalidValueException {
        this.roomName = Validator.requireText(roomName, "Oda", 25);
    }

    public double getTotalEnergyKwh() {
        return totalEnergyKwh;
    }

    public LocalDateTime getInstalledAt() {
        return installedAt;
    }

    @Override
    public String toString() {
        return name + " (" + roomName + ")";
    }
}
