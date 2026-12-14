package akilliev.ui.components;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Kod ile çizilen (vektörel) ikonlar. Harici resim dosyası gerekmez, her boyutta keskin görünür.
 * Tüm ikonlar 24x24'lük bir koordinat sisteminde çizilip istenen boyuta ölçeklenir.
 */
public class VectorIcon implements Icon {

    /** Desteklenen ikon türleri. */
    public enum Kind {
        HOME, GRID, BULB, THERMO, SHIELD, CAMERA, LOCK, UNLOCK, CURTAIN, PLUG, SMOKE, MOTION, VACUUM,
        SCENE, AUTOMATION, BOLT, LIST, TEST, CHECK, SETTINGS, PLUS, MINUS, TRASH, POWER, USER, LOGOUT,
        EDIT, PLAY, PAUSE, SUN, MOON, ALERT, ROOM, CLOSE, SEARCH, SNAPSHOT, EXPAND, DROP, FILM, CLOCK,
        SAVE, FOLDER, BATTERY, WIND, AWAY, EYE, REFRESH, INFO
    }

    private final Kind kind;
    private final int size;
    private final Color color;
    private final float strokeWidth;

    public VectorIcon(Kind kind, int size, Color color) {
        this(kind, size, color, 1.8f);
    }

    public VectorIcon(Kind kind, int size, Color color, float strokeWidth) {
        this.kind = kind;
        this.size = size;
        this.color = color;
        this.strokeWidth = strokeWidth;
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        paint((Graphics2D) g, kind, x, y, size, color, strokeWidth);
    }

    /** İkonu doğrudan bir Graphics2D üzerine çizer. */
    public static void paint(Graphics2D g, Kind kind, double x, double y, double size, Color color) {
        paint(g, kind, x, y, size, color, 1.8f);
    }

