package akilliev.ui.dialogs;

import akilliev.ui.Theme;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.StatCard;
import akilliev.ui.components.VectorIcon;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Tüm özel pencerelerin (diyalogların) ortak üst sınıfı: koyu tema, sürüklenebilir başlık, ESC ile kapanma. */
public class BaseDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final JPanel bodyHolder = new JPanel(new BorderLayout());
    private final JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    private Point dragStart;

    public BaseDialog(Component parent, String title, VectorIcon.Kind icon, Color color) {
        super(parent == null ? null : SwingUtilities.getWindowAncestor(parent) != null
                ? SwingUtilities.getWindowAncestor(parent) : (parent instanceof Window ? (Window) parent : null),
                title, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CARD);
        root.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(18, 22, 18, 22)));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        header.add(new StatCard.IconBadge(icon, color, 38), BorderLayout.WEST);
        header.add(Theme.label(title, Theme.semibold(17), Theme.TEXT), BorderLayout.CENTER);
        ModernButton close = new ModernButton("", ModernButton.Variant.GHOST, VectorIcon.Kind.CLOSE);
        close.setToolTipText("Kapat (Esc)");
        close.addActionListener(e -> dispose());
        header.add(close, BorderLayout.EAST);
        header.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        MouseAdapter drag = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStart = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragStart != null) {
                    Point loc = getLocation();
                    setLocation(loc.x + e.getX() - dragStart.x, loc.y + e.getY() - dragStart.y);
                }
            }
        };
        header.addMouseListener(drag);
        header.addMouseMotionListener(drag);

        bodyHolder.setOpaque(false);
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));

        root.add(header, BorderLayout.NORTH);
        root.add(bodyHolder, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    protected void setBody(JComponent body) {
        bodyHolder.removeAll();
        bodyHolder.add(body, BorderLayout.CENTER);
    }

    protected ModernButton addFooterButton(String text, ModernButton.Variant variant, Runnable action) {
        ModernButton b = new ModernButton(text, variant);
        b.addActionListener(e -> action.run());
        footer.add(b);
        return b;
    }

    protected void setDefaultButton(ModernButton button) {
        getRootPane().setDefaultButton(button);
    }

    public void showDialog() {
        pack();
        setLocationRelativeTo(getOwner());
        setVisible(true);
    }
}
