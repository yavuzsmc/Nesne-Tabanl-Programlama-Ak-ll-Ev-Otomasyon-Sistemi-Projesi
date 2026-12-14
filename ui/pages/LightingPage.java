package akilliev.ui.pages;

import akilliev.model.LogLevel;
import akilliev.model.devices.SmartLight;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.DeviceCard;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.Chip;
import akilliev.ui.components.ColorDot;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.ModernSlider;
import akilliev.ui.components.StatCard;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.components.WrapLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/** Aydınlatma: tüm ışıkları topluca yönetme, hazır ışık modları ve lamba kartları. */
public class LightingPage extends BasePage {
    private static final long serialVersionUID = 1L;

    private static final int[] COLORS = {0xFFD9A0, 0xFFFFFF, 0xA0C4FF, 0xC4B5FD, 0xFCA5A5, 0x86EFAC};
    private static final String[] COLOR_NAMES = {"Sıcak beyaz", "Soğuk beyaz", "Mavi", "Mor", "Pembe", "Yeşil"};

    private final List<DeviceCard> cards = new ArrayList<>();
    private StatCard onCard;
    private StatCard powerCard;
    private StatCard avgCard;
    private ModernSlider master;
    private JLabel masterValue;
    private boolean updating;

    public LightingPage(AppContext ctx) {
        super(ctx);
    }

    @Override
    protected void build() {
        SmartHome home = ctx.home();
        cards.clear();

        onCard = new StatCard("Açık Işıklar", VectorIcon.Kind.BULB, Theme.YELLOW);
        powerCard = new StatCard("Aydınlatma Tüketimi", VectorIcon.Kind.BOLT, Theme.ORANGE);
        avgCard = new StatCard("Ortalama Parlaklık", VectorIcon.Kind.SUN, Theme.ACCENT);
        JPanel stats = new JPanel(new GridLayout(1, 3, 18, 0));
        stats.setOpaque(false);
        stats.add(onCard);
        stats.add(powerCard);
        stats.add(avgCard);
        addSection(stats);

        // ---------------- Toplu kontrol
        JPanel body = new JPanel(new GridLayout(1, 2, 30, 0));
        body.setOpaque(false);

        JPanel leftCol = new JPanel(new BorderLayout(0, 12));
        leftCol.setOpaque(false);
        ModernButton allOn = new ModernButton("Tümünü Aç", ModernButton.Variant.PRIMARY, VectorIcon.Kind.SUN);
        allOn.addActionListener(e -> setAll(true));
        ModernButton allOff = new ModernButton("Tümünü Kapat", ModernButton.Variant.SECONDARY, VectorIcon.Kind.MOON);
        allOff.addActionListener(e -> setAll(false));
        leftCol.add(flow(FlowLayout.LEFT, 10, allOn, allOff), BorderLayout.NORTH);

        JPanel presets = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        presets.setOpaque(false);
        presets.add(Theme.label("Hazır modlar:", Theme.font(12.5f), Theme.TEXT_MUTED));
        addPreset(presets, "Parlak", 100, VectorIcon.Kind.SUN);
        addPreset(presets, "Rahat", 60, VectorIcon.Kind.HOME);
        addPreset(presets, "Loş", 30, VectorIcon.Kind.FILM);
        addPreset(presets, "Gece", 10, VectorIcon.Kind.MOON);
        leftCol.add(presets, BorderLayout.CENTER);
        body.add(leftCol);

        JPanel rightCol = new JPanel(new BorderLayout(0, 12));
        rightCol.setOpaque(false);
        JPanel masterHeader = new JPanel(new BorderLayout());
        masterHeader.setOpaque(false);
        masterHeader.add(Theme.label("Açık ışıkların ortak parlaklığı", Theme.font(12.5f), Theme.TEXT_MUTED), BorderLayout.WEST);
        masterValue = Theme.label("", Theme.semibold(13), Theme.TEXT);
        masterHeader.add(masterValue, BorderLayout.EAST);
        master = new ModernSlider(0, 100, 70);
        master.setAccent(Theme.YELLOW);
        master.addChangeListener(e -> {
            if (updating) {
                return;
            }
            masterValue.setText("%" + master.getValue());
            if (!master.getValueIsAdjusting()) {
                applyBrightnessToOn(master.getValue());
            }
        });
        JPanel masterBox = new JPanel(new BorderLayout(0, 6));
        masterBox.setOpaque(false);
        masterBox.add(masterHeader, BorderLayout.NORTH);
        masterBox.add(master, BorderLayout.CENTER);
        rightCol.add(masterBox, BorderLayout.NORTH);
        JPanel colors = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        colors.setOpaque(false);
        colors.add(Theme.label("Tüm ışıkların rengi:", Theme.font(12.5f), Theme.TEXT_MUTED));
        for (int i = 0; i < COLORS.length; i++) {
            int rgb = COLORS[i];
            String name = COLOR_NAMES[i];
            ColorDot dot = new ColorDot(new Color(rgb), name);
            dot.setPreferredSize(new Dimension(28, 28));
            dot.setOnClick(() -> {
                for (SmartLight l : home.getDevicesOf(SmartLight.class)) {
                    l.setColorRgb(rgb);
                }
                home.log(LogLevel.INFO, "Tüm ışıkların rengi \"" + name + "\" yapıldı.");
                ctx.changed();
            });
            colors.add(dot);
        }
        rightCol.add(colors, BorderLayout.CENTER);
        body.add(rightCol);
        addSection(card("Toplu Kontrol", "Evdeki tüm akıllı lambaları tek seferde yönetin", body, null));

        // ---------------- Lamba kartları
        JPanel grid = new JPanel(new WrapLayout(FlowLayout.LEFT, 16, 16));
        grid.setOpaque(false);
        for (SmartLight light : home.getDevicesOf(SmartLight.class)) {
            DeviceCard c = new DeviceCard(light, ctx);
            cards.add(c);
            grid.add(c);
        }
        if (cards.isEmpty()) {
            grid.add(Theme.label("Evde hiç akıllı lamba yok. Odalar & Cihazlar sayfasından ekleyebilirsiniz.",
                    Theme.font(13.5f), Theme.TEXT_MUTED));
        }
        addSection(card("Lambalar", home.getDevicesOf(SmartLight.class).size() + " akıllı lamba", grid, null));
    }

