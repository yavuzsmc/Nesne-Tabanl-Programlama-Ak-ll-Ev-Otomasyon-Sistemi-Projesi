package akilliev.service;

import akilliev.automation.ActionType;
import akilliev.automation.HomeAction;
import akilliev.automation.TimeRule;
import akilliev.exceptions.AuthenticationException;
import akilliev.exceptions.DeviceNotFoundException;
import akilliev.exceptions.DeviceOfflineException;
import akilliev.exceptions.DuplicateDeviceException;
import akilliev.exceptions.InvalidValueException;
import akilliev.exceptions.PermissionDeniedException;
import akilliev.exceptions.SmartHomeException;
import akilliev.model.DeviceType;
import akilliev.model.Validator;
import akilliev.model.devices.RobotVacuum;
import akilliev.model.devices.SecurityCamera;
import akilliev.model.devices.SmartLight;
import akilliev.model.devices.SmartLock;
import akilliev.model.devices.SmartPlug;
import akilliev.model.devices.Thermostat;
import akilliev.model.users.GuestUser;

import java.util.ArrayList;
import java.util.List;

/**
 * Birim test çalıştırıcısı: Sisteme KASITLI OLARAK hatalı veri girer ve
 * programın çökmek yerine doğru istisnayı fırlattığını doğrular.
 * Testler gerçek evi bozmamak için ayrı bir "kum havuzu" (sandbox) ev üzerinde çalışır.
 * Konsoldan çalıştırmak için: main metodu.
 */
public class SelfTestRunner {

    /** Tek bir test sonucunun kaydı. */
    public static final class TestResult {
        private final String name;
        private final String input;
        private final String expected;
        private final String actual;
        private final boolean passed;

        TestResult(String name, String input, String expected, String actual, boolean passed) {
            this.name = name;
            this.input = input;
            this.expected = expected;
            this.actual = actual;
            this.passed = passed;
        }

        public String getName() {
            return name;
        }

        public String getInput() {
            return input;
        }

        public String getExpected() {
            return expected;
        }

        public String getActual() {
            return actual;
        }

        public boolean isPassed() {
            return passed;
        }
    }

    @FunctionalInterface
    private interface TestBody {
        void run(SmartHome sandbox) throws Exception;
    }

    private static final class TestCase {
        final String name;
        final String input;
        final Class<? extends Exception> expected;
        final TestBody body;

        TestCase(String name, String input, Class<? extends Exception> expected, TestBody body) {
            this.name = name;
            this.input = input;
            this.expected = expected;
            this.body = body;
        }
    }

    private final List<TestCase> cases = new ArrayList<>();

