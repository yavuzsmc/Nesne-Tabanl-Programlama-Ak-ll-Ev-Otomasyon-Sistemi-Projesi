package akilliev.service;

import akilliev.automation.ActionType;
import akilliev.automation.EnergyRule;
import akilliev.automation.HomeAction;
import akilliev.automation.Scene;
import akilliev.automation.TemperatureRule;
import akilliev.automation.TimeRule;
import akilliev.exceptions.SmartHomeException;
import akilliev.model.DeviceType;
import akilliev.model.LogLevel;
import akilliev.model.SecurityMode;
import akilliev.model.devices.MotionSensor;
import akilliev.model.devices.RobotVacuum;
import akilliev.model.devices.SecurityCamera;
import akilliev.model.devices.SmartCurtain;
import akilliev.model.devices.SmartLight;
import akilliev.model.devices.SmartLock;
import akilliev.model.devices.SmartPlug;
import akilliev.model.devices.SmokeDetector;
import akilliev.model.devices.Thermostat;
import akilliev.model.devices.ThermostatMode;
import akilliev.model.users.AdminUser;
import akilliev.model.users.FamilyUser;
import akilliev.model.users.GuestUser;

/** Uygulama ilk kez açıldığında (veya sıfırlandığında) örnek bir akıllı ev oluşturur. */
public final class HomeFactory {

    public static final String[] DEFAULT_ROOMS = {
            "Salon", "Mutfak", "Yatak Odası", "Çocuk Odası", "Banyo", "Giriş", "Bahçe"
    };

    private HomeFactory() {
    }

    public static SmartHome createDefaultHome() {
        try {
            SmartHome home = new SmartHome("Akıllı Evim");

            // Kullanıcılar (3 farklı rol)
            home.addUser(new AdminUser("admin", "Ev Yöneticisi", "1234"));
            home.addUser(new FamilyUser("aile", "Aile Üyesi", "1111"));
            home.addUser(new GuestUser("misafir", "Misafir", "0000"));

            for (String room : DEFAULT_ROOMS) {
                home.addRoomInternal(room);
            }

            // ---------------- Salon
            home.addDeviceInternal(on(new SmartLight("LMB-001", "Tavan Lambası", "Salon", 85, 0xFFE2B0)));
            home.addDeviceInternal(new SmartLight("LMB-002", "Okuma Lambası", "Salon", 60, 0xFFF4E0));
            Thermostat salonThermo = new Thermostat("TRM-001", "Salon Termostatı", "Salon", 20.6);
            salonThermo.setTargetTemperature(22);
            salonThermo.turnOn();
            home.addDeviceInternal(salonThermo);
            SmartCurtain salonCurtain = new SmartCurtain("PRD-001", "Salon Perdesi", "Salon");
            salonCurtain.setPosition(70);
            home.addDeviceInternal(salonCurtain);
            home.addDeviceInternal(on(new SmartPlug("PRZ-001", "TV Prizi", "Salon", "Televizyon", 120)));
            SecurityCamera salonCam = new SecurityCamera("KAM-001", "Salon Kamerası", "Salon", false);
            salonCam.turnOn();
            home.addDeviceInternal(salonCam);
            home.addDeviceInternal(new MotionSensor("HRK-001", "Salon Hareket Sensörü", "Salon"));
            home.addDeviceInternal(new RobotVacuum("SPR-001", "Robot Süpürge", "Salon"));

            // ---------------- Mutfak
            home.addDeviceInternal(on(new SmartLight("LMB-003", "Mutfak Spotları", "Mutfak", 100, 0xFFFFFF)));
            home.addDeviceInternal(new SmokeDetector("DMN-001", "Mutfak Duman Dedektörü", "Mutfak"));
            home.addDeviceInternal(new SmartPlug("PRZ-002", "Kahve Makinesi", "Mutfak", "Kahve Makinesi", 1100));

            // ---------------- Yatak Odası
            home.addDeviceInternal(new SmartLight("LMB-004", "Başucu Lambası", "Yatak Odası", 40, 0xFFC27A));
            Thermostat bedThermo = new Thermostat("TRM-002", "Yatak Odası Termostatı", "Yatak Odası", 19.8);
            bedThermo.setTargetTemperature(21);
            bedThermo.setMode(ThermostatMode.EKO);
            bedThermo.turnOn();
            home.addDeviceInternal(bedThermo);
            SmartCurtain bedCurtain = new SmartCurtain("PRD-002", "Yatak Odası Perdesi", "Yatak Odası");
            bedCurtain.setPosition(30);
            home.addDeviceInternal(bedCurtain);

            // ---------------- Çocuk Odası
            home.addDeviceInternal(new SmartLight("LMB-005", "Gece Lambası", "Çocuk Odası", 15, 0xA0C4FF));
            home.addDeviceInternal(new SmokeDetector("DMN-002", "Çocuk Odası Duman Dedektörü", "Çocuk Odası"));

            // ---------------- Banyo
            home.addDeviceInternal(new SmartLight("LMB-006", "Banyo Aydınlatması", "Banyo", 90, 0xFFFFFF));
            home.addDeviceInternal(new SmartPlug("PRZ-003", "Havlupan Prizi", "Banyo", "Havlupan", 400));

            // ---------------- Giriş
            home.addDeviceInternal(new SmartLock("KLT-001", "Ana Kapı Kilidi", "Giriş", "1234"));
            SecurityCamera doorCam = new SecurityCamera("KAM-002", "Kapı Kamerası", "Giriş", false);
            doorCam.turnOn();
            doorCam.setRecording(true);
            home.addDeviceInternal(doorCam);
            home.addDeviceInternal(on(new SmartLight("LMB-007", "Antre Işığı", "Giriş", 70, 0xFFE2B0)));
            home.addDeviceInternal(new MotionSensor("HRK-002", "Giriş Hareket Sensörü", "Giriş"));

            // ---------------- Bahçe
            SecurityCamera gardenCam = new SecurityCamera("KAM-003", "Bahçe Kamerası", "Bahçe", true);
            gardenCam.turnOn();
            gardenCam.setNightVision(true);
            home.addDeviceInternal(gardenCam);
            home.addDeviceInternal(new SmartLight("LMB-008", "Bahçe Aydınlatması", "Bahçe", 100, 0xFFD08A));
            home.addDeviceInternal(new SmartLock("KLT-002", "Bahçe Kapısı Kilidi", "Bahçe", "4321"));

            createDefaultScenes(home);
            createDefaultRules(home);

            home.seedHistory();
            home.log(LogLevel.SUCCESS, "Akıllı ev sistemi varsayılan ayarlarla kuruldu.");
            return home;
        } catch (SmartHomeException e) {
            // Sabit örnek veriler her zaman geçerlidir; buraya düşmek programlama hatası demektir.
            throw new IllegalStateException("Varsayılan ev oluşturulamadı: " + e.getMessage(), e);
        }
    }

