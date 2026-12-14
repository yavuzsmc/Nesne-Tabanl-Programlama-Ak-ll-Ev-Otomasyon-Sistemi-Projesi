package akilliev.ui;

import akilliev.ui.components.DarkComboBoxUI;
import akilliev.ui.components.DarkScrollBarUI;
import akilliev.ui.components.RoundBorder;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.DefaultListCellRenderer;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.metal.MetalLookAndFeel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Uygulamanın tüm renk, yazı tipi ve bileşen stillerini tek yerden yöneten tema sınıfı. */
public final class Theme {

    public static final Color BG = new Color(0x0D1220);
    public static final Color SIDEBAR = new Color(0x10172A);
    public static final Color CARD = new Color(0x172036);
    public static final Color CARD_HOVER = new Color(0x1D2842);
    public static final Color CARD_INNER = new Color(0x121A2D);
    public static final Color BORDER = new Color(0x243049);
    public static final Color BORDER_LIGHT = new Color(0x2F3D5C);
    public static final Color INPUT = new Color(0x0F1628);
    public static final Color TEXT = new Color(0xE8EDF7);
    public static final Color TEXT_MUTED = new Color(0x8D98B0);
    public static final Color TEXT_DIM = new Color(0x5A6680);
    public static final Color ACCENT = new Color(0x5B8CFF);
    public static final Color ACCENT_DARK = new Color(0x3F6FE0);
    public static final Color GREEN = new Color(0x34D399);
    public static final Color ORANGE = new Color(0xFB923C);
    public static final Color RED = new Color(0xF87171);
    public static final Color RED_DARK = new Color(0xDC2626);
    public static final Color YELLOW = new Color(0xFACC15);
    public static final Color PURPLE = new Color(0xA78BFA);
    public static final Color CYAN = new Color(0x22D3EE);
    public static final Color PINK = new Color(0xF472B6);
    public static final Color TEAL = new Color(0x2DD4BF);
    public static final Color SWITCH_OFF = new Color(0x334060);

    private static final String FAMILY;
    private static final String SEMIBOLD_FAMILY;

    static {
        Set<String> fonts = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        FAMILY = fonts.contains("Segoe UI") ? "Segoe UI" : Font.SANS_SERIF;
        SEMIBOLD_FAMILY = fonts.contains("Segoe UI Semibold") ? "Segoe UI Semibold" : null;
    }

    private Theme() {
    }

    // ------------------------------------------------------------------ Yazı tipleri

    public static Font font(float size) {
        return new Font(FAMILY, Font.PLAIN, Math.round(size));
    }

    public static Font semibold(float size) {
        if (SEMIBOLD_FAMILY != null) {
            return new Font(SEMIBOLD_FAMILY, Font.PLAIN, Math.round(size));
        }
        return new Font(FAMILY, Font.BOLD, Math.round(size));
    }

    public static Font bold(float size) {
        return new Font(FAMILY, Font.BOLD, Math.round(size));
    }

    // ------------------------------------------------------------------ Renk yardımcıları

