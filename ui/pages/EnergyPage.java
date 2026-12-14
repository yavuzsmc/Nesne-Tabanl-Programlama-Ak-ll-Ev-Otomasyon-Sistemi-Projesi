package akilliev.ui.pages;

import akilliev.model.Device;
import akilliev.model.devices.SmartLight;
import akilliev.model.devices.SmartPlug;
import akilliev.model.devices.Thermostat;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.DeviceStyle;
import akilliev.ui.Theme;
import akilliev.ui.components.BarChart;
import akilliev.ui.components.HorizontalBarChart;
import akilliev.ui.components.StatCard;
import akilliev.ui.components.VectorIcon;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/** Enerji yönetimi: anlık güç, günlük tüketim, maliyet tahmini, cihaz bazında tüketim ve öneriler. */
public class EnergyPage extends BasePage {
    private static final long serialVersionUID = 1L;

    private StatCard nowCard;
    private StatCard todayCard;
    private StatCard costCard;
    private StatCard monthCard;
    private BarChart hourly;
    private HorizontalBarChart consumers;
    private JPanel tips;
    private String lastTips = "";

    public EnergyPage(AppContext ctx) {
        super(ctx);
    }

    @Override
    protected void build() {
        lastTips = "";
        nowCard = new StatCard("Anlık Güç", VectorIcon.Kind.BOLT, Theme.YELLOW);
        todayCard = new StatCard("Bugünkü Tüketim", VectorIcon.Kind.CLOCK, Theme.ACCENT);
        costCard = new StatCard("Bugünkü Maliyet", VectorIcon.Kind.SAVE, Theme.GREEN);
        monthCard = new StatCard("Aylık Tahmin", VectorIcon.Kind.LIST, Theme.PURPLE);
        JPanel stats = new JPanel(new GridLayout(1, 4, 18, 0));
        stats.setOpaque(false);
        stats.add(nowCard);
        stats.add(todayCard);
        stats.add(costCard);
        stats.add(monthCard);
        addSection(stats);

        hourly = new BarChart();
        hourly.setColor(Theme.ACCENT);
        hourly.setUnit("kWh", "%.2f");
        hourly.setPreferredSize(new Dimension(800, 260));
        addSection(card("Saatlik Tüketim (Bugün)", "Her sütun bir saati gösterir • Turuncu: şu anki saat • Üzerine gelerek değeri görün",
                hourly, null));

        consumers = new HorizontalBarChart();
        tips = new JPanel();
        tips.setOpaque(false);
        tips.setLayout(new BoxLayout(tips, BoxLayout.Y_AXIS));
        addSection(row(new double[]{0.55, 0.45},
                card("En Çok Tüketen Cihazlar", "Anlık güç (W) — ilk 10 cihaz", consumers, null),
                card("Tasarruf Önerileri", "Evin anlık durumuna göre otomatik üretilir", tipsWrap(), null)));
    }

    private JPanel tipsWrap() {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(tips, BorderLayout.NORTH);
        return wrap;
    }