    private void addPreset(JPanel panel, String name, int level, VectorIcon.Kind icon) {
        Chip chip = new Chip(name + " %" + level, icon, Theme.YELLOW);
        chip.addClickListener(() -> {
            UiActions.run(this, () -> {
                for (SmartLight l : ctx.home().getDevicesOf(SmartLight.class)) {
                    l.turnOn();
                    l.setBrightness(level);
                }
            });
            ctx.home().log(LogLevel.INFO, "Aydınlatma modu: " + name + " (%" + level + ")");
            ctx.changed();
        });
        panel.add(chip);
    }

    private void setAll(boolean on) {
        for (SmartLight l : ctx.home().getDevicesOf(SmartLight.class)) {
            if (on) {
                l.turnOn();
            } else {
                l.turnOff();
            }
        }
        ctx.home().log(LogLevel.INFO, on ? "Tüm ışıklar açıldı." : "Tüm ışıklar kapatıldı.");
        ctx.changed();
    }

    private void applyBrightnessToOn(int value) {
        int[] count = {0};
        UiActions.run(this, () -> {
            for (SmartLight l : ctx.home().getDevicesOf(SmartLight.class)) {
                if (l.isOn()) {
                    l.setBrightness(value);
                    count[0]++;
                }
            }
        });
        ctx.home().log(LogLevel.INFO, count[0] + " açık ışığın parlaklığı %" + value + " yapıldı.");
        ctx.changed();
    }

    @Override
    public void refreshState() {
        if (onCard == null) {
            return;
        }
        List<SmartLight> lights = ctx.home().getDevicesOf(SmartLight.class);
        int on = 0;
        double watt = 0;
        int sum = 0;
        for (SmartLight l : lights) {
            watt += l.getPowerUsage();
            if (l.isOn()) {
                on++;
                sum += l.getBrightness();
            }
        }
        onCard.setValue(on + " / " + lights.size());
        onCard.setSubText(on == 0 ? "Tüm ışıklar kapalı" : (lights.size() - on) + " lamba kapalı");
        powerCard.setValue(String.format("%.1f W", watt));
        powerCard.setSubText("LED aydınlatma, düşük tüketim");
        int avg = on == 0 ? 0 : sum / on;
        avgCard.setValue("%" + avg);
        avgCard.setSubText("Açık lambaların ortalaması");
        if (!master.getValueIsAdjusting()) {
            updating = true;
            masterValue.setText("%" + master.getValue());
            updating = false;
        }
        for (DeviceCard c : cards) {
            c.refresh();
        }
    }
}
