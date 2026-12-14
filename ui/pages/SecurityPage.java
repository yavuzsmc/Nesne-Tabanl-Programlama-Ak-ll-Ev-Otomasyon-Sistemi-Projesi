package akilliev.ui.pages;

import akilliev.model.LogLevel;
import akilliev.model.SecurityMode;
import akilliev.model.devices.SecurityCamera;
import akilliev.model.devices.Sensor;
import akilliev.model.devices.SmartLock;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.DeviceStyle;
import akilliev.ui.MainFrame;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.CameraFeed;
import akilliev.ui.components.Chip;
import akilliev.ui.components.MiniBar;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.StatCard;
import akilliev.ui.components.ToggleSwitch;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.dialogs.CameraViewerDialog;
import akilliev.ui.dialogs.Dialogs;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Güvenlik: alarm modu, canlı kameralar, kapı kilitleri ve sensörler. */
public class SecurityPage extends BasePage {
    private static final long serialVersionUID = 1L;

    private final List<ModeButton> modeButtons = new ArrayList<>();
    private final List<CameraTile> cameraTiles = new ArrayList<>();
    private final List<Runnable> rowUpdaters = new ArrayList<>();
    private JLabel alarmTitle;
    private JLabel alarmText;
    private StatCard.IconBadge alarmBadge;
    private ModernButton silence;
    private RoundedPanel alarmCard;

    public SecurityPage(AppContext ctx) {
        super(ctx);
    }

