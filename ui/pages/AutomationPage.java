package akilliev.ui.pages;

import akilliev.automation.AutomationRule;
import akilliev.service.SimulationEngine;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.StatCard;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.dialogs.Dialogs;
import akilliev.ui.dialogs.RuleEditorDialog;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Otomasyon kuralları: tablo halinde listeleme, ekleme, silme, açma/kapama ve elle çalıştırma. */
public class AutomationPage extends BasePage {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM HH:mm");
    private static final String[] COLUMNS = {"Aktif", "Kural Adı", "Tür", "Tetikleyici (EĞER)", "Eylem (İSE)", "Son Çalışma", "Sayı"};

    private RuleTableModel model;
    private StyledTable table;
    private StatCard countCard;
    private StatCard firedCard;
    private StatCard clockCard;
    private JComboBox<SimulationEngine.Speed> speed;
    private boolean updating;

    public AutomationPage(AppContext ctx) {
        super(ctx);
    }

    @Override
    protected void build() {
        SmartHome home = ctx.home();

        countCard = new StatCard("Etkin Kurallar", VectorIcon.Kind.AUTOMATION, Theme.CYAN);
        firedCard = new StatCard("Toplam Tetiklenme", VectorIcon.Kind.BOLT, Theme.GREEN);
        clockCard = new StatCard("Simülasyon Saati", VectorIcon.Kind.CLOCK, Theme.PURPLE);
        JPanel stats = new JPanel(new GridLayout(1, 3, 18, 0));
        stats.setOpaque(false);
        stats.add(countCard);
        stats.add(firedCard);
        stats.add(clockCard);
        addSection(stats);

        // ---------------- Simülasyon hızı açıklaması
        JPanel simBody = new JPanel(new BorderLayout(20, 0));
        simBody.setOpaque(false);
        JLabel explain = new JLabel(Dialogs.html("Sistem kendi saatiyle çalışır ve her dakika tüm kuralları kontrol eder "
                + "(for döngüsü + if/switch karar yapıları). Her saat başında otomatik saatlik rapor ve durum kontrolleri yapılır. "
                + "Sunumda kuralların çalıştığını görmek için hızı artırın: 3600x hızda 1 saniye = 1 saat.", 640));
        explain.setFont(Theme.font(13));
        explain.setForeground(Theme.TEXT_MUTED);
        simBody.add(explain, BorderLayout.CENTER);
        speed = Theme.combo(SimulationEngine.Speed.values());
        speed.setPreferredSize(new Dimension(230, 36));
        speed.setSelectedItem(ctx.engine().getSpeed());
        speed.addActionListener(e -> {
            if (!updating) {
                ctx.engine().setSpeed((SimulationEngine.Speed) speed.getSelectedItem());
                ctx.changed();
            }
        });
        simBody.add(flow(FlowLayout.RIGHT, 0, speed), BorderLayout.EAST);
        addSection(card("Zamanlayıcı Nasıl Çalışır?", null, simBody, null));

        // ---------------- Kural tablosu
        model = new RuleTableModel(home);
        table = new StyledTable(model);
        table.getColumnModel().getColumn(0).setMaxWidth(70);
        table.getColumnModel().getColumn(0).setCellRenderer(new CheckRenderer());
        table.getColumnModel().getColumn(2).setMaxWidth(90);
        table.getColumnModel().getColumn(6).setMaxWidth(60);
        table.getColumnModel().getColumn(5).setMaxWidth(110);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(3).setPreferredWidth(230);
        table.getColumnModel().getColumn(4).setPreferredWidth(300);
        JScrollPane sp = Theme.scroll(table);
        sp.setPreferredSize(new Dimension(800, Math.min(520, 44 + 39 * Math.max(4, home.getRules().size()))));
        sp.setBorder(new javax.swing.border.LineBorder(Theme.BORDER));

        boolean manage = ctx.canManageAutomation();
        ModernButton add = new ModernButton("Yeni Kural", ModernButton.Variant.PRIMARY, VectorIcon.Kind.PLUS);
        add.setEnabled(manage);
        add.addActionListener(e -> new RuleEditorDialog(this, ctx).showDialog());
        ModernButton runNow = new ModernButton("Şimdi Çalıştır", ModernButton.Variant.SECONDARY, VectorIcon.Kind.PLAY);
        runNow.addActionListener(e -> {
            AutomationRule r = selected();
            if (r != null) {
                UiActions.run(this, () -> ctx.home().runRuleNow(r.getId()));
            }
        });
        ModernButton delete = new ModernButton("Sil", ModernButton.Variant.GHOST, VectorIcon.Kind.TRASH);
        delete.setEnabled(manage);
        delete.addActionListener(e -> {
            AutomationRule r = selected();
            if (r != null && Dialogs.confirm(this, "Kuralı Sil", "\"" + r.getName() + "\" kuralı silinsin mi?", "Sil", true)) {
                UiActions.run(this, () -> ctx.home().removeRule(r.getId()));
            }
        });
        if (!manage) {
            add.setToolTipText(ctx.user().getRoleName() + " rolü kural ekleyemez");
            delete.setToolTipText(ctx.user().getRoleName() + " rolü kural silemez");
        }
        RoundedPanel tableCard = card("Otomasyon Kuralları", "\"Aktif\" kutusuna tıklayarak kuralı açıp kapatabilirsiniz",
                sp, flow(FlowLayout.RIGHT, 8, runNow, delete, add));
        addSection(tableCard);
    }

