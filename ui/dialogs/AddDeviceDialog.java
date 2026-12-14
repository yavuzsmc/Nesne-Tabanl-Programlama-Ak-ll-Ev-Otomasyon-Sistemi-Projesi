package akilliev.ui.dialogs;

import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.service.DeviceFactory;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.DeviceStyle;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.ToggleSwitch;
import akilliev.ui.components.VectorIcon;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;

/**
 * Yeni cihaz ekleme penceresi. Seçilen cihaz tipine göre ek alanlar görünür olur
 * (kilit için PIN, priz için bağlı cihaz ve güç, kamera için dış mekan seçeneği).
 */
public class AddDeviceDialog extends BaseDialog {
    private static final long serialVersionUID = 1L;

    private final SmartHome home;
    private final JComboBox<DeviceType> typeCombo;
    private final JLabel typeDescription;
    private final JLabel idPreview;
    private final JLabel pinLabel;
    private final JPasswordField pinField;
    private final JLabel applianceLabel;
    private final JTextField applianceField;
    private final JLabel wattLabel;
    private final JTextField wattField;
    private final JLabel outdoorLabel;
    private final JPanel outdoorRow;
    private final ToggleSwitch outdoorSwitch;

    public AddDeviceDialog(Component parent, AppContext ctx, String preselectedRoom) {
        super(parent, "Yeni Cihaz Ekle", VectorIcon.Kind.PLUS, Theme.ACCENT);
        this.home = ctx.home();

        FormPanel form = new FormPanel();
        form.setPreferredSize(new Dimension(420, 470));

        typeCombo = Theme.combo(DeviceType.values());
        form.addRow("Cihaz tipi", typeCombo);
        typeDescription = form.addHint("");

        JTextField nameField = Theme.textField(24);
        form.addRow("Cihaz adı", nameField);

        JComboBox<String> roomCombo = Theme.combo(home.getRoomNames().toArray(new String[0]));
        if (preselectedRoom != null) {
            roomCombo.setSelectedItem(preselectedRoom);
        }
        form.addRow("Oda", roomCombo);

        pinField = Theme.passwordField(10);
        pinLabel = form.addRow("Kilit PIN kodu (4-6 rakam)", pinField);

        applianceField = Theme.textField(20);
        applianceLabel = form.addRow("Prize bağlı cihaz (ör. Çamaşır Makinesi)", applianceField);
        wattField = Theme.textField(8);
        wattLabel = form.addRow("Bağlı cihazın gücü (W)", wattField);

        outdoorSwitch = new ToggleSwitch(false);
        outdoorRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        outdoorRow.setOpaque(false);
        outdoorRow.add(outdoorSwitch);
        outdoorRow.add(Theme.label("Dış mekan kamerası (bahçe görüntüsü)", Theme.font(13), Theme.TEXT_MUTED));
        outdoorLabel = form.addRow("Kamera konumu", outdoorRow);

        idPreview = form.addHint("");
        setBody(form);

        typeCombo.addActionListener(e -> updateTypeFields());
        updateTypeFields();

        addFooterButton("Vazgeç", ModernButton.Variant.GHOST, this::dispose);
        ModernButton add = addFooterButton("Cihazı Ekle", ModernButton.Variant.PRIMARY, () -> {
            DeviceType type = (DeviceType) typeCombo.getSelectedItem();
            String extra1;
            String extra2 = null;
            if (type == DeviceType.LOCK) {
                extra1 = new String(pinField.getPassword());
            } else if (type == DeviceType.PLUG) {
                extra1 = applianceField.getText();
                extra2 = wattField.getText();
            } else if (type == DeviceType.CAMERA) {
                extra1 = String.valueOf(outdoorSwitch.isSelected());
            } else {
                extra1 = null;
            }
            final String e1 = extra1;
            final String e2 = extra2;
            boolean ok = UiActions.run(this, () -> {
                Device device = DeviceFactory.create(type, home.generateDeviceId(type), nameField.getText(),
                        (String) roomCombo.getSelectedItem(), e1, e2);
                home.addDevice(device);
            });
            if (ok) {
                dispose();
            }
        });
        setDefaultButton(add);
    }

    private void updateTypeFields() {
        DeviceType type = (DeviceType) typeCombo.getSelectedItem();
        if (type == null) {
            return;
        }
        typeDescription.setText(Dialogs.html(type.getDescription(), 380));
        idPreview.setText(Dialogs.html("Sisteme verilecek kimlik: " + home.generateDeviceId(type), 380));
        boolean lock = type == DeviceType.LOCK;
        boolean plug = type == DeviceType.PLUG;
        boolean camera = type == DeviceType.CAMERA;
        pinLabel.setVisible(lock);
        pinField.setVisible(lock);
        applianceLabel.setVisible(plug);
        applianceField.setVisible(plug);
        wattLabel.setVisible(plug);
        wattField.setVisible(plug);
        outdoorLabel.setVisible(camera);
        outdoorRow.setVisible(camera);
        getContentPane().revalidate();
        getContentPane().repaint();
        typeCombo.setToolTipText(type.getDescription());
        DeviceStyle.icon(type);
    }
}
