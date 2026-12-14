package akilliev.ui.pages;

import akilliev.model.LogLevel;
import akilliev.model.Validator;
import akilliev.model.devices.SmartCurtain;
import akilliev.model.devices.Thermostat;
import akilliev.model.devices.ThermostatMode;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.DeviceCard;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.Chip;
import akilliev.ui.components.LineChart;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.StatCard;
import akilliev.ui.components.ThermostatDial;
import akilliev.ui.components.ToggleSwitch;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.components.WrapLayout;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/** İklim kontrolü: sürüklenebilir termostat kadranı, modlar, hazır ayarlar ve sıcaklık geçmişi. */
public class ClimatePage extends BasePage {
    private static final long serialVersionUID = 1L;

    private Thermostat selected;
    private final List<Chip> selectorChips = new ArrayList<>();
    private final List<Chip> modeChips = new ArrayList<>();
    private final List<DeviceCard> curtainCards = new ArrayList<>();
    private ThermostatDial dial;
    private ToggleSwitch power;
    private JLabel selectedTitle;
    private StatCard indoorCard;
    private StatCard outdoorCard;
    private StatCard humidityCard;
    private StatCard powerCard;
    private LineChart chart;
    private int lastPoints = -1;

    public ClimatePage(AppContext ctx) {
        super(ctx);
    }

