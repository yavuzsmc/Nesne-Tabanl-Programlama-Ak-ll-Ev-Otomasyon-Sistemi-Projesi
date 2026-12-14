package akilliev.ui;

import akilliev.Main;
import akilliev.exceptions.SmartHomeException;
import akilliev.model.LogLevel;
import akilliev.service.HomeFactory;
import akilliev.service.HomeListener;
import akilliev.service.LogEntry;
import akilliev.service.SmartHome;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.dialogs.Dialogs;
import akilliev.ui.pages.AutomationPage;
import akilliev.ui.pages.BasePage;
import akilliev.ui.pages.ClimatePage;
import akilliev.ui.pages.DashboardPage;
import akilliev.ui.pages.DevicesPage;
import akilliev.ui.pages.EnergyPage;
import akilliev.ui.pages.LightingPage;
import akilliev.ui.pages.LogPage;
import akilliev.ui.pages.ScenesPage;
import akilliev.ui.pages.SecurityPage;
import akilliev.ui.pages.SettingsPage;
import akilliev.ui.pages.TestPage;

import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.EnumMap;
import java.util.Map;

/**
 * Ana uygulama penceresi. HomeListener arayüzünü uygulayarak (Observer deseni)
 * evdeki her değişiklikte görünen sayfayı günceller.
 */
public class MainFrame extends JFrame implements HomeListener {
    private static final long serialVersionUID = 1L;

