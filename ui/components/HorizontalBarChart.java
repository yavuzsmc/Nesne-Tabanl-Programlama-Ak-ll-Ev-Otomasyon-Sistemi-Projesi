package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Yatay çubuk grafiği: cihaz bazında anlık güç tüketimini göstermek için. */
public class HorizontalBarChart extends JComponent {
    private static final long serialVersionUID = 1L;

    private final List<String> labels = new ArrayList<>();
    private final List<Double> values = new ArrayList<>();
    private final List<Color> colors = new ArrayList<>();
    private String unit = "W";

    public HorizontalBarChart() {
        setOpaque(false);
    }

    public void clear() {
        labels.clear();
        values.clear();
        colors.clear();
    }

    public void add(String label, double value, Color color) {
        labels.add(label);
        values.add(value);
        colors.add(color);
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(380, Math.max(60, labels.size() * 34 + 6));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int w = getWidth();
        double max = 1;
        for (double v : values) {
            max = Math.max(max, v);
        }
        int labelW = 170;
        int valueW = 78;
        int barMaxW = Math.max(40, w - labelW - valueW - 10);
        g2.setFont(Theme.font(12));
        FontMetrics fm = g2.getFontMetrics();
        if (labels.isEmpty()) {
            g2.setColor(Theme.TEXT_DIM);
            g2.drawString("Şu anda enerji tüketen açık cihaz yok.", 4, 24);
        }
        for (int i = 0; i < labels.size(); i++) {
            int y = i * 34 + 6;
            String label = labels.get(i);
            while (fm.stringWidth(label) > labelW - 12 && label.length() > 4) {
                label = label.substring(0, label.length() - 2);
                if (fm.stringWidth(label + "…") <= labelW - 12) {
                    label = label + "…";
                    break;
                }
            }
            g2.setColor(Theme.TEXT_MUTED);
            g2.drawString(label, 0, y + 15);
            g2.setColor(Theme.SWITCH_OFF);
            g2.fill(new RoundRectangle2D.Double(labelW, y + 5, barMaxW, 12, 12, 12));
            double bw = Math.max(12, barMaxW * values.get(i) / max);
            g2.setColor(colors.get(i));
            g2.fill(new RoundRectangle2D.Double(labelW, y + 5, bw, 12, 12, 12));
            String val = values.get(i) >= 100 ? String.format("%.0f %s", values.get(i), unit)
                    : String.format("%.1f %s", values.get(i), unit);
            g2.setColor(Theme.TEXT);
            g2.drawString(val, w - fm.stringWidth(val), y + 15);
        }
        g2.dispose();
    }
}
