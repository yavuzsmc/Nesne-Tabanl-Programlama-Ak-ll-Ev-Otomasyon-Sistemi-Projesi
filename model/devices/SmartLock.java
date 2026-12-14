package akilliev.model.devices;

import akilliev.exceptions.AuthenticationException;
import akilliev.exceptions.DeviceOfflineException;
import akilliev.exceptions.InvalidValueException;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.Environment;
import akilliev.model.LogLevel;
import akilliev.model.Validator;

/**
 * PIN korumalı akıllı kapı kilidi.
 * - 3 kez hatalı PIN girilirse 5 dakika boyunca kilit güvenlik bloğuna girer.
 * - Otomatik kilit açıksa, kapı 5 dakika açık kalınca kendini kilitler.
 */
public class SmartLock extends Device {
    private static final long serialVersionUID = 1L;

    public static final int MAX_ATTEMPTS = 3;
    public static final int AUTO_LOCK_MINUTES = 5;
    public static final int LOCKOUT_MINUTES = 5;

    private String pin;
    private boolean locked = true;
    private boolean autoLock = true;
    private int failedAttempts;
    private int lockoutMinutesLeft;
    private int unlockedMinutes;

    public SmartLock(String id, String name, String roomName, String pin) throws InvalidValueException {
        super(id, name, roomName);
        this.pin = Validator.requirePin(pin);
        turnOn();
    }

    public boolean isLocked() {
        return locked;
    }

    public void lock() {
        locked = true;
        unlockedMinutes = 0;
    }

    /** PIN doğrulaması yaparak kilidi açar. Hatalı PIN girişi AuthenticationException fırlatır. */
    public void unlock(String enteredPin) throws AuthenticationException, DeviceOfflineException {
        if (!isOn()) {
            throw new DeviceOfflineException(getName());
        }
        if (lockoutMinutesLeft > 0) {
            throw new AuthenticationException("Çok fazla hatalı deneme yapıldı! Kilit " + lockoutMinutesLeft
                    + " dakika boyunca güvenlik bloğunda.");
        }
        if (enteredPin == null || !enteredPin.trim().equals(pin)) {
            failedAttempts++;
            if (failedAttempts >= MAX_ATTEMPTS) {
                lockoutMinutesLeft = LOCKOUT_MINUTES;
                failedAttempts = 0;
                throw new AuthenticationException("Hatalı PIN! " + MAX_ATTEMPTS
                        + " hatalı deneme yapıldığı için kilit " + LOCKOUT_MINUTES + " dakika bloke edildi.");
            }
            throw new AuthenticationException("Hatalı PIN! Kalan deneme hakkı: " + (MAX_ATTEMPTS - failedAttempts));
        }
        failedAttempts = 0;
        locked = false;
        unlockedMinutes = 0;
    }

    /** Acil durumda (yangın) PIN sormadan kilidi açar. */
    public void emergencyUnlock() {
        locked = false;
        unlockedMinutes = -60; // acil durumda 1 saat boyunca otomatik kilitlenmez
    }

    public void changePin(String oldPin, String newPin) throws AuthenticationException, InvalidValueException {
        if (oldPin == null || !oldPin.trim().equals(pin)) {
            throw new AuthenticationException("Mevcut PIN hatalı.");
        }
        this.pin = Validator.requirePin(newPin);
    }

    public boolean isAutoLock() {
        return autoLock;
    }

    public void setAutoLock(boolean autoLock) {
        this.autoLock = autoLock;
    }

    public int getLockoutMinutesLeft() {
        return lockoutMinutesLeft;
    }

    @Override
    protected void onSimulateMinute(Environment env) {
        if (lockoutMinutesLeft > 0) {
            lockoutMinutesLeft--;
            if (lockoutMinutesLeft == 0) {
                env.log(LogLevel.INFO, getName() + ": güvenlik bloğu kaldırıldı.");
            }
        }
        if (!locked && autoLock && isOn()) {
            unlockedMinutes++;
            if (unlockedMinutes >= AUTO_LOCK_MINUTES) {
                lock();
                env.log(LogLevel.INFO, getName() + " " + AUTO_LOCK_MINUTES
                        + " dakika açık kaldığı için otomatik olarak kilitlendi.");
            }
        }
    }

    @Override
    public DeviceType getType() {
        return DeviceType.LOCK;
    }

    @Override
    public String getStatusText() {
        if (lockoutMinutesLeft > 0) {
            return "Güvenlik bloğu (" + lockoutMinutesLeft + " dk)";
        }
        String text = locked ? "Kilitli" : "Kilit açık";
        if (!isOn()) {
            text += " • Bağlantı yok";
        }
        return text;
    }

    @Override
    public double getPowerUsage() {
        return isOn() ? 0.8 : 0;
    }
}