    @Override
    protected void build() {
        SmartHome home = ctx.home();
        selectorChips.clear();
        modeChips.clear();
        curtainCards.clear();
        lastPoints = -1;
        List<Thermostat> thermostats = home.getDevicesOf(Thermostat.class);
        if (selected == null || !thermostats.contains(selected)) {
            selected = thermostats.isEmpty() ? null : thermostats.get(0);
        }

        if (selected == null) {
            addSection(card("Termostat bulunamadı", "Odalar & Cihazlar sayfasından bir termostat ekleyin.", null, null));
            dial = null;
            return;
        }

        // ---------------- Termostat seçici
        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        selector.setOpaque(false);
        selector.add(Theme.label("Termostat:", Theme.semibold(13), Theme.TEXT_MUTED));
        for (Thermostat t : thermostats) {
            Chip chip = new Chip(t.getName(), VectorIcon.Kind.THERMO, Theme.ORANGE);
            chip.addClickListener(() -> {
                selected = t;
                markDirty();
                ensureBuilt();
            });
            chip.setSelected(t == selected);
            selectorChips.add(chip);
            selector.add(chip);
        }
        addSection(selector);

        // ---------------- Kadran kartı
        RoundedPanel dialCard = new RoundedPanel(new BorderLayout(0, 12));
        dialCard.setBorder(new EmptyBorder(18, 20, 20, 20));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        selectedTitle = Theme.label(selected.getName(), Theme.semibold(16), Theme.TEXT);
        titles.add(selectedTitle);
        titles.add(Theme.label("Hedefi değiştirmek için halkayı sürükleyin", Theme.font(12), Theme.TEXT_DIM));
        head.add(titles, BorderLayout.CENTER);
        power = new ToggleSwitch(selected.isOn());
        power.setOnColor(Theme.ORANGE);
        Thermostat current = selected;
        power.addToggleListener(on -> {
            if (on) {
                current.turnOn();
            } else {
                current.turnOff();
            }
            home.log(LogLevel.INFO, current.getName() + (on ? " açıldı." : " kapatıldı."));
            ctx.changed();
        });
        head.add(power, BorderLayout.EAST);
        dialCard.add(head, BorderLayout.NORTH);

        dial = new ThermostatDial();
        dial.setOnTargetChosen(value -> {
            if (UiActions.run(this, () -> current.setTargetTemperature(value))) {
                home.log(LogLevel.INFO, String.format("%s hedef sıcaklığı %.1f°C yapıldı.", current.getName(), value));
                ctx.changed();
            }
        });
        dialCard.add(dial, BorderLayout.CENTER);

        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        JPanel modes = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        modes.setOpaque(false);
        for (ThermostatMode m : ThermostatMode.values()) {
            Chip chip = new Chip(m.getDisplayName(), modeIcon(m), modeColor(m));
            chip.addClickListener(() -> {
                if (UiActions.run(this, () -> current.setMode(m))) {
                    home.log(LogLevel.INFO, current.getName() + " modu: " + m.getDisplayName());
                    ctx.changed();
                }
            });
            modeChips.add(chip);
            modes.add(chip);
        }
        controls.add(modes);
        controls.add(javax.swing.Box.createVerticalStrut(12));

        ModernButton minus = new ModernButton("", ModernButton.Variant.SECONDARY, VectorIcon.Kind.MINUS);
        minus.setToolTipText("0.5°C azalt");
        minus.addActionListener(e -> adjust(current, -0.5));
        ModernButton plus = new ModernButton("", ModernButton.Variant.SECONDARY, VectorIcon.Kind.PLUS);
        plus.setToolTipText("0.5°C artır");
        plus.addActionListener(e -> adjust(current, 0.5));
        JTextField manual = Theme.textField(5);
        manual.setToolTipText("Hedef sıcaklığı elle yazın (5-35)");
        manual.setPreferredSize(new Dimension(80, 36));
        ModernButton apply = new ModernButton("Uygula", ModernButton.Variant.PRIMARY);
        Runnable applyManual = () -> {
            // Hatalı giriş (ör. "abc", "80") try-catch ile yakalanır ve kullanıcıya bildirilir.
            if (UiActions.run(this, () -> current.setTargetTemperature(Validator.parseDouble(manual.getText(), "Hedef sıcaklık")))) {
                home.log(LogLevel.INFO, String.format("%s hedef sıcaklığı %.1f°C yapıldı.", current.getName(),
                        current.getTargetTemperature()));
                manual.setText("");
                ctx.changed();
            }
        };
        apply.addActionListener(e -> applyManual.run());
        manual.addActionListener(e -> applyManual.run());
        JPanel adjustRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        adjustRow.setOpaque(false);
        adjustRow.add(minus);
        adjustRow.add(plus);
        adjustRow.add(javax.swing.Box.createHorizontalStrut(12));
        adjustRow.add(Theme.label("Elle gir:", Theme.font(12.5f), Theme.TEXT_MUTED));
        adjustRow.add(manual);
        adjustRow.add(apply);
        controls.add(adjustRow);
        dialCard.add(controls, BorderLayout.SOUTH);

        // ---------------- Sağ sütun: bilgiler ve hazır ayarlar
        indoorCard = new StatCard("Oda Sıcaklığı", VectorIcon.Kind.THERMO, Theme.ORANGE);
        outdoorCard = new StatCard("Dış Sıcaklık", VectorIcon.Kind.SUN, Theme.CYAN);
        humidityCard = new StatCard("Nem Oranı", VectorIcon.Kind.DROP, Theme.ACCENT);
        powerCard = new StatCard("Isıtma/Soğutma Gücü", VectorIcon.Kind.BOLT, Theme.YELLOW);
        JPanel infoGrid = new JPanel(new GridLayout(2, 2, 14, 14));
        infoGrid.setOpaque(false);
        infoGrid.add(indoorCard);
        infoGrid.add(outdoorCard);
        infoGrid.add(humidityCard);
        infoGrid.add(powerCard);

        JPanel presets = new JPanel(new GridLayout(2, 2, 10, 10));
        presets.setOpaque(false);
        addPreset(presets, current, "Konfor", 22, ThermostatMode.OTOMATIK, VectorIcon.Kind.HOME);
        addPreset(presets, current, "Eko", 19, ThermostatMode.EKO, VectorIcon.Kind.BOLT);
        addPreset(presets, current, "Uyku", 18, ThermostatMode.EKO, VectorIcon.Kind.MOON);
        addPreset(presets, current, "Tatil / Donma koruması", 12, ThermostatMode.ISITMA, VectorIcon.Kind.AWAY);
        ModernButton allThermo = new ModernButton("Tüm termostatlara uygula", ModernButton.Variant.GHOST, VectorIcon.Kind.REFRESH);
        allThermo.addActionListener(e -> {
            for (Thermostat t : home.getDevicesOf(Thermostat.class)) {
                UiActions.run(this, () -> {
                    t.setTargetTemperature(current.getTargetTemperature());
                    t.setMode(current.getMode());
                    t.turnOn();
                });
            }
            home.log(LogLevel.INFO, String.format("Tüm termostatlar %.1f°C / %s olarak ayarlandı.",
                    current.getTargetTemperature(), current.getMode()));
            ctx.changed();
        });
        JPanel presetBody = new JPanel(new BorderLayout(0, 12));
        presetBody.setOpaque(false);
        presetBody.add(presets, BorderLayout.CENTER);
        presetBody.add(flow(FlowLayout.LEFT, 0, allThermo), BorderLayout.SOUTH);

        JPanel rightCol = new JPanel(new BorderLayout(0, 18));
        rightCol.setOpaque(false);
        rightCol.add(infoGrid, BorderLayout.NORTH);
        rightCol.add(card("Hazır Ayarlar", "Tek tıkla sıcaklık ve mod seçimi", presetBody, null), BorderLayout.CENTER);

        addSection(row(new double[]{0.45, 0.55}, dialCard, rightCol));

        // ---------------- Grafik
        chart = new LineChart();
        chart.setPreferredSize(new Dimension(600, 240));
        addSection(card("Sıcaklık Geçmişi", "Ortalama iç sıcaklık ve dış hava sıcaklığı (son 24 saat)", chart, null));

        // ---------------- Perdeler (güneş ışığı ile ısı kontrolü)
        JPanel curtains = new JPanel(new WrapLayout(FlowLayout.LEFT, 16, 16));
        curtains.setOpaque(false);
        for (SmartCurtain c : home.getDevicesOf(SmartCurtain.class)) {
            DeviceCard dc = new DeviceCard(c, ctx);
            curtainCards.add(dc);
            curtains.add(dc);
        }
        if (!curtainCards.isEmpty()) {
            addSection(card("Perdeler", "Gün ışığından yararlanarak ısıtma maliyetini düşürün", curtains, null));
        }
    }

