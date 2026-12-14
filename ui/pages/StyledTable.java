package akilliev.ui.pages;

import akilliev.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;
import java.awt.Component;
import java.awt.Dimension;

/** Koyu temaya uygun tablo: satır yüksekliği, başlık ve satır renkleri. */
public class StyledTable extends JTable {
    private static final long serialVersionUID = 1L;

    public StyledTable(TableModel model) {
        super(model);
        setRowHeight(38);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setGridColor(Theme.BORDER);
        setIntercellSpacing(new Dimension(0, 1));
        setBackground(Theme.CARD);
        setForeground(Theme.TEXT);
        setSelectionBackground(new java.awt.Color(0x26355A));
        setSelectionForeground(Theme.TEXT);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setFont(Theme.font(13));
        setAutoCreateRowSorter(false);
        JTableHeader header = getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(10, 38));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                l.setBackground(Theme.CARD_INNER);
                l.setForeground(Theme.TEXT_MUTED);
                l.setFont(Theme.semibold(12));
                l.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_LIGHT),
                        BorderFactory.createEmptyBorder(0, 12, 0, 12)));
                return l;
            }
        });
        setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                l.setBackground(isSelected ? new java.awt.Color(0x26355A) : (row % 2 == 0 ? Theme.CARD : new java.awt.Color(0x19233A)));
                l.setForeground(Theme.TEXT);
                l.setToolTipText(value == null ? null : value.toString());
                return l;
            }
        });
    }
}