    public static void paint(Graphics2D g, Kind kind, double x, double y, double size, Color color, float strokeWidth) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        double s = size / 24.0;
        g2.scale(s, s);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        draw(g2, kind);
        g2.dispose();
    }

    private static void draw(Graphics2D g, Kind kind) {
        Path2D p = new Path2D.Double();
        switch (kind) {
            case HOME:
                p.moveTo(3, 11);
                p.lineTo(12, 3.5);
                p.lineTo(21, 11);
                p.moveTo(5.5, 9.5);
                p.lineTo(5.5, 20);
                p.lineTo(18.5, 20);
                p.lineTo(18.5, 9.5);
                g.draw(p);
                g.draw(new RoundRectangle2D.Double(10, 14, 4, 6, 1, 1));
                break;
            case GRID:
                g.draw(new RoundRectangle2D.Double(4, 4, 7, 7, 2, 2));
                g.draw(new RoundRectangle2D.Double(13, 4, 7, 7, 2, 2));
                g.draw(new RoundRectangle2D.Double(4, 13, 7, 7, 2, 2));
                g.draw(new RoundRectangle2D.Double(13, 13, 7, 7, 2, 2));
                break;
            case BULB:
                p.moveTo(9, 17);
                p.curveTo(9, 14, 5.5, 12.5, 5.5, 9);
                p.curveTo(5.5, 5.4, 8.4, 2.8, 12, 2.8);
                p.curveTo(15.6, 2.8, 18.5, 5.4, 18.5, 9);
                p.curveTo(18.5, 12.5, 15, 14, 15, 17);
                p.closePath();
                g.draw(p);
                g.draw(new Line2D.Double(9.5, 20, 14.5, 20));
                g.draw(new Line2D.Double(10.5, 22, 13.5, 22));
                break;
            case THERMO:
                Area t = new Area(new RoundRectangle2D.Double(9.5, 2.5, 5, 13, 5, 5));
                t.add(new Area(new Ellipse2D.Double(7, 12.5, 10, 10)));
                g.draw(t);
                g.fill(new Ellipse2D.Double(10, 15.5, 4, 4));
                g.draw(new Line2D.Double(12, 8, 12, 15));
                break;
            case SHIELD:
                p.moveTo(12, 2.8);
                p.lineTo(19.5, 5.8);
                p.lineTo(19.5, 11);
                p.curveTo(19.5, 16, 16, 19.6, 12, 21.2);
                p.curveTo(8, 19.6, 4.5, 16, 4.5, 11);
                p.lineTo(4.5, 5.8);
                p.closePath();
                g.draw(p);
                break;
            case CAMERA:
                g.draw(new RoundRectangle2D.Double(2.5, 7, 13.5, 10, 3, 3));
                p.moveTo(16, 10.5);
                p.lineTo(21.5, 7.5);
                p.lineTo(21.5, 16.5);
                p.lineTo(16, 13.5);
                g.draw(p);
                g.fill(new Ellipse2D.Double(5, 9.5, 2.4, 2.4));
                break;
            case LOCK:
                g.draw(new RoundRectangle2D.Double(5, 10.5, 14, 10.5, 3, 3));
                p.moveTo(8, 10.5);
                p.lineTo(8, 7.5);
                p.curveTo(8, 5, 9.8, 3, 12, 3);
                p.curveTo(14.2, 3, 16, 5, 16, 7.5);
                p.lineTo(16, 10.5);
                g.draw(p);
                g.fill(new Ellipse2D.Double(10.8, 14.2, 2.4, 2.4));
                break;
            case UNLOCK:
                g.draw(new RoundRectangle2D.Double(5, 10.5, 14, 10.5, 3, 3));
                p.moveTo(8, 10.5);
                p.lineTo(8, 7.5);
                p.curveTo(8, 5, 9.8, 3, 12, 3);
                p.curveTo(14, 3, 15.6, 4.5, 15.9, 6.5);
                g.draw(p);
                g.fill(new Ellipse2D.Double(10.8, 14.2, 2.4, 2.4));
                break;
            case CURTAIN:
                g.draw(new Line2D.Double(2.5, 3.5, 21.5, 3.5));
                p.moveTo(4.5, 3.5);
                p.curveTo(4.5, 10, 6, 15, 4, 20.5);
                p.lineTo(9.5, 20.5);
                p.curveTo(8, 14, 10, 9, 10, 3.5);
                p.moveTo(19.5, 3.5);
                p.curveTo(19.5, 10, 18, 15, 20, 20.5);
                p.lineTo(14.5, 20.5);
                p.curveTo(16, 14, 14, 9, 14, 3.5);
                g.draw(p);
                break;
            case PLUG:
                g.draw(new Line2D.Double(9, 2.5, 9, 7));
                g.draw(new Line2D.Double(15, 2.5, 15, 7));
                p.moveTo(6, 7);
                p.lineTo(18, 7);
                p.lineTo(18, 11);
                p.curveTo(18, 14.5, 15.5, 16.5, 12, 16.5);
                p.curveTo(8.5, 16.5, 6, 14.5, 6, 11);
                p.closePath();
                g.draw(p);
                g.draw(new Line2D.Double(12, 16.5, 12, 21.5));
                break;
            case SMOKE:
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Ellipse2D.Double(8.5, 8.5, 7, 7));
                g.fill(new Ellipse2D.Double(11, 11, 2, 2));
                break;
            case MOTION:
                g.fill(new Ellipse2D.Double(11.5, 2.5, 4, 4));
                p.moveTo(13, 8);
                p.lineTo(11, 13.5);
                p.lineTo(13.5, 16.5);
                p.lineTo(13.5, 21);
                p.moveTo(11, 13.5);
                p.lineTo(8, 21);
                p.moveTo(7.5, 11);
                p.lineTo(10.5, 8.5);
                p.lineTo(13, 8);
                p.lineTo(15.5, 11.5);
                p.lineTo(18, 12);
                g.draw(p);
                break;
            case VACUUM:
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                g.draw(new Line2D.Double(8.5, 5.8, 15.5, 5.8));
                break;
            case SCENE:
                p.moveTo(10, 3);
                p.quadTo(11, 9, 17, 10);
                p.quadTo(11, 11, 10, 17);
                p.quadTo(9, 11, 3, 10);
                p.quadTo(9, 9, 10, 3);
                p.closePath();
                g.draw(p);
                Path2D small = new Path2D.Double();
                small.moveTo(18, 14);
                small.quadTo(18.5, 17, 21, 17.5);
                small.quadTo(18.5, 18, 18, 21);
                small.quadTo(17.5, 18, 15, 17.5);
                small.quadTo(17.5, 17, 18, 14);
                g.draw(small);
                break;
            case AUTOMATION:
                g.draw(new Ellipse2D.Double(3, 3, 6, 6));
                g.draw(new Ellipse2D.Double(15, 15, 6, 6));
                p.moveTo(9, 6);
                p.lineTo(15, 6);
                p.curveTo(18, 6, 18, 6, 18, 9);
                p.lineTo(18, 15);
                p.moveTo(15, 18);
                p.lineTo(9, 18);
                p.curveTo(6, 18, 6, 18, 6, 15);
                p.lineTo(6, 9);
                g.draw(p);
                break;
            case BOLT:
                p.moveTo(13.5, 2.5);
                p.lineTo(5, 13.5);
                p.lineTo(11.5, 13.5);
                p.lineTo(10.5, 21.5);
                p.lineTo(19, 10.5);
                p.lineTo(12.5, 10.5);
                p.closePath();
                g.draw(p);
                break;
            case LIST:
                g.draw(new Line2D.Double(9, 6, 20, 6));
                g.draw(new Line2D.Double(9, 12, 20, 12));
                g.draw(new Line2D.Double(9, 18, 20, 18));
                g.fill(new Ellipse2D.Double(3.8, 4.8, 2.4, 2.4));
                g.fill(new Ellipse2D.Double(3.8, 10.8, 2.4, 2.4));
                g.fill(new Ellipse2D.Double(3.8, 16.8, 2.4, 2.4));
                break;
            case TEST:
                p.moveTo(9, 3);
                p.lineTo(9, 9.5);
                p.lineTo(4, 18.5);
                p.curveTo(3.3, 19.8, 4.2, 21, 5.6, 21);
                p.lineTo(18.4, 21);
                p.curveTo(19.8, 21, 20.7, 19.8, 20, 18.5);
                p.lineTo(15, 9.5);
                p.lineTo(15, 3);
                g.draw(p);
                g.draw(new Line2D.Double(7.5, 3, 16.5, 3));
                g.draw(new Line2D.Double(6.5, 15, 17.5, 15));
                break;
            case CHECK:
                p.moveTo(4.5, 12.5);
                p.lineTo(9.5, 17.5);
                p.lineTo(19.5, 6.5);
                g.draw(p);
                break;
            case SETTINGS:
                g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    g.draw(new Line2D.Double(12 + Math.cos(a) * 6.5, 12 + Math.sin(a) * 6.5,
                            12 + Math.cos(a) * 9, 12 + Math.sin(a) * 9));
                }
                g.draw(new Ellipse2D.Double(5.5, 5.5, 13, 13));
                break;
            case PLUS:
                g.draw(new Line2D.Double(12, 5, 12, 19));
                g.draw(new Line2D.Double(5, 12, 19, 12));
                break;
            case MINUS:
                g.draw(new Line2D.Double(5, 12, 19, 12));
                break;
            case TRASH:
                g.draw(new Line2D.Double(4, 6.5, 20, 6.5));
                p.moveTo(9, 6.5);
                p.lineTo(9, 4);
                p.lineTo(15, 4);
                p.lineTo(15, 6.5);
                p.moveTo(6, 6.5);
                p.lineTo(7, 20.5);
                p.lineTo(17, 20.5);
                p.lineTo(18, 6.5);
                g.draw(p);
                g.draw(new Line2D.Double(10, 10.5, 10, 16.5));
                g.draw(new Line2D.Double(14, 10.5, 14, 16.5));
                break;
            case POWER:
                g.draw(new Arc2D.Double(4.5, 4.5, 15, 15, 125, 290, Arc2D.OPEN));
                g.draw(new Line2D.Double(12, 2.5, 12, 11));
                break;
            case USER:
                g.draw(new Ellipse2D.Double(8, 3, 8, 8));
                g.draw(new Arc2D.Double(4, 13.5, 16, 14, 0, 180, Arc2D.OPEN));
                break;
            case LOGOUT:
                p.moveTo(10, 4);
                p.lineTo(5, 4);
                p.lineTo(5, 20);
                p.lineTo(10, 20);
                g.draw(p);
                g.draw(new Line2D.Double(9.5, 12, 20, 12));
                Path2D arrow = new Path2D.Double();
                arrow.moveTo(16, 8);
                arrow.lineTo(20, 12);
                arrow.lineTo(16, 16);
                g.draw(arrow);
                break;
            case AWAY:
                p.moveTo(14, 4);
                p.lineTo(19, 4);
                p.lineTo(19, 20);
                p.lineTo(14, 20);
                g.draw(p);
                g.draw(new Line2D.Double(4, 12, 14.5, 12));
                Path2D a2 = new Path2D.Double();
                a2.moveTo(8, 8);
                a2.lineTo(4, 12);
                a2.lineTo(8, 16);
                g.draw(a2);
                break;
            case EDIT:
                p.moveTo(4, 20);
                p.lineTo(5, 15.5);
                p.lineTo(15.5, 5);
                p.lineTo(19, 8.5);
                p.lineTo(8.5, 19);
                p.closePath();
                g.draw(p);
                g.draw(new Line2D.Double(13.5, 7, 17, 10.5));
                break;
            case PLAY:
                p.moveTo(7, 4.5);
                p.lineTo(19, 12);
                p.lineTo(7, 19.5);
                p.closePath();
                g.draw(p);
                break;
            case PAUSE:
                g.draw(new Line2D.Double(9, 5, 9, 19));
                g.draw(new Line2D.Double(15, 5, 15, 19));
                break;
            case SUN:
                g.draw(new Ellipse2D.Double(7.5, 7.5, 9, 9));
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    g.draw(new Line2D.Double(12 + Math.cos(a) * 7.5, 12 + Math.sin(a) * 7.5,
                            12 + Math.cos(a) * 9.8, 12 + Math.sin(a) * 9.8));
                }
                break;
            case MOON:
                Area moon = new Area(new Ellipse2D.Double(3.5, 3.5, 17, 17));
                moon.subtract(new Area(new Ellipse2D.Double(9, 0.5, 15, 15)));
                g.draw(moon);
                break;
            case ALERT:
                p.moveTo(12, 3);
                p.lineTo(21.5, 20);
                p.lineTo(2.5, 20);
                p.closePath();
                g.draw(p);
                g.draw(new Line2D.Double(12, 9.5, 12, 14));
                g.fill(new Ellipse2D.Double(10.9, 16, 2.2, 2.2));
                break;
            case ROOM:
                g.draw(new RoundRectangle2D.Double(6, 3, 12, 18, 2, 2));
                g.fill(new Ellipse2D.Double(14, 11, 2.2, 2.2));
                break;
            case CLOSE:
                g.draw(new Line2D.Double(6, 6, 18, 18));
                g.draw(new Line2D.Double(18, 6, 6, 18));
                break;
            case SEARCH:
                g.draw(new Ellipse2D.Double(4, 4, 12, 12));
                g.draw(new Line2D.Double(14.5, 14.5, 20, 20));
                break;
            case SNAPSHOT:
                p.moveTo(3, 8);
                p.lineTo(7, 8);
                p.lineTo(9, 5);
                p.lineTo(15, 5);
                p.lineTo(17, 8);
                p.lineTo(21, 8);
                p.lineTo(21, 19.5);
                p.lineTo(3, 19.5);
                p.closePath();
                g.draw(p);
                g.draw(new Ellipse2D.Double(8.5, 9.5, 7, 7));
                break;
            case EXPAND:
                p.moveTo(4, 9);
                p.lineTo(4, 4);
                p.lineTo(9, 4);
                p.moveTo(15, 4);
                p.lineTo(20, 4);
                p.lineTo(20, 9);
                p.moveTo(20, 15);
                p.lineTo(20, 20);
                p.lineTo(15, 20);
                p.moveTo(9, 20);
                p.lineTo(4, 20);
                p.lineTo(4, 15);
                g.draw(p);
                break;
            case DROP:
                p.moveTo(12, 3);
                p.curveTo(12, 3, 5.5, 10, 5.5, 14.5);
                p.curveTo(5.5, 18.5, 8.5, 21, 12, 21);
                p.curveTo(15.5, 21, 18.5, 18.5, 18.5, 14.5);
                p.curveTo(18.5, 10, 12, 3, 12, 3);
                p.closePath();
                g.draw(p);
                break;
            case FILM:
                g.draw(new RoundRectangle2D.Double(3, 5, 18, 14, 3, 3));
                g.draw(new Line2D.Double(7.5, 5, 7.5, 19));
                g.draw(new Line2D.Double(16.5, 5, 16.5, 19));
                g.draw(new Line2D.Double(3, 12, 7.5, 12));
                g.draw(new Line2D.Double(16.5, 12, 21, 12));
                break;
            case CLOCK:
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                p.moveTo(12, 7);
                p.lineTo(12, 12);
                p.lineTo(15.5, 14);
                g.draw(p);
                break;
            case SAVE:
                p.moveTo(4, 4);
                p.lineTo(16.5, 4);
                p.lineTo(20, 7.5);
                p.lineTo(20, 20);
                p.lineTo(4, 20);
                p.closePath();
                g.draw(p);
                g.draw(new Rectangle2D.Double(8, 4, 7, 5));
                g.draw(new Rectangle2D.Double(7.5, 13, 9, 7));
                break;
            case FOLDER:
                p.moveTo(3, 6);
                p.lineTo(9, 6);
                p.lineTo(11, 8.5);
                p.lineTo(21, 8.5);
                p.lineTo(21, 19);
                p.lineTo(3, 19);
                p.closePath();
                g.draw(p);
                break;
            case BATTERY:
                g.draw(new RoundRectangle2D.Double(3, 7.5, 16, 9, 2.5, 2.5));
                g.fill(new RoundRectangle2D.Double(19.5, 10, 2, 4, 1, 1));
                g.fill(new RoundRectangle2D.Double(5, 9.5, 7, 5, 1, 1));
                break;
            case WIND:
                p.moveTo(3, 9);
                p.lineTo(14, 9);
                p.curveTo(17, 9, 17, 4.5, 14, 4.5);
                p.moveTo(3, 13);
                p.lineTo(18, 13);
                p.curveTo(21.5, 13, 21.5, 18.5, 18, 18.5);
                p.moveTo(3, 17);
                p.lineTo(10, 17);
                g.draw(p);
                break;
            case EYE:
                p.moveTo(2.5, 12);
                p.curveTo(5, 7, 8.5, 5, 12, 5);
                p.curveTo(15.5, 5, 19, 7, 21.5, 12);
                p.curveTo(19, 17, 15.5, 19, 12, 19);
                p.curveTo(8.5, 19, 5, 17, 2.5, 12);
                p.closePath();
                g.draw(p);
                g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                break;
            case REFRESH:
                g.draw(new Arc2D.Double(4, 4, 16, 16, 60, 280, Arc2D.OPEN));
                Path2D r = new Path2D.Double();
                r.moveTo(16, 3);
                r.lineTo(16.2, 6.6);
                r.lineTo(12.6, 6.9);
                g.draw(r);
                break;
            case INFO:
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Line2D.Double(12, 11, 12, 16.5));
                g.fill(new Ellipse2D.Double(10.9, 6.8, 2.2, 2.2));
                break;
            default:
                g.draw(new Ellipse2D.Double(4, 4, 16, 16));
                break;
        }
    }
}
