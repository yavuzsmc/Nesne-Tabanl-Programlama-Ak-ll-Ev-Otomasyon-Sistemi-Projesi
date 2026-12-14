# Akıllı Ev Otomasyon Sistemi (Java Swing)

Nesne Tabanlı Programlama dersi için hazırlanmış, grafik arayüzlü bir akıllı ev kontrol paneli.
Harici kütüphane kullanılmaz; yalnızca JDK (17 veya üstü) yeterlidir.

## Nasıl çalıştırılır?

**IntelliJ IDEA ile**
1. `File > Open` → `AkilliEvOtomasyonu` klasörünü seçin.
2. Sağ üstteki çalıştırma listesinden **"Akıllı Ev Uygulaması"** seçili olsun → yeşil ▶ düğmesine basın.
   (Alternatif: `src/akilliev/Main.java` dosyasını açıp `main` metodunun yanındaki ▶ düğmesine basın.)
3. IntelliJ "Project SDK is not defined" uyarısı verirse: uyarıdaki **Setup SDK** → kurulu JDK'yı (17/21) seçin.

**IntelliJ olmadan:** `calistir.bat` dosyasına çift tıklayın (hazır `AkilliEv.jar` dosyasını açar).

## Giriş bilgileri

| Rol | Kullanıcı adı | Şifre | Yetki |
|---|---|---|---|
| Yönetici | `admin` | `1234` | Her şey |
| Aile Üyesi | `aile` | `1111` | Cihaz/otomasyon yönetimi, ayar değiştiremez |
| Misafir | `misafir` | `0000` | Yalnızca cihazları kullanabilir, ekleme/silme yok |

- Alarm güvenlik PIN'i: **1234**
- Kapı kilitleri: Ana Kapı **1234**, Bahçe Kapısı **4321**
- 3 hatalı girişte giriş ekranı 15 saniye kilitlenir.

## Özellikler

- **Genel Bakış:** hızlı senaryolar, aktif cihaz, sıcaklık, anlık güç, güvenlik durumu, oda kartları, grafikler
- **Odalar ve Cihazlar:** oda ekleme/silme, **cihaz ekleme/düzenleme/silme**, arama ve filtreleme, her cihazın canlı kontrolü
- **Aydınlatma:** parlaklık kaydırıcıları, renk seçimi, toplu aç/kapat, hazır ışık modları
- **İklim:** sürüklenebilir termostat kadranı, ısıtma/soğutma/otomatik/eko modları, sıcaklık geçmişi grafiği
- **Güvenlik ve Kameralar:** canlı (simüle) kamera görüntüleri, kayıt, gece görüşü, fotoğraf çekme, kilitler, sensörler,
  alarm modları (Devre Dışı / Evde / Dışarıda), hırsız ve yangın testi
- **Senaryolar:** hazır ve kullanıcı tanımlı çok adımlı senaryolar
- **Otomasyon Kuralları:** zaman, sıcaklık ve enerji tetikleyicili EĞER → İSE kuralları
- **Enerji:** saatlik tüketim, maliyet (₺), aylık tahmin, en çok tüketenler, tasarruf önerileri
- **Olay Günlüğü:** tüm olaylar, filtreleme, `.txt` olarak dışa aktarma
- **Sistem Testleri:** hatalı verilerle 20 otomatik birim testi + canlı hatalı veri denemesi
- **Ayarlar:** ev adı, elektrik tarifesi, simülasyon hızı/saati, PIN ve şifre değiştirme, veri sıfırlama

Veriler `data/akilli_ev_verileri.dat` dosyasına otomatik kaydedilir (program kapatılıp açılınca kaldığı yerden devam eder).

## Sunum için önerilen akış (yaklaşık 5 dakika)

1. `admin / 1234` ile giriş → Genel Bakış ekranını tanıtın.
2. **Aydınlatma:** bir lambanın parlaklığını kaydırın, renk değiştirin, "Tümünü Kapat".
3. **İklim:** termostat kadranını sürükleyin, modu "Soğutma" yapın.
4. **Odalar ve Cihazlar → Cihaz Ekle:** yeni bir lamba ekleyin, sonra çöp kutusu simgesiyle silin.
   Cihaz adını boş bırakıp kaydetmeyi deneyin: sistem çökmez, uyarı verir.
5. **Güvenlik:** "Hırsız Testi" → alarm çalar, kameralarda hareket görünür → "Alarmı Sustur" (PIN 1234).
   Yanlış PIN girin: hata mesajı gösterilir.
6. **Otomasyon:** üst çubuktan hızı **3600x** yapın, Ayarlar'dan saati **07:25** yapın → birkaç saniye içinde
   07:30 kuralı çalışır, perdeler açılır ve sağ altta bildirim çıkar.
7. **Sistem Testleri:** "Tüm Testleri Çalıştır" → 20/20 başarılı. Canlı denemede parlaklığa `150` veya `abc` yazın.
8. Çıkış yapıp `misafir / 0000` ile girin: cihaz ekleme ve silme düğmeleri pasiftir (yetki kontrolü).

## Kullanılan nesne yönelimli kavramlar

| Kavram | Projedeki karşılığı |
|---|---|
| Sınıf hiyerarşisi ve kalıtım | `Device` → `SmartLight`, `Thermostat`, `SecurityCamera`, `SmartLock`, `SmartCurtain`, `SmartPlug`, `RobotVacuum`, `Sensor` → `SmokeDetector`, `MotionSensor`; `User` → `AdminUser`, `FamilyUser`, `GuestUser` |
| Soyut sınıflar | `Device`, `Sensor`, `User`, `AutomationRule`, `BasePage` |
| Arayüzler (interface) | `Controllable`, `Adjustable`, `EnergyConsumer`, `Environment`, `HomeListener` |
| Çok biçimlilik | `simulateMinute()`, `getPowerUsage()`, `shouldFire()`, `getRoleName()` her alt sınıfta farklı çalışır |
| Kapsülleme | Tüm alanlar `private`; değerler `setter` içinde doğrulanır (`Validator`) |
| Yapıcılar | Her sınıfta parametreli yapıcı; `super(...)` zinciri |
| Özel istisnalar | `SmartHomeException` ve 6 alt sınıfı (`InvalidValueException`, `DeviceNotFoundException` ...) |
| Hata yönetimi | Tüm kullanıcı işlemleri `UiActions.run` içinde `try-catch` ile korunur; sistem çökmez |
| Döngü / if-else / switch | Her dakika tüm kurallar `for` döngüsüyle denetlenir; saatlik rapor; güvenlik moduna göre `switch` |
| Tasarım desenleri | Factory (`DeviceFactory`, `HomeFactory`), Observer (`HomeListener`), Template Method (`Device.simulateMinute`), Facade (`SmartHome`) |
| Birim testleri | `SelfTestRunner`: 18 hatalı veri + 2 doğru veri testi |

## Proje yapısı

```
src/akilliev/
├── Main.java              Uygulamanın giriş noktası
├── exceptions/            Özel istisna sınıfları
├── model/                 Arayüzler, Device, Room, Validator, enum'lar
│   ├── devices/           Tüm akıllı cihaz sınıfları
│   └── users/             Kullanıcı rolleri
├── automation/            Kurallar, senaryolar, eylemler
├── service/               SmartHome (ev yönetimi), simülasyon, kayıt, fabrikalar, testler
└── ui/                    Swing arayüzü (sayfalar, diyaloglar, bileşenler)
```
