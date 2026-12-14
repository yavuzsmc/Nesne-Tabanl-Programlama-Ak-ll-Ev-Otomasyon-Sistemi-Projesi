package akilliev.service;

import akilliev.automation.AutomationRule;
import akilliev.automation.Scene;
import akilliev.exceptions.AuthenticationException;
import akilliev.exceptions.DeviceNotFoundException;
import akilliev.exceptions.DuplicateDeviceException;
import akilliev.exceptions.InvalidValueException;
import akilliev.exceptions.PermissionDeniedException;
import akilliev.exceptions.SmartHomeException;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.Environment;
import akilliev.model.LogLevel;
import akilliev.model.Room;
import akilliev.model.SecurityMode;
import akilliev.model.Validator;
import akilliev.model.devices.MotionSensor;
import akilliev.model.devices.SecurityCamera;
import akilliev.model.devices.Sensor;
import akilliev.model.devices.SmartCurtain;
import akilliev.model.devices.SmartLight;
import akilliev.model.devices.SmartLock;
import akilliev.model.devices.SmartPlug;
import akilliev.model.devices.Thermostat;
import akilliev.model.users.User;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Akıllı evin merkezi kontrol sınıfı (Facade).
 * Odalar, cihazlar, senaryolar, kurallar, kullanıcılar, güvenlik ve enerji takibi burada yönetilir.
 * Environment arayüzünü uygulayarak cihazlara saat, sıcaklık ve günlük hizmeti sağlar.
 */
public class SmartHome implements Environment, Serializable {
    private static final long serialVersionUID = 1L;

    public static final int MAX_DEVICES = 60;
    public static final int MAX_ROOMS = 15;
    private static final int MAX_SCENE_DEPTH = 3;
    private static final int HISTORY_SIZE = 48;
    private static final double[] MONTHLY_MEAN_TEMP = {5, 6, 9, 13, 18, 23, 26, 26, 22, 17, 11, 7};

    private String homeName;
    private final List<Room> rooms = new ArrayList<>();
    private final List<Device> devices = new ArrayList<>();
    private final List<Scene> scenes = new ArrayList<>();
    private final List<AutomationRule> rules = new ArrayList<>();
    private final List<User> users = new ArrayList<>();
    private final EventLog eventLog = new EventLog();

    private int ruleCounter;
    private SecurityMode securityMode = SecurityMode.DEVRE_DISI;
    private String securityPin = "1234";
    private boolean alarmActive;
    private boolean fireAlarm;
    private String alarmMessage = "";

    private LocalDateTime simTime;
    private double outdoorTemperature;
    private double weatherOffset;
    private double electricityPrice = 2.60;
    private final double[] hourlyEnergy = new double[24];
    private double todayEnergyKwh;
    private double yesterdayEnergyKwh;
    private double energyThisHour;
    private final List<double[]> temperatureHistory = new ArrayList<>();
    private final List<String> temperatureLabels = new ArrayList<>();

    // transient alanlar dosyaya kaydedilmez (arayüz dinleyicileri, oturumdaki kullanıcı...)
    private transient List<HomeListener> listeners;
    private transient Random random;
    private transient User currentUser;
    private transient int sceneDepth;

    public SmartHome(String homeName) throws InvalidValueException {
        setHomeNameInternal(homeName);
        this.simTime = LocalDateTime.now().withSecond(0).withNano(0);
        this.outdoorTemperature = computeOutdoorTemperature(simTime);
    }

    // =================================================================== Dinleyiciler (Observer)

    private List<HomeListener> listeners() {
        if (listeners == null) {
            listeners = new ArrayList<>();
        }
        return listeners;
    }

    public void addListener(HomeListener listener) {
        listeners().add(listener);
    }

    public void removeListener(HomeListener listener) {
        listeners().remove(listener);
    }

    public void clearListeners() {
        listeners().clear();
    }

    public void fireStateChanged() {
        for (HomeListener l : new ArrayList<>(listeners())) {
            l.onStateChanged();
        }
    }

    public void fireStructureChanged() {
        for (HomeListener l : new ArrayList<>(listeners())) {
            l.onStructureChanged();
        }
    }

    // =================================================================== Kullanıcılar ve yetki

