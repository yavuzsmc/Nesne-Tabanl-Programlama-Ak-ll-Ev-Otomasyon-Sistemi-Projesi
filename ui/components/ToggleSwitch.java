package akilliev.ui.components;

import akilliev.ui.Theme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Animasyonlu aç/kapa anahtarı (iOS tarzı). Yalnızca kullanıcı tıkladığında dinleyicileri çağırır. */
public class ToggleSwitch extends JComponent {
    private static final long serialVersionUID = 1L;

    private boolean selected;
    private float position;
    private Color onColor = Theme.ACCENT;
    private final List<Consumer<Boolean>> listeners = new ArrayList<>();
    private final Timer animator;

    public ToggleSwitch(boolean selected) {
        this.selected = selected;
        this.position = selected ? 1f : 0f;
        setPreferredSize(new Dimension(44, 24));
        setMinimumSize(new Dimension(44, 24));
        setMaximumSize(new Dimension(44, 24));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setOpaque(false);
        animator = new Timer(15, e -> animateStep());
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!isEnabled()) {
                    return;
                }
                ToggleSwitch.this.selected = !ToggleSwitch.this.selected;
                animator.start();
                for (Consumer<Boolean> l : new ArrayList<>(listeners)) {
                    l.accept(ToggleSwitch.this.selected);
                }
            }
        });
    }

    private void animateStep() {
        float target = selected ? 1f : 0f;
        float diff = target - position;
        if (Math.abs(diff) < 0.06f) {
            position = target;
            animator.stop();
        } else {
            position += diff * 0.35f;
        }
        repaint();
    }

    public void addToggleListener(Consumer<Boolean> listener) {
        listeners.add(listener);
    }

    public boolean isSelected() {
        return selected;
    }

    /** Durumu programatik olarak değiştirir (dinleyiciler ÇAĞRILMAZ). */
    public void setSelected(boolean selected) {
        if (this.selected != selected) {
            this.selected = selected;
            if (isShowing()) {
                animator.start();
            } else {
                position = selected ? 1f : 0f;
                repaint();
            }
        }
    }

    public void setOnColor(Color onColor) {
        this.onColor = onColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int w = getWidth();
        int h = getHeight();
        int trackH = Math.min(h, 24);
        int y = (h - trackH) / 2;
        Color track = Theme.mix(Theme.SWITCH_OFF, onColor, position);
        if (!isEnabled()) {
            track = Theme.mix(track, Theme.CARD, 0.55);
        }
        g2.setColor(track);
        g2.fill(new RoundRectangle2D.Double(0, y, w, trackH, trackH, trackH));
        double knob = trackH - 6;
        double x = 3 + position * (w - knob - 6);
        g2.setColor(new Color(0, 0, 0, 50));
        g2.fill(new Ellipse2D.Double(x, y + 4, knob, knob));
        g2.setColor(isEnabled() ? Color.WHITE : new Color(0xB8C0D0));
        g2.fill(new Ellipse2D.Double(x, y + 3, knob, knob));
        g2.dispose();
    }
}
