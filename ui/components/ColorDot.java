package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;

/** Lamba rengi seçmek için tıklanabilir renk noktası. */
public class ColorDot extends JComponent {
    private static final long serialVersionUID = 1L;

    private final Color color;
    private boolean selected;
    private Runnable onClick;

    public ColorDot(Color color, String tooltip) {
        this.color = color;
        setToolTipText(tooltip);
        setPreferredSize(new Dimension(24, 24));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setOpaque(false);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (isEnabled() && onClick != null) {
                    onClick.run();
                }
            }
        });
    }

    public Color getColor() {
        return color;
    }

    public void setOnClick(Runnable onClick) {
        this.onClick = onClick;
    }

    public void setSelected(boolean selected) {
        if (this.selected != selected) {
            this.selected = selected;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        double s = Math.min(getWidth(), getHeight());
        if (selected) {
            g2.setColor(Color.WHITE);
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.draw(new Ellipse2D.Double(1, 1, s - 2, s - 2));
        }
        g2.setColor(color);
        g2.fill(new Ellipse2D.Double(4, 4, s - 8, s - 8));
        g2.dispose();
    }
}