    @Override
    protected void build() {
        SmartHome home = ctx.home();
        modeButtons.clear();
        cameraTiles.clear();
        rowUpdaters.clear();

        // ---------------- Güvenlik modu
        JPanel modes = new JPanel(new GridLayout(1, 3, 12, 0));
        modes.setOpaque(false);
        modeButtons.add(new ModeButton(SecurityMode.DEVRE_DISI, VectorIcon.Kind.UNLOCK, Theme.TEXT_MUTED));
        modeButtons.add(new ModeButton(SecurityMode.EVDE, VectorIcon.Kind.MOON, Theme.ACCENT));
        modeButtons.add(new ModeButton(SecurityMode.DISARIDA, VectorIcon.Kind.SHIELD, Theme.GREEN));
        for (ModeButton b : modeButtons) {
            modes.add(b);
        }
        RoundedPanel modeCard = card("Alarm Sistemi Modu", "Devre dışı bırakmak için güvenlik PIN'i gerekir (varsayılan: 1234)", modes, null);

        // ---------------- Alarm durumu
        alarmCard = new RoundedPanel(new BorderLayout(14, 0));
        alarmCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        alarmBadge = new StatCard.IconBadge(VectorIcon.Kind.SHIELD, Theme.GREEN, 52);
        JPanel badgeWrap = new JPanel(new BorderLayout());
        badgeWrap.setOpaque(false);
        badgeWrap.add(alarmBadge, BorderLayout.NORTH);
        alarmCard.add(badgeWrap, BorderLayout.WEST);
        JPanel alarmTexts = new JPanel();
        alarmTexts.setOpaque(false);
        alarmTexts.setLayout(new BoxLayout(alarmTexts, BoxLayout.Y_AXIS));
        alarmTitle = Theme.label("", Theme.bold(18), Theme.TEXT);
        alarmText = Theme.label("", Theme.font(12.5f), Theme.TEXT_MUTED);
        alarmTitle.setAlignmentX(LEFT_ALIGNMENT);
        alarmText.setAlignmentX(LEFT_ALIGNMENT);
        alarmTexts.add(alarmTitle);
        alarmTexts.add(javax.swing.Box.createVerticalStrut(4));
        alarmTexts.add(alarmText);
        alarmTexts.add(javax.swing.Box.createVerticalStrut(14));
        silence = new ModernButton("Alarmı Sustur", ModernButton.Variant.DANGER, VectorIcon.Kind.CLOSE);
        silence.addActionListener(e -> MainFrame.askSilenceAlarm(this, ctx));
        ModernButton intrusion = new ModernButton("Hırsız Testi", ModernButton.Variant.SECONDARY, VectorIcon.Kind.MOTION);
        intrusion.setToolTipText("Hareket sensörünü tetikler. Tepki, güvenlik moduna göre değişir.");
        intrusion.addActionListener(e -> {
            if (home.getSecurityMode() == SecurityMode.DEVRE_DISI) {
                if (!Dialogs.confirm(this, "Hırsız Testi", "Alarm şu anda devre dışı; hareket yalnızca kayda geçer.\n"
                        + "Testi görmek için sistem \"Dışarıda\" moduna alınsın mı?", "Dışarıda Moduna Al", false)) {
                    UiActions.run(this, home::simulateIntrusion);
                    return;
                }
                home.setSecurityModeBySystem(SecurityMode.DISARIDA);
            }
            UiActions.run(this, home::simulateIntrusion);
        });
        ModernButton fire = new ModernButton("Yangın Testi", ModernButton.Variant.SECONDARY, VectorIcon.Kind.SMOKE);
        fire.setToolTipText("Duman dedektörünü tetikler ve acil durum protokolünü çalıştırır.");
        fire.addActionListener(e -> {
            if (Dialogs.confirm(this, "Yangın Testi", "Duman dedektörü tetiklenecek. Acil durum protokolü çalışacak:\n"
                    + "ışıklar tam parlaklıkta açılır, kapı kilitleri açılır, ısıtma kapanır.\nDevam edilsin mi?",
                    "Testi Başlat", true)) {
                UiActions.run(this, () -> {
                    List<Sensor> smoke = new ArrayList<>();
                    for (Sensor s : home.getDevicesOf(Sensor.class)) {
                        if (s.isCritical()) {
                            smoke.add(s);
                        }
                    }
                    if (smoke.isEmpty()) {
                        throw new akilliev.exceptions.DeviceNotFoundException("Duman dedektörü (evde yok)");
                    }
                    home.simulateSensor(smoke.get(0).getId());
                });
            }
        });
        JPanel alarmButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        alarmButtons.setOpaque(false);
        alarmButtons.setAlignmentX(LEFT_ALIGNMENT);
        alarmButtons.add(silence);
        alarmButtons.add(javax.swing.Box.createHorizontalStrut(8));
        alarmButtons.add(intrusion);
        alarmButtons.add(javax.swing.Box.createHorizontalStrut(8));
        alarmButtons.add(fire);
        alarmTexts.add(alarmButtons);
        alarmCard.add(alarmTexts, BorderLayout.CENTER);

        addSection(row(new double[]{0.56, 0.44}, modeCard, alarmCard));

        // ---------------- Kameralar
        JPanel cams = new JPanel(new GridLayout(0, 2, 16, 16));
        cams.setOpaque(false);
        for (SecurityCamera cam : home.getDevicesOf(SecurityCamera.class)) {
            CameraTile tile = new CameraTile(cam);
            cameraTiles.add(tile);
            cams.add(tile);
        }
        if (cameraTiles.isEmpty()) {
            cams.add(Theme.label("Evde kayıtlı kamera yok.", Theme.font(13), Theme.TEXT_MUTED));
        }
        addSection(card("Canlı Kameralar", cameraTiles.size() + " kamera • Görüntüye çift tıklayarak büyütün", cams, null));

        // ---------------- Kilitler ve sensörler
        JPanel locks = new JPanel();
        locks.setOpaque(false);
        locks.setLayout(new BoxLayout(locks, BoxLayout.Y_AXIS));
        for (SmartLock lock : home.getDevicesOf(SmartLock.class)) {
            locks.add(lockRow(lock));
        }
        JPanel sensors = new JPanel();
        sensors.setOpaque(false);
        sensors.setLayout(new BoxLayout(sensors, BoxLayout.Y_AXIS));
        for (Sensor s : home.getDevicesOf(Sensor.class)) {
            sensors.add(sensorRow(s));
        }
        addSection(row(null,
                card("Kapı Kilitleri", "PIN ile açılır, 5 dakika sonra otomatik kilitlenir", locks, null),
                card("Sensörler", "Duman ve hareket sensörleri", sensors, null)));
    }

