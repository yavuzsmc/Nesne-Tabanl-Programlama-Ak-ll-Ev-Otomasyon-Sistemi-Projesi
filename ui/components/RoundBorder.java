package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.border.AbstractBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.geom.RoundRectangle2D;

/** Köşeleri yuvarlatılmış ince çerçeve. */
public class RoundBorder extends AbstractBorder {
    private static final long serialVersionUID = 1L;

    private final Color color;
    private final int radius;

    public RoundBorder(Color color, int radius) {
        this.color = color;
        this.radius = radius;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        Color border = c.hasFocus() && c.isEnabled() ? Theme.ACCENT : color;
        g2.setColor(border);
        g2.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, width - 1.0, height - 1.0, radius, radius));
        g2.dispose();
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(2, 2, 2, 2);
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        insets.set(2, 2, 2, 2);
        return insets;
    }
}
