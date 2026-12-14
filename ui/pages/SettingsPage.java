package akilliev.ui.pages;

import akilliev.model.LogLevel;
import akilliev.model.Validator;
import akilliev.service.SimulationEngine;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.dialogs.Dialogs;
import akilliev.ui.dialogs.FormPanel;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/** Ayarlar: ev bilgileri, tarife, simülasyon saati, PIN/şifre değişikliği, veri yönetimi ve proje hakkında. */
public class SettingsPage extends BasePage {
    private static final long serialVersionUID = 1L;

    private JComboBox<SimulationEngine.Speed> speed;
    private ModernButton pause;
    private boolean updating;

    public SettingsPage(AppContext ctx) {
        super(ctx);
    }

    @Override
    protected void build() {
        SmartHome home = ctx.home();
        boolean admin = ctx.canChangeSettings();

        if (!admin) {
            JLabel warn = new JLabel(new VectorIcon(VectorIcon.Kind.LOCK, 18, Theme.ORANGE));
            warn.setText("  " + ctx.user().getRoleName() + " olarak giriş yaptınız. Sistem ayarlarını yalnızca Yönetici değiştirebilir; ilgili alanlar kilitlidir.");
            warn.setFont(Theme.semibold(13));
            warn.setForeground(Theme.ORANGE);
            addSection(warn);
        }

        // ---------------- Ev bilgileri
        FormPanel homeForm = new FormPanel();
        JTextField name = Theme.textField(20);
        name.setText(home.getHomeName());
        homeForm.addRow("Ev adı", name);
        ModernButton saveName = new ModernButton("Kaydet", ModernButton.Variant.PRIMARY, VectorIcon.Kind.SAVE);
        saveName.addActionListener(e -> {
            if (UiActions.run(this, () -> home.setHomeName(name.getText()))) {
                Dialogs.success(this, "Kaydedildi", "Ev adı güncellendi.");
            }
        });
        homeForm.addFull(flow(FlowLayout.LEFT, 0, saveName));

        JTextField price = Theme.textField(8);
        price.setText(String.format("%.2f", home.getElectricityPrice()));
        homeForm.addRow("Elektrik birim fiyatı (₺/kWh)", price);
        ModernButton savePrice = new ModernButton("Tarifeyi Güncelle", ModernButton.Variant.SECONDARY, VectorIcon.Kind.BOLT);
        savePrice.addActionListener(e -> {
            if (UiActions.run(this, () -> home.setElectricityPrice(Validator.parseDouble(price.getText(), "Birim fiyat")))) {
                Dialogs.success(this, "Kaydedildi", String.format("Yeni birim fiyat: %.2f ₺/kWh", home.getElectricityPrice()));
            }
        });
        homeForm.addFull(flow(FlowLayout.LEFT, 0, savePrice));
        lock(admin, name, saveName, price, savePrice);

        // ---------------- Simülasyon
        FormPanel simForm = new FormPanel();
        speed = Theme.combo(SimulationEngine.Speed.values());
        speed.setSelectedItem(ctx.engine().getSpeed());
        speed.addActionListener(e -> {
            if (!updating) {
                ctx.engine().setSpeed((SimulationEngine.Speed) speed.getSelectedItem());
                ctx.changed();
            }
        });
        simForm.addRow("Simülasyon hızı", speed);
        JTextField clock = Theme.textField(6);
        clock.setText("07:25");
        simForm.addRow("Saati ayarla (SS:DD) — ör. kuralları denemek için 07:25", clock);
        ModernButton setClock = new ModernButton("Saati Uygula", ModernButton.Variant.SECONDARY, VectorIcon.Kind.CLOCK);
        setClock.addActionListener(e -> UiActions.run(this, () -> {
            String[] parts = Validator.requireText(clock.getText(), "Saat", 5).split(":");
            if (parts.length != 2) {
                throw new akilliev.exceptions.InvalidValueException("Saat SS:DD biçiminde olmalıdır (ör. 07:25).");
            }
            home.setSimulationClock(Validator.parseInt(parts[0], "Saat"), Validator.parseInt(parts[1], "Dakika"));
        }));
        pause = new ModernButton("Duraklat", ModernButton.Variant.SECONDARY, VectorIcon.Kind.PAUSE);
        pause.addActionListener(e -> {
            ctx.engine().setPaused(!ctx.engine().isPaused());
            refreshState();
        });
        simForm.addFull(flow(FlowLayout.LEFT, 8, setClock, pause));
        simForm.addHint("Saat yalnızca ileri alınabilir; geçmiş bir saat girilirse ertesi güne geçilir.");
        setClock.setEnabled(admin);
        clock.setEnabled(admin);

        addSection(row(null,
                card("Ev Bilgileri ve Tarife", "Gösterge panelinde ve maliyet hesaplarında kullanılır", homeForm, null),
                card("Simülasyon", "Sistem saati ve hızı (otomasyonları hızlı test etmek için)", simForm, null)));

        // ---------------- Güvenlik PIN'i ve hesap şifresi
        FormPanel pinForm = new FormPanel();
        JPasswordField oldPin = Theme.passwordField(8);
        JPasswordField newPin = Theme.passwordField(8);
        pinForm.addRow("Mevcut güvenlik PIN'i", oldPin);
        pinForm.addRow("Yeni PIN (4-6 rakam)", newPin);
        ModernButton savePin = new ModernButton("PIN'i Değiştir", ModernButton.Variant.PRIMARY, VectorIcon.Kind.SHIELD);
        savePin.addActionListener(e -> {
            if (UiActions.run(this, () -> home.changeSecurityPin(new String(oldPin.getPassword()), new String(newPin.getPassword())))) {
                oldPin.setText("");
                newPin.setText("");
                Dialogs.success(this, "PIN Değiştirildi", "Alarm sistemi için yeni güvenlik PIN'i kaydedildi.");
            }
        });
        pinForm.addFull(flow(FlowLayout.LEFT, 0, savePin));
        lock(admin, oldPin, newPin, savePin);

        FormPanel pwForm = new FormPanel();
        JPasswordField oldPw = Theme.passwordField(10);
        JPasswordField newPw = Theme.passwordField(10);
        pwForm.addRow("Mevcut şifre", oldPw);
        pwForm.addRow("Yeni şifre (en az 4 karakter)", newPw);
        ModernButton savePw = new ModernButton("Şifremi Değiştir", ModernButton.Variant.PRIMARY, VectorIcon.Kind.USER);
        savePw.addActionListener(e -> {
            if (UiActions.run(this, () -> ctx.user().changePassword(new String(oldPw.getPassword()), new String(newPw.getPassword())))) {
                oldPw.setText("");
                newPw.setText("");
                home.log(LogLevel.SUCCESS, ctx.user().getDisplayName() + " şifresini değiştirdi.");
                Dialogs.success(this, "Şifre Değiştirildi", "Bir sonraki girişte yeni şifrenizi kullanın.");
            }
        });
        pwForm.addFull(flow(FlowLayout.LEFT, 0, savePw));
        addSection(row(null,
                card("Alarm Güvenlik PIN'i", "Alarmı susturmak ve sistemi devre dışı bırakmak için kullanılır", pinForm, null),
                card("Hesabım: " + ctx.user().getDisplayName(), "Rol: " + ctx.user().getRoleName()
                        + " • Kullanıcı adı: " + ctx.user().getUsername(), pwForm, null)));

        // ---------------- Veri yönetimi
        JPanel dataBody = new JPanel(new BorderLayout(0, 12));
        dataBody.setOpaque(false);
        JLabel path = new JLabel(Dialogs.html("Tüm veriler (cihazlar, kurallar, senaryolar, günlük) şu dosyada saklanır ve her 30 saniyede "
                + "bir otomatik kaydedilir:\n" + ctx.store().getDataFile().getAbsolutePath(), 900));
        path.setFont(Theme.font(12.5f));
        path.setForeground(Theme.TEXT_MUTED);
        dataBody.add(path, BorderLayout.NORTH);
        ModernButton saveNow = new ModernButton("Şimdi Kaydet", ModernButton.Variant.PRIMARY, VectorIcon.Kind.SAVE);
        saveNow.addActionListener(e -> {
            if (UiActions.run(this, () -> ctx.store().save(home))) {
                home.log(LogLevel.SUCCESS, "Veriler elle kaydedildi.");
                Dialogs.success(this, "Kaydedildi", "Tüm veriler dosyaya kaydedildi.");
            }
        });
        ModernButton openDir = new ModernButton("Klasörü Aç", ModernButton.Variant.SECONDARY, VectorIcon.Kind.FOLDER);
        openDir.addActionListener(e -> UiActions.run(this, () -> {
            java.io.File dir = ctx.store().getDataFile().getParentFile();
            if (!dir.exists() && !dir.mkdirs()) {
                throw new akilliev.exceptions.SmartHomeException("Klasör oluşturulamadı.");
            }
            Desktop.getDesktop().open(dir);
        }));
        ModernButton reset = new ModernButton("Varsayılana Sıfırla", ModernButton.Variant.DANGER, VectorIcon.Kind.REFRESH);
        reset.addActionListener(e -> {
            if (Dialogs.confirm(this, "Fabrika Ayarlarına Dön", "Tüm cihazlar, kurallar, senaryolar ve olay günlüğü silinip "
                    + "örnek ev yeniden kurulacak. Ardından giriş ekranına dönülecek. Emin misiniz?", "Sıfırla", true)) {
                ctx.frame().resetToDefaults();
            }
        });
        reset.setEnabled(admin);
        dataBody.add(flow(FlowLayout.LEFT, 10, saveNow, openDir, reset), BorderLayout.CENTER);
        addSection(card("Veri Yönetimi", "Kalıcı kayıt (Java Serialization) ve sıfırlama", dataBody, null));

        // ---------------- Hakkında
        JPanel about = new JPanel(new GridLayout(1, 2, 30, 0));
        about.setOpaque(false);
        JLabel left = new JLabel(Dialogs.html("Akıllı Ev Otomasyon Sistemi v1.0\n"
                + "Meslek Yüksekokulu • Bilgisayar Programcılığı\n"
                + "Nesne Tabanlı Programlama (Java) Dönem Projesi\n\n"
                + "Saf Java (Swing) ile geliştirilmiştir; harici kütüphane gerektirmez. "
                + "Tüm ikonlar ve grafikler kod ile çizilir.", 420));
        left.setFont(Theme.font(13));
        left.setForeground(Theme.TEXT_MUTED);
        JLabel right = new JLabel(Dialogs.html("Kullanılan OOP kavramları:\n"
                + "• Soyut sınıflar: Device, Sensor, User, AutomationRule, BasePage\n"
                + "• Arayüzler: Controllable, Adjustable, EnergyConsumer, Environment, HomeListener\n"
                + "• Kalıtım: 9 cihaz sınıfı, 3 kullanıcı rolü, 3 kural türü\n"
                + "• Çok biçimlilik: getPowerUsage(), getStatusText(), checkCondition()\n"
                + "• Kapsülleme: private alanlar + doğrulamalı setter metotlar\n"
                + "• Özel istisnalar + try-catch, Factory ve Observer desenleri", 470));
        right.setFont(Theme.font(13));
        right.setForeground(Theme.TEXT_MUTED);
        about.add(left);
        about.add(right);
        addSection(card("Proje Hakkında", null, about, null));
    }

    private static void lock(boolean enabled, JComponent... components) {
        for (JComponent c : components) {
            c.setEnabled(enabled);
            if (!enabled) {
                c.setToolTipText("Bu ayarı yalnızca Yönetici değiştirebilir");
            }
        }
    }

    @Override
    public void refreshState() {
        if (speed == null) {
            return;
        }
        updating = true;
        speed.setSelectedItem(ctx.engine().getSpeed());
        updating = false;
        boolean paused = ctx.engine().isPaused();
        pause.setText(paused ? "Devam Et" : "Duraklat");
        pause.setIconKind(paused ? VectorIcon.Kind.PLAY : VectorIcon.Kind.PAUSE);
    }

    @SuppressWarnings("unused")
    private static JPanel wrap(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(c);
        return p;
    }
}