    private JPanel listRow(VectorIcon.Kind icon, Color color, JLabel title, JLabel sub, JPanel right) {
        RoundedPanel row = new RoundedPanel(new BorderLayout(12, 0), Theme.CARD_INNER, 14);
        row.setBorder(new EmptyBorder(10, 12, 10, 12));
        row.add(new StatCard.IconBadge(icon, color, 38), BorderLayout.WEST);
        JPanel texts = new JPanel(new GridLayout(2, 1));
        texts.setOpaque(false);
        texts.add(title);
        texts.add(sub);
        row.add(texts, BorderLayout.CENTER);
        row.add(right, BorderLayout.EAST);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(0, 0, 10, 0));
        wrap.add(row);
        wrap.setAlignmentX(LEFT_ALIGNMENT);
        wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        return wrap;
    }

    private JPanel lockRow(SmartLock lock) {
        JLabel title = Theme.label(lock.getName(), Theme.semibold(13.5f), Theme.TEXT);
        JLabel sub = Theme.label("", Theme.font(12), Theme.TEXT_MUTED);
        ModernButton button = new ModernButton("", ModernButton.Variant.PRIMARY);
        button.addActionListener(e -> akilliev.ui.DeviceCard.toggleLock(this, ctx, lock));
        JPanel right = flow(FlowLayout.RIGHT, 0, button);
        JPanel row = listRow(VectorIcon.Kind.LOCK, Theme.PURPLE, title, sub, right);
        rowUpdaters.add(() -> {
            sub.setText(lock.getRoomName() + " • " + lock.getStatusText());
            sub.setForeground(lock.isLocked() ? Theme.TEXT_MUTED : Theme.ORANGE);
            if (lock.isLocked()) {
                button.setText("Kilidi Aç");
                button.setIconKind(VectorIcon.Kind.UNLOCK);
                button.setVariant(ModernButton.Variant.PRIMARY);
            } else {
                button.setText("Kilitle");
                button.setIconKind(VectorIcon.Kind.LOCK);
                button.setVariant(ModernButton.Variant.WARNING);
            }
        });
        return row;
    }

    private JPanel sensorRow(Sensor sensor) {
        JLabel title = Theme.label(sensor.getName(), Theme.semibold(13.5f), Theme.TEXT);
        JLabel sub = Theme.label("", Theme.font(12), Theme.TEXT_MUTED);
        MiniBar battery = new MiniBar(sensor.getBatteryLevel());
        battery.setPreferredSize(new Dimension(60, 8));
        battery.setToolTipText("Pil seviyesi");
        ModernButton test = new ModernButton("Test", ModernButton.Variant.GHOST, VectorIcon.Kind.ALERT);
        test.setToolTipText("Sensörü tetikle");
        test.addActionListener(e -> UiActions.run(this, () -> ctx.home().simulateSensor(sensor.getId())));
        ToggleSwitch enabled = new ToggleSwitch(sensor.isOn());
        enabled.setOnColor(DeviceStyle.color(sensor.getType()));
        enabled.setToolTipText("Sensörü etkinleştir / devre dışı bırak");
        enabled.addToggleListener(on -> {
            if (on) {
                sensor.turnOn();
            } else {
                sensor.turnOff();
            }
            ctx.home().log(LogLevel.INFO, sensor.getName() + (on ? " etkinleştirildi." : " devre dışı bırakıldı."));
            ctx.changed();
        });
        JPanel right = flow(FlowLayout.RIGHT, 10, battery, test, enabled);
        JPanel row = listRow(DeviceStyle.icon(sensor.getType()), DeviceStyle.color(sensor.getType()), title, sub, right);
        rowUpdaters.add(() -> {
            sub.setText(sensor.getRoomName() + " • " + sensor.getStatusText());
            sub.setForeground(sensor.isTriggered() ? Theme.RED : Theme.TEXT_MUTED);
            battery.setValue(sensor.getBatteryLevel());
            enabled.setSelected(sensor.isOn());
        });
        return row;
    }

    @Override
    public void refreshState() {
        if (alarmTitle == null) {
            return;
        }
        SmartHome home = ctx.home();
        for (ModeButton b : modeButtons) {
            b.repaint();
        }
        if (home.isAlarmActive()) {
            alarmTitle.setText(home.isFireAlarm() ? "YANGIN ALARMI!" : "ALARM ÇALIYOR!");
            alarmTitle.setForeground(Theme.RED);
            alarmText.setText(Dialogs.html(home.getAlarmMessage(), 330));
            alarmBadge.setKind(VectorIcon.Kind.ALERT);
            alarmBadge.setColor(Theme.RED);
            alarmCard.setBorderColor(Theme.RED);
            alarmCard.setAccentGlow(Theme.RED);
            silence.setVisible(true);
        } else {
            alarmTitle.setText("Sistem Güvende");
            alarmTitle.setForeground(Theme.TEXT);
            alarmText.setText(Dialogs.html(home.getSecurityMode().getDescription(), 330));
            alarmBadge.setKind(VectorIcon.Kind.SHIELD);
            alarmBadge.setColor(home.getSecurityMode() == SecurityMode.DEVRE_DISI ? Theme.TEXT_MUTED : Theme.GREEN);
            alarmCard.setBorderColor(Theme.BORDER);
            alarmCard.setAccentGlow(null);
            silence.setVisible(false);
        }
        for (CameraTile t : cameraTiles) {
            t.refresh();
        }
        for (Runnable r : rowUpdaters) {
            r.run();
        }
    }

    // ===================================================================== Bileşenler

    /** Büyük güvenlik modu butonu. */
    private final class ModeButton extends JPanel {
        private static final long serialVersionUID = 1L;

        private final SecurityMode mode;
        private final VectorIcon.Kind icon;
        private final Color color;
        private boolean hover;

        ModeButton(SecurityMode mode, VectorIcon.Kind icon, Color color) {
            this.mode = mode;
            this.icon = icon;
            this.color = color;
            setOpaque(false);
            setPreferredSize(new Dimension(150, 112));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(mode.getDescription());
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    choose();
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        private void choose() {
            SmartHome home = ctx.home();
            if (home.getSecurityMode() == mode) {
                return;
            }
            String pin = null;
            if (mode == SecurityMode.DEVRE_DISI) {
                pin = Dialogs.askText(this, "Güvenlik PIN'i", "Alarm sistemini devre dışı bırakmak için güvenlik PIN kodunu girin:", "", true);
                if (pin == null) {
                    return;
                }
            }
            String p = pin;
            UiActions.run(this, () -> home.changeSecurityMode(mode, p));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            boolean selected = ctx.home().getSecurityMode() == mode;
            Color c = selected ? color : Theme.TEXT_DIM;
            g2.setColor(selected ? Theme.alpha(color, 36) : (hover ? Theme.CARD_HOVER : Theme.CARD_INNER));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(selected ? Theme.alpha(color, 170) : Theme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            VectorIcon.paint(g2, icon, 16, 16, 28, c);
            g2.setFont(Theme.semibold(14.5f));
            g2.setColor(selected ? Theme.TEXT : Theme.TEXT_MUTED);
            g2.drawString(mode.getDisplayName(), 16, 66);
            g2.setFont(Theme.font(11.5f));
            g2.setColor(selected ? Theme.mix(color, Color.WHITE, 0.3) : Theme.TEXT_DIM);
            g2.drawString(selected ? "● Etkin" : "Seçmek için tıklayın", 16, 88);
            g2.dispose();
        }
    }

    /** Kamera kutusu: canlı görüntü + kontroller. */
    private final class CameraTile extends RoundedPanel {
        private static final long serialVersionUID = 1L;

        private final SecurityCamera cam;
        private final ToggleSwitch power;
        private final Chip rec;
        private final Chip night;
        private final Chip motion;
        private final JLabel status;

        CameraTile(SecurityCamera cam) {
            super(new BorderLayout(0, 10), Theme.CARD_INNER, 16);
            this.cam = cam;
            setBorder(new EmptyBorder(10, 10, 12, 10));
            CameraFeed feed = new CameraFeed(cam, () -> ctx.engine().getDisplayTime());
            feed.setPreferredSize(new Dimension(420, 236));
            feed.setToolTipText("Büyütmek için çift tıklayın");
            feed.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2) {
                        new CameraViewerDialog(CameraTile.this, ctx, cam).showDialog();
                    }
                }
            });
            add(feed, BorderLayout.CENTER);

            JPanel bottom = new JPanel(new BorderLayout(8, 8));
            bottom.setOpaque(false);
            JPanel head = new JPanel(new BorderLayout(8, 0));
            head.setOpaque(false);
            JPanel titles = new JPanel(new GridLayout(2, 1));
            titles.setOpaque(false);
            titles.add(Theme.label(cam.getName(), Theme.semibold(13.5f), Theme.TEXT));
            status = Theme.label("", Theme.font(12), Theme.TEXT_MUTED);
            titles.add(status);
            head.add(titles, BorderLayout.CENTER);
            power = new ToggleSwitch(cam.isOn());
            power.setOnColor(Theme.CYAN);
            power.setToolTipText("Kamerayı aç / kapat");
            power.addToggleListener(on -> {
                if (on) {
                    cam.turnOn();
                } else {
                    cam.turnOff();
                }
                ctx.home().log(LogLevel.INFO, cam.getName() + (on ? " açıldı." : " kapatıldı."));
                ctx.changed();
            });
            head.add(power, BorderLayout.EAST);
            bottom.add(head, BorderLayout.NORTH);

            rec = new Chip("Kayıt", VectorIcon.Kind.FILM, Theme.RED);
            rec.addClickListener(() -> {
                if (UiActions.run(this, () -> cam.setRecording(!cam.isRecording()))) {
                    ctx.home().log(LogLevel.INFO, cam.getName() + (cam.isRecording() ? ": kayıt başladı." : ": kayıt durduruldu."));
                    ctx.changed();
                }
            });
            night = new Chip("Gece Görüşü", VectorIcon.Kind.MOON, Theme.GREEN);
            night.addClickListener(() -> {
                if (UiActions.run(this, () -> cam.setNightVision(!cam.isNightVision()))) {
                    ctx.changed();
                }
            });
            motion = new Chip("Hareket", VectorIcon.Kind.MOTION, Theme.YELLOW);
            motion.addClickListener(() -> {
                cam.setMotionDetection(!cam.isMotionDetection());
                ctx.changed();
            });
            ModernButton snap = new ModernButton("", ModernButton.Variant.SECONDARY, VectorIcon.Kind.SNAPSHOT);
            snap.setToolTipText("Fotoğraf çek (PNG olarak kaydedilir)");
            snap.addActionListener(e -> CameraViewerDialog.takeSnapshot(this, ctx, feed));
            ModernButton expand = new ModernButton("", ModernButton.Variant.SECONDARY, VectorIcon.Kind.EXPAND);
            expand.setToolTipText("Tam ekran izle");
            expand.addActionListener(e -> new CameraViewerDialog(this, ctx, cam).showDialog());
            JPanel controls = new JPanel(new BorderLayout());
            controls.setOpaque(false);
            controls.add(flow(FlowLayout.LEFT, 6, rec, night, motion), BorderLayout.WEST);
            controls.add(flow(FlowLayout.RIGHT, 6, snap, expand), BorderLayout.EAST);
            bottom.add(controls, BorderLayout.CENTER);
            add(bottom, BorderLayout.SOUTH);
        }

        void refresh() {
            power.setSelected(cam.isOn());
            rec.setSelected(cam.isRecording());
            night.setSelected(cam.isNightVision());
            motion.setSelected(cam.isMotionDetection());
            rec.setEnabled(cam.isOn());
            night.setEnabled(cam.isOn());
            String text = cam.getRoomName() + " • " + cam.getStatusText();
            if (cam.isMotionActive()) {
                text += " • HAREKET!";
            }
            status.setText(text);
            status.setForeground(cam.isMotionActive() ? Theme.YELLOW : Theme.TEXT_MUTED);
            setBorderColor(cam.isRecording() ? Theme.alpha(Theme.RED, 140) : Theme.BORDER);
        }
    }
}
