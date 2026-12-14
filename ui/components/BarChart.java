package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/** Dikey sütun grafiği. Fareyle üzerine gelinen sütunun değeri gösterilir. */
public class BarChart extends JComponent {
    private static final long serialVersionUID = 1L;

    private double[] values = new double[0];
    private String[] labels = new String[0];
    private Color color = Theme.ACCENT;
    private int highlightIndex = -1;
    private int hoverIndex = -1;
    private String unit = "";
    private String valueFormat = "%.2f";
    private int labelEvery = 1;

    public BarChart() {
        setPreferredSize(new Dimension(400, 220));
        setOpaque(false);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = indexAt(e.getX());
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

    public void setData(double[] values, String[] labels) {
        this.values = values == null ? new double[0] : values.clone();
        this.labels = labels == null ? new String[0] : labels.clone();
        repaint();
    }

    public void setColor(Color color) {
        this.color = color;
    }

    public void setHighlightIndex(int index) {
        this.highlightIndex = index;
    }

    public void setUnit(String unit, String valueFormat) {
        this.unit = unit;
        this.valueFormat = valueFormat;
    }

    public void setLabelEvery(int every) {
        this.labelEvery = Math.max(1, every);
    }

    private static final int LEFT = 44;
    private static final int RIGHT = 10;
    private static final int TOP = 26;
    private static final int BOTTOM = 26;

    private int indexAt(int x) {
        if (values.length == 0) {
            return -1;
        }
        double slot = (getWidth() - LEFT - RIGHT) / (double) values.length;
        int idx = (int) ((x - LEFT) / slot);
        return idx >= 0 && idx < values.length ? idx : -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int w = getWidth();
        int h = getHeight();
        int chartH = h - TOP - BOTTOM;
        int chartW = w - LEFT - RIGHT;

        double max = 0;
        for (double v : values) {
            max = Math.max(max, v);
        }
        double niceMax = niceCeiling(max);

        // Izgara çizgileri ve eksen etiketleri
        g2.setFont(Theme.font(11));
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i <= 4; i++) {
            int y = TOP + chartH - (int) (chartH * i / 4.0);
            g2.setColor(Theme.alpha(Theme.BORDER_LIGHT, 110));
            g2.drawLine(LEFT, y, w - RIGHT, y);
            String label = formatAxis(niceMax * i / 4.0);
            g2.setColor(Theme.TEXT_DIM);
            g2.drawString(label, LEFT - 8 - fm.stringWidth(label), y + 4);
        }

        if (values.length == 0) {
            g2.dispose();
            return;
        }
        double slot = chartW / (double) values.length;
        double barW = Math.max(3, Math.min(34, slot * 0.62));
        for (int i = 0; i < values.length; i++) {
            double v = values[i];
            double bh = niceMax <= 0 ? 0 : chartH * (v / niceMax);
            double x = LEFT + slot * i + (slot - barW) / 2;
            double y = TOP + chartH - bh;
            Color c = color;
            if (i == highlightIndex) {
                c = Theme.ORANGE;
            }
            if (hoverIndex >= 0 && i != hoverIndex) {
                c = Theme.alpha(c, 120);
            }
            if (bh > 0.5) {
                g2.setPaint(new GradientPaint(0, (float) y, c, 0, (float) (TOP + chartH), Theme.alpha(c, 90)));
                g2.fill(new RoundRectangle2D.Double(x, y, barW, bh + 4, 6, 6));
            }
            if (i < labels.length && (i % labelEvery == 0 || i == highlightIndex)) {
                String lb = labels[i];
                g2.setColor(i == highlightIndex ? Theme.TEXT : Theme.TEXT_DIM);
                g2.drawString(lb, (float) (x + barW / 2 - fm.stringWidth(lb) / 2.0), h - 8);
            }
        }
        // Zemini temiz göstermek için alt çizgi
        g2.setColor(Theme.BORDER_LIGHT);
        g2.drawLine(LEFT, TOP + chartH, w - RIGHT, TOP + chartH);

        if (hoverIndex >= 0) {
            String text = (hoverIndex < labels.length ? labels[hoverIndex] + "  •  " : "")
                    + String.format(valueFormat, values[hoverIndex]) + " " + unit;
            g2.setFont(Theme.semibold(12));
            FontMetrics f2 = g2.getFontMetrics();
            int tw = f2.stringWidth(text) + 18;
            double cx = LEFT + slot * hoverIndex + slot / 2;
            int tx = (int) Math.max(LEFT, Math.min(w - RIGHT - tw, cx - tw / 2.0));
            g2.setColor(new Color(0x0B1020));
            g2.fillRoundRect(tx, 0, tw, 22, 10, 10);
            g2.setColor(Theme.BORDER_LIGHT);
            g2.drawRoundRect(tx, 0, tw, 22, 10, 10);
            g2.setColor(Theme.TEXT);
            g2.drawString(text, tx + 9, 15);
        }
        g2.dispose();
    }

    private String formatAxis(double v) {
        if (v >= 1000) {
            return String.format("%.1fk", v / 1000);
        }
        if (v >= 10 || v == 0) {
            return String.format("%.0f", v);
        }
        return String.format("%.1f", v);
    }

    static double niceCeiling(double max) {
        if (max <= 0) {
            return 1;
        }
        double exp = Math.pow(10, Math.floor(Math.log10(max)));
        double f = max / exp;
        double nice;
        if (f <= 1) {
            nice = 1;
        } else if (f <= 2) {
            nice = 2;
        } else if (f <= 2.5) {
            nice = 2.5;
        } else if (f <= 5) {
            nice = 5;
        } else {
            nice = 10;
        }
        return nice * exp;
    }
}