    public SelfTestRunner() {
        cases.add(new TestCase("Lamba parlaklığı sınır dışı", "setBrightness(150)", InvalidValueException.class,
                h -> ((SmartLight) h.findDevice("LMB-001")).setBrightness(150)));
        cases.add(new TestCase("Negatif parlaklık", "setBrightness(-20)", InvalidValueException.class,
                h -> ((SmartLight) h.findDevice("LMB-001")).setBrightness(-20)));
        cases.add(new TestCase("Termostat aşırı sıcaklık", "setTargetTemperature(80)", InvalidValueException.class,
                h -> ((Thermostat) h.findDevice("TRM-001")).setTargetTemperature(80)));
        cases.add(new TestCase("Sayı yerine metin girişi", "\"yirmi iki\" → sayı", InvalidValueException.class,
                h -> Validator.parseDouble("yirmi iki", "Hedef sıcaklık")));
        cases.add(new TestCase("Boş cihaz adı", "new SmartLight(\"   \")", InvalidValueException.class,
                h -> new SmartLight("LMB-099", "   ", "Salon")));
        cases.add(new TestCase("Null (boş) oda adı", "addRoom(null)", InvalidValueException.class,
                h -> h.addRoom(null)));
        cases.add(new TestCase("Var olmayan odaya cihaz", "oda = \"Çatı Katı\"", InvalidValueException.class,
                h -> h.addDevice(new SmartLight("LMB-098", "Çatı Lambası", "Çatı Katı"))));
        cases.add(new TestCase("Aynı ID ile ikinci cihaz", "ID = LMB-001", DuplicateDeviceException.class,
                h -> h.addDevice(new SmartLight("LMB-001", "Kopya Lamba", "Salon"))));
        cases.add(new TestCase("Olmayan cihazı silme", "removeDevice(\"XYZ-999\")", DeviceNotFoundException.class,
                h -> h.removeDevice("XYZ-999")));
        cases.add(new TestCase("Kapı kilidi hatalı PIN", "unlock(\"0000\")", AuthenticationException.class,
                h -> ((SmartLock) h.findDevice("KLT-001")).unlock("0000")));
        cases.add(new TestCase("Harf içeren PIN", "PIN = \"12ab\"", InvalidValueException.class,
                h -> new SmartLock("KLT-099", "Test Kilidi", "Giriş", "12ab")));
        cases.add(new TestCase("Kapalı kameradan fotoğraf", "kamera kapalıyken snapshot", DeviceOfflineException.class,
                h -> {
                    SecurityCamera cam = (SecurityCamera) h.findDevice("KAM-001");
                    cam.turnOff();
                    cam.registerSnapshot();
                }));
        cases.add(new TestCase("Prize aşırı yük", "setLoadWatts(5000)", InvalidValueException.class,
                h -> ((SmartPlug) h.findDevice("PRZ-001")).setLoadWatts(5000)));
        cases.add(new TestCase("Geçersiz kural saati", "saat 25:70", InvalidValueException.class,
                h -> new TimeRule(99, "Hatalı Kural", 25, 70, TimeRule.DayFilter.HER_GUN,
                        HomeAction.notify("test"))));
        cases.add(new TestCase("Pili bitmiş süpürgeyi başlatma", "pil %5 → startCleaning()", InvalidValueException.class,
                h -> {
                    RobotVacuum v = (RobotVacuum) h.findDevice("SPR-001");
                    v.setBatteryForTest(5);
                    v.startCleaning();
                }));
        cases.add(new TestCase("Misafir cihaz silmeye çalışıyor", "rol = Misafir", PermissionDeniedException.class,
                h -> {
                    h.setCurrentUser(new GuestUser("test", "Test Misafir", "0000"));
                    try {
                        h.removeDevice("LMB-001");
                    } finally {
                        h.setCurrentUser(null);
                    }
                }));
        cases.add(new TestCase("Alarmı yanlış PIN ile susturma", "silenceAlarm(\"9999\")", AuthenticationException.class,
                h -> h.silenceAlarm("9999")));
        cases.add(new TestCase("Olmayan cihaza senaryo eylemi", "forDevice(\"YOK-001\")", DeviceNotFoundException.class,
                h -> HomeAction.forDevice(ActionType.CIHAZI_AC, "YOK-001", 0).execute(h)));
        // Pozitif testler: geçerli veri hata VERMEMELİ
        cases.add(new TestCase("Geçerli parlaklık (pozitif test)", "setBrightness(75)", null,
                h -> ((SmartLight) h.findDevice("LMB-001")).setBrightness(75)));
        cases.add(new TestCase("Geçerli cihaz ekleme (pozitif test)", "Yeni lamba → Banyo", null,
                h -> h.addDevice(DeviceFactory.create(DeviceType.LIGHT, h.generateDeviceId(DeviceType.LIGHT),
                        "Ayna Lambası", "Banyo", null, null))));
    }

    public int getTestCount() {
        return cases.size();
    }

    public List<TestResult> runAll() {
        SmartHome sandbox = HomeFactory.createDefaultHome();
        List<TestResult> results = new ArrayList<>();
        for (TestCase tc : cases) {
            results.add(runOne(tc, sandbox));
        }
        return results;
    }