    @Override
    public void refreshState() {
        if (nowCard == null) {
            return;
        }
        SmartHome home = ctx.home();
        double power = home.getTotalPower();
        nowCard.setValue(power >= 1000 ? String.format("%.2f kW", power / 1000) : String.format("%.0f W", power));
        nowCard.setSubText(home.getActiveDeviceCount() + " cihaz açık");
        todayCard.setValue(String.format("%.2f kWh", home.getTodayEnergyKwh()));
        double diff = home.getTodayEnergyKwh() - home.getYesterdayEnergyKwh();
        todayCard.setSubText(String.format("Dün: %.2f kWh", home.getYesterdayEnergyKwh()));
        costCard.setValue(String.format("%.2f ₺", home.getTodayCost()));
        costCard.setSubText(String.format("Birim fiyat: %.2f ₺/kWh", home.getElectricityPrice()));
        monthCard.setValue(String.format("%.0f ₺", home.getMonthlyCostEstimate()));
        monthCard.setSubText(diff > 0 ? "Dünden fazla tüketim var" : "Bugünkü hıza göre 30 günlük");

        String[] labels = new String[24];
        for (int h = 0; h < 24; h++) {
            labels[h] = String.format("%02d", h);
        }
        hourly.setHighlightIndex(home.getSimTime().getHour());
        hourly.setData(home.getHourlyEnergy(), labels);

        List<Device> sorted = new ArrayList<>(home.getDevices());
        sorted.sort((a, b) -> Double.compare(b.getPowerUsage(), a.getPowerUsage()));
        consumers.clear();
        int count = 0;
        for (Device d : sorted) {
            if (count >= 10 || d.getPowerUsage() < 1) {
                break;
            }
            consumers.add(d.getName(), d.getPowerUsage(), DeviceStyle.color(d.getType()));
            count++;
        }
        consumers.revalidate();
        consumers.repaint();
        refreshTips(home);
    }

    /** Evin durumuna göre if-else kuralları ile tasarruf önerileri üretir. */
    private void refreshTips(SmartHome home) {
        List<String[]> list = new ArrayList<>();
        int hour = home.getSimTime().getHour();
        int lightsOn = 0;
        for (SmartLight l : home.getDevicesOf(SmartLight.class)) {
            if (l.isOn()) {
                lightsOn++;
            }
        }
        if (hour >= 8 && hour < 17 && lightsOn > 2) {
            list.add(new String[]{"BULB", "Gündüz saatinde " + lightsOn + " ışık açık. Perdeleri açıp gün ışığından yararlanın."});
        }
        for (Thermostat t : home.getDevicesOf(Thermostat.class)) {
            if (t.isOn() && t.getTargetTemperature() > 23) {
                list.add(new String[]{"THERMO", String.format("%s hedefi %.1f°C. Her 1°C düşüş yaklaşık %%6 tasarruf sağlar.",
                        t.getName(), t.getTargetTemperature())});
            }
        }
        for (SmartPlug p : home.getDevicesOf(SmartPlug.class)) {
            if (p.isOn() && p.getLoadWatts() >= 800 && p.getTimerMinutesLeft() == 0) {
                list.add(new String[]{"PLUG", p.getApplianceName() + " (" + p.getLoadWatts()
                        + " W) açık. Zamanlayıcı kurarak unutulmasını önleyin."});
            }
        }
        if (home.getTotalPower() > 3000) {
            list.add(new String[]{"BOLT", "Anlık tüketim 3 kW'ın üzerinde. Yüksek güçlü cihazları farklı saatlere yayın."});
        }
        if (hour >= 17 && hour < 22) {
            list.add(new String[]{"CLOCK", "17:00-22:00 arası puant saatleridir; çamaşır/bulaşık makinesini 22:00 sonrasına erteleyin."});
        }
        if (list.isEmpty()) {
            list.add(new String[]{"CHECK", "Harika! Şu anda enerji kullanımınız verimli görünüyor."});
        }
        StringBuilder key = new StringBuilder();
        for (String[] t : list) {
            key.append(t[1]);
        }
        if (key.toString().equals(lastTips)) {
            return;
        }
        lastTips = key.toString();
        tips.removeAll();
        for (String[] t : list) {
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(6, 0, 8, 0));
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.add(new JLabel(new VectorIcon(VectorIcon.Kind.valueOf(t[0]), 18,
                    "CHECK".equals(t[0]) ? Theme.GREEN : Theme.ORANGE)), BorderLayout.WEST);
            JLabel text = new JLabel(akilliev.ui.dialogs.Dialogs.html(t[1], 330));
            text.setFont(Theme.font(12.5f));
            text.setForeground(Theme.TEXT_MUTED);
            row.add(text, BorderLayout.CENTER);
            tips.add(row);
        }
        tips.revalidate();
        tips.repaint();
    }
}
