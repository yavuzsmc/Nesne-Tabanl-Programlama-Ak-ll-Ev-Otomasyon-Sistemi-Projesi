package akilliev.ui;

import akilliev.ui.components.VectorIcon;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** Uygulama logosu (gradyan zemin üzerinde ev ikonu). Pencere simgesi olarak da kullanılır. */
public class AppLogo extends JComponent {
    private static final long serialVersionUID = 1L;

    private final int size;

    public AppLogo(int size) {
        this.size = size;
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int y = (getHeight() - size) / 2;
        paintLogo(g2, 0, y, size);
        g2.dispose();
    }

    public static void paintLogo(Graphics2D g2, int x, int y, int size) {
        g2.setPaint(new GradientPaint(x, y, Theme.ACCENT, x + size, y + size, Theme.PURPLE));
        g2.fillRoundRect(x, y, size, size, size / 2 - 2, size / 2 - 2);
        double icon = size * 0.6;
        VectorIcon.paint(g2, VectorIcon.Kind.HOME, x + (size - icon) / 2, y + (size - icon) / 2 - size * 0.02, icon,
                Color.WHITE, 2.2f);
    }

    /** Pencere ve görev çubuğu simgeleri için farklı boyutlarda logo resimleri. */
    public static List<Image> windowIcons() {
        List<Image> list = new ArrayList<>();
        for (int s : new int[]{16, 24, 32, 48, 64, 128}) {
            BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            Theme.antialias(g2);
            paintLogo(g2, 0, 0, s);
            g2.dispose();
            list.add(img);
        }
        return list;
    }
}
