package akilliev.ui.pages;

import akilliev.ui.AppContext;
import akilliev.ui.Theme;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.ScrollablePanel;

import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Tüm sayfaların SOYUT üst sınıfı. Her sayfa kendi içeriğini build() ile kurar,
 * refreshState() ile her saniye güncel verileri gösterir.
 */
public abstract class BasePage extends JPanel {
    private static final long serialVersionUID = 1L;

    protected final AppContext ctx;
    protected final ScrollablePanel content;
    protected final JScrollPane scrollPane;
    private boolean dirty = true;
    private int sectionRow;

    protected BasePage(AppContext ctx) {
        super(new BorderLayout());
        this.ctx = ctx;
        setOpaque(false);
        content = new ScrollablePanel(new GridBagLayout());
        content.setBorder(new EmptyBorder(22, 26, 26, 26));
        scrollPane = Theme.scroll(content);
        add(scrollPane, BorderLayout.CENTER);
    }

    /** Sayfa içeriğini sıfırdan oluşturur. */
    protected abstract void build();

    /** Verileri yeniler (her saniye çağrılır). */
    public abstract void refreshState();

    public void markDirty() {
        dirty = true;
    }

    /** İçerik değiştiyse yeniden oluşturur. */
    public void ensureBuilt() {
        if (dirty) {
            dirty = false;
            content.removeAll();
            sectionRow = 0;
            build();
            GridBagConstraints filler = new GridBagConstraints();
            filler.gridx = 0;
            filler.gridy = sectionRow++;
            filler.weighty = 1;
            content.add(Box.createVerticalGlue(), filler);
            content.revalidate();
            content.repaint();
            refreshState();
        }
    }

    /** İçeriğe tam genişlikte bir bölüm ekler. */
    protected void addSection(JComponent component) {
        addSection(component, 18);
    }

    protected void addSection(JComponent component, int bottomGap) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = sectionRow++;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTH;
        c.insets = new Insets(0, 0, bottomGap, 0);
        content.add(component, c);
    }

    /** Bileşenleri verilen ağırlıklarla yan yana yerleştiren satır. */
    protected static JPanel row(double[] weights, JComponent... components) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        for (int i = 0; i < components.length; i++) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = i;
            c.gridy = 0;
            c.weightx = weights == null ? 1 : weights[i];
            c.weighty = 1;
            c.fill = GridBagConstraints.BOTH;
            c.insets = new Insets(0, i == 0 ? 0 : 9, 0, i == components.length - 1 ? 0 : 9);
            row.add(components[i], c);
        }
        return row;
    }

    /** Başlıklı kart. */
    protected static RoundedPanel card(String title, String subtitle, JComponent body, JComponent headerRight) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS));
        JLabel t = Theme.label(title, Theme.semibold(15.5f), Theme.TEXT);
        titles.add(t);
        if (subtitle != null) {
            titles.add(Box.createVerticalStrut(2));
            titles.add(Theme.label(subtitle, Theme.font(12), Theme.TEXT_DIM));
        }
        header.add(titles, BorderLayout.CENTER);
        if (headerRight != null) {
            header.add(headerRight, BorderLayout.EAST);
        }
        card.add(header, BorderLayout.NORTH);
        if (body != null) {
            card.add(body, BorderLayout.CENTER);
        }
        return card;
    }

    protected static JPanel flow(int align, int hgap, JComponent... comps) {
        JPanel p = new JPanel(new java.awt.FlowLayout(align, hgap, 0));
        p.setOpaque(false);
        for (JComponent c : comps) {
            p.add(c);
        }
        return p;
    }
}
