package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.function.DoubleConsumer;

/**
 * Fareyle sürüklenerek hedef sıcaklık ayarlanan dairesel termostat kadranı.
 * Yay 225°'den başlayıp saat yönünde 270° döner (5°C → 35°C).
 */
public class ThermostatDial extends JComponent {
    private static final long serialVersionUID = 1L;

    private static final double MIN = 5;
    private static final double MAX = 35;
    private static final double START_ANGLE = 225;
    private static final double SWEEP = 270;

    private double current = 21;
    private double target = 22;
    private String stateText = "Beklemede";
    private Color stateColor = Theme.TEXT_MUTED;
    private boolean powered = true;
    private boolean dragging;
    private DoubleConsumer onTargetChosen;

    public ThermostatDial() {
        setPreferredSize(new Dimension(320, 320));
        setMinimumSize(new Dimension(260, 260));
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled() || !powered) {
                    return;
                }
                dragging = true;
                updateFromMouse(e.getX(), e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragging) {
                    updateFromMouse(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (dragging) {
                    dragging = false;
                    if (onTargetChosen != null) {
                        onTargetChosen.accept(target);
                    }
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    public void setOnTargetChosen(DoubleConsumer consumer) {
        this.onTargetChosen = consumer;
    }

    public boolean isDragging() {
        return dragging;
    }

    public void setValues(double current, double target, String stateText, Color stateColor, boolean powered) {
        this.current = current;
        if (!dragging) {
            this.target = target;
        }
        this.stateText = stateText;
        this.stateColor = stateColor;
        this.powered = powered;
        repaint();
    }

    private void updateFromMouse(int mx, int my) {
        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;
        double deg = Math.toDegrees(Math.atan2(cy - my, mx - cx));
        double rel = START_ANGLE - deg;
        while (rel < 0) {
            rel += 360;
        }
        while (rel >= 360) {
            rel -= 360;
        }
        if (rel > SWEEP) {
            rel = rel < SWEEP + 45 ? SWEEP : 0; // alttaki boşlukta en yakın uca yapış
        }
        double value = MIN + rel / SWEEP * (MAX - MIN);
        target = Math.round(value * 2) / 2.0;
        repaint();
    }

    private double angleFor(double value) {
        double clamped = Math.max(MIN, Math.min(MAX, value));
        return START_ANGLE - (clamped - MIN) / (MAX - MIN) * SWEEP;
    }

    private static Color colorFor(double value) {
        double t = (value - MIN) / (MAX - MIN);
        Color cold = new Color(0x38BDF8);
        Color mid = new Color(0xA78BFA);
        Color hot = new Color(0xFB7185);
        return t < 0.5 ? Theme.mix(cold, mid, t * 2) : Theme.mix(mid, hot, (t - 0.5) * 2);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int size = Math.min(getWidth(), getHeight()) - 20;
        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;
        double r = size / 2.0 - 14;
        double stroke = 16;

        // İç daire (hafif parlama)
        Color glow = powered ? colorFor(target) : Theme.TEXT_DIM;
        double innerR = r - 28;
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) innerR,
                new float[]{0f, 1f}, new Color[]{Theme.alpha(glow, 46), Theme.alpha(Theme.CARD_INNER, 255)}));
        g2.fill(new Ellipse2D.Double(cx - innerR, cy - innerR, innerR * 2, innerR * 2));
        g2.setColor(Theme.BORDER);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Ellipse2D.Double(cx - innerR, cy - innerR, innerR * 2, innerR * 2));