    private final AppContext ctx;
    private final Map<PageKey, BasePage> pages = new EnumMap<>(PageKey.class);
    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);
    private final Sidebar sidebar;
    private final TopBar topBar;
    private final AlarmBanner banner;
    private final JPanel toastPanel;
    private PageKey current = PageKey.DASHBOARD;
    private boolean closing;

    public MainFrame(AppContext ctx) {
        super("Akıllı Ev Otomasyon Sistemi");
        this.ctx = ctx;
        ctx.setFrame(this);
        setIconImages(AppLogo.windowIcons());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        sidebar = new Sidebar(ctx, this::showPage, this::logout);
        root.add(sidebar, BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BG);
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        topBar = new TopBar(ctx);
        banner = new AlarmBanner();
        north.add(topBar);
        north.add(banner);
        main.add(north, BorderLayout.NORTH);
        cardPanel.setOpaque(false);
        main.add(cardPanel, BorderLayout.CENTER);
        root.add(main, BorderLayout.CENTER);
        setContentPane(root);

        // Sayfalar (her biri BasePage'den türetilmiş)
        pages.put(PageKey.DASHBOARD, new DashboardPage(ctx));
        pages.put(PageKey.DEVICES, new DevicesPage(ctx));
        pages.put(PageKey.LIGHTING, new LightingPage(ctx));
        pages.put(PageKey.CLIMATE, new ClimatePage(ctx));
        pages.put(PageKey.SECURITY, new SecurityPage(ctx));
        pages.put(PageKey.SCENES, new ScenesPage(ctx));
        pages.put(PageKey.AUTOMATION, new AutomationPage(ctx));
        pages.put(PageKey.ENERGY, new EnergyPage(ctx));
        pages.put(PageKey.LOG, new LogPage(ctx));
        pages.put(PageKey.TESTS, new TestPage(ctx));
        pages.put(PageKey.SETTINGS, new SettingsPage(ctx));
        for (Map.Entry<PageKey, BasePage> e : pages.entrySet()) {
            cardPanel.add(e.getValue(), e.getKey().name());
        }

        // Bildirim (toast) katmanı
        toastPanel = new JPanel();
        toastPanel.setOpaque(false);
        toastPanel.setLayout(new BoxLayout(toastPanel, BoxLayout.Y_AXIS));
        getLayeredPane().add(toastPanel, JLayeredPane.POPUP_LAYER);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                layoutToasts();
            }
        });

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int w = Math.min(1500, screen.width - 40);
        int h = Math.min(930, screen.height - 70);
        setSize(w, h);
        setMinimumSize(new Dimension(Math.min(1150, w), Math.min(680, h)));
        setLocationRelativeTo(null);
        if (screen.width <= 1400) {
            setExtendedState(MAXIMIZED_BOTH);
        }

        ctx.home().addListener(this);
        showPage(PageKey.DASHBOARD);
        onStateChanged();
        ctx.engine().start();
    }

    // ======================================================================== Gezinme

    public void showPage(PageKey key) {
        current = key;
        BasePage page = pages.get(key);
        page.ensureBuilt();
        cards.show(cardPanel, key.name());
        topBar.setPage(key);
        sidebar.setSelected(key);
        page.refreshState();
    }

    public void showRoom(String room) {
        ((DevicesPage) pages.get(PageKey.DEVICES)).selectRoom(room);
        showPage(PageKey.DEVICES);
    }

    // ======================================================================== HomeListener

    @Override
    public void onStateChanged() {
        if (closing) {
            return;
        }
        topBar.refresh();
        banner.refresh();
        sidebar.setAlarm(ctx.home().isAlarmActive());
        pages.get(current).refreshState();
    }

    @Override
    public void onStructureChanged() {
        if (closing) {
            return;
        }
        for (BasePage p : pages.values()) {
            p.markDirty();
        }
        pages.get(current).ensureBuilt();
        onStateChanged();
    }

    @Override
    public void onLogAdded(LogEntry entry) {
        if (closing) {
            return;
        }
        String msg = entry.getMessage();
        boolean important = entry.getLevel() == LogLevel.ALARM || entry.getLevel() == LogLevel.WARNING
                || msg.startsWith("Otomasyon çalıştı") || msg.startsWith("Senaryo çalıştırıldı")
                || msg.startsWith("Yeni cihaz");
        if (important) {
            showToast(entry);
        }
    }

    // ======================================================================== Bildirimler

    private void showToast(LogEntry entry) {
        while (toastPanel.getComponentCount() >= 4) {
            toastPanel.remove(0);
        }
        Toast toast = new Toast(entry);
        toastPanel.add(toast);
        layoutToasts();
        Timer t = new Timer(entry.getLevel() == LogLevel.ALARM ? 8000 : 4500, e -> {
            toastPanel.remove(toast);
            layoutToasts();
        });
        t.setRepeats(false);
        t.start();
    }

    private void layoutToasts() {
        Dimension pref = toastPanel.getPreferredSize();
        int width = 380;
        Rectangle bounds = getLayeredPane().getBounds();
        toastPanel.setBounds(bounds.width - width - 28, bounds.height - pref.height - 18, width, pref.height);
        toastPanel.revalidate();
        toastPanel.repaint();
    }

    /** Sağ üstte birkaç saniye görünen bildirim kartı. */
    private static final class Toast extends JPanel {
        private static final long serialVersionUID = 1L;

        Toast(LogEntry entry) {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(0, 0, 10, 0));
            Color c;
            VectorIcon.Kind icon;
            switch (entry.getLevel()) {
                case ALARM:
                    c = Theme.RED;
                    icon = VectorIcon.Kind.ALERT;
                    break;
                case WARNING:
                    c = Theme.ORANGE;
                    icon = VectorIcon.Kind.ALERT;
                    break;
                case SUCCESS:
                    c = Theme.GREEN;
                    icon = VectorIcon.Kind.CHECK;
                    break;
                default:
                    c = Theme.ACCENT;
                    icon = VectorIcon.Kind.INFO;
                    break;
            }
            RoundedPanel card = new RoundedPanel(new BorderLayout(12, 0), new Color(0x1A2440), 14);
            card.setBorderColor(Theme.alpha(c, 150));
            card.setBorder(new EmptyBorder(12, 14, 12, 14));
            card.add(new JLabel(new VectorIcon(icon, 20, c)), BorderLayout.WEST);
            JPanel texts = new JPanel(new BorderLayout(0, 2));
            texts.setOpaque(false);
            texts.add(Theme.label(entry.getLevel().getDisplayName() + "  •  " + entry.getShortTime(), Theme.semibold(12), c),
                    BorderLayout.NORTH);
            JLabel msg = new JLabel(Dialogs.html(entry.getMessage(), 215));
            msg.setFont(Theme.font(12.5f));
            msg.setForeground(Theme.TEXT);
            texts.add(msg, BorderLayout.CENTER);
            card.add(texts, BorderLayout.CENTER);
            add(card);
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(380, getPreferredSize().height));
        }
    }

    // ======================================================================== Alarm bandı

    /** Alarm çaldığında üst çubuğun altında yanıp sönen kırmızı bant. */
    private final class AlarmBanner extends JPanel {
        private static final long serialVersionUID = 1L;

        private final JLabel text;
        private boolean blink;

        AlarmBanner() {
            super(new BorderLayout(14, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(12, 26, 12, 22));
            text = Theme.label("", Theme.semibold(14), Color.WHITE);
            text.setIcon(new VectorIcon(VectorIcon.Kind.ALERT, 22, Color.WHITE));
            text.setIconTextGap(12);
            add(text, BorderLayout.CENTER);
            ModernButton silence = new ModernButton("Alarmı Sustur", ModernButton.Variant.SECONDARY, VectorIcon.Kind.CLOSE);
            silence.addActionListener(e -> askSilenceAlarm(this, ctx));
            ModernButton go = new ModernButton("Kameraları Gör", ModernButton.Variant.SECONDARY, VectorIcon.Kind.CAMERA);
            go.addActionListener(e -> showPage(PageKey.SECURITY));
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            buttons.setOpaque(false);
            buttons.add(go);
            buttons.add(silence);
            add(buttons, BorderLayout.EAST);
            setVisible(false);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        }

        void refresh() {
            SmartHome home = ctx.home();
            boolean active = home.isAlarmActive();
            if (active != isVisible()) {
                setVisible(active);
                revalidate();
            }
            if (active) {
                blink = !blink;
                text.setText(home.getAlarmMessage());
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Color a = blink ? new Color(0xB91C1C) : new Color(0x7F1D1D);
            g2.setPaint(new GradientPaint(0, 0, a, getWidth(), 0, new Color(0x450A0A)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Alarmı susturmak için PIN sorar. Güvenlik sayfası da bu metodu kullanır. */
    public static void askSilenceAlarm(Component parent, AppContext ctx) {
        String pin = Dialogs.askText(parent, "Alarmı Sustur", "Alarmı susturmak için güvenlik PIN kodunu girin.\n"
                + "(Varsayılan PIN: 1234)", "", true);
        if (pin != null) {
            UiActions.run(parent, () -> ctx.home().silenceAlarm(pin));
        }
    }

    // ======================================================================== Oturum / çıkış

    private boolean saveQuietly() {
        try {
            ctx.store().save(ctx.home());
            return true;
        } catch (SmartHomeException e) {
            return Dialogs.confirm(this, "Kayıt Hatası", e.getMessage() + "\nYine de devam edilsin mi?", "Devam Et", true);
        }
    }

    private void shutdown() {
        closing = true;
        ctx.engine().stop();
        ctx.home().removeListener(this);
        dispose();
    }

    public void logout() {
        if (!Dialogs.confirm(this, "Oturumu Kapat", "Oturum kapatılacak ve giriş ekranına dönülecek.", "Çıkış Yap", false)) {
            return;
        }
        ctx.home().log(LogLevel.INFO, ctx.user().getDisplayName() + " oturumu kapattı.");
        if (saveQuietly()) {
            shutdown();
            ctx.home().setCurrentUser(null);
            Main.showLogin(ctx.home(), ctx.store(), null);
        }
    }

    public void exitApplication() {
        ctx.home().log(LogLevel.INFO, "Uygulama kapatıldı.");
        if (saveQuietly()) {
            shutdown();
            System.exit(0);
        }
    }

    public void resetToDefaults() {
        shutdown();
        ctx.store().deleteSavedData();
        SmartHome fresh = HomeFactory.createDefaultHome();
        String notice = "Sistem varsayılan ayarlara döndürüldü.";
        try {
            ctx.store().save(fresh);
        } catch (SmartHomeException e) {
            notice += " (Kayıt uyarısı: " + e.getMessage() + ")";
        }
        Main.showLogin(fresh, ctx.store(), notice);
    }
}
