package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/** Yuvarlak köşeli, üzerine gelince renk değiştiren modern buton. */
public class ModernButton extends JButton {
    private static final long serialVersionUID = 1L;

    /** Buton görünüm türleri. */
    public enum Variant { PRIMARY, SECONDARY, DANGER, SUCCESS, GHOST, WARNING }

    private Variant variant;
    private VectorIcon.Kind iconKind;
    private boolean hover;
    private boolean pressed;
    private Color customColor;

    public ModernButton(String text) {
        this(text, Variant.SECONDARY, null);
    }

    public ModernButton(String text, Variant variant) {
        this(text, variant, null);
    }

    public ModernButton(String text, Variant variant, VectorIcon.Kind icon) {
        super(text);
        this.variant = variant;
        this.iconKind = icon;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFont(Theme.semibold(13));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(8, text == null || text.isEmpty() ? 9 : 16, 8, text == null || text.isEmpty() ? 9 : 16));
        setIconTextGap(8);
        updateColors();
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    public void setVariant(Variant variant) {
        this.variant = variant;
        updateColors();
        repaint();
    }

    public void setIconKind(VectorIcon.Kind kind) {
        this.iconKind = kind;
        updateColors();
    }

    /** Butona özel bir renk verir (ör. senaryo kartları). */
    public void setCustomColor(Color color) {
        this.customColor = color;
        updateColors();
        repaint();
    }

    private Color baseColor() {
        if (customColor != null) {
            return customColor;
        }
        switch (variant) {
            case PRIMARY:
                return Theme.ACCENT;
            case DANGER:
                return Theme.RED_DARK;
            case SUCCESS:
                return new Color(0x059669);
            case WARNING:
                return new Color(0xD97706);
            case GHOST:
                return new Color(0, 0, 0, 0);
            case SECONDARY:
            default:
                return new Color(0x24304A);
        }
    }

    private Color textColor() {
        if (variant == Variant.GHOST && customColor == null) {
            return Theme.TEXT_MUTED;
        }
        return variant == Variant.SECONDARY && customColor == null ? Theme.TEXT : Color.WHITE;
    }

    private void updateColors() {
        setForeground(textColor());
        if (iconKind != null) {
            setIcon(new VectorIcon(iconKind, 16, textColor()));
            setDisabledIcon(new VectorIcon(iconKind, 16, Theme.TEXT_DIM));
        } else {
            setIcon(null);
            setDisabledIcon(null);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, getWidth() - 1.0, getHeight() - 1.0, 12, 12);
        Color bg = baseColor();
        if (!isEnabled()) {
            g2.setColor(new Color(0x1A2236));
            g2.fill(shape);
            g2.setColor(Theme.BORDER);
            g2.draw(shape);
        } else if (variant == Variant.GHOST && customColor == null) {
            if (hover) {
                g2.setColor(new Color(0x1F2A44));
                g2.fill(shape);
            }
            g2.setColor(hover ? Theme.BORDER_LIGHT : Theme.BORDER);
            g2.draw(shape);
        } else {
            if (pressed) {
                bg = bg.darker();
            } else if (hover) {
                bg = Theme.mix(bg, Color.WHITE, 0.12);
            }
            g2.setColor(bg);
            g2.fill(shape);
            if (variant == Variant.SECONDARY && customColor == null) {
                g2.setColor(hover ? Theme.BORDER_LIGHT : new Color(0x2C3955));
                g2.draw(shape);
            }
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
