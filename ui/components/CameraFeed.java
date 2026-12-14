package akilliev.ui.components;

import akilliev.model.devices.SecurityCamera;
import akilliev.ui.Theme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Simüle edilmiş canlı kamera görüntüsü. Odanın türüne (iç mekan, giriş, bahçe) göre sahne çizer;
 * günün saatine göre aydınlık/karanlık, gece görüşü açıksa yeşil tonlarda gösterir.
 * Hareket algılandığında sahnede bir silüet dolaşır ve etrafına algılama kutusu çizilir.
 */
public class CameraFeed extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm:ss");

    private enum Tone { DAY, DARK, NIGHT_VISION }

    private final SecurityCamera camera;
    private final Supplier<LocalDateTime> clock;
    private final Timer timer;
    private final Random random = new Random();
    private final int sceneType;
    private long frame;
    private Tone tone = Tone.DAY;

    public CameraFeed(SecurityCamera camera, Supplier<LocalDateTime> clock) {
        this.camera = camera;
        this.clock = clock;
        String room = camera.getRoomName().toLowerCase();
        if (camera.isOutdoor() || room.contains("bahçe") || room.contains("bahce")) {
            sceneType = 2;
        } else if (room.contains("giriş") || room.contains("giris") || room.contains("koridor") || room.contains("antre")) {
            sceneType = 1;
        } else {
            sceneType = 0;
        }
        setPreferredSize(new Dimension(420, 236));
        setOpaque(false);
        timer = new Timer(90, e -> {
            frame++;
            repaint();
        });
    }

    public SecurityCamera getCamera() {
        return camera;
    }

    @Override
    public void addNotify() {
        super.addNotify();
        timer.start();
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    /** Anlık görüntüyü (fotoğraf) bir resim olarak üretir. */
    public BufferedImage capture(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        Theme.antialias(g2);
        paintFeed(g2, width, height, false);
        g2.dispose();
        return img;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        g2.setClip(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
        paintFeed(g2, getWidth(), getHeight(), true);
        g2.dispose();
    }

    private void paintFeed(Graphics2D g2, int w, int h, boolean live) {
        if (!camera.isOn()) {
            paintNoSignal(g2, w, h);
            return;
        }
        LocalDateTime now = clock.get();
        int hour = now.getHour();
        boolean dark = hour < 7 || hour >= 19;
        if (camera.isNightVision()) {
            tone = Tone.NIGHT_VISION;
        } else {
            tone = dark ? Tone.DARK : Tone.DAY;
        }

        switch (sceneType) {
            case 1:
                drawEntrance(g2, w, h, dark);
                break;
            case 2:
                drawGarden(g2, w, h, dark);
                break;
            default:
                drawLivingRoom(g2, w, h, dark);
                break;
        }

        // Hareket varsa silüet
        Rectangle2D personBox = null;
        if (camera.isMotionActive()) {
            double t = frame / 40.0;
            double px = w * (0.2 + 0.6 * (0.5 + 0.5 * Math.sin(t)));
            double scale = h / 236.0;
            double py = h * 0.88;
            personBox = drawPerson(g2, px, py, scale);
        }

        // Gürültü ve tarama çizgisi (gerçek kamera hissi)
        for (int i = 0; i < (w * h) / 900; i++) {
            int nx = random.nextInt(Math.max(1, w));
            int ny = random.nextInt(Math.max(1, h));
            g2.setColor(new Color(255, 255, 255, random.nextInt(tone == Tone.NIGHT_VISION ? 40 : 22)));
            g2.fillRect(nx, ny, 1, 1);
        }
        if (live) {
            int scan = (int) ((frame * 4) % Math.max(1, h));
            g2.setColor(new Color(255, 255, 255, 10));
            g2.fillRect(0, scan, w, 3);
        }
        // Kenar kararması (vinyet)
        float radius = (float) Math.max(w, h) * 0.75f;
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(w / 2.0, h / 2.0), radius,
                new float[]{0.55f, 1f}, new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 150)}));
        g2.fillRect(0, 0, w, h);

        if (personBox != null) {
            g2.setColor(Theme.YELLOW);
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(personBox);
            g2.setFont(Theme.semibold(11));
            g2.fillRect((int) personBox.getX(), (int) personBox.getY() - 16, 74, 16);
            g2.setColor(Color.BLACK);
            g2.drawString("HAREKET", (int) personBox.getX() + 6, (int) personBox.getY() - 4);
        }

        // Bilgi katmanı
        g2.setFont(Theme.semibold(12));
        FontMetrics fm = g2.getFontMetrics();
        drawTag(g2, 10, 10, camera.getName().toUpperCase(), new Color(0, 0, 0, 140), Color.WHITE);
        if (camera.isRecording()) {
            boolean blink = (frame / 6) % 2 == 0 || !live;
            int tx = 10;
            int ty = 36;
            drawTag(g2, tx, ty, "   REC", new Color(0, 0, 0, 140), Color.WHITE);
            if (blink) {
                g2.setColor(new Color(0xEF4444));
                g2.fill(new Ellipse2D.Double(tx + 7, ty + 6, 9, 9));
            }
        }
        String time = now.format(TIME);
        drawTag(g2, w - fm.stringWidth(time) - 26, 10, time, new Color(0, 0, 0, 140), Color.WHITE);
        String info = "1080p • 25 FPS" + (camera.isNightVision() ? " • GECE GÖRÜŞÜ" : "");
        drawTag(g2, 10, h - 32, info, new Color(0, 0, 0, 140),
                camera.isNightVision() ? new Color(0x86EFAC) : new Color(0xCBD5E1));
    }

    private void drawTag(Graphics2D g2, int x, int y, String text, Color bg, Color fg) {
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(text) + 16;
        g2.setColor(bg);
        g2.fillRoundRect(x, y, w, 22, 8, 8);
        g2.setColor(fg);
        g2.drawString(text, x + 8, y + 15);
    }

    /** Sahne rengini o anki görüntü moduna (gündüz / karanlık / gece görüşü) göre dönüştürür. */
    private Color c(int rgb) {
        Color base = new Color(rgb);
        switch (tone) {
            case DARK:
                return Theme.mix(base, new Color(0x05070D), 0.78);
            case NIGHT_VISION:
                double lum = (0.3 * base.getRed() + 0.59 * base.getGreen() + 0.11 * base.getBlue()) / 255.0;
                lum = Math.min(1, 0.12 + lum * 0.95);
                return new Color((int) (lum * 70), (int) (lum * 235), (int) (lum * 110));
            case DAY:
            default:
                return base;
        }
    }

    private void drawLivingRoom(Graphics2D g, int w, int h, boolean dark) {
        double horizon = h * 0.6;
        g.setPaint(new GradientPaint(0, 0, c(0xD9CBB5), 0, (float) horizon, c(0xBFAF96)));
        g.fill(new Rectangle2D.Double(0, 0, w, horizon));
        g.setColor(c(0x8A6A4E));
        g.fill(new Rectangle2D.Double(0, horizon, w, h - horizon));
        g.setColor(c(0x775A42));
        g.setStroke(new BasicStroke(1f));
        for (int i = -6; i <= 6; i++) {
            g.drawLine((int) (w / 2.0 + i * w / 14.0), (int) horizon, (int) (w / 2.0 + i * w / 4.0), h);
        }
        // Pencere
        double wx = w * 0.58;
        double wy = h * 0.12;
        double ww = w * 0.3;
        double wh = h * 0.34;
        g.setColor(c(dark ? 0x1B2440 : 0x9FD3F5));
        g.fill(new Rectangle2D.Double(wx, wy, ww, wh));
        g.setColor(c(0xF4EFE6));
        g.setStroke(new BasicStroke(Math.max(2f, w / 140f)));
        g.draw(new Rectangle2D.Double(wx, wy, ww, wh));
        g.drawLine((int) (wx + ww / 2), (int) wy, (int) (wx + ww / 2), (int) (wy + wh));
        // Tablo
        g.setColor(c(0x5B7A99));
        g.fill(new Rectangle2D.Double(w * 0.12, h * 0.16, w * 0.18, h * 0.2));
        g.setColor(c(0x3F3227));
        g.draw(new Rectangle2D.Double(w * 0.12, h * 0.16, w * 0.18, h * 0.2));
        // Kanepe
        g.setColor(c(0x4A5A78));
        g.fill(new RoundRectangle2D.Double(w * 0.06, h * 0.5, w * 0.42, h * 0.2, 18, 18));
        g.setColor(c(0x5B6D8F));
        g.fill(new RoundRectangle2D.Double(w * 0.08, h * 0.6, w * 0.38, h * 0.16, 14, 14));
        g.setColor(c(0x3A4760));
        g.fill(new RoundRectangle2D.Double(w * 0.04, h * 0.56, w * 0.06, h * 0.2, 10, 10));
        g.fill(new RoundRectangle2D.Double(w * 0.44, h * 0.56, w * 0.06, h * 0.2, 10, 10));
        // Sehpa
        g.setColor(c(0x6B4F3A));
        g.fill(new RoundRectangle2D.Double(w * 0.56, h * 0.72, w * 0.22, h * 0.06, 8, 8));
        g.fill(new Rectangle2D.Double(w * 0.58, h * 0.77, w * 0.015, h * 0.08));
        g.fill(new Rectangle2D.Double(w * 0.75, h * 0.77, w * 0.015, h * 0.08));
        // Saksı bitkisi
        g.setColor(c(0x8C5A3C));
        g.fill(new RoundRectangle2D.Double(w * 0.88, h * 0.62, w * 0.07, h * 0.1, 6, 6));
        g.setColor(c(0x3F7D4E));
        g.fill(new Ellipse2D.Double(w * 0.855, h * 0.44, w * 0.13, h * 0.2));
        // Lamba ışığı
        g.setColor(c(0x3A3A3A));
        g.fillRect((int) (w * 0.53), (int) (h * 0.32), 2, (int) (h * 0.3));
        g.setColor(c(0xF6E7B0));
        g.fill(new Ellipse2D.Double(w * 0.505, h * 0.27, w * 0.06, h * 0.07));
    }

    private void drawEntrance(Graphics2D g, int w, int h, boolean dark) {
        g.setColor(c(0xC9C2B8));
        g.fillRect(0, 0, w, h);
        double vx = w * 0.5;
        double vy = h * 0.45;
        // Sol ve sağ duvarlar
        Path2D left = new Path2D.Double();
        left.moveTo(0, 0);
        left.lineTo(vx - w * 0.16, vy - h * 0.25);
        left.lineTo(vx - w * 0.16, vy + h * 0.25);
        left.lineTo(0, h);
        left.closePath();
        g.setColor(c(0xB3AA9D));
        g.fill(left);
        Path2D right = new Path2D.Double();
        right.moveTo(w, 0);
        right.lineTo(vx + w * 0.16, vy - h * 0.25);
        right.lineTo(vx + w * 0.16, vy + h * 0.25);
        right.lineTo(w, h);
        right.closePath();
        g.setColor(c(0xA89F92));
        g.fill(right);
        // Zemin
        Path2D floor = new Path2D.Double();
        floor.moveTo(0, h);
        floor.lineTo(vx - w * 0.16, vy + h * 0.25);
        floor.lineTo(vx + w * 0.16, vy + h * 0.25);
        floor.lineTo(w, h);
        floor.closePath();
        g.setColor(c(0x6E6259));
        g.fill(floor);
        // Kapı
        g.setColor(c(0x5A3E2B));
        g.fill(new Rectangle2D.Double(vx - w * 0.08, vy - h * 0.2, w * 0.16, h * 0.45));
        g.setColor(c(0xE5C07B));
        g.fill(new Ellipse2D.Double(vx + w * 0.045, vy + h * 0.03, w * 0.015, w * 0.015));
        // Halı
        Path2D rug = new Path2D.Double();
        rug.moveTo(vx - w * 0.2, h * 0.95);
        rug.lineTo(vx - w * 0.1, vy + h * 0.32);
        rug.lineTo(vx + w * 0.1, vy + h * 0.32);
        rug.lineTo(vx + w * 0.2, h * 0.95);
        rug.closePath();
        g.setColor(c(0x7C2D3A));
        g.fill(rug);
        // Askılık
        g.setColor(c(0x3B2F28));
        g.fillRect((int) (w * 0.1), (int) (h * 0.2), (int) (w * 0.012), (int) (h * 0.55));
        g.setColor(c(0x2F4A6B));
        g.fill(new RoundRectangle2D.Double(w * 0.075, h * 0.24, w * 0.06, h * 0.22, 10, 10));
        if (dark) {
            g.setColor(c(0xFFE8A3));
            g.fill(new Ellipse2D.Double(vx - 6, 4, 12, 8));
        }
    }

    private void drawGarden(Graphics2D g, int w, int h, boolean dark) {
        double horizon = h * 0.5;
        g.setPaint(new GradientPaint(0, 0, c(dark ? 0x0B1630 : 0x7EC8F0), 0, (float) horizon, c(dark ? 0x1E2B4F : 0xCDEBFA)));
        g.fill(new Rectangle2D.Double(0, 0, w, horizon));
        if (dark) {
            g.setColor(c(0xF5F3CE));
            g.fill(new Ellipse2D.Double(w * 0.8, h * 0.08, w * 0.05, w * 0.05));
        } else {
            g.setColor(c(0xFFFFFF));
            g.fill(new Ellipse2D.Double(w * 0.15, h * 0.1, w * 0.12, h * 0.07));
            g.fill(new Ellipse2D.Double(w * 0.2, h * 0.07, w * 0.1, h * 0.08));
        }
        // Uzak tepeler
        g.setColor(c(0x4C7A52));
        g.fill(new Ellipse2D.Double(-w * 0.2, horizon - h * 0.12, w * 0.8, h * 0.3));
        g.setColor(c(0x5A8C5E));
        g.fill(new Ellipse2D.Double(w * 0.4, horizon - h * 0.09, w * 0.9, h * 0.28));
        // Çimen
        g.setColor(c(0x5E9E57));
        g.fill(new Rectangle2D.Double(0, horizon, w, h - horizon));
        // Yol
        Path2D path = new Path2D.Double();
        path.moveTo(w * 0.42, horizon);
        path.lineTo(w * 0.5, horizon);
        path.lineTo(w * 0.75, h);
        path.lineTo(w * 0.3, h);
        path.closePath();
        g.setColor(c(0xB9A88A));
        g.fill(path);
        // Çit
        g.setColor(c(0xE8E2D4));
        g.setStroke(new BasicStroke(Math.max(2f, w / 160f)));
        for (int i = 0; i < 9; i++) {
            int x = (int) (w * 0.55 + i * w * 0.05);
            g.drawLine(x, (int) (horizon - h * 0.02), x, (int) (horizon + h * 0.09));
        }
        g.drawLine((int) (w * 0.54), (int) (horizon + h * 0.01), w, (int) (horizon + h * 0.01));
        g.drawLine((int) (w * 0.54), (int) (horizon + h * 0.06), w, (int) (horizon + h * 0.06));
        // Ağaç
        g.setColor(c(0x5B4030));
        g.fill(new Rectangle2D.Double(w * 0.12, h * 0.38, w * 0.03, h * 0.3));
        g.setColor(c(0x2F6B3A));
        g.fill(new Ellipse2D.Double(w * 0.04, h * 0.16, w * 0.19, h * 0.3));
        g.setColor(c(0x3A7F46));
        g.fill(new Ellipse2D.Double(w * 0.08, h * 0.12, w * 0.14, h * 0.22));
        // Bahçe lambası
        g.setColor(c(0x2C2C2C));
        g.fillRect((int) (w * 0.27), (int) (h * 0.5), 3, (int) (h * 0.28));
        g.setColor(c(dark ? 0xFFE08A : 0xDDDDDD));
        g.fill(new Ellipse2D.Double(w * 0.262, h * 0.47, 12, 10));
    }

    private Rectangle2D drawPerson(Graphics2D g, double x, double footY, double scale) {
        double bodyH = 92 * scale;
        double headR = 12 * scale;
        Color body = c(0x1F2937);
        g.setColor(new Color(0, 0, 0, 60));
        g.fill(new Ellipse2D.Double(x - 22 * scale, footY - 5 * scale, 44 * scale, 10 * scale));
        g.setColor(body);
        g.fill(new RoundRectangle2D.Double(x - 15 * scale, footY - bodyH, 30 * scale, bodyH * 0.6, 14 * scale, 14 * scale));
        g.fill(new RoundRectangle2D.Double(x - 13 * scale, footY - bodyH * 0.45, 11 * scale, bodyH * 0.45, 6, 6));
        g.fill(new RoundRectangle2D.Double(x + 2 * scale, footY - bodyH * 0.45, 11 * scale, bodyH * 0.45, 6, 6));
        g.fill(new Ellipse2D.Double(x - headR, footY - bodyH - headR * 2 - 2 * scale, headR * 2, headR * 2));
        double top = footY - bodyH - headR * 2 - 8 * scale;
        return new Rectangle2D.Double(x - 26 * scale, top, 52 * scale, footY - top + 4 * scale);
    }

    private void paintNoSignal(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(0x0A0E18));
        g2.fillRect(0, 0, w, h);
        for (int i = 0; i < (w * h) / 60; i++) {
            int v = random.nextInt(70);
            g2.setColor(new Color(v, v, v + 8));
            g2.fillRect(random.nextInt(Math.max(1, w)), random.nextInt(Math.max(1, h)), 2, 2);
        }
        g2.setColor(new Color(0, 0, 0, 150));
        g2.fillRoundRect(w / 2 - 90, h / 2 - 42, 180, 84, 16, 16);
        VectorIcon.paint(g2, VectorIcon.Kind.CAMERA, w / 2.0 - 14, h / 2.0 - 34, 28, Theme.TEXT_MUTED);
        g2.setFont(Theme.bold(15));
        FontMetrics fm = g2.getFontMetrics();
        String text = "SİNYAL YOK";
        g2.setColor(Theme.TEXT);
        g2.drawString(text, w / 2 - fm.stringWidth(text) / 2, h / 2 + 14);
        g2.setFont(Theme.font(11));
        fm = g2.getFontMetrics();
        String sub = "Kamera kapalı";
        g2.setColor(Theme.TEXT_MUTED);
        g2.drawString(sub, w / 2 - fm.stringWidth(sub) / 2, h / 2 + 31);
    }
}
