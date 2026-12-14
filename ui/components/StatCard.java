package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;

/** Gösterge paneli için ikonlu istatistik kartı (başlık, büyük değer, alt açıklama). */
public class StatCard extends RoundedPanel {
    private static final long serialVersionUID = 1L;

    private final JLabel valueLabel;
    private final JLabel subLabel;
    private final IconBadge badge;

    public StatCard(String title, VectorIcon.Kind icon, Color color) {
        super(new BorderLayout(14, 0));
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        setAccentGlow(color);

        badge = new IconBadge(icon, color, 46);
        add(badge, BorderLayout.WEST);

        JPanel texts = new JPanel(new GridLayout(3, 1, 0, 0));
        texts.setOpaque(false);
        texts.add(Theme.label(title, Theme.font(12.5f), Theme.TEXT_MUTED));
        valueLabel = Theme.label("-", Theme.bold(22), Theme.TEXT);
        texts.add(valueLabel);
        subLabel = Theme.label(" ", Theme.font(12), Theme.TEXT_DIM);
        texts.add(subLabel);
        add(texts, BorderLayout.CENTER);
        setPreferredSize(new Dimension(240, 104));
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }

    public void setSubText(String text) {
        subLabel.setText(text);
    }

    public void setSubColor(Color color) {
        subLabel.setForeground(color);
    }

    public void setAccent(Color color) {
        badge.setColor(color);
        setAccentGlow(color);
    }

    /** Yuvarlak renkli zemin üzerinde ikon. */
    public static class IconBadge extends JComponent {
        private static final long serialVersionUID = 1L;

        private VectorIcon.Kind kind;
        private Color color;
        private final int size;
        private boolean active = true;

        public IconBadge(VectorIcon.Kind kind, Color color, int size) {
            this.kind = kind;
            this.color = color;
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setOpaque(false);
        }

        public void setColor(Color color) {
            this.color = color;
            repaint();
        }

        public void setKind(VectorIcon.Kind kind) {
            this.kind = kind;
            repaint();
        }

        public void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            int y = (getHeight() - size) / 2;
            Color c = active ? color : Theme.TEXT_DIM;
            g2.setColor(Theme.alpha(c, active ? 40 : 28));
            g2.fillRoundRect(0, y, size, size, size / 2 + 4, size / 2 + 4);
            double iconSize = size * 0.5;
            VectorIcon.paint(g2, kind, (size - iconSize) / 2, y + (size - iconSize) / 2, iconSize, c);
            g2.dispose();
        }
    }
}
