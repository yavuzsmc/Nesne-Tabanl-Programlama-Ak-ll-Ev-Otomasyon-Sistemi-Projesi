package akilliev.ui.pages;

import akilliev.exceptions.SmartHomeException;
import akilliev.model.LogLevel;
import akilliev.service.SelfTestRunner;
import akilliev.ui.AppContext;
import akilliev.ui.Theme;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.StatCard;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.dialogs.Dialogs;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Sistem testleri: Sisteme kasıtlı olarak hatalı veri girilir ve programın
 * çökmeden doğru istisnayı yakaladığı tablo halinde gösterilir.
 */
public class TestPage extends BasePage {
    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNS = {"Durum", "Test", "Girilen Hatalı Veri", "Beklenen", "Sistemin Tepkisi"};

    private final List<SelfTestRunner.TestResult> results = new ArrayList<>();
    private AbstractTableModel model;
    private StatCard totalCard;
    private StatCard passCard;
    private StatCard failCard;

    public TestPage(AppContext ctx) {
        super(ctx);
    }

    @Override
    protected void build() {
        SelfTestRunner runner = new SelfTestRunner();

        totalCard = new StatCard("Toplam Test", VectorIcon.Kind.TEST, Theme.ACCENT);
        passCard = new StatCard("Başarılı", VectorIcon.Kind.CHECK, Theme.GREEN);
        failCard = new StatCard("Başarısız", VectorIcon.Kind.CLOSE, Theme.RED);
        totalCard.setValue(String.valueOf(runner.getTestCount()));
        totalCard.setSubText("Hatalı veri senaryosu");
        passCard.setValue("—");
        passCard.setSubText("Henüz çalıştırılmadı");
        failCard.setValue("—");
        failCard.setSubText("Henüz çalıştırılmadı");
        JPanel stats = new JPanel(new GridLayout(1, 3, 18, 0));
        stats.setOpaque(false);
        stats.add(totalCard);
        stats.add(passCard);
        stats.add(failCard);
        addSection(stats);

        // ---------------- Canlı deneme kutusu
        JPanel live = new JPanel(new BorderLayout(0, 12));
        live.setOpaque(false);
        JComboBox<String> field = Theme.combo(SelfTestRunner.MANUAL_FIELDS);
        field.setPreferredSize(new Dimension(260, 36));
        JTextField input = Theme.textField(16);
        input.setPreferredSize(new Dimension(200, 36));
        input.setToolTipText("Örn: 150, abc, -5, 25:70, boş bırakın...");
        ModernButton check = new ModernButton("Doğrula", ModernButton.Variant.PRIMARY, VectorIcon.Kind.CHECK);
        JLabel result = Theme.label(" ", Theme.semibold(13.5f), Theme.TEXT_MUTED);
        Runnable validate = () -> {
            try {
                String ok = SelfTestRunner.validateManualInput(field.getSelectedIndex(), input.getText());
                result.setForeground(Theme.GREEN);
                result.setIcon(new VectorIcon(VectorIcon.Kind.CHECK, 18, Theme.GREEN));
                result.setText(ok);
            } catch (SmartHomeException ex) {
                // Hatalı veri yakalandı: program çökmez, mesaj gösterilir.
                result.setForeground(Theme.RED);
                result.setIcon(new VectorIcon(VectorIcon.Kind.ALERT, 18, Theme.RED));
                result.setText(ex.getClass().getSimpleName() + ": " + ex.getMessage());
            }
        };
        check.addActionListener(e -> validate.run());
        input.addActionListener(e -> validate.run());
        live.add(flow(FlowLayout.LEFT, 10, field, input, check), BorderLayout.NORTH);
        live.add(result, BorderLayout.CENTER);
        addSection(card("Canlı Hatalı Veri Denemesi", "Bir alan seçin ve istediğiniz değeri yazın — hatalı girişlerde sistem çökmez, açıklayıcı mesaj verir",
                live, null));

        // ---------------- Otomatik test tablosu
        model = new AbstractTableModel() {
            private static final long serialVersionUID = 1L;

            @Override
            public int getRowCount() {
                return results.size();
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
                SelfTestRunner.TestResult r = results.get(rowIndex);
                switch (columnIndex) {
                    case 0:
                        return r.isPassed() ? "GEÇTİ" : "KALDI";
                    case 1:
                        return r.getName();
                    case 2:
                        return r.getInput();
                    case 3:
                        return r.getExpected();
                    default:
                        return r.getActual();
                }
            }
        };
        StyledTable table = new StyledTable(model);
        table.getColumnModel().getColumn(0).setMaxWidth(90);
        table.getColumnModel().getColumn(0).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(1).setPreferredWidth(210);
        table.getColumnModel().getColumn(2).setPreferredWidth(170);
        table.getColumnModel().getColumn(3).setPreferredWidth(190);
        table.getColumnModel().getColumn(4).setPreferredWidth(420);
        JScrollPane sp = Theme.scroll(table);
        sp.setBorder(new javax.swing.border.LineBorder(Theme.BORDER));
        sp.setPreferredSize(new Dimension(800, 44 + 39 * runner.getTestCount()));

        ModernButton run = new ModernButton("Tüm Testleri Çalıştır", ModernButton.Variant.PRIMARY, VectorIcon.Kind.PLAY);
        run.addActionListener(e -> runTests(runner));
        RoundedPanel tableCard = card("Otomatik Birim Testleri",
                "Testler gerçek evinizi etkilemez; ayrı bir deneme (sandbox) evi üzerinde çalışır", sp,
                flow(FlowLayout.RIGHT, 0, run));
        addSection(tableCard);

        JLabel note = new JLabel(Dialogs.html("Bu testler projedeki try-catch bloklarını ve özel istisna sınıflarını "
                + "(InvalidValueException, DuplicateDeviceException, DeviceNotFoundException, AuthenticationException, "
                + "DeviceOfflineException, PermissionDeniedException) doğrular. Konsoldan çalıştırmak için: "
                + "akilliev.service.SelfTestRunner sınıfının main metodu.", 900));
        note.setFont(Theme.font(12.5f));
        note.setForeground(Theme.TEXT_DIM);
        note.setBorder(new EmptyBorder(0, 4, 0, 0));
        addSection(note);
    }