        // Arka plan yayı
        g2.setStroke(new BasicStroke((float) stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Theme.SWITCH_OFF);
        g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, START_ANGLE, -SWEEP, Arc2D.OPEN));

        // Renk geçişli dolu yay (küçük parçalar halinde)
        double targetAngle = angleFor(target);
        double filled = START_ANGLE - targetAngle;
        if (powered && filled > 0) {
            int steps = Math.max(1, (int) (filled / 3));
            double stepAngle = filled / steps;
            for (int i = 0; i < steps; i++) {
                double a = START_ANGLE - i * stepAngle;
                double value = MIN + (i * stepAngle) / SWEEP * (MAX - MIN);
                g2.setColor(colorFor(value));
                g2.setStroke(new BasicStroke((float) stroke, i == 0 ? BasicStroke.CAP_ROUND : BasicStroke.CAP_BUTT,
                        BasicStroke.JOIN_ROUND));
                g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, a, -(stepAngle + 0.6), Arc2D.OPEN));
            }
        }

        // Ölçek çizgileri
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int v = 5; v <= 35; v += 5) {
            double a = Math.toRadians(angleFor(v));
            double r1 = r + stroke / 2 + 5;
            double r2 = r1 + 6;
            g2.setColor(Theme.TEXT_DIM);
            g2.drawLine((int) (cx + r1 * Math.cos(a)), (int) (cy - r1 * Math.sin(a)),
                    (int) (cx + r2 * Math.cos(a)), (int) (cy - r2 * Math.sin(a)));
        }

        // Mevcut sıcaklık işareti
        double ca = Math.toRadians(angleFor(current));
        double mr = r - stroke / 2 - 7;
        g2.setColor(Theme.TEXT);
        g2.fill(new Ellipse2D.Double(cx + mr * Math.cos(ca) - 3, cy - mr * Math.sin(ca) - 3, 6, 6));

        // Tutamaç (hedef)
        double ta = Math.toRadians(targetAngle);
        double kx = cx + r * Math.cos(ta);
        double ky = cy - r * Math.sin(ta);
        g2.setColor(new Color(0, 0, 0, 90));
        g2.fill(new Ellipse2D.Double(kx - 13, ky - 11, 26, 26));
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(kx - 13, ky - 13, 26, 26));
        g2.setColor(powered ? colorFor(target) : Theme.TEXT_DIM);
        g2.fill(new Ellipse2D.Double(kx - 6, ky - 6, 12, 12));

        // Merkez metinleri
        g2.setColor(Theme.TEXT_MUTED);
        g2.setFont(Theme.font(13));
        FontMetrics fm = g2.getFontMetrics();
        String top = powered ? "HEDEF" : "KAPALI";
        g2.drawString(top, (float) (cx - fm.stringWidth(top) / 2.0), (float) (cy - 42));

        g2.setFont(Theme.bold(54));
        fm = g2.getFontMetrics();
        String big = String.format("%.1f°", target);
        g2.setColor(powered ? Theme.TEXT : Theme.TEXT_DIM);
        g2.drawString(big, (float) (cx - fm.stringWidth(big) / 2.0 + 6), (float) (cy + 16));

        g2.setFont(Theme.font(13));
        fm = g2.getFontMetrics();
        String now = String.format("Oda: %.1f°C", current);
        g2.setColor(Theme.TEXT_MUTED);
        g2.drawString(now, (float) (cx - fm.stringWidth(now) / 2.0), (float) (cy + 44));

        g2.setFont(Theme.semibold(13));
        fm = g2.getFontMetrics();
        int pillW = fm.stringWidth(stateText) + 24;
        g2.setColor(Theme.alpha(stateColor, 40));
        g2.fillRoundRect((int) (cx - pillW / 2.0), (int) (cy + 56), pillW, 24, 24, 24);
        g2.setColor(stateColor);
        g2.drawString(stateText, (float) (cx - fm.stringWidth(stateText) / 2.0), (float) (cy + 73));

        g2.setFont(Theme.font(11));
        g2.setColor(Theme.TEXT_DIM);
        double la = Math.toRadians(angleFor(MIN));
        double ha = Math.toRadians(angleFor(MAX));
        double lr = r + 2;
        g2.drawString("5°", (float) (cx + lr * Math.cos(la) - 4), (float) (cy - lr * Math.sin(la) + 26));
        g2.drawString("35°", (float) (cx + lr * Math.cos(ha) - 12), (float) (cy - lr * Math.sin(ha) + 26));
        g2.dispose();
    }
}
