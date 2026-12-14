package akilliev.ui.pages;

import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.DeviceCard;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.components.WrapLayout;
import akilliev.ui.dialogs.AddDeviceDialog;
import akilliev.ui.dialogs.Dialogs;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Odalar ve cihazlar: oda filtresi, arama, cihaz ekleme / kaldırma ve tüm cihaz kartları. */
public class DevicesPage extends BasePage {
    private static final long serialVersionUID = 1L;

    private static final String ALL_ROOMS = "Tüm Odalar";
    private static final String ALL_TYPES = "Tüm cihaz tipleri";

    private final Map<String, DeviceCard> cardCache = new LinkedHashMap<>();
    private final List<RoomButton> roomButtons = new ArrayList<>();
    private String selectedRoom = ALL_ROOMS;
    private JPanel cardsPanel;
    private JTextField search;
    private JComboBox<Object> typeFilter;
    private JLabel countLabel;
    private ModernButton removeRoomButton;

    public DevicesPage(AppContext ctx) {
        super(ctx);
    }

    public void selectRoom(String room) {
        selectedRoom = room == null ? ALL_ROOMS : room;
        markDirty();
    }

    @Override
    protected void build() {
        SmartHome home = ctx.home();
        cardCache.clear();
        roomButtons.clear();
        if (!ALL_ROOMS.equals(selectedRoom) && !home.hasRoom(selectedRoom)) {
            selectedRoom = ALL_ROOMS;
        }

        // ---------------- Sol: oda listesi
        RoundedPanel roomsPanel = new RoundedPanel(new BorderLayout(0, 10));
        roomsPanel.setBorder(new EmptyBorder(16, 12, 16, 12));
        roomsPanel.add(Theme.label("  ODALAR", Theme.semibold(11.5f), Theme.TEXT_DIM), BorderLayout.NORTH);
        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        RoomButton all = new RoomButton(ALL_ROOMS, home.getDevices().size());
        roomButtons.add(all);
        list.add(all);
        for (String room : home.getRoomNames()) {
            RoomButton b = new RoomButton(room, home.getDevicesInRoom(room).size());
            roomButtons.add(b);
            list.add(b);
        }
        roomsPanel.add(list, BorderLayout.CENTER);
        JPanel roomActions = new JPanel(new java.awt.GridLayout(2, 1, 0, 8));
        roomActions.setOpaque(false);
        ModernButton addRoom = new ModernButton("Oda Ekle", ModernButton.Variant.SECONDARY, VectorIcon.Kind.PLUS);
        addRoom.addActionListener(e -> {
            String name = Dialogs.askText(this, "Yeni Oda", "Eklenecek odanın adını yazın (ör. Çalışma Odası):", "", false);
            if (name != null) {
                UiActions.run(this, () -> home.addRoom(name));
            }
        });
        removeRoomButton = new ModernButton("Odayı Sil", ModernButton.Variant.GHOST, VectorIcon.Kind.TRASH);
        removeRoomButton.addActionListener(e -> {
            if (Dialogs.confirm(this, "Odayı Sil", "\"" + selectedRoom + "\" odası silinecek. Emin misiniz?", "Sil", true)) {
                String room = selectedRoom;
                if (UiActions.run(this, () -> home.removeRoom(room))) {
                    selectedRoom = ALL_ROOMS;
                }
            }
        });
        boolean manage = ctx.canManageDevices();
        addRoom.setEnabled(manage);
        removeRoomButton.setEnabled(manage && !ALL_ROOMS.equals(selectedRoom));
        roomActions.add(addRoom);
        roomActions.add(removeRoomButton);
        roomsPanel.add(roomActions, BorderLayout.SOUTH);
        roomsPanel.setPreferredSize(new Dimension(220, roomsPanel.getPreferredSize().height));

        // ---------------- Sağ: araç çubuğu + kartlar
        JPanel right = new JPanel(new BorderLayout(0, 16));
        right.setOpaque(false);
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        search = Theme.textField(18);
        search.setToolTipText("Cihaz adı veya kimliğiyle ara");
        search.putClientProperty("placeholder", "Cihaz ara...");
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                layoutCards();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                layoutCards();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                layoutCards();
            }
        });
        Object[] types = new Object[DeviceType.values().length + 1];
        types[0] = ALL_TYPES;
        System.arraycopy(DeviceType.values(), 0, types, 1, DeviceType.values().length);
        typeFilter = Theme.combo(types);
        typeFilter.setPreferredSize(new Dimension(200, 36));
        typeFilter.addActionListener(e -> layoutCards());
        JPanel leftTools = flow(FlowLayout.LEFT, 10, labeledSearch(), typeFilter);
        countLabel = Theme.label("", Theme.font(12.5f), Theme.TEXT_MUTED);
        leftTools.add(countLabel);
        toolbar.add(leftTools, BorderLayout.CENTER);
        ModernButton addDevice = new ModernButton("Cihaz Ekle", ModernButton.Variant.PRIMARY, VectorIcon.Kind.PLUS);
        addDevice.setEnabled(manage);
        if (!manage) {
            addDevice.setToolTipText(ctx.user().getRoleName() + " rolü cihaz ekleyemez");
        }
        addDevice.addActionListener(e -> new AddDeviceDialog(this, ctx,
                ALL_ROOMS.equals(selectedRoom) ? null : selectedRoom).showDialog());
        toolbar.add(flow(FlowLayout.RIGHT, 0, addDevice), BorderLayout.EAST);
        right.add(toolbar, BorderLayout.NORTH);

        cardsPanel = new JPanel(new WrapLayout(FlowLayout.LEFT, 16, 16));
        cardsPanel.setOpaque(false);
        for (Device d : home.getDevices()) {
            cardCache.put(d.getId(), new DeviceCard(d, ctx));
        }
        right.add(cardsPanel, BorderLayout.CENTER);

        JPanel main = new JPanel(new BorderLayout(20, 0));
        main.setOpaque(false);
        JPanel roomsWrap = new JPanel(new BorderLayout());
        roomsWrap.setOpaque(false);
        roomsWrap.add(roomsPanel, BorderLayout.NORTH);
        main.add(roomsWrap, BorderLayout.WEST);
        main.add(right, BorderLayout.CENTER);
        addSection(main, 0);
        layoutCards();
    }

    private JPanel labeledSearch() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        JLabel icon = new JLabel(new VectorIcon(VectorIcon.Kind.SEARCH, 16, Theme.TEXT_DIM));
        icon.setBorder(new EmptyBorder(0, 0, 0, 8));
        p.add(icon, BorderLayout.WEST);
        p.add(search, BorderLayout.CENTER);
        search.setPreferredSize(new Dimension(210, 36));
        return p;
    }

    /** Seçili oda, tip filtresi ve arama metnine göre kartları yerleştirir. */
    private void layoutCards() {
        if (cardsPanel == null) {
            return;
        }
        String query = search.getText().trim().toLowerCase();
        Object type = typeFilter.getSelectedItem();
        cardsPanel.removeAll();
        int shown = 0;
        for (DeviceCard card : cardCache.values()) {
            Device d = card.getDevice();
            boolean roomOk = ALL_ROOMS.equals(selectedRoom) || d.getRoomName().equalsIgnoreCase(selectedRoom);
            boolean typeOk = !(type instanceof DeviceType) || d.getType() == type;
            boolean textOk = query.isEmpty() || d.getName().toLowerCase().contains(query)
                    || d.getId().toLowerCase().contains(query);
            if (roomOk && typeOk && textOk) {
                cardsPanel.add(card);
                shown++;
            }
        }
        if (shown == 0) {
            RoundedPanel empty = new RoundedPanel(new BorderLayout(), Theme.CARD_INNER, 16);
            empty.setBorder(new EmptyBorder(30, 30, 30, 30));
            empty.add(Theme.label("Bu filtreye uyan cihaz yok. \"Cihaz Ekle\" ile yeni cihaz ekleyebilirsiniz.",
                    Theme.font(13.5f), Theme.TEXT_MUTED), BorderLayout.CENTER);
            cardsPanel.add(empty);
        }
        countLabel.setText(shown + " cihaz gösteriliyor");
        for (RoomButton b : roomButtons) {
            b.repaint();
        }
        cardsPanel.revalidate();
        cardsPanel.repaint();
        content.revalidate();
    }

    @Override
    public void refreshState() {
        for (java.awt.Component c : cardsPanel == null ? new java.awt.Component[0] : cardsPanel.getComponents()) {
            if (c instanceof DeviceCard) {
                ((DeviceCard) c).refresh();
            }
        }
    }

    /** Sol menüdeki oda butonu. */
    private final class RoomButton extends JPanel {
        private static final long serialVersionUID = 1L;

        private final String room;
        private final int count;
        private boolean hover;

        RoomButton(String room, int count) {
            this.room = room;
            this.count = count;
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(190, 38));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            setAlignmentX(LEFT_ALIGNMENT);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    selectedRoom = RoomButton.this.room;
                    removeRoomButton.setEnabled(ctx.canManageDevices() && !ALL_ROOMS.equals(selectedRoom));
                    layoutCards();
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            boolean selected = room.equals(selectedRoom);
            if (selected) {
                g2.setColor(Theme.alpha(Theme.ACCENT, 45));
                g2.fillRoundRect(0, 2, getWidth(), getHeight() - 4, 12, 12);
            } else if (hover) {
                g2.setColor(Theme.CARD_HOVER);
                g2.fillRoundRect(0, 2, getWidth(), getHeight() - 4, 12, 12);
            }
            Color fg = selected ? Theme.TEXT : Theme.TEXT_MUTED;
            VectorIcon.paint(g2, ALL_ROOMS.equals(room) ? VectorIcon.Kind.HOME : VectorIcon.Kind.ROOM,
                    10, getHeight() / 2.0 - 8, 16, selected ? Theme.ACCENT : Theme.TEXT_DIM);
            g2.setFont(selected ? Theme.semibold(13) : Theme.font(13));
            g2.setColor(fg);
            g2.drawString(room, 36, getHeight() / 2 + 5);
            String c = String.valueOf(count);
            g2.setFont(Theme.semibold(11.5f));
            int w = g2.getFontMetrics().stringWidth(c) + 14;
            g2.setColor(selected ? Theme.ACCENT : Theme.SWITCH_OFF);
            g2.fillRoundRect(getWidth() - w - 8, getHeight() / 2 - 9, w, 18, 18, 18);
            g2.setColor(Color.WHITE);
            g2.drawString(c, getWidth() - w - 1, getHeight() / 2 + 4);
            g2.dispose();
        }
    }
}
