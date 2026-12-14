package akilliev.ui;

import akilliev.exceptions.AuthenticationException;
import akilliev.exceptions.InvalidValueException;
import akilliev.model.users.User;
import akilliev.service.DataStore;
import akilliev.service.SimulationEngine;
import akilliev.service.SmartHome;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.VectorIcon;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;

/**
 * Giriş ekranı. Hatalı kullanıcı adı/şifre girişleri try-catch ile yakalanır;
 * 3 hatalı denemeden sonra giriş 15 saniye kilitlenir.
 */
public class LoginFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private static final int MAX_ATTEMPTS = 3;
    private static final int LOCK_SECONDS = 15;

    private final SmartHome home;
    private final DataStore store;
    private final JTextField username;
    private final JPasswordField password;
    private final JLabel error;
    private final ModernButton loginButton;
    private int failedAttempts;
    private int lockSecondsLeft;
    private Point dragStart;

    public LoginFrame(SmartHome home, DataStore store, String notice) {
        super("Akıllı Ev — Giriş");
        this.home = home;
        this.store = store;
        setUndecorated(true);
        setIconImages(AppLogo.windowIcons());
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(Theme.BG);
        root.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));
        root.add(new ArtPanel());

        // ---------------- Form tarafı
        JPanel formSide = new JPanel(new BorderLayout());
        formSide.setBackground(Theme.BG);
        JPanel closeRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        closeRow.setOpaque(false);
        ModernButton close = new ModernButton("", ModernButton.Variant.GHOST, VectorIcon.Kind.CLOSE);
        close.setToolTipText("Kapat");
        close.addActionListener(e -> System.exit(0));
        closeRow.add(close);
        formSide.add(closeRow, BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(0, 56, 30, 56));
        form.add(left(Theme.label("Hoş geldiniz", Theme.bold(28), Theme.TEXT)));
        form.add(Box.createVerticalStrut(6));
        form.add(left(Theme.label("Evinizi yönetmek için giriş yapın", Theme.font(14), Theme.TEXT_MUTED)));
        form.add(Box.createVerticalStrut(28));

        form.add(left(Theme.label("Kullanıcı adı", Theme.semibold(12.5f), Theme.TEXT_MUTED)));
        form.add(Box.createVerticalStrut(6));
        username = Theme.textField(20);
        username.setText("admin");
        form.add(full(username, 42));
        form.add(Box.createVerticalStrut(14));
        form.add(left(Theme.label("Şifre", Theme.semibold(12.5f), Theme.TEXT_MUTED)));
        form.add(Box.createVerticalStrut(6));
        password = Theme.passwordField(20);
        form.add(full(password, 42));
        form.add(Box.createVerticalStrut(10));
        error = Theme.label(" ", Theme.semibold(12.5f), Theme.RED);
        if (notice != null) {
            error.setText(akilliev.ui.dialogs.Dialogs.html(notice, 270));
            error.setForeground(Theme.ORANGE);
        }
        form.add(left(error));
        form.add(Box.createVerticalStrut(12));
        loginButton = new ModernButton("Giriş Yap", ModernButton.Variant.PRIMARY, VectorIcon.Kind.LOGOUT);
        loginButton.setFont(Theme.semibold(14));
        form.add(full(loginButton, 46));
        form.add(Box.createVerticalStrut(26));

        // Demo hesaplar
        RoundedPanel demo = new RoundedPanel(new BorderLayout(0, 8), Theme.CARD, 14);
        demo.setBorder(new EmptyBorder(12, 14, 12, 14));
        demo.add(Theme.label("Demo hesaplar (tıklayarak doldurun)", Theme.semibold(12), Theme.TEXT_MUTED), BorderLayout.NORTH);
        JPanel accounts = new JPanel(new GridLayout(3, 1, 0, 4));
        accounts.setOpaque(false);
        accounts.add(account("Yönetici", "admin", "1234", Theme.ACCENT));
        accounts.add(account("Aile Üyesi", "aile", "1111", Theme.GREEN));
        accounts.add(account("Misafir (kısıtlı)", "misafir", "0000", Theme.ORANGE));
        demo.add(accounts, BorderLayout.CENTER);
        form.add(full(demo, 140));
        formSide.add(form, BorderLayout.CENTER);
        root.add(formSide);
        setContentPane(root);

        loginButton.addActionListener(e -> attemptLogin());
        password.addActionListener(e -> attemptLogin());
        username.addActionListener(e -> password.requestFocusInWindow());
        getRootPane().setDefaultButton(loginButton);

        MouseAdapter drag = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStart = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragStart != null) {
                    Point p = e.getLocationOnScreen();
                    setLocation(p.x - dragStart.x, p.y - dragStart.y);
                }
            }
        };
        root.addMouseListener(drag);
        root.addMouseMotionListener(drag);

        setSize(980, 620);
        setLocationRelativeTo(null);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                password.requestFocusInWindow();
            }
        });
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    private static JComponent full(JComponent c, int height) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        c.setPreferredSize(new Dimension(300, height));
        return c;
    }

    private JComponent account(String role, String user, String pass, Color color) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JLabel name = Theme.label(role, Theme.semibold(13), color);
        name.setIcon(new VectorIcon(VectorIcon.Kind.USER, 15, color));
        name.setIconTextGap(8);
        row.add(name, BorderLayout.WEST);
        row.add(Theme.label(user + "  /  " + pass, Theme.font(13), Theme.TEXT_MUTED), BorderLayout.EAST);
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                username.setText(user);
                password.setText(pass);
                password.requestFocusInWindow();
            }
        });
        return row;
    }

    private void attemptLogin() {
        if (lockSecondsLeft > 0) {
            return;
        }
        try {
            User user = home.authenticate(username.getText(), new String(password.getPassword()));
            openMainWindow(user);
        } catch (AuthenticationException | InvalidValueException ex) {
            failedAttempts++;
            password.setText("");
            if (failedAttempts >= MAX_ATTEMPTS) {
                startLockout();
            } else {
                error.setForeground(Theme.RED);
                error.setText(akilliev.ui.dialogs.Dialogs.html(ex.getMessage() + "  (Kalan deneme: "
                        + (MAX_ATTEMPTS - failedAttempts) + ")", 270));
            }
        }
    }

    private void startLockout() {
        lockSecondsLeft = LOCK_SECONDS;
        loginButton.setEnabled(false);
        username.setEnabled(false);
        password.setEnabled(false);
        error.setForeground(Theme.ORANGE);
        error.setText("3 hatalı deneme! Giriş " + lockSecondsLeft + " saniye kilitlendi.");
        Timer timer = new Timer(1000, null);
        timer.addActionListener(e -> {
            lockSecondsLeft--;
            if (lockSecondsLeft <= 0) {
                timer.stop();
                failedAttempts = 0;
                loginButton.setEnabled(true);
                username.setEnabled(true);
                password.setEnabled(true);
                error.setForeground(Theme.TEXT_MUTED);
                error.setText("Tekrar deneyebilirsiniz.");
                password.requestFocusInWindow();
            } else {
                error.setText("3 hatalı deneme! Giriş " + lockSecondsLeft + " saniye kilitlendi.");
            }
        });
        timer.start();
    }

    private void openMainWindow(User user) {
        home.setCurrentUser(user);
        SimulationEngine engine = new SimulationEngine(home, store);
        AppContext ctx = new AppContext(home, user, engine, store);
        MainFrame frame = new MainFrame(ctx);
        frame.setVisible(true);
        dispose();
    }

    /** Giriş ekranının sol tarafındaki görsel tanıtım paneli. */
    private static final class ArtPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        ArtPanel() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(48, 48, 44, 40));
            JPanel top = new JPanel(new BorderLayout(14, 0));
            top.setOpaque(false);
            top.add(new AppLogo(52), BorderLayout.WEST);
            JPanel t = new JPanel(new GridLayout(2, 1));
            t.setOpaque(false);
            t.add(Theme.label("AkıllıEv", Theme.bold(24), Color.WHITE));
            t.add(Theme.label("Ev Otomasyon Sistemi", Theme.font(13.5f), new Color(0xC7D2FE)));
            top.add(t, BorderLayout.CENTER);
            add(top, BorderLayout.NORTH);

            JPanel features = new JPanel();
            features.setOpaque(false);
            features.setLayout(new BoxLayout(features, BoxLayout.Y_AXIS));
            JLabel headline = new JLabel("<html><div style='width:330px'>Eviniz, tek bir panelden<br>sizin kontrolünüzde.</div></html>");
            headline.setFont(Theme.bold(27));
            headline.setForeground(Color.WHITE);
            features.add(headline);
            features.add(Box.createVerticalStrut(26));
            features.add(feature(VectorIcon.Kind.BULB, "Aydınlatma, perde ve priz kontrolü"));
            features.add(feature(VectorIcon.Kind.THERMO, "Akıllı termostat ve iklim takibi"));
            features.add(feature(VectorIcon.Kind.CAMERA, "Canlı kamera, kilit ve alarm sistemi"));
            features.add(feature(VectorIcon.Kind.AUTOMATION, "Zaman ve sıcaklık tabanlı otomasyonlar"));
            features.add(feature(VectorIcon.Kind.BOLT, "Enerji tüketimi ve maliyet analizi"));
            JPanel wrap = new JPanel(new BorderLayout());
            wrap.setOpaque(false);
            wrap.add(features, BorderLayout.SOUTH);
            add(wrap, BorderLayout.CENTER);

            add(Theme.label("Nesne Tabanlı Programlama (Java) Projesi", Theme.font(12), new Color(0xA5B4FC)),
                    BorderLayout.SOUTH);
        }

        private JComponent feature(VectorIcon.Kind icon, String text) {
            JLabel l = new JLabel(text, new VectorIcon(icon, 20, new Color(0xC7D2FE)), JLabel.LEFT);
            l.setFont(Theme.font(14.5f));
            l.setForeground(new Color(0xE0E7FF));
            l.setIconTextGap(14);
            l.setBorder(new EmptyBorder(7, 0, 7, 0));
            l.setAlignmentX(LEFT_ALIGNMENT);
            return l;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, new Color(0x1E3A8A), w, h, new Color(0x4C1D95)));
            g2.fillRect(0, 0, w, h);
            g2.setPaint(new RadialGradientPaint(new Point2D.Double(w * 0.85, h * 0.2), w * 0.6f,
                    new float[]{0f, 1f}, new Color[]{new Color(96, 165, 250, 90), new Color(96, 165, 250, 0)}));
            g2.fillRect(0, 0, w, h);
            g2.setPaint(new RadialGradientPaint(new Point2D.Double(w * 0.1, h * 0.95), w * 0.55f,
                    new float[]{0f, 1f}, new Color[]{new Color(192, 132, 252, 80), new Color(192, 132, 252, 0)}));
            g2.fillRect(0, 0, w, h);
            VectorIcon.paint(g2, VectorIcon.Kind.HOME, w - 250, 90, 300, new Color(255, 255, 255, 18), 1f);
            g2.dispose();
        }
    }
}
