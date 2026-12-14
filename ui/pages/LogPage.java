package akilliev.ui.pages;

import akilliev.model.LogLevel;
import akilliev.service.LogEntry;
import akilliev.ui.AppContext;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.dialogs.Dialogs;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Olay günlüğü: seviye ve metne göre filtreleme, dışa aktarma, temizleme. */
public class LogPage extends BasePage {
    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNS = {"Zaman", "Seviye", "Olay"};

    private final List<LogEntry> rows = new ArrayList<>();
    private LogModel model;
    private JComboBox<Object> levelFilter;
    private JTextField search;
    private JLabel count;
    private int lastSize = -1;
    private LogEntry lastEntry;

    public LogPage(AppContext ctx) {
        super(ctx);
    }

    @Override
    protected void build() {
        lastSize = -1;
        Object[] levels = new Object[LogLevel.values().length + 1];
        levels[0] = "Tüm seviyeler";
        System.arraycopy(LogLevel.values(), 0, levels, 1, LogLevel.values().length);
        levelFilter = Theme.combo(levels);
        levelFilter.setPreferredSize(new Dimension(170, 36));
        levelFilter.addActionListener(e -> reload());
        search = Theme.textField(18);
        search.setPreferredSize(new Dimension(220, 36));
        search.setToolTipText("Mesaj içinde ara");
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                reload();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                reload();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                reload();
            }
        });
        count = Theme.label("", Theme.font(12.5f), Theme.TEXT_MUTED);

        ModernButton export = new ModernButton("Dışa Aktar (.txt)", ModernButton.Variant.SECONDARY, VectorIcon.Kind.SAVE);
        export.addActionListener(e -> {
            File[] file = new File[1];
            if (UiActions.run(this, () -> file[0] = ctx.store().exportLog(ctx.home()))) {
                Dialogs.success(this, "Günlük Dışa Aktarıldı", "Dosya kaydedildi:\n" + file[0].getAbsolutePath());
                openFolder(file[0].getParentFile());
            }
        });
        ModernButton clear = new ModernButton("Temizle", ModernButton.Variant.GHOST, VectorIcon.Kind.TRASH);
        clear.setEnabled(ctx.canChangeSettings());
        if (!ctx.canChangeSettings()) {
            clear.setToolTipText("Yalnızca yönetici günlüğü temizleyebilir");
        }
        clear.addActionListener(e -> {
            if (Dialogs.confirm(this, "Günlüğü Temizle", "Tüm olay kayıtları silinecek. Emin misiniz?", "Temizle", true)) {
                UiActions.run(this, () -> ctx.home().clearLog());
            }
        });

        addSection(flow(FlowLayout.LEFT, 10, Theme.label("Filtre:", Theme.font(13), Theme.TEXT_MUTED), levelFilter,
                search, count));

        model = new LogModel();
        StyledTable table = new StyledTable(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(0).setMaxWidth(160);
        table.getColumnModel().getColumn(1).setPreferredWidth(110);
        table.getColumnModel().getColumn(1).setMaxWidth(120);
        table.getColumnModel().getColumn(1).setCellRenderer(new LevelRenderer());
        JScrollPane sp = Theme.scroll(table);
        sp.setBorder(new javax.swing.border.LineBorder(Theme.BORDER));
        sp.setPreferredSize(new Dimension(800, 560));
        addSection(card("Olaylar", "En yeni kayıt en üstte • En fazla 500 kayıt saklanır", sp,
                flow(FlowLayout.RIGHT, 8, clear, export)));
        reload();
    }

    private void openFolder(File dir) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir);
            }
        } catch (Exception ex) {
            // Klasör açılamazsa sorun değil; yol zaten kullanıcıya gösterildi.
        }
    }

    private void reload() {
        if (model == null) {
            return;
        }
        Object level = levelFilter.getSelectedItem();
        String q = search.getText().trim().toLowerCase();
        rows.clear();
        List<LogEntry> all = ctx.home().getEventLog().getEntries();
        for (int i = all.size() - 1; i >= 0; i--) {
            LogEntry e = all.get(i);
            boolean levelOk = !(level instanceof LogLevel) || e.getLevel() == level;
            boolean textOk = q.isEmpty() || e.getMessage().toLowerCase().contains(q);
            if (levelOk && textOk) {
                rows.add(e);
            }
        }
        model.fireTableDataChanged();
        count.setText(rows.size() + " kayıt  •  " + ctx.home().getEventLog().countByLevel(LogLevel.ALARM) + " alarm, "
                + ctx.home().getEventLog().countByLevel(LogLevel.WARNING) + " uyarı");
    }

    @Override
    public void refreshState() {
        if (model == null) {
            return;
        }
        List<LogEntry> all = ctx.home().getEventLog().getEntries();
        LogEntry newest = all.isEmpty() ? null : all.get(all.size() - 1);
        if (all.size() != lastSize || newest != lastEntry) {
            lastSize = all.size();
            lastEntry = newest;
            reload();
        }
    }

    private final class LogModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            LogEntry e = rows.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return e.getFormattedTime();
                case 1:
                    return e.getLevel();
                default:
                    return e.getMessage();
            }
        }
    }

    /** Seviye sütununu renkli hap olarak çizer. */
    private static final class LevelRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private LogLevel level;
        private boolean selected;
        private int row;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            this.level = (LogLevel) value;
            this.selected = isSelected;
            this.row = row;
            setText("");
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            g2.setColor(selected ? new Color(0x26355A) : (row % 2 == 0 ? Theme.CARD : new Color(0x19233A)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (level != null) {
                Color c = DashboardPage.levelColor(level);
                g2.setFont(Theme.semibold(11.5f));
                int w = g2.getFontMetrics().stringWidth(level.getDisplayName()) + 20;
                g2.setColor(Theme.alpha(c, 40));
                g2.fillRoundRect(10, getHeight() / 2 - 11, w, 22, 22, 22);
                g2.setColor(c);
                g2.drawString(level.getDisplayName(), 20, getHeight() / 2 + 4);
            }
            g2.dispose();
        }
    }
}