    private static <T extends akilliev.model.Device> T on(T device) {
        device.turnOn();
        return device;
    }

    private static void createDefaultScenes(SmartHome home) throws SmartHomeException {
        Scene morning = new Scene("Günaydın", "Perdeler açılır, ev ısınır, kahve hazırlanır.", "SUN", true);
        morning.addAction(HomeAction.forGroup(ActionType.SEVIYE_AYARLA, DeviceType.CURTAIN, 100));
        morning.addAction(HomeAction.forGroup(ActionType.SEVIYE_AYARLA, DeviceType.THERMOSTAT, 22));
        morning.addAction(HomeAction.forDevice(ActionType.SEVIYE_AYARLA, "LMB-004", 60));
        morning.addAction(HomeAction.forDevice(ActionType.CIHAZI_AC, "PRZ-002", 0));
        morning.addAction(HomeAction.setSecurity(SecurityMode.DEVRE_DISI));
        home.addSceneInternal(morning);

        Scene leaving = new Scene("Evden Çıktım", "Işıklar ve prizler kapanır, kapılar kilitlenir, alarm kurulur.", "AWAY", true);
        leaving.addAction(HomeAction.forGroup(ActionType.CIHAZI_KAPAT, DeviceType.LIGHT, 0));
        leaving.addAction(HomeAction.forGroup(ActionType.CIHAZI_KAPAT, DeviceType.PLUG, 0));
        leaving.addAction(HomeAction.forGroup(ActionType.KILITLE, DeviceType.LOCK, 0));
        leaving.addAction(HomeAction.forGroup(ActionType.SEVIYE_AYARLA, DeviceType.THERMOSTAT, 17));
        leaving.addAction(HomeAction.forGroup(ActionType.CIHAZI_AC, DeviceType.ROBOT_VACUUM, 0));
        leaving.addAction(HomeAction.setSecurity(SecurityMode.DISARIDA));
        home.addSceneInternal(leaving);

        Scene arriving = new Scene("Eve Geldim", "Alarm kapanır, antre ve salon aydınlanır, ev ısıtılır.", "HOME", true);
        arriving.addAction(HomeAction.setSecurity(SecurityMode.DEVRE_DISI));
        arriving.addAction(HomeAction.forDevice(ActionType.SEVIYE_AYARLA, "LMB-007", 80));
        arriving.addAction(HomeAction.forDevice(ActionType.SEVIYE_AYARLA, "LMB-001", 75));
        arriving.addAction(HomeAction.forGroup(ActionType.SEVIYE_AYARLA, DeviceType.THERMOSTAT, 22));
        arriving.addAction(HomeAction.forGroup(ActionType.KAYDI_DURDUR, DeviceType.CAMERA, 0));
        home.addSceneInternal(arriving);

        Scene night = new Scene("İyi Geceler", "Tüm ışıklar söner, perdeler kapanır, gece güvenliği açılır.", "MOON", true);
        night.addAction(HomeAction.forGroup(ActionType.CIHAZI_KAPAT, DeviceType.LIGHT, 0));
        night.addAction(HomeAction.forDevice(ActionType.SEVIYE_AYARLA, "LMB-005", 10));
        night.addAction(HomeAction.forGroup(ActionType.SEVIYE_AYARLA, DeviceType.CURTAIN, 0));
        night.addAction(HomeAction.forGroup(ActionType.KILITLE, DeviceType.LOCK, 0));
        night.addAction(HomeAction.forGroup(ActionType.SEVIYE_AYARLA, DeviceType.THERMOSTAT, 19));
        night.addAction(HomeAction.forDevice(ActionType.CIHAZI_KAPAT, "PRZ-001", 0));
        night.addAction(HomeAction.setSecurity(SecurityMode.EVDE));
        home.addSceneInternal(night);

        Scene cinema = new Scene("Sinema Modu", "Salon kararır, TV açılır, okuma lambası loş kalır.", "FILM", true);
        cinema.addAction(HomeAction.forDevice(ActionType.CIHAZI_KAPAT, "LMB-001", 0));
        cinema.addAction(HomeAction.forDevice(ActionType.SEVIYE_AYARLA, "LMB-002", 15));
        cinema.addAction(HomeAction.forDevice(ActionType.SEVIYE_AYARLA, "PRD-001", 0));
        cinema.addAction(HomeAction.forDevice(ActionType.CIHAZI_AC, "PRZ-001", 0));
        home.addSceneInternal(cinema);
    }

