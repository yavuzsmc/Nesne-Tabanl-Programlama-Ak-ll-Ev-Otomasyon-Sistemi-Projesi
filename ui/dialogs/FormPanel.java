package akilliev.ui.dialogs;

import akilliev.ui.Theme;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Etiket + alan satırlarından oluşan form düzeni. */
public class FormPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private int row;

    public FormPanel() {
        super(new GridBagLayout());
        setOpaque(false);
        // Alt dolgu: satırların dikeyde ortalanmasını engeller, form hep üstten başlar.
        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0;
        filler.gridy = 10_000;
        filler.weighty = 1;
        filler.fill = GridBagConstraints.VERTICAL;
        JPanel glue = new JPanel();
        glue.setOpaque(false);
        glue.setPreferredSize(new java.awt.Dimension(0, 0));
        add(glue, filler);
    }

    public JLabel addRow(String label, JComponent field) {
        JLabel l = Theme.label(label, Theme.semibold(12.5f), Theme.TEXT_MUTED);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 4, 0);
        add(l, c);
        c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row + 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 12, 0);
        add(field, c);
        row += 2;
        return l;
    }

    public void addFull(JComponent component) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row++;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 12, 0);
        add(component, c);
    }

    public JLabel addHint(String text) {
        JLabel l = new JLabel(Dialogs.html(text, 320));
        l.setFont(Theme.font(12));
        l.setForeground(Theme.TEXT_DIM);
        addFull(l);
        return l;
    }
}
