package akilliev.model.devices;

import akilliev.exceptions.DeviceOfflineException;
import akilliev.exceptions.InvalidValueException;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.Environment;
import akilliev.model.LogLevel;

/** Canlı görüntü, kayıt, gece görüşü ve hareket algılama özellikli güvenlik kamerası. */
public class SecurityCamera extends Device {
    private static final long serialVersionUID = 1L;

    private final boolean outdoor;
    private boolean recording;
    private boolean nightVision;
    private boolean motionDetection = true;
    private int motionMinutesLeft;
    private int snapshotCount;

    public SecurityCamera(String id, String name, String roomName, boolean outdoor) throws InvalidValueException {
        super(id, name, roomName);
        this.outdoor = outdoor;
    }

    public boolean isRecording() {
        return isOn() && recording;
    }

    public void setRecording(boolean recording) throws DeviceOfflineException {
        if (recording && !isOn()) {
            throw new DeviceOfflineException(getName());
        }
        this.recording = recording;
    }

    public boolean isNightVision() {
        return nightVision;
    }

    public void setNightVision(boolean nightVision) throws DeviceOfflineException {
        if (!isOn()) {
            throw new DeviceOfflineException(getName());
        }
        this.nightVision = nightVision;
    }

    public boolean isMotionDetection() {
        return motionDetection;
    }

    public void setMotionDetection(boolean motionDetection) {
        this.motionDetection = motionDetection;
        if (!motionDetection) {
            motionMinutesLeft = 0;
        }
    }

    public boolean isMotionActive() {
        return isOn() && motionMinutesLeft > 0;
    }

    public boolean isOutdoor() {
        return outdoor;
    }

    public int getSnapshotCount() {
        return snapshotCount;
    }

    /** Fotoğraf çekme işlemi: kamera kapalıysa istisna fırlatır. */
    public void registerSnapshot() throws DeviceOfflineException {
        if (!isOn()) {
            throw new DeviceOfflineException(getName());
        }
        snapshotCount++;
    }

    /** Dışarıdan (sensör veya test butonu) hareket bildirildiğinde çağrılır. */
    public void signalMotion() {
        if (isOn() && motionDetection) {
            motionMinutesLeft = 3;
        }
    }

    @Override
    public void turnOff() {
        super.turnOff();
        recording = false;
        motionMinutesLeft = 0;
    }

    @Override
    protected void onSimulateMinute(Environment env) {
        if (motionMinutesLeft > 0) {
            motionMinutesLeft--;
        }
        // Gündüz saatlerinde ara sıra rastgele hareket (kedi, rüzgar, yoldan geçen biri...)
        int hour = env.getTime().getHour();
        boolean dayTime = hour >= 8 && hour < 22;
        if (isOn() && motionDetection && dayTime && motionMinutesLeft == 0 && env.nextRandom() < 0.01) {
            motionMinutesLeft = 2;
            env.log(LogLevel.INFO, getName() + ": görüş alanında hareket algılandı.");
        }
    }

    @Override
    public DeviceType getType() {
        return DeviceType.CAMERA;
    }

    @Override
    public String getStatusText() {
        if (!isOn()) {
            return "Çevrimdışı";
        }
        String text = isRecording() ? "Kayıt yapılıyor" : "Canlı izleniyor";
        if (nightVision) {
            text += " • Gece görüşü";
        }
        return text;
    }

    @Override
    public double getPowerUsage() {
        if (!isOn()) {
            return 0;
        }
        double watt = recording ? 7.5 : 5.0;
        if (nightVision) {
            watt += 2.0;
        }
        return watt;
    }
}