    public void addUser(User user) throws DuplicateDeviceException {
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(user.getUsername())) {
                throw new DuplicateDeviceException("Bu kullanıcı adı zaten kayıtlı: " + user.getUsername());
            }
        }
        users.add(user);
    }

    /** Kullanıcı adı ve şifreyi doğrular. Hatalıysa AuthenticationException fırlatır. */
    public User authenticate(String username, String password) throws AuthenticationException, InvalidValueException {
        String name = Validator.requireText(username, "Kullanıcı adı", 20);
        Validator.requireText(password, "Şifre", 30);
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(name)) {
                if (u.checkPassword(password)) {
                    return u;
                }
                throw new AuthenticationException("Şifre hatalı.");
            }
        }
        throw new AuthenticationException("\"" + name + "\" adında bir kullanıcı bulunamadı.");
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
        if (user != null) {
            log(LogLevel.INFO, user.getDisplayName() + " (" + user.getRoleName() + ") sisteme giriş yaptı.");
        }
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public List<User> getUsers() {
        return Collections.unmodifiableList(users);
    }

    private void checkDevicePermission(String operation) throws PermissionDeniedException {
        if (currentUser != null && !currentUser.canManageDevices()) {
            throw new PermissionDeniedException(currentUser.getRoleName(), operation);
        }
    }

    private void checkAutomationPermission(String operation) throws PermissionDeniedException {
        if (currentUser != null && !currentUser.canManageAutomation()) {
            throw new PermissionDeniedException(currentUser.getRoleName(), operation);
        }
    }

    private void checkSettingsPermission(String operation) throws PermissionDeniedException {
        if (currentUser != null && !currentUser.canChangeSettings()) {
            throw new PermissionDeniedException(currentUser.getRoleName(), operation);
        }
    }

    // =================================================================== Odalar

    public List<Room> getRooms() {
        return Collections.unmodifiableList(rooms);
    }

    public List<String> getRoomNames() {
        List<String> names = new ArrayList<>();
        for (Room r : rooms) {
            names.add(r.getName());
        }
        return names;
    }

    public boolean hasRoom(String name) {
        for (Room r : rooms) {
            if (r.getName().equalsIgnoreCase(name == null ? "" : name.trim())) {
                return true;
            }
        }
        return false;
    }

    public void addRoom(String name) throws SmartHomeException {
        checkDevicePermission("Oda ekleme");
        Room room = new Room(name); // ad doğrulaması kurucuda yapılır
        if (hasRoom(room.getName())) {
            throw new DuplicateDeviceException("\"" + room.getName() + "\" adında bir oda zaten var.");
        }
        if (rooms.size() >= MAX_ROOMS) {
            throw new InvalidValueException("En fazla " + MAX_ROOMS + " oda eklenebilir.");
        }
        rooms.add(room);
        log(LogLevel.SUCCESS, "Yeni oda eklendi: " + room.getName());
        fireStructureChanged();
    }

    /** Sistem kurulumu için yetki kontrolü yapmadan oda ekler. */
    void addRoomInternal(String name) throws InvalidValueException {
        rooms.add(new Room(name));
    }

    public void removeRoom(String name) throws SmartHomeException {
        checkDevicePermission("Oda silme");
        Room target = null;
        for (Room r : rooms) {
            if (r.getName().equalsIgnoreCase(name)) {
                target = r;
                break;
            }
        }
        if (target == null) {
            throw new InvalidValueException("Oda bulunamadı: " + name);
        }
        int count = getDevicesInRoom(target.getName()).size();
        if (count > 0) {
            throw new SmartHomeException("\"" + target.getName() + "\" odasında " + count
                    + " cihaz var. Önce bu cihazları silin veya başka odaya taşıyın.");
        }
        if (rooms.size() == 1) {
            throw new SmartHomeException("Evde en az bir oda bulunmalıdır.");
        }
        rooms.remove(target);
        log(LogLevel.INFO, "Oda silindi: " + target.getName());
        fireStructureChanged();
    }

    // =================================================================== Cihazlar

    public List<Device> getDevices() {
        return Collections.unmodifiableList(devices);
    }

    public List<Device> getDevicesInRoom(String roomName) {
        List<Device> result = new ArrayList<>();
        for (Device d : devices) {
            if (d.getRoomName().equalsIgnoreCase(roomName)) {
                result.add(d);
            }
        }
        return result;
    }

    public List<Device> getDevicesByType(DeviceType type) {
        List<Device> result = new ArrayList<>();
        for (Device d : devices) {
            if (d.getType() == type) {
                result.add(d);
            }
        }
        return result;
    }

    /** Generic (tür parametreli) metot: istenen sınıftaki tüm cihazları döndürür. */
    public <T extends Device> List<T> getDevicesOf(Class<T> type) {
        List<T> result = new ArrayList<>();
        for (Device d : devices) {
            if (type.isInstance(d)) {
                result.add(type.cast(d));
            }
        }
        return result;
    }

    public Device findDevice(String id) throws DeviceNotFoundException {
        Device d = findDeviceOrNull(id);
        if (d == null) {
            throw new DeviceNotFoundException(id);
        }
        return d;
    }

    public Device findDeviceOrNull(String id) {
        if (id == null) {
            return null;
        }
        for (Device d : devices) {
            if (d.getId().equalsIgnoreCase(id.trim())) {
                return d;
            }
        }
        return null;
    }

    /** İlgili tip için kullanılmayan ilk kimliği üretir (ör. LMB-004). */
    public String generateDeviceId(DeviceType type) {
        for (int n = 1; n < 1000; n++) {
            String candidate = String.format("%s-%03d", type.getIdPrefix(), n);
            if (findDeviceOrNull(candidate) == null) {
                return candidate;
            }
        }
        return type.getIdPrefix() + "-" + System.currentTimeMillis();
    }

    public void addDevice(Device device) throws SmartHomeException {
        checkDevicePermission("Cihaz ekleme");
        addDeviceInternal(device);
        log(LogLevel.SUCCESS, "Yeni cihaz eklendi: " + device.getName() + " (" + device.getType().getDisplayName()
                + ", " + device.getRoomName() + ")");
        fireStructureChanged();
    }

    void addDeviceInternal(Device device) throws SmartHomeException {
        if (device == null) {
            throw new InvalidValueException("Eklenecek cihaz boş olamaz.");
        }
        if (devices.size() >= MAX_DEVICES) {
            throw new InvalidValueException("Maksimum cihaz sayısına (" + MAX_DEVICES + ") ulaşıldı.");
        }
        if (!hasRoom(device.getRoomName())) {
            throw new InvalidValueException("\"" + device.getRoomName() + "\" adında bir oda yok. Önce odayı ekleyin.");
        }
        if (findDeviceOrNull(device.getId()) != null) {
            throw new DuplicateDeviceException("Bu kimliğe sahip bir cihaz zaten var: " + device.getId());
        }
        for (Device d : devices) {
            if (d.getRoomName().equalsIgnoreCase(device.getRoomName()) && d.getName().equalsIgnoreCase(device.getName())) {
                throw new DuplicateDeviceException("\"" + device.getRoomName() + "\" odasında \"" + device.getName()
                        + "\" adında bir cihaz zaten var.");
            }
        }
        devices.add(device);
    }

    public void removeDevice(String id) throws SmartHomeException {
        checkDevicePermission("Cihaz silme");
        Device device = findDevice(id);
        devices.remove(device);

        // Silinen cihaza bağlı kural ve senaryo eylemlerini de temizle (veri bütünlüğü).
        int removedRules = 0;
        for (int i = rules.size() - 1; i >= 0; i--) {
            if (rules.get(i).getAction().targetsDevice(device.getId())) {
                rules.remove(i);
                removedRules++;
            }
        }
        int removedActions = 0;
        for (Scene s : scenes) {
            removedActions += s.removeActionsForDevice(device.getId());
        }
        String extra = "";
        if (removedRules > 0 || removedActions > 0) {
            extra = " (Bağlı " + removedRules + " kural ve " + removedActions + " senaryo eylemi de silindi.)";
        }
        log(LogLevel.WARNING, "Cihaz sistemden kaldırıldı: " + device.getName() + extra);
        fireStructureChanged();
    }

    public void updateDevice(String id, String newName, String newRoom) throws SmartHomeException {
        checkDevicePermission("Cihaz düzenleme");
        Device device = findDevice(id);
        String name = Validator.requireText(newName, "Cihaz adı", 30);
        String room = Validator.requireText(newRoom, "Oda", 25);
        if (!hasRoom(room)) {
            throw new InvalidValueException("\"" + room + "\" adında bir oda yok.");
        }
        for (Device d : devices) {
            if (d != device && d.getRoomName().equalsIgnoreCase(room) && d.getName().equalsIgnoreCase(name)) {
                throw new DuplicateDeviceException("\"" + room + "\" odasında \"" + name + "\" adında bir cihaz zaten var.");
            }
        }
        String oldName = device.getName();
        device.setName(name);
        device.setRoomName(room);
        log(LogLevel.INFO, "Cihaz güncellendi: " + oldName + " → " + name + " (" + room + ")");
        fireStructureChanged();
    }

    public int getActiveDeviceCount() {
        int count = 0;
        for (Device d : devices) {
            if (d.isOn()) {
                count++;
            }
        }
        return count;
    }

    /** Evin anlık toplam güç tüketimi (W). Çok biçimlilik: her cihaz kendi tüketimini hesaplar. */
    public double getTotalPower() {
        double total = 0;
        for (Device d : devices) {
            total += d.getPowerUsage();
        }
        return total;
    }

    public double getAverageIndoorTemperature() {
        List<Thermostat> thermostats = getDevicesOf(Thermostat.class);
        if (thermostats.isEmpty()) {
            return outdoorTemperature + 6;
        }
        double sum = 0;
        for (Thermostat t : thermostats) {
            sum += t.getCurrentTemperature();
        }
        return sum / thermostats.size();
    }

    // =================================================================== Senaryolar

    public List<Scene> getScenes() {
        return Collections.unmodifiableList(scenes);
    }

    public Scene findScene(String name) throws InvalidValueException {
        for (Scene s : scenes) {
            if (s.getName().equalsIgnoreCase(name)) {
                return s;
            }
        }
        throw new InvalidValueException("Senaryo bulunamadı: " + name);
    }

    public void addScene(Scene scene) throws SmartHomeException {
        checkAutomationPermission("Senaryo ekleme");
        addSceneInternal(scene);
        log(LogLevel.SUCCESS, "Yeni senaryo oluşturuldu: " + scene.getName());
        fireStructureChanged();
    }

    void addSceneInternal(Scene scene) throws SmartHomeException {
        if (scene == null) {
            throw new InvalidValueException("Senaryo boş olamaz.");
        }
        if (scene.getActions().isEmpty()) {
            throw new InvalidValueException("Senaryoya en az bir eylem eklenmelidir.");
        }
        for (Scene s : scenes) {
            if (s.getName().equalsIgnoreCase(scene.getName())) {
                throw new DuplicateDeviceException("\"" + scene.getName() + "\" adında bir senaryo zaten var.");
            }
        }
        scenes.add(scene);
    }

    public void removeScene(String name) throws SmartHomeException {
        checkAutomationPermission("Senaryo silme");
        Scene scene = findScene(name);
        if (scene.isBuiltIn()) {
            throw new SmartHomeException("Hazır senaryolar silinemez. Yalnızca kendi oluşturduğunuz senaryoları silebilirsiniz.");
        }
        scenes.remove(scene);
        log(LogLevel.INFO, "Senaryo silindi: " + scene.getName());
        fireStructureChanged();
    }

    public Scene.Result activateScene(String name) throws SmartHomeException {
        Scene scene = findScene(name);
        if (sceneDepth >= MAX_SCENE_DEPTH) {
            throw new SmartHomeException("Senaryolar birbirini sonsuz döngüde çağırıyor: " + name);
        }
        sceneDepth++;
        Scene.Result result;
        try {
            result = scene.activate(this, simTime);
        } finally {
            sceneDepth--;
        }
        if (result.getErrors().isEmpty()) {
            log(LogLevel.SUCCESS, "Senaryo çalıştırıldı: " + scene.getName() + " (" + result.getSuccessCount() + " işlem)");
        } else {
            log(LogLevel.WARNING, "Senaryo kısmen çalıştı: " + scene.getName() + " — " + result.getErrors().size()
                    + " hata: " + result.getErrors().get(0));
        }
        fireStateChanged();
        return result;
    }

    // =================================================================== Otomasyon kuralları

    public List<AutomationRule> getRules() {
        return Collections.unmodifiableList(rules);
    }

    public int nextRuleId() {
        return ++ruleCounter;
    }

    public void addRule(AutomationRule rule) throws SmartHomeException {
        checkAutomationPermission("Kural ekleme");
        if (rule == null) {
            throw new InvalidValueException("Kural boş olamaz.");
        }
        rules.add(rule);
        log(LogLevel.SUCCESS, "Yeni otomasyon kuralı: " + rule.getName() + " [" + rule.getTriggerDescription() + "]");
        fireStructureChanged();
    }

    void addRuleInternal(AutomationRule rule) {
        rules.add(rule);
    }

    public AutomationRule findRule(int id) throws InvalidValueException {
        for (AutomationRule r : rules) {
            if (r.getId() == id) {
                return r;
            }
        }
        throw new InvalidValueException("Kural bulunamadı: #" + id);
    }

    public void removeRule(int id) throws SmartHomeException {
        checkAutomationPermission("Kural silme");
        AutomationRule rule = findRule(id);
        rules.remove(rule);
        log(LogLevel.INFO, "Otomasyon kuralı silindi: " + rule.getName());
        fireStructureChanged();
    }

    public void setRuleEnabled(int id, boolean enabled) throws SmartHomeException {
        checkAutomationPermission("Kural açma/kapatma");
        AutomationRule rule = findRule(id);
        rule.setEnabled(enabled);
        log(LogLevel.INFO, "Kural " + (enabled ? "etkinleştirildi: " : "devre dışı bırakıldı: ") + rule.getName());
        fireStateChanged();
    }

    public void runRuleNow(int id) throws SmartHomeException {
        AutomationRule rule = findRule(id);
        rule.fire(this, simTime);
        log(LogLevel.SUCCESS, "Kural elle çalıştırıldı: " + rule.getName());
        fireStateChanged();
    }

    // =================================================================== Güvenlik

    public SecurityMode getSecurityMode() {
        return securityMode;
    }

    /** Kullanıcının güvenlik modunu değiştirmesi. Alarmı kapatmak (Devre Dışı) PIN gerektirir. */
    public void changeSecurityMode(SecurityMode mode, String pin) throws SmartHomeException {
        if (mode == null) {
            throw new InvalidValueException("Güvenlik modu seçilmelidir.");
        }
        if (mode == SecurityMode.DEVRE_DISI && securityMode != SecurityMode.DEVRE_DISI) {
            verifySecurityPin(pin);
        }
        setSecurityModeBySystem(mode);
    }

    /** Senaryo ve kuralların güvenlik modunu değiştirmesi (PIN gerekmez). */
    public void setSecurityModeBySystem(SecurityMode mode) {
        if (mode == null || mode == securityMode) {
            return;
        }
        securityMode = mode;
        log(LogLevel.INFO, "Güvenlik modu değiştirildi: " + mode.getDisplayName());
        if (mode == SecurityMode.DISARIDA) {
            int locked = 0;
            for (SmartLock lock : getDevicesOf(SmartLock.class)) {
                if (!lock.isLocked()) {
                    lock.lock();
                    locked++;
                }
            }
            for (SecurityCamera cam : getDevicesOf(SecurityCamera.class)) {
                cam.turnOn();
                try {
                    cam.setRecording(true);
                } catch (SmartHomeException e) {
                    log(LogLevel.WARNING, cam.getName() + " kayda başlatılamadı: " + e.getMessage());
                }
            }
            if (locked > 0) {
                log(LogLevel.WARNING, "Dışarıda moduna geçerken açık kalan " + locked + " kapı otomatik kilitlendi.");
            }
        }
        fireStateChanged();
    }

    public void verifySecurityPin(String pin) throws AuthenticationException {
        if (pin == null || !pin.trim().equals(securityPin)) {
            log(LogLevel.WARNING, "Güvenlik sistemine hatalı PIN girildi.");
            throw new AuthenticationException("Güvenlik PIN kodu hatalı.");
        }
    }

    public void changeSecurityPin(String oldPin, String newPin) throws SmartHomeException {
        checkSettingsPermission("Güvenlik PIN'i değiştirme");
        verifySecurityPin(oldPin);
        securityPin = Validator.requirePin(newPin);
        log(LogLevel.SUCCESS, "Güvenlik PIN kodu değiştirildi.");
    }

    public boolean isAlarmActive() {
        return alarmActive;
    }

    public boolean isFireAlarm() {
        return fireAlarm;
    }

    public String getAlarmMessage() {
        return alarmMessage;
    }

    public void silenceAlarm(String pin) throws AuthenticationException {
        verifySecurityPin(pin);
        alarmActive = false;
        fireAlarm = false;
        alarmMessage = "";
        for (Sensor s : getDevicesOf(Sensor.class)) {
            s.reset();
        }
        log(LogLevel.SUCCESS, "Alarm susturuldu ve sensörler sıfırlandı.");
        fireStateChanged();
    }

    private void raiseAlarm(String message, boolean fire) {
        alarmActive = true;
        fireAlarm = fireAlarm || fire;
        alarmMessage = message;
        log(LogLevel.ALARM, message);
    }

    /** Sensör tetiklendiğinde çağrılır. Tepki, güvenlik moduna göre switch ile belirlenir. */
    @Override
    public void reportSensorTrigger(Sensor sensor) {
        if (sensor.isCritical()) {
            raiseAlarm(sensor.getAlarmMessage(), true);
            runEmergencyProtocol();
            fireStateChanged();
            return;
        }
        String room = sensor.getRoomName();
        for (SecurityCamera cam : getDevicesOf(SecurityCamera.class)) {
            if (cam.getRoomName().equalsIgnoreCase(room)) {
                cam.signalMotion();
            }
        }
        switch (securityMode) {
            case DISARIDA:
                raiseAlarm(sensor.getAlarmMessage(), false);
                startAllCameraRecording();
                break;
            case EVDE:
                if (isNight()) {
                    log(LogLevel.WARNING, "Gece hareketi: " + room + " — kameralar kayda başladı.");
                    startAllCameraRecording();
                } else {
                    log(LogLevel.INFO, room + ": hareket algılandı.");
                }
                break;
            case DEVRE_DISI:
            default:
                log(LogLevel.INFO, room + ": hareket algılandı.");
                if (isDark()) {
                    autoLightRoom(room);
                }
                break;
        }
        fireStateChanged();
    }

    private void autoLightRoom(String room) {
        int count = 0;
        for (SmartLight light : getDevicesOf(SmartLight.class)) {
            if (light.getRoomName().equalsIgnoreCase(room) && !light.isOn()) {
                light.turnOn();
                count++;
            }
        }
        if (count > 0) {
            log(LogLevel.INFO, room + ": hava karanlık olduğu için " + count + " ışık otomatik açıldı.");
        }
    }

    private void startAllCameraRecording() {
        for (SecurityCamera cam : getDevicesOf(SecurityCamera.class)) {
            if (cam.isOn() && !cam.isRecording()) {
                try {
                    cam.setRecording(true);
                } catch (SmartHomeException e) {
                    // Kamera kapalıysa kayda başlayamaz; diğer kameralar denenmeye devam eder.
                }
            }
        }
    }

    /** Yangın durumunda: ışıkları tam aç, perdeleri aç, kapı kilitlerini aç, ısıtmayı kapat. */
    private void runEmergencyProtocol() {
        int lights = 0;
        int doors = 0;
        for (Device d : devices) {
            if (d instanceof SmartLight) {
                d.turnOn();
                try {
                    ((SmartLight) d).setBrightness(100);
                } catch (InvalidValueException e) {
                    // 100 her zaman geçerlidir
                }
                lights++;
            } else if (d instanceof SmartCurtain) {
                ((SmartCurtain) d).open();
            } else if (d instanceof SmartLock) {
                ((SmartLock) d).emergencyUnlock();
                doors++;
            } else if (d instanceof Thermostat) {
                d.turnOff();
            } else if (d instanceof SmartPlug) {
                d.turnOff();
            }
        }
        startAllCameraRecording();
        log(LogLevel.ALARM, "Acil durum protokolü: " + lights + " ışık tam parlaklıkta açıldı, " + doors
                + " kapı kilidi açıldı, ısıtma ve prizler kapatıldı.");
    }

    /** Test / sunum için sensörü elle tetikler. */
    public void simulateSensor(String sensorId) throws SmartHomeException {
        Device d = findDevice(sensorId);
        if (!(d instanceof Sensor)) {
            throw new InvalidValueException(d.getName() + " bir sensör değil.");
        }
        ((Sensor) d).trigger(this);
    }

    /** Test için evdeki ilk hareket sensörünü tetikler (yoksa hata verir). */
    public void simulateIntrusion() throws SmartHomeException {
        List<MotionSensor> sensors = getDevicesOf(MotionSensor.class);
        if (sensors.isEmpty()) {
            throw new DeviceNotFoundException("Hareket sensörü (evde hiç yok)");
        }
        sensors.get(0).trigger(this);
    }

    private boolean isNight() {
        int h = simTime.getHour();
        return h >= 23 || h < 6;
    }

    private boolean isDark() {
        int h = simTime.getHour();
        return h >= 18 || h < 7;
    }

    // =================================================================== Simülasyon

    /** Simülasyon saatini 1 dakika ilerletir ve tüm iş kurallarını çalıştırır. */
    public void advanceMinute() {
        LocalDateTime previous = simTime;
        simTime = simTime.plusMinutes(1);
        updateOutdoorTemperature();

        // 1) Her cihaz kendi davranışını çalıştırır (çok biçimlilik).
        for (Device d : new ArrayList<>(devices)) {
            d.simulateMinute(this);
        }

        // 2) Enerji sayaçları
        double kwh = getTotalPower() / 1000.0 / 60.0;
        energyThisHour += kwh;
        todayEnergyKwh += kwh;
        hourlyEnergy[previous.getHour()] += kwh;

        // 3) Otomasyon kuralları
        for (AutomationRule rule : new ArrayList<>(rules)) {
            if (rule.shouldFire(this, simTime)) {
                try {
                    rule.fire(this, simTime);
                    log(LogLevel.SUCCESS, "Otomasyon çalıştı: " + rule.getName() + " → "
                            + rule.getAction().describe(this));
                } catch (SmartHomeException e) {
                    log(LogLevel.WARNING, "Otomasyon \"" + rule.getName() + "\" çalıştırılamadı: " + e.getMessage());
                }
            }
        }

        // 4) Periyodik işler
        if (simTime.getMinute() % 30 == 0) {
            recordTemperature();
        }
        if (simTime.getMinute() == 0) {
            onHourPassed(previous.getHour());
        }
        if (simTime.getHour() == 0 && simTime.getMinute() == 0) {
            onNewDay();
        }
    }

    /** SAATLİK OTOMATİK TETİKLEME: her saat başında rapor ve durum kontrolleri. */
    private void onHourPassed(int finishedHour) {
        double kwh = energyThisHour;
        energyThisHour = 0;
        log(LogLevel.INFO, String.format("Saatlik rapor %02d:00-%02d:00 → %.2f kWh tüketildi (%.2f ₺).",
                finishedHour, (finishedHour + 1) % 24, kwh, kwh * electricityPrice));

        int hour = simTime.getHour();
        int lightsOn = 0;
        int unlockedDoors = 0;
        int lowBattery = 0;
        for (Device d : devices) {
            if (d instanceof SmartLight && d.isOn()) {
                lightsOn++;
            } else if (d instanceof SmartLock && !((SmartLock) d).isLocked()) {
                unlockedDoors++;
            } else if (d instanceof Sensor && ((Sensor) d).getBatteryLevel() <= 15) {
                lowBattery++;
            }
        }
        if (hour >= 1 && hour <= 5 && lightsOn > 0) {
            log(LogLevel.WARNING, "Gece saatinde " + lightsOn + " ışık açık unutulmuş. Kapatmayı düşünün.");
        }
        if ((hour >= 22 || hour < 6) && unlockedDoors > 0) {
            log(LogLevel.WARNING, "Gece saatinde " + unlockedDoors + " kapı kilitsiz duruyor!");
        }
        if (lowBattery > 0) {
            log(LogLevel.WARNING, lowBattery + " sensörün pili değiştirilmeli.");
        }
        if (kwh > 4.0) {
            log(LogLevel.WARNING, String.format("Son 1 saatteki tüketim yüksek (%.2f kWh). Enerji sayfasını inceleyin.", kwh));
        }
    }

    private void onNewDay() {
        log(LogLevel.INFO, String.format("Gün sonu raporu: toplam %.2f kWh, maliyet %.2f ₺.",
                todayEnergyKwh, todayEnergyKwh * electricityPrice));
        yesterdayEnergyKwh = todayEnergyKwh;
        todayEnergyKwh = 0;
        Arrays.fill(hourlyEnergy, 0);
    }

    private void recordTemperature() {
        temperatureHistory.add(new double[]{getAverageIndoorTemperature(), outdoorTemperature});
        temperatureLabels.add(String.format("%02d:%02d", simTime.getHour(), simTime.getMinute()));
        while (temperatureHistory.size() > HISTORY_SIZE) {
            temperatureHistory.remove(0);
            temperatureLabels.remove(0);
        }
    }

    /** Uygulama ilk açıldığında grafiklerin boş görünmemesi için geçmiş veriyi tahmini olarak doldurur. */
    void seedHistory() {
        temperatureHistory.clear();
        temperatureLabels.clear();
        LocalDateTime start = simTime.withMinute(simTime.getMinute() < 30 ? 0 : 30);
        for (int i = HISTORY_SIZE - 1; i >= 1; i--) {
            LocalDateTime t = start.minusMinutes(30L * i);
            double outdoor = computeOutdoorTemperature(t);
            double indoor = 21.3 + Math.sin(i / 5.0) * 0.6;
            temperatureHistory.add(new double[]{indoor, outdoor});
            temperatureLabels.add(String.format("%02d:%02d", t.getHour(), t.getMinute()));
        }
        Arrays.fill(hourlyEnergy, 0);
        todayEnergyKwh = 0;
        for (int h = 0; h < simTime.getHour(); h++) {
            double base = (h < 6) ? 0.25 : (h < 9 ? 0.9 : (h < 17 ? 0.55 : 1.35));
            hourlyEnergy[h] = base + random().nextDouble() * 0.35;
            todayEnergyKwh += hourlyEnergy[h];
        }
        yesterdayEnergyKwh = 16.8;
    }

    private void updateOutdoorTemperature() {
        if (random().nextDouble() < 0.05) {
            weatherOffset += (random().nextDouble() - 0.5) * 0.4;
            weatherOffset = Math.max(-2, Math.min(2, weatherOffset));
        }
        outdoorTemperature = computeOutdoorTemperature(simTime) + weatherOffset;
    }

    private double computeOutdoorTemperature(LocalDateTime t) {
        double mean = MONTHLY_MEAN_TEMP[t.getMonthValue() - 1];
        double hour = t.getHour() + t.getMinute() / 60.0;
        // En sıcak saat 15:00, en soğuk saat 03:00
        return mean + 4.5 * Math.cos((hour - 15) / 24.0 * 2 * Math.PI);
    }

    // =================================================================== Environment

    @Override
    public LocalDateTime getTime() {
        return simTime;
    }

    @Override
    public double getOutdoorTemperature() {
        return outdoorTemperature;
    }

    @Override
    public double nextRandom() {
        return random().nextDouble();
    }

    private Random random() {
        if (random == null) {
            random = new Random();
        }
        return random;
    }

    @Override
    public void log(LogLevel level, String message) {
        LogEntry entry = new LogEntry(simTime, level, message);
        eventLog.add(entry);
        for (HomeListener l : new ArrayList<>(listeners())) {
            l.onLogAdded(entry);
        }
    }

    // =================================================================== Ayarlar & Enerji

    public String getHomeName() {
        return homeName;
    }

    public void setHomeName(String homeName) throws SmartHomeException {
        checkSettingsPermission("Ev adını değiştirme");
        setHomeNameInternal(homeName);
        log(LogLevel.INFO, "Ev adı değiştirildi: " + this.homeName);
        fireStructureChanged();
    }

    private void setHomeNameInternal(String homeName) throws InvalidValueException {
        this.homeName = Validator.requireText(homeName, "Ev adı", 30);
    }

    public double getElectricityPrice() {
        return electricityPrice;
    }

    public void setElectricityPrice(double price) throws SmartHomeException {
        checkSettingsPermission("Elektrik tarifesi değiştirme");
        this.electricityPrice = Validator.requireRange(price, 0.1, 50, "Elektrik birim fiyatı (₺/kWh)");
        log(LogLevel.INFO, String.format("Elektrik birim fiyatı %.2f ₺/kWh olarak güncellendi.", electricityPrice));
        fireStateChanged();
    }

    public void setSimulationClock(int hour, int minute) throws SmartHomeException {
        checkSettingsPermission("Simülasyon saatini değiştirme");
        Validator.requireRange(hour, 0, 23, "Saat");
        Validator.requireRange(minute, 0, 59, "Dakika");
        LocalDateTime newTime = simTime.withHour(hour).withMinute(minute).withSecond(0);
        if (newTime.isBefore(simTime)) {
            // Geriye gitmek yerine ertesi günün o saatine ilerle; günlük sayaçlar tutarlı kalsın.
            onNewDay();
            newTime = newTime.plusDays(1);
        }
        simTime = newTime;
        outdoorTemperature = computeOutdoorTemperature(simTime) + weatherOffset;
        log(LogLevel.INFO, String.format("Simülasyon saati %02d:%02d olarak ayarlandı.", hour, minute));
        fireStateChanged();
    }

    public LocalDateTime getSimTime() {
        return simTime;
    }

    public double[] getHourlyEnergy() {
        return hourlyEnergy.clone();
    }

    public double getTodayEnergyKwh() {
        return todayEnergyKwh;
    }

    public double getYesterdayEnergyKwh() {
        return yesterdayEnergyKwh;
    }

    public double getTodayCost() {
        return todayEnergyKwh * electricityPrice;
    }

    /** Günün geçen kısmına göre aylık maliyet tahmini. */
    public double getMonthlyCostEstimate() {
        double dayFraction = (simTime.getHour() * 60 + simTime.getMinute()) / 1440.0;
        double dailyEstimate = dayFraction < 0.1 ? Math.max(yesterdayEnergyKwh, todayEnergyKwh)
                : todayEnergyKwh / dayFraction;
        return dailyEstimate * 30 * electricityPrice;
    }

    public List<double[]> getTemperatureHistory() {
        return Collections.unmodifiableList(temperatureHistory);
    }

    public List<String> getTemperatureLabels() {
        return Collections.unmodifiableList(temperatureLabels);
    }

    public EventLog getEventLog() {
        return eventLog;
    }

    public void clearLog() throws SmartHomeException {
        checkSettingsPermission("Olay günlüğünü temizleme");
        eventLog.clear();
        log(LogLevel.INFO, "Olay günlüğü temizlendi.");
        fireStateChanged();
    }
}
