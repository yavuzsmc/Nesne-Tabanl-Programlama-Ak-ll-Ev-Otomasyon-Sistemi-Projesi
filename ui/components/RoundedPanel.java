package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;

/** Köşeleri yuvarlatılmış, isteğe bağlı çerçeveli kart paneli. */
public class RoundedPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private Color background;
    private Color borderColor;
    private final int radius;
    private Color accentGlow;

    public RoundedPanel(LayoutManager layout) {
        this(layout, Theme.CARD, 18);
    }

    public RoundedPanel(LayoutManager layout, Color background, int radius) {
        super(layout);
        this.background = background;
        this.radius = radius;
        this.borderColor = Theme.BORDER;
        setOpaque(false);
    }

    public void setCardBackground(Color color) {
        this.background = color;
        repaint();
    }

    public void setBorderColor(Color color) {
        this.borderColor = color;
        repaint();
    }

    /** Kartın üst kısmına hafif renkli bir parıltı ekler (ör. açık cihazlar için). */
    public void setAccentGlow(Color color) {
        this.accentGlow = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, getWidth() - 1.0, getHeight() - 1.0, radius, radius);
        g2.setColor(background);
        g2.fill(shape);
        if (accentGlow != null) {
            g2.setClip(shape);
            g2.setPaint(new java.awt.GradientPaint(0, 0, Theme.alpha(accentGlow, 38), 0, getHeight() * 0.7f,
                    Theme.alpha(accentGlow, 0)));
            g2.fill(shape);
            g2.setClip(null);
        }
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.draw(shape);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
