package akilliev.ui.dialogs;

import akilliev.ui.Theme;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.VectorIcon;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;

/** Bilgi, hata, onay ve metin girişi için hazır, temaya uygun pencereler. */
public final class Dialogs {

    private Dialogs() {
    }

    public static String html(String text, int width) {
        String safe = text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
        return "<html><div style='width:" + width + "px'>" + safe + "</div></html>";
    }

    private static JLabel messageLabel(String message) {
        JLabel l = new JLabel(html(message, 360));
        l.setFont(Theme.font(13.5f));
        l.setForeground(Theme.TEXT_MUTED);
        return l;
    }

    public static void info(Component parent, String title, String message) {
        simple(parent, title, message, VectorIcon.Kind.INFO, Theme.ACCENT);
    }

    public static void success(Component parent, String title, String message) {
        simple(parent, title, message, VectorIcon.Kind.CHECK, Theme.GREEN);
    }

    public static void error(Component parent, String title, String message) {
        simple(parent, title, message, VectorIcon.Kind.ALERT, Theme.RED);
    }

    private static void simple(Component parent, String title, String message, VectorIcon.Kind icon, Color color) {
        BaseDialog d = new BaseDialog(parent, title, icon, color);
        d.setBody(messageLabel(message));
        ModernButton ok = d.addFooterButton("Tamam", ModernButton.Variant.PRIMARY, d::dispose);
        d.setDefaultButton(ok);
        d.showDialog();
    }

    public static boolean confirm(Component parent, String title, String message, String okText, boolean danger) {
        final boolean[] result = {false};
        BaseDialog d = new BaseDialog(parent, title, danger ? VectorIcon.Kind.ALERT : VectorIcon.Kind.INFO,
                danger ? Theme.RED : Theme.ACCENT);
        d.setBody(messageLabel(message));
        d.addFooterButton("Vazgeç", ModernButton.Variant.GHOST, d::dispose);
        ModernButton ok = d.addFooterButton(okText, danger ? ModernButton.Variant.DANGER : ModernButton.Variant.PRIMARY, () -> {
            result[0] = true;
            d.dispose();
        });
        d.setDefaultButton(ok);
        d.showDialog();
        return result[0];
    }

    /** Kullanıcıdan metin ister. İptal edilirse null döner. */
    public static String askText(Component parent, String title, String message, String initial, boolean secret) {
        final String[] result = {null};
        BaseDialog d = new BaseDialog(parent, title, secret ? VectorIcon.Kind.LOCK : VectorIcon.Kind.EDIT, Theme.ACCENT);
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(messageLabel(message), BorderLayout.NORTH);
        JTextField field = secret ? Theme.passwordField(18) : Theme.textField(18);
        if (initial != null) {
            field.setText(initial);
            field.selectAll();
        }
        body.add(field, BorderLayout.CENTER);
        d.setBody(body);
        d.addFooterButton("Vazgeç", ModernButton.Variant.GHOST, d::dispose);
        ModernButton ok = d.addFooterButton("Onayla", ModernButton.Variant.PRIMARY, () -> {
            result[0] = secret ? new String(((JPasswordField) field).getPassword()) : field.getText();
            d.dispose();
        });
        d.setDefaultButton(ok);
        d.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                field.requestFocusInWindow();
            }
        });
        d.showDialog();
        return result[0];
    }
}
