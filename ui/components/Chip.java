package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Küçük, seçilebilir hap (chip) buton: "Kayıt", "Gece görüşü", mod seçimi vb. */
public class Chip extends JComponent {
    private static final long serialVersionUID = 1L;

    private String text;
    private final VectorIcon.Kind icon;
    private Color color;
    private boolean selected;
    private boolean hover;
    private final List<Runnable> listeners = new ArrayList<>();

    public Chip(String text, VectorIcon.Kind icon, Color color) {
        this.text = text;
        this.icon = icon;
        this.color = color;
        setFont(Theme.semibold(12));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setOpaque(false);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (isEnabled()) {
                    for (Runnable r : new ArrayList<>(listeners)) {
                        r.run();
                    }
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    public void addClickListener(Runnable r) {
        listeners.add(r);
    }

    public void setSelected(boolean selected) {
        if (this.selected != selected) {
            this.selected = selected;
            repaint();
        }
    }

    public boolean isSelected() {
        return selected;
    }

    public void setText(String text) {
        this.text = text;
        revalidate();
        repaint();
    }

    public void setColor(Color color) {
        this.color = color;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int w = fm.stringWidth(text) + 22 + (icon != null ? 20 : 0);
        return new Dimension(w, 30);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int h = getHeight();
        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, h - 1.0, h, h);
        Color c = isEnabled() ? color : Theme.TEXT_DIM;
        if (selected) {
            g2.setColor(Theme.alpha(c, 48));
            g2.fill(shape);
            g2.setColor(Theme.alpha(c, 150));
            g2.draw(shape);
        } else {
            g2.setColor(hover && isEnabled() ? Theme.CARD_HOVER : Theme.CARD_INNER);
            g2.fill(shape);
            g2.setColor(Theme.BORDER_LIGHT);
            g2.draw(shape);
        }
        int x = 11;
        Color fg = selected ? Theme.mix(c, Color.WHITE, 0.35) : (isEnabled() ? Theme.TEXT_MUTED : Theme.TEXT_DIM);
        if (icon != null) {
            VectorIcon.paint(g2, icon, x, (h - 15) / 2.0, 15, fg);
            x += 20;
        }
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(fg);
        g2.drawString(text, x, (h + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }
}