    private void runTests(SelfTestRunner runner) {
        results.clear();
        results.addAll(runner.runAll());
        model.fireTableDataChanged();
        int pass = 0;
        for (SelfTestRunner.TestResult r : results) {
            if (r.isPassed()) {
                pass++;
            }
        }
        int fail = results.size() - pass;
        passCard.setValue(String.valueOf(pass));
        passCard.setSubText(String.format("Başarı oranı %%%d", results.isEmpty() ? 0 : pass * 100 / results.size()));
        failCard.setValue(String.valueOf(fail));
        failCard.setSubText(fail == 0 ? "Sistem hiçbir testte çökmedi" : "İnceleme gerekli");
        ctx.home().log(fail == 0 ? LogLevel.SUCCESS : LogLevel.WARNING,
                "Birim testleri çalıştırıldı: " + pass + "/" + results.size() + " başarılı.");
    }

    @Override
    public void refreshState() {
        // Test sonuçları yalnızca butona basıldığında değişir.
    }

    /** GEÇTİ / KALDI sütununu renkli gösterir. */
    private static final class StatusRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            boolean pass = "GEÇTİ".equals(value);
            l.setIcon(new VectorIcon(pass ? VectorIcon.Kind.CHECK : VectorIcon.Kind.CLOSE, 14, pass ? Theme.GREEN : Theme.RED));
            l.setForeground(pass ? Theme.GREEN : Theme.RED);
            l.setFont(Theme.semibold(12));
            l.setBorder(new EmptyBorder(0, 12, 0, 6));
            l.setBackground(isSelected ? new Color(0x26355A) : (row % 2 == 0 ? Theme.CARD : new Color(0x19233A)));
            return l;
        }
    }

    @SuppressWarnings("unused")
    private static JPanel vertical() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }
}
