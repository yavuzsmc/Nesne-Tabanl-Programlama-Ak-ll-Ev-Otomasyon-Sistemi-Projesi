package akilliev.ui;

import akilliev.ui.components.ModernButton;
import akilliev.ui.components.VectorIcon;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/** Sol menü: logo, sayfa bağlantıları, oturum açan kullanıcı ve çıkış butonu. */
public class Sidebar extends JPanel {
    private static final long serialVersionUID = 1L;

    private final Map<PageKey, NavItem> items = new EnumMap<>(PageKey.class);
    private PageKey selected = PageKey.DASHBOARD;
    private boolean alarm;

    public Sidebar(AppContext ctx, Consumer<PageKey> onSelect, Runnable onLogout) {
        super(new BorderLayout());
        setBackground(Theme.SIDEBAR);
        setPreferredSize(new Dimension(236, 10));
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));

        // Logo
        JPanel logo = new JPanel(new BorderLayout(12, 0)) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
            }
        };
        logo.setOpaque(false);
        logo.setBorder(new EmptyBorder(22, 20, 22, 16));
        logo.add(new AppLogo(40), BorderLayout.WEST);
        JPanel logoText = new JPanel(new java.awt.GridLayout(2, 1));
        logoText.setOpaque(false);
        logoText.add(Theme.label("AkıllıEv", Theme.bold(18), Theme.TEXT));
        logoText.add(Theme.label("Otomasyon Paneli", Theme.font(12), Theme.TEXT_DIM));
        logo.add(logoText, BorderLayout.CENTER);
        add(logo, BorderLayout.NORTH);

        // Menü
        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(new EmptyBorder(0, 12, 0, 12));
        nav.add(section("KONTROL"));
        for (PageKey k : new PageKey[]{PageKey.DASHBOARD, PageKey.DEVICES, PageKey.LIGHTING, PageKey.CLIMATE,
                PageKey.SECURITY, PageKey.SCENES, PageKey.AUTOMATION, PageKey.ENERGY}) {
            nav.add(item(k, onSelect));
        }
        nav.add(Box.createVerticalStrut(10));
        nav.add(section("SİSTEM"));
        for (PageKey k : new PageKey[]{PageKey.LOG, PageKey.TESTS, PageKey.SETTINGS}) {
            nav.add(item(k, onSelect));
        }
        add(Theme.scroll(nav), BorderLayout.CENTER);

        // Kullanıcı
        JPanel user = new JPanel(new BorderLayout(10, 0));
        user.setOpaque(false);
        user.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER), new EmptyBorder(14, 16, 16, 12)));
        user.add(new Avatar(ctx.user().getDisplayName()), BorderLayout.WEST);
        JPanel names = new JPanel(new java.awt.GridLayout(2, 1));
        names.setOpaque(false);
        names.add(Theme.label(ctx.user().getDisplayName(), Theme.semibold(13), Theme.TEXT));
        names.add(Theme.label(ctx.user().getRoleName(), Theme.font(11.5f), Theme.TEXT_DIM));
        user.add(names, BorderLayout.CENTER);
        ModernButton logout = new ModernButton("", ModernButton.Variant.GHOST, VectorIcon.Kind.LOGOUT);
        logout.setToolTipText("Oturumu kapat");
        logout.setBorder(new EmptyBorder(7, 8, 7, 8));
        logout.addActionListener(e -> onLogout.run());
        user.add(logout, BorderLayout.EAST);
        add(user, BorderLayout.SOUTH);
    }

    private JComponent section(String text) {
        JLabel l = Theme.label(text, Theme.semibold(11), Theme.TEXT_DIM);
        l.setBorder(new EmptyBorder(8, 12, 8, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private JComponent item(PageKey key, Consumer<PageKey> onSelect) {
        NavItem item = new NavItem(key, onSelect);
        items.put(key, item);
        return item;
    }

    public void setSelected(PageKey key) {
        this.selected = key;
        repaint();
        for (NavItem i : items.values()) {
            i.repaint();
        }
    }

    public void setAlarm(boolean alarm) {
        if (this.alarm != alarm) {
            this.alarm = alarm;
            NavItem sec = items.get(PageKey.SECURITY);
            if (sec != null) {
                sec.repaint();
            }
        }
    }

    /** Menü satırı. */
    private final class NavItem extends JComponent {
        private static final long serialVersionUID = 1L;

        private final PageKey key;
        private boolean hover;

        NavItem(PageKey key, Consumer<PageKey> onSelect) {
            this.key = key;
            setAlignmentX(LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(200, 42));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    onSelect.accept(NavItem.this.key);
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

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            boolean sel = key == selected;
            if (sel) {
                g2.setColor(Theme.alpha(Theme.ACCENT, 38));
                g2.fillRoundRect(0, 3, getWidth(), getHeight() - 6, 12, 12);
                g2.setColor(Theme.ACCENT);
                g2.fillRoundRect(0, 12, 3, getHeight() - 24, 3, 3);
            } else if (hover) {
                g2.setColor(new Color(0x18213A));
                g2.fillRoundRect(0, 3, getWidth(), getHeight() - 6, 12, 12);
            }
            Color fg = sel ? Theme.TEXT : (hover ? Theme.TEXT : Theme.TEXT_MUTED);
            VectorIcon.paint(g2, key.getIcon(), 14, getHeight() / 2.0 - 9, 18, sel ? Theme.ACCENT : fg);
            g2.setFont(sel ? Theme.semibold(13.5f) : Theme.font(13.5f));
            g2.setColor(fg);
            g2.drawString(key.getTitle(), 44, getHeight() / 2 + 5);
            if (key == PageKey.SECURITY && alarm) {
                g2.setColor(Theme.RED);
                g2.fillOval(getWidth() - 20, getHeight() / 2 - 5, 10, 10);
            }
            g2.dispose();
        }
    }

    /** Kullanıcının baş harfiyle yuvarlak avatar. */
    private static final class Avatar extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String initial;

        Avatar(String name) {
            this.initial = name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            setPreferredSize(new Dimension(38, 38));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            int y = (getHeight() - 38) / 2;
            g2.setPaint(new java.awt.GradientPaint(0, y, Theme.ACCENT, 38, y + 38, Theme.PURPLE));
            g2.fillOval(0, y, 38, 38);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.bold(16));
            int w = g2.getFontMetrics().stringWidth(initial);
            g2.drawString(initial, 19 - w / 2, y + 25);
            g2.dispose();
        }
    }
}