    public static Color alpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    public static Color mix(Color a, Color b, double t) {
        double k = Math.max(0, Math.min(1, t));
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * k),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * k),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * k));
    }

    public static void antialias(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    // ------------------------------------------------------------------ Look & Feel

    public static void install() {
        System.setProperty("awt.useSystemAAFontSettings", "lcd");
        System.setProperty("swing.aatext", "true");
        try {
            UIManager.put("swing.boldMetal", Boolean.FALSE);
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception e) {
            // Metal her JDK'da vardır; olmazsa varsayılan görünümle devam edilir.
            System.err.println("Görünüm teması yüklenemedi: " + e.getMessage());
        }
        put("Panel.background", BG);
        put("OptionPane.background", CARD);
        put("OptionPane.messageForeground", TEXT);
        put("Label.foreground", TEXT);
        put("Viewport.background", BG);
        put("ScrollPane.background", BG);
        put("TextField.background", INPUT);
        put("TextField.foreground", TEXT);
        put("TextField.caretForeground", TEXT);
        put("TextField.selectionBackground", ACCENT_DARK);
        put("TextField.selectionForeground", Color.WHITE);
        put("TextField.inactiveForeground", TEXT_DIM);
        put("TextField.inactiveBackground", CARD_INNER);
        put("PasswordField.background", INPUT);
        put("PasswordField.foreground", TEXT);
        put("PasswordField.caretForeground", TEXT);
        put("PasswordField.selectionBackground", ACCENT_DARK);
        put("TextArea.background", INPUT);
        put("TextArea.foreground", TEXT);
        put("TextArea.caretForeground", TEXT);
        put("ComboBox.background", INPUT);
        put("ComboBox.foreground", TEXT);
        put("ComboBox.selectionBackground", ACCENT_DARK);
        put("ComboBox.selectionForeground", Color.WHITE);
        put("ComboBox.disabledBackground", CARD_INNER);
        put("ComboBox.disabledForeground", TEXT_DIM);
        put("List.background", INPUT);
        put("List.foreground", TEXT);
        put("List.selectionBackground", ACCENT_DARK);
        put("List.selectionForeground", Color.WHITE);
        put("ToolTip.background", new Color(0x0B1020));
        put("ToolTip.foreground", TEXT);
        put("Table.background", CARD);
        put("Table.foreground", TEXT);
        put("Table.gridColor", BORDER);
        put("Table.selectionBackground", new Color(0x26355A));
        put("Table.selectionForeground", TEXT);
        put("TableHeader.background", CARD_INNER);
        put("TableHeader.foreground", TEXT_MUTED);
        put("CheckBox.background", CARD);
        put("CheckBox.foreground", TEXT);
        put("RadioButton.background", CARD);
        put("RadioButton.foreground", TEXT);
        put("Button.disabledText", TEXT_DIM);
        put("Spinner.background", INPUT);
        put("PopupMenu.background", CARD);
        put("Separator.foreground", BORDER);
        put("ScrollBar.background", BG);
        put("ScrollBar.track", BG);
        put("ScrollBar.thumb", BORDER_LIGHT);
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT), new EmptyBorder(5, 8, 5, 8)));
        UIManager.put("ToolTip.font", font(12));
        UIManager.put("Label.font", font(13));
        UIManager.put("TextField.font", font(13));
        UIManager.put("ComboBox.font", font(13));
        UIManager.put("List.font", font(13));
        UIManager.put("Table.font", font(13));
        UIManager.put("TableHeader.font", semibold(12));
        UIManager.put("CheckBox.font", font(13));
        UIManager.put("RadioButton.font", font(13));
        UIManager.put("Button.font", semibold(13));
    }

    private static void put(String key, Color color) {
        UIManager.put(key, new ColorUIResource(color));
    }

    // ------------------------------------------------------------------ Bileşen fabrikaları

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static Border inputBorder() {
        return BorderFactory.createCompoundBorder(new RoundBorder(BORDER_LIGHT, 10), new EmptyBorder(7, 10, 7, 10));
    }

    public static JTextField textField(int columns) {
        JTextField field = new JTextField(columns);
        styleInput(field);
        return field;
    }

    public static JPasswordField passwordField(int columns) {
        JPasswordField field = new JPasswordField(columns);
        styleInput(field);
        field.setEchoChar('•');
        return field;
    }

    public static void styleInput(JTextField field) {
        field.setFont(font(13));
        field.setBackground(INPUT);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setDisabledTextColor(TEXT_DIM);
        field.setSelectionColor(ACCENT_DARK);
        field.setSelectedTextColor(Color.WHITE);
        field.setBorder(inputBorder());
        field.setOpaque(true);
    }

    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> combo = new JComboBox<>(items);
        styleCombo(combo);
        return combo;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void styleCombo(JComboBox<?> combo) {
        combo.setUI(new DarkComboBoxUI());
        combo.setFont(font(13));
        combo.setBackground(INPUT);
        combo.setForeground(TEXT);
        combo.setBorder(new RoundBorder(BORDER_LIGHT, 10));
        combo.setMaximumRowCount(12);
        ListCellRenderer renderer = new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                l.setBorder(new EmptyBorder(6, 10, 6, 10));
                l.setFont(font(13));
                if (isSelected) {
                    l.setBackground(ACCENT_DARK);
                    l.setForeground(Color.WHITE);
                } else {
                    l.setBackground(INPUT);
                    l.setForeground(combo.isEnabled() ? TEXT : TEXT_DIM);
                }
                return l;
            }
        };
        ((JComboBox) combo).setRenderer(renderer);
    }

    public static JScrollPane scroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new DarkScrollBarUI());
        sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.getVerticalScrollBar().setOpaque(false);
        sp.getHorizontalScrollBar().setOpaque(false);
        return sp;
    }

    public static void transparent(JComponent... components) {
        for (JComponent c : components) {
            c.setOpaque(false);
        }
    }
}