    private static void createDefaultRules(SmartHome home) throws SmartHomeException {
        home.addRuleInternal(new TimeRule(home.nextRuleId(), "Sabah perdeleri aç", 7, 30, TimeRule.DayFilter.HER_GUN,
                HomeAction.forGroup(ActionType.SEVIYE_AYARLA, DeviceType.CURTAIN, 100)));
        home.addRuleInternal(new TimeRule(home.nextRuleId(), "Robot süpürge temizliği", 10, 0, TimeRule.DayFilter.HAFTA_ICI,
                HomeAction.forDevice(ActionType.CIHAZI_AC, "SPR-001", 0)));
        home.addRuleInternal(new TimeRule(home.nextRuleId(), "Akşam bahçe ışığı", 18, 0, TimeRule.DayFilter.HER_GUN,
                HomeAction.forDevice(ActionType.CIHAZI_AC, "LMB-008", 0)));
        home.addRuleInternal(new TimeRule(home.nextRuleId(), "Gece modu", 23, 30, TimeRule.DayFilter.HER_GUN,
                HomeAction.runScene("İyi Geceler")));
        home.addRuleInternal(new TimeRule(home.nextRuleId(), "Bahçe ışığını kapat", 1, 0, TimeRule.DayFilter.HER_GUN,
                HomeAction.forDevice(ActionType.CIHAZI_KAPAT, "LMB-008", 0)));
        home.addRuleInternal(new TemperatureRule(home.nextRuleId(), "Aşırı sıcak koruması",
                TemperatureRule.Source.IC_ORTAM, TemperatureRule.Comparison.USTUNE_CIKARSA, 27,
                HomeAction.forGroup(ActionType.SEVIYE_AYARLA, DeviceType.THERMOSTAT, 22)));
        home.addRuleInternal(new TemperatureRule(home.nextRuleId(), "Don uyarısı",
                TemperatureRule.Source.DIS_ORTAM, TemperatureRule.Comparison.ALTINA_DUSERSE, 0,
                HomeAction.notify("Dış sıcaklık 0°C altına düştü. Bahçe tesisatını kontrol edin.")));
        home.addRuleInternal(new EnergyRule(home.nextRuleId(), "Yüksek tüketim uyarısı", 4500,
                HomeAction.notify("Anlık tüketim 4500 W'ı aştı! Gereksiz cihazları kapatın.")));
    }
}
