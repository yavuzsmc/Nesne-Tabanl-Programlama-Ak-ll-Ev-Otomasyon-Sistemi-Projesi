package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JSlider;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/** Dolgu renkli iz ve yuvarlak tutamaçlı kaydırıcı. İzin herhangi bir yerine tıklanınca oraya atlar. */
public class ModernSlider extends JSlider {
    private static final long serialVersionUID = 1L;

    private Color accent = Theme.ACCENT;

    public ModernSlider(int min, int max, int value) {
        super(min, max, Math.max(min, Math.min(max, value)));
        setOpaque(false);
        setFocusable(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setUI(new ModernSliderUI(this));
        setPreferredSize(new Dimension(160, 22));
    }

    public void setAccent(Color accent) {
        this.accent = accent;
        repaint();
    }

    public Color getAccent() {
        return accent;
    }

    @Override
    public void updateUI() {
        setUI(new ModernSliderUI(this));
    }

    private static final class ModernSliderUI extends BasicSliderUI {

        ModernSliderUI(JSlider slider) {
            super(slider);
        }

        @Override
        protected Dimension getThumbSize() {
            return new Dimension(16, 16);
        }

        @Override
        public void paintTrack(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            Rectangle t = trackRect;
            double cy = t.y + t.height / 2.0;
            double h = 6;
            g2.setColor(Theme.SWITCH_OFF);
            g2.fill(new RoundRectangle2D.Double(t.x, cy - h / 2, t.width, h, h, h));
            int fillTo = thumbRect.x + thumbRect.width / 2;
            Color accent = ((ModernSlider) slider).getAccent();
            g2.setColor(slider.isEnabled() ? accent : Theme.TEXT_DIM);
            g2.fill(new RoundRectangle2D.Double(t.x, cy - h / 2, Math.max(h, fillTo - t.x), h, h, h));
            g2.dispose();
        }

        @Override
        public void paintThumb(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            Rectangle r = thumbRect;
            Color accent = ((ModernSlider) slider).getAccent();
            g2.setColor(new Color(0, 0, 0, 60));
            g2.fill(new Ellipse2D.Double(r.x, r.y + 1.5, r.width, r.height));
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(r.x, r.y, r.width, r.height));
            g2.setColor(slider.isEnabled() ? accent : Theme.TEXT_DIM);
            g2.fill(new Ellipse2D.Double(r.x + 4.5, r.y + 4.5, r.width - 9, r.height - 9));
            g2.dispose();
        }

        @Override
        public void paintFocus(Graphics g) {
            // Odak çerçevesi çizilmez.
        }

        @Override
        protected TrackListener createTrackListener(JSlider s) {
            return new TrackListener() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (!slider.isEnabled()) {
                        return;
                    }
                    if (!thumbRect.contains(e.getPoint())) {
                        slider.setValueIsAdjusting(true);
                        slider.setValue(valueForXPosition(e.getX()));
                    }
                    super.mousePressed(e);
                }

                @Override
                public boolean shouldScroll(int direction) {
                    return false;
                }
            };
        }
    }
}
