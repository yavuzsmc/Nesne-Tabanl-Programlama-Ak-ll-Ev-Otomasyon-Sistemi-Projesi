package akilliev.ui;

import akilliev.model.Adjustable;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.LogLevel;
import akilliev.model.Validator;
import akilliev.model.devices.RobotVacuum;
import akilliev.model.devices.SecurityCamera;
import akilliev.model.devices.Sensor;
import akilliev.model.devices.SmartLight;
import akilliev.model.devices.SmartLock;
import akilliev.model.devices.SmartPlug;
import akilliev.model.devices.Thermostat;
import akilliev.model.devices.ThermostatMode;
import akilliev.ui.components.Chip;
import akilliev.ui.components.ColorDot;
import akilliev.ui.components.MiniBar;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.ModernSlider;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.StatCard;
import akilliev.ui.components.ToggleSwitch;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.dialogs.Dialogs;
import akilliev.ui.dialogs.EditDeviceDialog;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Tek bir cihazın kontrol kartı. Kart, cihazın tipine göre farklı kontroller üretir:
 * Adjustable arayüzünü uygulayan her cihaz için kaydırıcı, kameralar için kayıt düğmeleri vb.
 */
public class DeviceCard extends RoundedPanel {
    private static final long serialVersionUID = 1L;

    public static final Dimension SIZE = new Dimension(290, 244);

    static final int[] LIGHT_COLORS = {0xFFD9A0, 0xFFFFFF, 0xA0C4FF, 0xC4B5FD, 0xFCA5A5, 0x86EFAC};
    static final String[] LIGHT_COLOR_NAMES = {"Sıcak beyaz", "Soğuk beyaz", "Mavi", "Mor", "Pembe", "Yeşil"};

    private final Device device;
    private final AppContext ctx;
    private final ToggleSwitch power;
    private final JLabel nameLabel;
    private final JLabel subLabel;
    private final JLabel statusLabel;
    private final JLabel powerLabel;
    private final StatCard.IconBadge badge;
    private final List<Runnable> updaters = new ArrayList<>();
    private boolean updating;

