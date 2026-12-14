package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** İnce ilerleme çubuğu (pil seviyesi gibi değerler için). Renk değere göre otomatik seçilir. */
public class MiniBar extends JComponent {
    private static final long serialVersionUID = 1L;

    private int value;

    public MiniBar(int value) {
        this.value = value;
        setPreferredSize(new Dimension(120, 8));
        setOpaque(false);
    }

    public void setValue(int value) {
        if (this.value != value) {
            this.value = value;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int h = Math.min(getHeight(), 8);
        int y = (getHeight() - h) / 2;
        g2.setColor(Theme.SWITCH_OFF);
        g2.fill(new RoundRectangle2D.Double(0, y, getWidth(), h, h, h));
        Color c;
        if (value <= 20) {
            c = Theme.RED;
        } else if (value <= 50) {
            c = Theme.ORANGE;
        } else {
            c = Theme.GREEN;
        }
        g2.setColor(c);
        g2.fill(new RoundRectangle2D.Double(0, y, Math.max(h, getWidth() * value / 100.0), h, h, h));
        g2.dispose();
    }
}