    private TestResult runOne(TestCase tc, SmartHome sandbox) {
        String expectedText = tc.expected == null ? "Hata olmamalı" : tc.expected.getSimpleName();
        try {
            tc.body.run(sandbox);
            if (tc.expected == null) {
                return new TestResult(tc.name, tc.input, expectedText, "İşlem başarıyla tamamlandı", true);
            }
            return new TestResult(tc.name, tc.input, expectedText, "İstisna fırlatılmadı!", false);
        } catch (Exception e) {
            boolean ok = tc.expected != null && tc.expected.isInstance(e);
            return new TestResult(tc.name, tc.input, expectedText,
                    e.getClass().getSimpleName() + ": " + e.getMessage(), ok);
        }
    }

    /** "Canlı doğrulama" kutusu için desteklenen alanlar. */
    public static final String[] MANUAL_FIELDS = {
            "Parlaklık (0-100)", "Hedef sıcaklık (5-35 °C)", "PIN kodu (4-6 rakam)",
            "Priz yükü (1-3680 W)", "Saat (SS:DD)", "Cihaz adı (en fazla 30 karakter)"
    };

    /** Kullanıcının elle yazdığı değeri doğrular; geçerliyse açıklama döndürür, değilse istisna fırlatır. */
    public static String validateManualInput(int fieldIndex, String text) throws SmartHomeException {
        switch (fieldIndex) {
            case 0: {
                int v = Validator.requireRange(Validator.parseInt(text, "Parlaklık"), 0, 100, "Parlaklık");
                return "Geçerli parlaklık: %" + v;
            }
            case 1: {
                double v = Validator.requireRange(Validator.parseDouble(text, "Hedef sıcaklık"), 5, 35, "Hedef sıcaklık");
                return String.format("Geçerli sıcaklık: %.1f °C", v);
            }
            case 2:
                return "Geçerli PIN: " + Validator.requirePin(text).replaceAll("\\d", "•");
            case 3: {
                int v = Validator.parseInt(text, "Priz yükü");
                if (v > SmartPlug.MAX_LOAD_WATT) {
                    throw new InvalidValueException("Aşırı yük! En fazla " + SmartPlug.MAX_LOAD_WATT + " W. (Girilen: " + v + ")");
                }
                Validator.requireRange(v, 1, SmartPlug.MAX_LOAD_WATT, "Priz yükü");
                return "Geçerli yük: " + v + " W";
            }
            case 4: {
                String t = Validator.requireText(text, "Saat", 5);
                String[] parts = t.split(":");
                if (parts.length != 2) {
                    throw new InvalidValueException("Saat SS:DD biçiminde olmalıdır (ör. 07:30). (Girilen: \"" + t + "\")");
                }
                int h = Validator.requireRange(Validator.parseInt(parts[0], "Saat"), 0, 23, "Saat");
                int m = Validator.requireRange(Validator.parseInt(parts[1], "Dakika"), 0, 59, "Dakika");
                return String.format("Geçerli saat: %02d:%02d", h, m);
            }
            case 5:
                return "Geçerli ad: \"" + Validator.requireText(text, "Cihaz adı", 30) + "\"";
            default:
                throw new InvalidValueException("Bilinmeyen alan.");
        }
    }

    /** Testleri konsolda çalıştırmak için. */
    public static void main(String[] args) {
        SelfTestRunner runner = new SelfTestRunner();
        int passed = 0;
        for (TestResult r : runner.runAll()) {
            System.out.printf("[%s] %-40s | %s%n", r.isPassed() ? "GEÇTİ" : "KALDI", r.getName(), r.getActual());
            if (r.isPassed()) {
                passed++;
            }
        }
        System.out.println("Sonuç: " + passed + "/" + runner.getTestCount() + " test başarılı.");
    }
}