    public DeviceCard(Device device, AppContext ctx) {
        super(new BorderLayout(0, 10));
        this.device = device;
        this.ctx = ctx;
        setPreferredSize(SIZE);
        setBorder(new EmptyBorder(16, 16, 12, 14));

        // ---------------- Üst kısım: ikon, ad, aç/kapa
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        badge = new StatCard.IconBadge(DeviceStyle.icon(device.getType()), DeviceStyle.color(device.getType()), 42);
        top.add(badge, BorderLayout.WEST);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        nameLabel = Theme.label(device.getName(), Theme.semibold(13.5f), Theme.TEXT);
        subLabel = Theme.label("", Theme.font(11.5f), Theme.TEXT_DIM);
        titles.add(nameLabel);
        titles.add(subLabel);
        top.add(titles, BorderLayout.CENTER);
        power = new ToggleSwitch(device.isOn());
        power.setOnColor(DeviceStyle.color(device.getType()));
        power.setToolTipText("Cihazı aç / kapat");
        power.addToggleListener(on -> {
            if (on) {
                device.turnOn();
            } else {
                device.turnOff();
            }
            ctx.home().log(LogLevel.INFO, device.getName() + (on ? " açıldı." : " kapatıldı."));
            ctx.changed();
        });
        JPanel switchWrap = new JPanel(new GridBagLayout());
        switchWrap.setOpaque(false);
        switchWrap.add(power);
        top.add(switchWrap, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // ---------------- Orta kısım: tipe özel kontroller
        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.setOpaque(false);
        buildControls(controls);
        add(controls, BorderLayout.CENTER);

        // ---------------- Alt kısım: durum, güç, düzenle/sil
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        JPanel info = new JPanel(new GridLayout(2, 1));
        info.setOpaque(false);
        statusLabel = Theme.label("", Theme.semibold(12), Theme.TEXT);
        powerLabel = Theme.label("", Theme.font(11.5f), Theme.TEXT_DIM);
        info.add(statusLabel);
        info.add(powerLabel);
        footer.add(info, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        actions.setOpaque(false);
        ModernButton edit = iconButton(VectorIcon.Kind.EDIT, "Adını / odasını düzenle");
        edit.addActionListener(e -> new EditDeviceDialog(this, ctx, device).showDialog());
        ModernButton delete = iconButton(VectorIcon.Kind.TRASH, "Cihazı sistemden kaldır");
        delete.addActionListener(e -> {
            if (Dialogs.confirm(this, "Cihazı Kaldır", "\"" + device.getName() + "\" cihazı sistemden kaldırılacak.\n"
                    + "Bu cihaza bağlı otomasyon kuralları da silinir. Emin misiniz?", "Kaldır", true)) {
                UiActions.run(this, () -> ctx.home().removeDevice(device.getId()));
            }
        });
        if (!ctx.canManageDevices()) {
            // Yetkisi olmayan kullanıcı için butonlar pasif (Enabled = false)
            edit.setEnabled(false);
            delete.setEnabled(false);
            edit.setToolTipText(ctx.user().getRoleName() + " rolü cihaz düzenleyemez");
            delete.setToolTipText(ctx.user().getRoleName() + " rolü cihaz silemez");
        }
        actions.add(edit);
        actions.add(delete);
        footer.add(actions, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        refresh();
    }

    public Device getDevice() {
        return device;
    }

    private static ModernButton iconButton(VectorIcon.Kind kind, String tooltip) {
        ModernButton b = new ModernButton("", ModernButton.Variant.GHOST, kind);
        b.setToolTipText(tooltip);
        b.setBorder(new EmptyBorder(6, 7, 6, 7));
        return b;
    }

    // =====================================================================================
    // Tipe özel kontroller
    // =====================================================================================

    private void buildControls(JPanel p) {
        if (device instanceof Adjustable) {
            addLevelControl(p, (Adjustable) device);
        }
        switch (device.getType()) {
            case LIGHT:
                addLightColors(p, (SmartLight) device);
                break;
            case THERMOSTAT:
                addThermostatControls(p, (Thermostat) device);
                break;
            case CAMERA:
                addCameraControls(p, (SecurityCamera) device);
                break;
            case LOCK:
                addLockControls(p, (SmartLock) device);
                break;
            case PLUG:
                addPlugControls(p, (SmartPlug) device);
                break;
            case SMOKE_DETECTOR:
            case MOTION_SENSOR:
                addSensorControls(p, (Sensor) device);
                break;
            case ROBOT_VACUUM:
                addVacuumControls(p, (RobotVacuum) device);
                break;
            default:
                break;
        }
        p.add(javax.swing.Box.createVerticalGlue());
    }

    private JPanel row(int gap, Component... comps) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        r.setOpaque(false);
        r.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Component c : comps) {
            r.add(c);
        }
        r.setMaximumSize(new Dimension(Integer.MAX_VALUE, r.getPreferredSize().height));
        return r;
    }

    private void spacer(JPanel p, int h) {
        JComponent s = (JComponent) javax.swing.Box.createVerticalStrut(h);
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(s);
    }

    private String levelText(Adjustable a) {
        if (device instanceof Thermostat) {
            return String.format("%.1f°C", ((Thermostat) device).getTargetTemperature());
        }
        return a.getLevel() + a.getLevelUnit();
    }

    private void addLevelControl(JPanel p, Adjustable a) {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(Theme.label(a.getLevelLabel(), Theme.font(12), Theme.TEXT_MUTED), BorderLayout.WEST);
        JLabel value = Theme.label(levelText(a), Theme.semibold(12.5f), Theme.TEXT);
        header.add(value, BorderLayout.EAST);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        p.add(header);
        spacer(p, 2);

        ModernSlider slider = new ModernSlider(a.getMinLevel(), a.getMaxLevel(), a.getLevel());
        slider.setAccent(DeviceStyle.color(device.getType()));
        slider.setAlignmentX(Component.LEFT_ALIGNMENT);
        slider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        slider.addChangeListener(e -> {
            if (updating) {
                return;
            }
            int v = slider.getValue();
            boolean ok = UiActions.run(this, () -> {
                a.setLevel(v);
                if (device instanceof SmartLight && v > 0 && !device.isOn()) {
                    device.turnOn();
                }
            });
            value.setText(levelText(a));
            if (ok && !slider.getValueIsAdjusting()) {
                ctx.home().log(LogLevel.INFO, device.getName() + ": " + a.getLevelLabel().toLowerCase()
                        + " " + levelText(a) + " olarak ayarlandı.");
            }
            ctx.changed();
        });
        p.add(slider);
        spacer(p, 8);
        updaters.add(() -> {
            if (!slider.getValueIsAdjusting()) {
                slider.setValue(a.getLevel());
            }
            value.setText(levelText(a));
        });
    }

    private void addLightColors(JPanel p, SmartLight light) {
        List<ColorDot> dots = new ArrayList<>();
        JPanel r = row(2);
        r.add(Theme.label("Renk ", Theme.font(12), Theme.TEXT_MUTED));
        for (int i = 0; i < LIGHT_COLORS.length; i++) {
            int rgb = LIGHT_COLORS[i];
            String name = LIGHT_COLOR_NAMES[i];
            ColorDot dot = new ColorDot(new Color(rgb), name);
            dot.setOnClick(() -> {
                light.setColorRgb(rgb);
                light.turnOn();
                ctx.home().log(LogLevel.INFO, light.getName() + " rengi \"" + name + "\" yapıldı.");
                ctx.changed();
            });
            dots.add(dot);
            r.add(dot);
        }
        r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        p.add(r);
        updaters.add(() -> {
            for (ColorDot d : dots) {
                d.setSelected((d.getColor().getRGB() & 0xFFFFFF) == light.getColorRgb());
            }
        });
    }

    private void addThermostatControls(JPanel p, Thermostat t) {
        JComboBox<ThermostatMode> mode = Theme.combo(ThermostatMode.values());
        mode.setSelectedItem(t.getMode());
        mode.setPreferredSize(new Dimension(118, 30));
        mode.setToolTipText("Çalışma modu");
        mode.addActionListener(e -> {
            if (updating) {
                return;
            }
            ThermostatMode selected = (ThermostatMode) mode.getSelectedItem();
            if (UiActions.run(this, () -> t.setMode(selected))) {
                ctx.home().log(LogLevel.INFO, t.getName() + " modu: " + selected);
                ctx.changed();
            }
        });
        JLabel info = Theme.label("", Theme.font(12), Theme.TEXT_MUTED);
        p.add(row(10, mode, info));
        updaters.add(() -> {
            if (!mode.isPopupVisible()) {
                mode.setSelectedItem(t.getMode());
            }
            info.setText(String.format("Oda %.1f° • Nem %%%d", t.getCurrentTemperature(), t.getHumidity()));
        });
    }

    private void addCameraControls(JPanel p, SecurityCamera cam) {
        Chip rec = new Chip("Kayıt", VectorIcon.Kind.FILM, Theme.RED);
        rec.addClickListener(() -> {
            if (UiActions.run(this, () -> cam.setRecording(!cam.isRecording()))) {
                ctx.home().log(LogLevel.INFO, cam.getName() + (cam.isRecording() ? ": kayıt başladı." : ": kayıt durduruldu."));
                ctx.changed();
            }
        });
        Chip night = new Chip("Gece", VectorIcon.Kind.MOON, Theme.GREEN);
        night.setToolTipText("Gece görüşü (kızılötesi)");
        night.addClickListener(() -> {
            if (UiActions.run(this, () -> cam.setNightVision(!cam.isNightVision()))) {
                ctx.changed();
            }
        });
        Chip motion = new Chip("Hareket", VectorIcon.Kind.MOTION, Theme.YELLOW);
        motion.setToolTipText("Hareket algılama");
        motion.addClickListener(() -> {
            cam.setMotionDetection(!cam.isMotionDetection());
            ctx.changed();
        });
        p.add(row(6, rec, night, motion));
        spacer(p, 10);
        ModernButton watch = new ModernButton("Canlı İzle", ModernButton.Variant.SECONDARY, VectorIcon.Kind.EYE);
        watch.addActionListener(e -> ctx.navigate(PageKey.SECURITY));
        p.add(row(0, watch));
        updaters.add(() -> {
            rec.setSelected(cam.isRecording());
            night.setSelected(cam.isNightVision());
            motion.setSelected(cam.isMotionDetection());
        });
    }

    private void addLockControls(JPanel p, SmartLock lock) {
        ModernButton button = new ModernButton("Kilidi Aç", ModernButton.Variant.PRIMARY, VectorIcon.Kind.UNLOCK);
        button.setPreferredSize(new Dimension(150, 36));
        button.addActionListener(e -> toggleLock(this, ctx, lock));
        p.add(row(0, button));
        spacer(p, 10);
        ToggleSwitch auto = new ToggleSwitch(lock.isAutoLock());
        auto.setOnColor(Theme.PURPLE);
        auto.addToggleListener(on -> {
            lock.setAutoLock(on);
            ctx.home().log(LogLevel.INFO, lock.getName() + ": otomatik kilit " + (on ? "açıldı." : "kapatıldı."));
            ctx.changed();
        });
        p.add(row(8, auto, Theme.label("5 dk sonra otomatik kilitle", Theme.font(12), Theme.TEXT_MUTED)));
        updaters.add(() -> {
            if (lock.isLocked()) {
                button.setText("Kilidi Aç");
                button.setIconKind(VectorIcon.Kind.UNLOCK);
                button.setVariant(ModernButton.Variant.PRIMARY);
            } else {
                button.setText("Kilitle");
                button.setIconKind(VectorIcon.Kind.LOCK);
                button.setVariant(ModernButton.Variant.WARNING);
            }
            auto.setSelected(lock.isAutoLock());
        });
    }

    /** Kilit açma / kapama: açarken PIN sorulur. Güvenlik sayfası da bu metodu kullanır. */
    public static void toggleLock(Component parent, AppContext ctx, SmartLock lock) {
        if (lock.isLocked()) {
            String pin = Dialogs.askText(parent, "PIN Kodu", "\"" + lock.getName() + "\" kilidini açmak için PIN kodunu girin."
                    + "\n(Varsayılan PIN: Ana kapı 1234, Bahçe kapısı 4321)", "", true);
            if (pin == null) {
                return;
            }
            boolean ok = UiActions.run(parent, () -> lock.unlock(pin));
            if (ok) {
                ctx.home().log(LogLevel.INFO, lock.getName() + " kilidi açıldı.");
            } else {
                ctx.home().log(LogLevel.WARNING, lock.getName() + ": hatalı PIN denemesi!");
            }
        } else {
            lock.lock();
            ctx.home().log(LogLevel.INFO, lock.getName() + " kilitlendi.");
        }
        ctx.changed();
    }

    private void addPlugControls(JPanel p, SmartPlug plug) {
        JLabel info = Theme.label("", Theme.font(12), Theme.TEXT_MUTED);
        p.add(row(0, info));
        spacer(p, 10);
        ModernButton timer = new ModernButton("Zamanlayıcı", ModernButton.Variant.SECONDARY, VectorIcon.Kind.CLOCK);
        timer.addActionListener(e -> {
            String text = Dialogs.askText(this, "Zamanlayıcı", "Priz kaç dakika sonra kapansın? (1-720, iptal için 0)",
                    String.valueOf(Math.max(plug.getTimerMinutesLeft(), 30)), false);
            if (text != null && UiActions.run(this, () -> plug.setTimer(Validator.parseInt(text, "Süre")))) {
                ctx.home().log(LogLevel.INFO, plug.getName() + ": zamanlayıcı " + plug.getTimerMinutesLeft() + " dakikaya kuruldu.");
                ctx.changed();
            }
        });
        ModernButton load = new ModernButton("Güç", ModernButton.Variant.SECONDARY, VectorIcon.Kind.BOLT);
        load.setToolTipText("Bağlı cihazın gücünü (W) değiştir");
        load.addActionListener(e -> {
            String text = Dialogs.askText(this, "Bağlı Cihaz Gücü", "Prize bağlı cihazın gücünü Watt olarak girin (1-"
                    + SmartPlug.MAX_LOAD_WATT + "):", String.valueOf(plug.getLoadWatts()), false);
            if (text != null && UiActions.run(this, () -> plug.setLoadWatts(Validator.parseInt(text, "Cihaz gücü (W)")))) {
                ctx.home().log(LogLevel.INFO, plug.getName() + ": bağlı cihaz gücü " + plug.getLoadWatts() + " W olarak güncellendi.");
                ctx.changed();
            }
        });
        p.add(row(8, timer, load));
        updaters.add(() -> info.setText("Bağlı: " + plug.getApplianceName() + " (" + plug.getLoadWatts() + " W)"
                + (plug.getTimerMinutesLeft() > 0 ? " • " + plug.getTimerMinutesLeft() + " dk kaldı" : "")));
    }

    private void addSensorControls(JPanel p, Sensor sensor) {
        MiniBar battery = new MiniBar(sensor.getBatteryLevel());
        battery.setPreferredSize(new Dimension(120, 8));
        JLabel pct = Theme.label("", Theme.font(12), Theme.TEXT_MUTED);
        p.add(row(8, Theme.label("Pil", Theme.font(12), Theme.TEXT_MUTED), battery, pct));
        spacer(p, 12);
        boolean smoke = sensor.getType() == DeviceType.SMOKE_DETECTOR;
        ModernButton test = new ModernButton(smoke ? "Duman Testi" : "Hareket Testi",
                ModernButton.Variant.WARNING, VectorIcon.Kind.ALERT);
        test.setToolTipText("Sensörü tetikleyerek sistemin tepkisini dener");
        test.addActionListener(e -> UiActions.run(this, () -> ctx.home().simulateSensor(sensor.getId())));
        ModernButton reset = new ModernButton("Sıfırla", ModernButton.Variant.SECONDARY, VectorIcon.Kind.REFRESH);
        reset.addActionListener(e -> {
            sensor.reset();
            ctx.changed();
        });
        p.add(row(8, test, reset));
        updaters.add(() -> {
            battery.setValue(sensor.getBatteryLevel());
            pct.setText("%" + sensor.getBatteryLevel());
        });
    }

    private void addVacuumControls(JPanel p, RobotVacuum vacuum) {
        MiniBar battery = new MiniBar(vacuum.getBattery());
        JLabel pct = Theme.label("", Theme.font(12), Theme.TEXT_MUTED);
        p.add(row(8, Theme.label("Pil", Theme.font(12), Theme.TEXT_MUTED), battery, pct));
        spacer(p, 12);
        ModernButton start = new ModernButton("Temizle", ModernButton.Variant.PRIMARY, VectorIcon.Kind.PLAY);
        start.addActionListener(e -> {
            if (UiActions.run(this, vacuum::startCleaning)) {
                ctx.home().log(LogLevel.INFO, vacuum.getName() + " temizliğe başladı.");
                ctx.changed();
            }
        });
        ModernButton dock = new ModernButton("Şarja Gönder", ModernButton.Variant.SECONDARY, VectorIcon.Kind.BATTERY);
        dock.addActionListener(e -> {
            vacuum.returnToDock();
            ctx.home().log(LogLevel.INFO, vacuum.getName() + " şarj istasyonuna gönderildi.");
            ctx.changed();
        });
        p.add(row(8, start, dock));
        updaters.add(() -> {
            battery.setValue(vacuum.getBattery());
            pct.setText("%" + vacuum.getBattery());
        });
    }

    // =====================================================================================

    /** Kartı modeldeki güncel değerlerle yeniler (programatik güncellemeler dinleyicileri tetiklemez). */
    public void refresh() {
        updating = true;
        try {
            boolean on = device.isOn();
            power.setSelected(on);
            nameLabel.setText(device.getName());
            nameLabel.setToolTipText(device.getName());
            subLabel.setText(device.getRoomName() + " • " + device.getId());
            statusLabel.setText(device.getStatusText());
            statusLabel.setForeground(statusColor());
            double watt = device.getPowerUsage();
            powerLabel.setText(watt >= 100 ? String.format("%.0f W anlık tüketim", watt)
                    : String.format("%.1f W anlık tüketim", watt));
            Color accent = DeviceStyle.color(device.getType());
            if (device instanceof SmartLight && on) {
                accent = new Color(((SmartLight) device).getColorRgb());
            }
            badge.setColor(accent);
            badge.setActive(on);
            setAccentGlow(on ? accent : null);
            boolean alarm = device instanceof Sensor && ((Sensor) device).isTriggered();
            setBorderColor(alarm ? Theme.RED : Theme.BORDER);
            for (Runnable r : updaters) {
                r.run();
            }
        } finally {
            updating = false;
        }
    }

    private Color statusColor() {
        if (device instanceof Sensor && ((Sensor) device).isTriggered()) {
            return Theme.RED;
        }
        if (device instanceof SmartLock && !((SmartLock) device).isLocked()) {
            return Theme.ORANGE;
        }
        if (device instanceof SecurityCamera && ((SecurityCamera) device).isRecording()) {
            return Theme.RED;
        }
        return device.isOn() ? Theme.TEXT : Theme.TEXT_DIM;
    }
}
