package akilliev.ui;

import akilliev.model.SecurityMode;
import akilliev.service.SimulationEngine;
import akilliev.service.SmartHome;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.VectorIcon;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Üst çubuk: sayfa başlığı, simülasyon saati, hava durumu, güvenlik modu ve hız kontrolü. */
public class TopBar extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("d MMMM EEEE  •  HH:mm:ss",
            Locale.forLanguageTag("tr-TR"));

    private final AppContext ctx;
    private final JLabel title;
    private final JLabel subtitle;
    private final InfoChip clock;
    private final InfoChip weather;
    private final InfoChip security;
    private final JComboBox<SimulationEngine.Speed> speed;
    private final ModernButton pause;
    private boolean updating;

    public TopBar(AppContext ctx) {
        super(new BorderLayout(20, 0));
        this.ctx = ctx;
        setBackground(Theme.BG);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                new EmptyBorder(14, 26, 14, 22)));

        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        title = Theme.label("", Theme.bold(21), Theme.TEXT);
        subtitle = Theme.label("", Theme.font(12.5f), Theme.TEXT_DIM);
        titles.add(title);
        titles.add(subtitle);
        add(titles, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        clock = new InfoChip(VectorIcon.Kind.CLOCK, Theme.PURPLE);
        clock.setToolTipText("Simülasyon saati (otomasyon kuralları bu saate göre çalışır)");
        weather = new InfoChip(VectorIcon.Kind.SUN, Theme.CYAN);
        weather.setToolTipText("Dış hava sıcaklığı");
        security = new InfoChip(VectorIcon.Kind.SHIELD, Theme.GREEN);
        security.setToolTipText("Güvenlik modu — değiştirmek için tıklayın");
        security.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        security.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                ctx.navigate(PageKey.SECURITY);
            }
        });
        speed = Theme.combo(SimulationEngine.Speed.values());
        speed.setPreferredSize(new Dimension(196, 36));
        speed.setToolTipText("Simülasyon hızı");
        speed.setSelectedItem(ctx.engine().getSpeed());
        speed.addActionListener(e -> {
            if (!updating) {
                ctx.engine().setSpeed((SimulationEngine.Speed) speed.getSelectedItem());
            }
        });
        pause = new ModernButton("", ModernButton.Variant.SECONDARY, VectorIcon.Kind.PAUSE);
        pause.setToolTipText("Simülasyonu duraklat / devam ettir");
        pause.addActionListener(e -> ctx.engine().setPaused(!ctx.engine().isPaused()));
        right.add(clock);
        right.add(weather);
        right.add(security);
        right.add(speed);
        right.add(pause);
        add(right, BorderLayout.EAST);
    }

    public void setPage(PageKey key) {
        title.setText(key.getTitle());
        subtitle.setText(key.getSubtitle());
    }

    public void refresh() {
        SmartHome home = ctx.home();
        clock.setText(ctx.engine().getDisplayTime().format(CLOCK));
        int hour = home.getSimTime().getHour();
        boolean night = hour < 7 || hour >= 18;
        weather.setIcon(night ? VectorIcon.Kind.MOON : VectorIcon.Kind.SUN);
        weather.setText(String.format("Dışarı %.1f°C", home.getOutdoorTemperature()));
        if (home.isAlarmActive()) {
            security.setIcon(VectorIcon.Kind.ALERT);
            security.setColor(Theme.RED);
            security.setText("ALARM");
        } else {
            SecurityMode mode = home.getSecurityMode();
            security.setIcon(mode == SecurityMode.DEVRE_DISI ? VectorIcon.Kind.UNLOCK : VectorIcon.Kind.SHIELD);
            security.setColor(mode == SecurityMode.DEVRE_DISI ? Theme.TEXT_MUTED : Theme.GREEN);
            security.setText(mode.getDisplayName());
        }
        updating = true;
        speed.setSelectedItem(ctx.engine().getSpeed());
        updating = false;
        boolean paused = ctx.engine().isPaused();
        pause.setIconKind(paused ? VectorIcon.Kind.PLAY : VectorIcon.Kind.PAUSE);
        pause.setVariant(paused ? ModernButton.Variant.WARNING : ModernButton.Variant.SECONDARY);
    }

    /** İkon + metin içeren yuvarlak bilgi kutucuğu. */
    private static final class InfoChip extends JComponent {
        private static final long serialVersionUID = 1L;

        private VectorIcon.Kind icon;
        private Color color;
        private String text = "";

        InfoChip(VectorIcon.Kind icon, Color color) {
            this.icon = icon;
            this.color = color;
            setFont(Theme.semibold(12.5f));
        }

        void setText(String text) {
            if (!text.equals(this.text)) {
                boolean resize = text.length() != this.text.length();
                this.text = text;
                if (resize) {
                    revalidate();
                }
                repaint();
            }
        }

        void setIcon(VectorIcon.Kind icon) {
            this.icon = icon;
            repaint();
        }

        void setColor(Color color) {
            this.color = color;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(text) + 46, 36);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            g2.setColor(Theme.CARD);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.setColor(Theme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            VectorIcon.paint(g2, icon, 12, getHeight() / 2.0 - 8, 16, color);
            g2.setFont(getFont());
            g2.setColor(Theme.TEXT);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, 36, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
