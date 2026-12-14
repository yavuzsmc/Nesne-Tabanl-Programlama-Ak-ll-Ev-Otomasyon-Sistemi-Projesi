package akilliev.ui.pages;

import akilliev.automation.Scene;
import akilliev.model.Device;
import akilliev.model.LogLevel;
import akilliev.model.SecurityMode;
import akilliev.model.devices.SmartLock;
import akilliev.model.devices.Thermostat;
import akilliev.service.LogEntry;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.DeviceStyle;
import akilliev.ui.PageKey;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.BarChart;
import akilliev.ui.components.LineChart;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.StatCard;
import akilliev.ui.components.VectorIcon;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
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

/** Genel bakış: istatistikler, hızlı senaryolar, odalar, son olaylar ve grafikler. */
public class DashboardPage extends BasePage {
    private static final long serialVersionUID = 1L;

    private JLabel greeting;
    private JLabel summary;
    private StatCard devicesCard;
    private StatCard tempCard;
    private StatCard powerCard;
    private StatCard securityCard;
    private JPanel eventsList;
    private BarChart energyChart;
    private LineChart tempChart;
    private final List<RoomTile> roomTiles = new ArrayList<>();
    private int lastLogSize = -1;
    private LogEntry lastEntry;
    private int lastChartHour = -1;
    private int lastTempPoints = -1;

    public DashboardPage(AppContext ctx) {
        super(ctx);
    }

