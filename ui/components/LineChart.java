package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** Birden fazla seriyi destekleyen yumuşak çizgi grafiği (ör. iç ve dış sıcaklık). */
public class LineChart extends JComponent {
    private static final long serialVersionUID = 1L;

    private static final int LEFT = 40;
    private static final int RIGHT = 14;
    private static final int TOP = 30;
    private static final int BOTTOM = 26;

    private final List<double[]> series = new ArrayList<>();
    private final List<String> names = new ArrayList<>();
    private final List<Color> colors = new ArrayList<>();
    private List<String> labels = new ArrayList<>();
    private String unit = "°C";
    private int hoverIndex = -1;

    public LineChart() {
        setPreferredSize(new Dimension(400, 220));
        setOpaque(false);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int n = pointCount();
                if (n < 2) {
                    return;
                }
                double step = (getWidth() - LEFT - RIGHT) / (double) (n - 1);
                int idx = (int) Math.round((e.getX() - LEFT) / step);
                idx = Math.max(0, Math.min(n - 1, idx));
                if (idx != hoverIndex) {
                    hoverIndex = idx;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverIndex = -1;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    public void clearSeries() {
        series.clear();
        names.clear();
        colors.clear();
    }

    public void addSeries(String name, Color color, double[] data) {
        names.add(name);
        colors.add(color);
        series.add(data.clone());
    }

    public void setLabels(List<String> labels) {
        this.labels = new ArrayList<>(labels);
        repaint();
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    private int pointCount() {
        return series.isEmpty() ? 0 : series.get(0).length;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int w = getWidth();
        int h = getHeight();
        int chartW = w - LEFT - RIGHT;
        int chartH = h - TOP - BOTTOM;
        int n = pointCount();

        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (double[] s : series) {
            for (double v : s) {
                min = Math.min(min, v);
                max = Math.max(max, v);
            }
        }
        if (n == 0) {
            min = 0;
            max = 30;
        }
        min = Math.floor(min - 1);
        max = Math.ceil(max + 1);
        if (max - min < 4) {
            max = min + 4;
        }

        // Lejant
        g2.setFont(Theme.font(12));
        FontMetrics fm = g2.getFontMetrics();
        int lx = LEFT;
        for (int i = 0; i < names.size(); i++) {
            g2.setColor(colors.get(i));
            g2.fillRoundRect(lx, 8, 14, 4, 4, 4);
            g2.setColor(Theme.TEXT_MUTED);
            g2.drawString(names.get(i), lx + 20, 14);
            lx += 20 + fm.stringWidth(names.get(i)) + 22;
        }

        g2.setFont(Theme.font(11));
        fm = g2.getFontMetrics();
        for (int i = 0; i <= 4; i++) {
            double v = min + (max - min) * i / 4.0;
            int y = TOP + chartH - (int) (chartH * i / 4.0);
            g2.setColor(Theme.alpha(Theme.BORDER_LIGHT, 100));
            g2.drawLine(LEFT, y, w - RIGHT, y);
            String label = String.format("%.0f°", v);
            g2.setColor(Theme.TEXT_DIM);
            g2.drawString(label, LEFT - 8 - fm.stringWidth(label), y + 4);
        }
        if (n < 2) {
            g2.dispose();
            return;
        }
        double step = chartW / (double) (n - 1);
        int every = Math.max(1, n / 8);
        for (int i = 0; i < n && i < labels.size(); i += every) {
            String lb = labels.get(i);
            g2.setColor(Theme.TEXT_DIM);
            g2.drawString(lb, (float) (LEFT + step * i - fm.stringWidth(lb) / 2.0), h - 8);
        }

        for (int s = series.size() - 1; s >= 0; s--) {
            double[] data = series.get(s);
            Color c = colors.get(s);
            Path2D line = new Path2D.Double();
            for (int i = 0; i < n; i++) {
                double x = LEFT + step * i;
                double y = TOP + chartH - (data[i] - min) / (max - min) * chartH;
                if (i == 0) {
                    line.moveTo(x, y);
                } else {
                    double px = LEFT + step * (i - 1);
                    double py = TOP + chartH - (data[i - 1] - min) / (max - min) * chartH;
                    double mx = (px + x) / 2;
                    line.curveTo(mx, py, mx, y, x, y);
                }
            }
            if (s == 0) {
                Path2D area = new Path2D.Double(line);
                area.lineTo(LEFT + step * (n - 1), TOP + chartH);
                area.lineTo(LEFT, TOP + chartH);
                area.closePath();
                g2.setPaint(new GradientPaint(0, TOP, Theme.alpha(c, 70), 0, TOP + chartH, Theme.alpha(c, 0)));
                g2.fill(area);
            }
            g2.setColor(c);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(line);
        }

        if (hoverIndex >= 0 && hoverIndex < n) {
            double x = LEFT + step * hoverIndex;
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(Theme.BORDER_LIGHT);
            g2.drawLine((int) x, TOP, (int) x, TOP + chartH);
            StringBuilder sb = new StringBuilder();
            if (hoverIndex < labels.size()) {
                sb.append(labels.get(hoverIndex)).append("   ");
            }
            for (int s = 0; s < series.size(); s++) {
                double v = series.get(s)[hoverIndex];
                double y = TOP + chartH - (v - min) / (max - min) * chartH;
                g2.setColor(colors.get(s));
                g2.fill(new Ellipse2D.Double(x - 4.5, y - 4.5, 9, 9));
                g2.setColor(Theme.BG);
                g2.fill(new Ellipse2D.Double(x - 2, y - 2, 4, 4));
                sb.append(names.get(s)).append(": ").append(String.format("%.1f", v)).append(unit);
                if (s < series.size() - 1) {
                    sb.append("   ");
                }
            }
            g2.setFont(Theme.semibold(12));
            FontMetrics f2 = g2.getFontMetrics();
            int tw = f2.stringWidth(sb.toString()) + 18;
            int tx = (int) Math.max(LEFT, Math.min(w - RIGHT - tw, x - tw / 2.0));
            g2.setColor(new Color(0x0B1020));
            g2.fillRoundRect(tx, TOP - 2, tw, 22, 10, 10);
            g2.setColor(Theme.BORDER_LIGHT);
            g2.drawRoundRect(tx, TOP - 2, tw, 22, 10, 10);
            g2.setColor(Theme.TEXT);
            g2.drawString(sb.toString(), tx + 9, TOP + 13);
        }
        g2.dispose();
    }
}
