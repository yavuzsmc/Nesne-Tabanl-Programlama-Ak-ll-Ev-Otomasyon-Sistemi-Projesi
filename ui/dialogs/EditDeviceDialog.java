package akilliev.ui.dialogs;

import akilliev.model.Device;
import akilliev.ui.AppContext;
import akilliev.ui.DeviceStyle;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.ModernButton;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Dimension;

/** Var olan bir cihazın adını ve odasını değiştirme penceresi. */
public class EditDeviceDialog extends BaseDialog {
    private static final long serialVersionUID = 1L;

    public EditDeviceDialog(Component parent, AppContext ctx, Device device) {
        super(parent, "Cihazı Düzenle", DeviceStyle.icon(device.getType()), DeviceStyle.color(device.getType()));
        FormPanel form = new FormPanel();
        form.setPreferredSize(new Dimension(400, 200));
        JTextField name = Theme.textField(24);
        name.setText(device.getName());
        form.addRow("Cihaz adı", name);
        JComboBox<String> room = Theme.combo(ctx.home().getRoomNames().toArray(new String[0]));
        room.setSelectedItem(device.getRoomName());
        form.addRow("Oda", room);
        form.addHint("Kimlik: " + device.getId() + "  •  Tip: " + device.getType().getDisplayName());
        setBody(form);

        addFooterButton("Vazgeç", ModernButton.Variant.GHOST, this::dispose);
        ModernButton save = addFooterButton("Kaydet", ModernButton.Variant.PRIMARY, () -> {
            if (UiActions.run(this, () -> ctx.home().updateDevice(device.getId(), name.getText(),
                    (String) room.getSelectedItem()))) {
                dispose();
            }
        });
        setDefaultButton(save);
    }
}