    private AutomationRule selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Dialogs.info(this, "Kural Seçin", "Lütfen önce tablodan bir kural seçin.");
            return null;
        }
        return ctx.home().getRules().get(row);
    }

    @Override
    public void refreshState() {
        if (model == null) {
            return;
        }
        SmartHome home = ctx.home();
        int enabled = 0;
        int fired = 0;
        for (AutomationRule r : home.getRules()) {
            if (r.isEnabled()) {
                enabled++;
            }
            fired += r.getTriggerCount();
        }
        countCard.setValue(enabled + " / " + home.getRules().size());
        countCard.setSubText("Zaman, sıcaklık ve enerji kuralları");
        firedCard.setValue(String.valueOf(fired));
        firedCard.setSubText("Bu oturumda otomatik çalışma");
        clockCard.setValue(ctx.engine().getDisplayTime().format(DateTimeFormatter.ofPattern("HH:mm")));
        clockCard.setSubText(ctx.engine().isPaused() ? "Duraklatıldı" : "Hız: " + ctx.engine().getSpeed());
        updating = true;
        speed.setSelectedItem(ctx.engine().getSpeed());
        updating = false;
        int sel = table.getSelectedRow();
        model.fireTableRowsUpdated(0, Math.max(0, model.getRowCount() - 1));
        if (sel >= 0 && sel < model.getRowCount()) {
            table.setRowSelectionInterval(sel, sel);
        }
    }

    /** Kural tablosunun veri modeli. */
    private final class RuleTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private final SmartHome home;

        RuleTableModel(SmartHome home) {
            this.home = home;
        }

        private List<AutomationRule> rules() {
            return home.getRules();
        }

        @Override
        public int getRowCount() {
            return rules().size();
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
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Boolean.class : String.class;
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 0;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            if (rowIndex >= rules().size()) {
                return "";
            }
            AutomationRule r = rules().get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return r.isEnabled();
                case 1:
                    return r.getName();
                case 2:
                    return r.getTypeName();
                case 3:
                    return r.getTriggerDescription();
                case 4:
                    return r.getAction().describe(home);
                case 5:
                    return r.getLastTriggeredAt() == null ? "—" : r.getLastTriggeredAt().format(TIME);
                case 6:
                    return String.valueOf(r.getTriggerCount());
                default:
                    return "";
            }
        }

        @Override
        public void setValueAt(Object value, int rowIndex, int columnIndex) {
            if (columnIndex == 0 && rowIndex < rules().size()) {
                AutomationRule r = rules().get(rowIndex);
                UiActions.run(AutomationPage.this, () -> home.setRuleEnabled(r.getId(), Boolean.TRUE.equals(value)));
                fireTableRowsUpdated(rowIndex, rowIndex);
            }
        }
    }

    /** "Aktif" sütunu için onay kutusu görünümü. */
    private static final class CheckRenderer extends JCheckBox implements TableCellRenderer {
        private static final long serialVersionUID = 1L;

        CheckRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(new EmptyBorder(0, 0, 0, 0));
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            boolean on = Boolean.TRUE.equals(value);
            setSelected(on);
            setIcon(new ToggleIcon(on));
            setBackground(isSelected ? new java.awt.Color(0x26355A) : (row % 2 == 0 ? Theme.CARD : new java.awt.Color(0x19233A)));
            return this;
        }
    }

    /** Tablo içinde küçük aç/kapa anahtarı çizimi. */
    private static final class ToggleIcon implements javax.swing.Icon {
        private final boolean on;

        ToggleIcon(boolean on) {
            this.on = on;
        }

        @Override
        public void paintIcon(Component c, java.awt.Graphics g, int x, int y) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            Theme.antialias(g2);
            g2.setColor(on ? Theme.CYAN : Theme.SWITCH_OFF);
            g2.fillRoundRect(x, y, 34, 18, 18, 18);
            g2.setColor(java.awt.Color.WHITE);
            g2.fillOval(on ? x + 18 : x + 2, y + 2, 14, 14);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 34;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }
    }
}