    private void addPreset(JPanel panel, Thermostat t, String name, double temp, ThermostatMode mode, VectorIcon.Kind icon) {
        ModernButton b = new ModernButton(String.format("%s  •  %.0f°C", name, temp), ModernButton.Variant.SECONDARY, icon);
        b.addActionListener(e -> {
            if (UiActions.run(this, () -> {
                t.turnOn();
                t.setTargetTemperature(temp);
                t.setMode(mode);
            })) {
                ctx.home().log(LogLevel.INFO, String.format("%s: \"%s\" ayarı uygulandı (%.0f°C, %s).",
                        t.getName(), name, temp, mode));
                ctx.changed();
            }
        });
        panel.add(b);
    }

    private void adjust(Thermostat t, double delta) {
        if (UiActions.run(this, () -> t.setTargetTemperature(t.getTargetTemperature() + delta))) {
            ctx.changed();
        }
    }

    private static VectorIcon.Kind modeIcon(ThermostatMode m) {
        switch (m) {
            case ISITMA:
                return VectorIcon.Kind.SUN;
            case SOGUTMA:
                return VectorIcon.Kind.WIND;
            case EKO:
                return VectorIcon.Kind.BOLT;
            default:
                return VectorIcon.Kind.AUTOMATION;
        }
    }

    private static Color modeColor(ThermostatMode m) {
        switch (m) {
            case ISITMA:
                return Theme.ORANGE;
            case SOGUTMA:
                return Theme.CYAN;
            case EKO:
                return Theme.GREEN;
            default:
                return Theme.PURPLE;
        }
    }

    @Override
    public void refreshState() {
        if (dial == null || selected == null) {
            return;
        }
        SmartHome home = ctx.home();
        Thermostat t = selected;
        Thermostat.HvacState state = t.getState();
        Color stateColor;
        switch (state) {
            case ISITIYOR:
                stateColor = Theme.ORANGE;
                break;
            case SOGUTUYOR:
                stateColor = Theme.CYAN;
                break;
            default:
                stateColor = Theme.TEXT_MUTED;
                break;
        }
        dial.setValues(t.getCurrentTemperature(), t.getTargetTemperature(),
                t.isOn() ? state.getLabel() + " • " + t.getMode() : "Kapalı", stateColor, t.isOn());
        power.setSelected(t.isOn());
        for (int i = 0; i < modeChips.size(); i++) {
            modeChips.get(i).setSelected(ThermostatMode.values()[i] == t.getMode());
        }
        for (Component c : modeChips) {
            c.setEnabled(t.isOn());
        }
        indoorCard.setValue(String.format("%.1f°C", t.getCurrentTemperature()));
        indoorCard.setSubText(String.format("Hedef: %.1f°C", t.getTargetTemperature()));
        outdoorCard.setValue(String.format("%.1f°C", home.getOutdoorTemperature()));
        double diff = t.getCurrentTemperature() - home.getOutdoorTemperature();
        outdoorCard.setSubText(String.format("İçerisi %.1f° daha %s", Math.abs(diff), diff >= 0 ? "sıcak" : "serin"));
        humidityCard.setValue("%" + t.getHumidity());
        int h = t.getHumidity();
        humidityCard.setSubText(h < 40 ? "Hava kuru" : (h > 60 ? "Nem yüksek" : "İdeal aralıkta (40-60)"));
        double watt = t.getPowerUsage();
        powerCard.setValue(watt >= 1000 ? String.format("%.1f kW", watt / 1000) : String.format("%.0f W", watt));
        powerCard.setSubText(state.getLabel());

        if (home.getTemperatureHistory().size() != lastPoints) {
            lastPoints = home.getTemperatureHistory().size();
            List<double[]> hist = home.getTemperatureHistory();
            double[] in = new double[hist.size()];
            double[] out = new double[hist.size()];
            for (int i = 0; i < hist.size(); i++) {
                in[i] = hist.get(i)[0];
                out[i] = hist.get(i)[1];
            }
            chart.clearSeries();
            chart.addSeries("İç sıcaklık", Theme.ORANGE, in);
            chart.addSeries("Dış sıcaklık", Theme.CYAN, out);
            chart.setLabels(home.getTemperatureLabels());
        }
        for (DeviceCard c : curtainCards) {
            c.refresh();
        }
    }
}