    @Override
    protected void build() {
        SmartHome home = ctx.home();
        roomTiles.clear();
        lastLogSize = -1;
        lastChartHour = -1;
        lastTempPoints = -1;

        // ---------------- Karşılama + hızlı senaryolar
        RoundedPanel hero = new RoundedPanel(new BorderLayout(20, 0)) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.antialias(g2);
                g2.setPaint(new java.awt.GradientPaint(0, 0, Theme.alpha(Theme.ACCENT, 55), getWidth(), 0,
                        Theme.alpha(Theme.PURPLE, 10)));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                VectorIcon.paint(g2, VectorIcon.Kind.HOME, getWidth() - 170, -20, 190, Theme.alpha(Color.WHITE, 12), 1.2f);
                g2.dispose();
            }
        };
        hero.setBorder(new EmptyBorder(22, 24, 22, 24));
        JPanel heroText = new JPanel();
        heroText.setOpaque(false);
        heroText.setLayout(new BoxLayout(heroText, BoxLayout.Y_AXIS));
        greeting = Theme.label("", Theme.bold(24), Theme.TEXT);
        summary = Theme.label("", Theme.font(13.5f), Theme.TEXT_MUTED);
        heroText.add(greeting);
        heroText.add(javax.swing.Box.createVerticalStrut(6));
        heroText.add(summary);
        heroText.add(javax.swing.Box.createVerticalStrut(16));
        JPanel scenes = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        scenes.setOpaque(false);
        scenes.setAlignmentX(LEFT_ALIGNMENT);
        int i = 0;
        for (Scene scene : home.getScenes()) {
            if (i++ >= 6) {
                break;
            }
            ModernButton b = new ModernButton(scene.getName(), ModernButton.Variant.SECONDARY,
                    DeviceStyle.sceneIcon(scene.getIconKey()));
            b.setToolTipText(scene.getDescription());
            b.addActionListener(e -> UiActions.run(this, () -> home.activateScene(scene.getName())));
            scenes.add(b);
            scenes.add(javax.swing.Box.createHorizontalStrut(10));
        }
        heroText.add(scenes);
        hero.add(heroText, BorderLayout.CENTER);
        addSection(hero);

        // ---------------- İstatistik kartları
        devicesCard = new StatCard("Aktif Cihazlar", VectorIcon.Kind.GRID, Theme.ACCENT);
        tempCard = new StatCard("Ortalama İç Sıcaklık", VectorIcon.Kind.THERMO, Theme.ORANGE);
        powerCard = new StatCard("Anlık Güç Tüketimi", VectorIcon.Kind.BOLT, Theme.YELLOW);
        securityCard = new StatCard("Güvenlik Durumu", VectorIcon.Kind.SHIELD, Theme.GREEN);
        clickable(devicesCard, PageKey.DEVICES);
        clickable(tempCard, PageKey.CLIMATE);
        clickable(powerCard, PageKey.ENERGY);
        clickable(securityCard, PageKey.SECURITY);
        JPanel stats = new JPanel(new GridLayout(1, 4, 18, 0));
        stats.setOpaque(false);
        stats.add(devicesCard);
        stats.add(tempCard);
        stats.add(powerCard);
        stats.add(securityCard);
        addSection(stats);

        // ---------------- Odalar + son olaylar
        JPanel roomGrid = new JPanel(new GridLayout(0, 3, 12, 12));
        roomGrid.setOpaque(false);
        for (String room : home.getRoomNames()) {
            RoomTile tile = new RoomTile(room);
            roomTiles.add(tile);
            roomGrid.add(tile);
        }
        ModernButton allDevices = new ModernButton("Tüm Cihazlar", ModernButton.Variant.GHOST, VectorIcon.Kind.GRID);
        allDevices.addActionListener(e -> ctx.navigate(PageKey.DEVICES));
        RoundedPanel roomsCard = card("Odalar", "Bir odaya tıklayarak cihazlarını yönetin", roomGrid, allDevices);

        eventsList = new JPanel();
        eventsList.setOpaque(false);
        eventsList.setLayout(new BoxLayout(eventsList, BoxLayout.Y_AXIS));
        ModernButton allLogs = new ModernButton("Tümü", ModernButton.Variant.GHOST, VectorIcon.Kind.LIST);
        allLogs.addActionListener(e -> ctx.navigate(PageKey.LOG));
        RoundedPanel eventsCard = card("Son Olaylar", "Otomasyonlar, alarmlar ve kullanıcı işlemleri", eventsList, allLogs);
        addSection(row(new double[]{0.6, 0.4}, roomsCard, eventsCard));

        // ---------------- Grafikler
        energyChart = new BarChart();
        energyChart.setColor(Theme.ACCENT);
        energyChart.setUnit("kWh", "%.2f");
        energyChart.setLabelEvery(3);
        energyChart.setPreferredSize(new Dimension(400, 230));
        tempChart = new LineChart();
        tempChart.setPreferredSize(new Dimension(400, 230));
        addSection(row(null,
                card("Bugünkü Enerji Tüketimi", "Saatlik kWh (turuncu: şu anki saat)", energyChart, null),
                card("Sıcaklık Geçmişi", "Son 24 saat, 30 dakikalık ölçümler", tempChart, null)));
    }

    private void clickable(JComponent c, PageKey key) {
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.setToolTipText(key.getTitle() + " sayfasına git");
        c.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                ctx.navigate(key);
            }
        });
    }

    @Override
    public void refreshState() {
        if (greeting == null) {
            return;
        }
        SmartHome home = ctx.home();
        int hour = home.getSimTime().getHour();
        String hello;
        if (hour >= 5 && hour < 12) {
            hello = "Günaydın";
        } else if (hour >= 12 && hour < 18) {
            hello = "İyi günler";
        } else if (hour >= 18 && hour < 22) {
            hello = "İyi akşamlar";
        } else {
            hello = "İyi geceler";
        }
        greeting.setText(hello + ", " + ctx.user().getDisplayName());
        int active = home.getActiveDeviceCount();
        summary.setText(String.format("%s • %d cihaz açık • Güvenlik: %s • Dışarısı %.1f°C",
                home.getHomeName(), active, home.getSecurityMode().getDisplayName(), home.getOutdoorTemperature()));

        devicesCard.setValue(active + " / " + home.getDevices().size());
        devicesCard.setSubText(home.getRooms().size() + " odada kayıtlı cihaz");

        tempCard.setValue(String.format("%.1f°C", home.getAverageIndoorTemperature()));
        int heating = 0;
        for (Thermostat t : home.getDevicesOf(Thermostat.class)) {
            if (t.getState() != Thermostat.HvacState.BEKLEMEDE) {
                heating++;
            }
        }
        tempCard.setSubText(heating > 0 ? heating + " termostat aktif çalışıyor" : "Tüm termostatlar dengede");

        double power = home.getTotalPower();
        powerCard.setValue(power >= 1000 ? String.format("%.2f kW", power / 1000) : String.format("%.0f W", power));
        powerCard.setSubText(String.format("Bugün %.2f kWh • %.2f ₺", home.getTodayEnergyKwh(), home.getTodayCost()));

        int unlocked = 0;
        for (SmartLock l : home.getDevicesOf(SmartLock.class)) {
            if (!l.isLocked()) {
                unlocked++;
            }
        }
        if (home.isAlarmActive()) {
            securityCard.setValue("ALARM!");
            securityCard.setAccent(Theme.RED);
            securityCard.setSubText(home.isFireAlarm() ? "Yangın alarmı aktif" : "İzinsiz giriş algılandı");
            securityCard.setSubColor(Theme.RED);
        } else {
            SecurityMode mode = home.getSecurityMode();
            securityCard.setValue(mode.getDisplayName());
            securityCard.setAccent(mode == SecurityMode.DEVRE_DISI ? Theme.TEXT_MUTED : Theme.GREEN);
            securityCard.setSubText(unlocked == 0 ? "Tüm kapılar kilitli" : unlocked + " kapı kilitsiz");
            securityCard.setSubColor(unlocked == 0 ? Theme.TEXT_DIM : Theme.ORANGE);
        }

        for (RoomTile tile : roomTiles) {
            tile.refresh();
        }
        refreshEvents();
        refreshCharts();
    }

    private void refreshEvents() {
        List<LogEntry> recent = ctx.home().getEventLog().getRecent(8);
        LogEntry newest = recent.isEmpty() ? null : recent.get(0);
        int size = ctx.home().getEventLog().size();
        if (size == lastLogSize && newest == lastEntry) {
            return;
        }
        lastLogSize = size;
        lastEntry = newest;
        eventsList.removeAll();
        for (LogEntry e : recent) {
            eventsList.add(new EventRow(e));
        }
        if (recent.isEmpty()) {
            eventsList.add(Theme.label("Henüz olay yok.", Theme.font(13), Theme.TEXT_DIM));
        }
        eventsList.revalidate();
        eventsList.repaint();
    }

    private void refreshCharts() {
        SmartHome home = ctx.home();
        int hour = home.getSimTime().getHour();
        double[] hourly = home.getHourlyEnergy();
        String[] labels = new String[24];
        for (int h = 0; h < 24; h++) {
            labels[h] = String.format("%02d", h);
        }
        energyChart.setHighlightIndex(hour);
        energyChart.setData(hourly, labels);
        if (hour != lastChartHour || home.getTemperatureHistory().size() != lastTempPoints) {
            lastChartHour = hour;
            lastTempPoints = home.getTemperatureHistory().size();
            List<double[]> hist = home.getTemperatureHistory();
            double[] in = new double[hist.size()];
            double[] out = new double[hist.size()];
            for (int i = 0; i < hist.size(); i++) {
                in[i] = hist.get(i)[0];
                out[i] = hist.get(i)[1];
            }
            tempChart.clearSeries();
            tempChart.addSeries("İç sıcaklık", Theme.ORANGE, in);
            tempChart.addSeries("Dış sıcaklık", Theme.CYAN, out);
            tempChart.setLabels(home.getTemperatureLabels());
        }
    }

    // ===================================================================== Yardımcı bileşenler

    /** Gösterge panelindeki oda kutucuğu. */
    private final class RoomTile extends RoundedPanel {
        private static final long serialVersionUID = 1L;

        private final String room;
        private final JLabel counts;
        private final JLabel temp;
        private final JPanel icons;
        private boolean hover;

        RoomTile(String room) {
            super(new BorderLayout(0, 6), Theme.CARD_INNER, 14);
            this.room = room;
            setBorder(new EmptyBorder(12, 14, 12, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            top.add(Theme.label(room, Theme.semibold(14), Theme.TEXT), BorderLayout.WEST);
            temp = Theme.label("", Theme.font(12.5f), Theme.ORANGE);
            top.add(temp, BorderLayout.EAST);
            add(top, BorderLayout.NORTH);
            counts = Theme.label("", Theme.font(12), Theme.TEXT_MUTED);
            add(counts, BorderLayout.CENTER);
            icons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            icons.setOpaque(false);
            add(icons, BorderLayout.SOUTH);
            setPreferredSize(new Dimension(160, 92));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    ctx.showRoom(room);
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    setCardBackground(Theme.CARD_HOVER);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    setCardBackground(Theme.CARD_INNER);
                }
            });
        }

        void refresh() {
            List<Device> devices = ctx.home().getDevicesInRoom(room);
            int on = 0;
            Double t = null;
            icons.removeAll();
            for (Device d : devices) {
                if (d.isOn()) {
                    on++;
                }
                if (d instanceof Thermostat) {
                    t = ((Thermostat) d).getCurrentTemperature();
                }
                if (icons.getComponentCount() < 7) {
                    JLabel ic = new JLabel(new VectorIcon(DeviceStyle.icon(d.getType()), 15,
                            d.isOn() ? DeviceStyle.color(d.getType()) : Theme.TEXT_DIM));
                    ic.setToolTipText(d.getName());
                    icons.add(ic);
                }
            }
            counts.setText(devices.size() + " cihaz • " + on + " açık");
            temp.setText(t == null ? "" : String.format("%.1f°C", t));
            icons.revalidate();
            icons.repaint();
            setBorderColor(hover ? Theme.BORDER_LIGHT : Theme.BORDER);
        }
    }

    /** Son olaylar listesindeki satır. */
    private static final class EventRow extends JPanel {
        private static final long serialVersionUID = 1L;

        EventRow(LogEntry e) {
            super(new BorderLayout(10, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(6, 0, 6, 0));
            setAlignmentX(LEFT_ALIGNMENT);
            Color color = levelColor(e.getLevel());
            JComponent dot = new JComponent() {
                private static final long serialVersionUID = 1L;

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    Theme.antialias(g2);
                    g2.setColor(color);
                    g2.fillOval(2, getHeight() / 2 - 4, 8, 8);
                    g2.dispose();
                }
            };
            dot.setPreferredSize(new Dimension(12, 12));
            add(dot, BorderLayout.WEST);
            JLabel msg = Theme.label(e.getMessage(), Theme.font(12.5f), Theme.TEXT);
            msg.setToolTipText(e.getMessage());
            add(msg, BorderLayout.CENTER);
            add(Theme.label(e.getShortTime(), Theme.font(12), Theme.TEXT_DIM), BorderLayout.EAST);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            setPreferredSize(new Dimension(100, 32));
        }
    }

    static Color levelColor(LogLevel level) {
        switch (level) {
            case SUCCESS:
                return Theme.GREEN;
            case WARNING:
                return Theme.ORANGE;
            case ALARM:
                return Theme.RED;
            case INFO:
            default:
                return Theme.ACCENT;
        }
    }
}
