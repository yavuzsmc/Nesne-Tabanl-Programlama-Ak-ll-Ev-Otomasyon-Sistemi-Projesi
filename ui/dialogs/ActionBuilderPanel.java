package akilliev.ui.dialogs;

import akilliev.automation.ActionType;
import akilliev.automation.HomeAction;
import akilliev.automation.Scene;
import akilliev.exceptions.InvalidValueException;
import akilliev.exceptions.SmartHomeException;
import akilliev.model.Adjustable;
import akilliev.model.Device;
import akilliev.model.DeviceType;
import akilliev.model.SecurityMode;
import akilliev.model.Validator;
import akilliev.service.SmartHome;
import akilliev.ui.Theme;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;

/**
 * Senaryo ve kural pencerelerinde ortak kullanılan "eylem oluşturucu".
 * Seçilen eylem türüne göre yalnızca ilgili alanlar gösterilir ve hedef listesi filtrelenir.
 */
public class ActionBuilderPanel extends FormPanel {
    private static final long serialVersionUID = 1L;

    /** Hedef listesi öğesi: tek bir cihaz veya bir cihaz grubu. */
    private static final class Target {
        final String label;
        final String deviceId;
        final DeviceType group;

        Target(String label, String deviceId, DeviceType group) {
            this.label = label;
            this.deviceId = deviceId;
            this.group = group;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final SmartHome home;
    private final JComboBox<ActionType> typeCombo;
    private final JComboBox<Target> targetCombo;
    private final JLabel targetLabel;
    private final JTextField valueField;
    private final JLabel valueLabel;
    private final JComboBox<SecurityMode> modeCombo;
    private final JLabel modeLabel;
    private final JComboBox<String> sceneCombo;
    private final JLabel sceneLabel;
    private final JTextField textField;
    private final JLabel textLabel;

    public ActionBuilderPanel(SmartHome home, boolean allowScenes) {
        this.home = home;
        ActionType[] types = allowScenes ? ActionType.values() : new ActionType[]{
                ActionType.CIHAZI_AC, ActionType.CIHAZI_KAPAT, ActionType.SEVIYE_AYARLA, ActionType.KILITLE,
                ActionType.KAYDI_BASLAT, ActionType.KAYDI_DURDUR, ActionType.GUVENLIK_MODU, ActionType.BILDIRIM};
        typeCombo = Theme.combo(types);
        addRow("Eylem", typeCombo);
        targetCombo = new JComboBox<>();
        Theme.styleCombo(targetCombo);
        targetLabel = addRow("Hedef cihaz veya grup", targetCombo);
        valueField = Theme.textField(6);
        valueField.setText("50");
        valueLabel = addRow("Değer (parlaklık/açıklık %, termostat °C)", valueField);
        modeCombo = Theme.combo(SecurityMode.values());
        modeLabel = addRow("Güvenlik modu", modeCombo);
        String[] sceneNames = home.getScenes().stream().map(Scene::getName).toArray(String[]::new);
        sceneCombo = Theme.combo(sceneNames);
        sceneLabel = addRow("Çalıştırılacak senaryo", sceneCombo);
        textField = Theme.textField(24);
        textLabel = addRow("Bildirim metni", textField);
        typeCombo.addActionListener(e -> updateFields());
        updateFields();
    }

    private void updateFields() {
        ActionType type = (ActionType) typeCombo.getSelectedItem();
        if (type == null) {
            return;
        }
        boolean device = type.needsDevice();
        targetLabel.setVisible(device);
        targetCombo.setVisible(device);
        valueLabel.setVisible(type.needsValue());
        valueField.setVisible(type.needsValue());
        modeLabel.setVisible(type == ActionType.GUVENLIK_MODU);
        modeCombo.setVisible(type == ActionType.GUVENLIK_MODU);
        sceneLabel.setVisible(type == ActionType.SENARYO_CALISTIR);
        sceneCombo.setVisible(type == ActionType.SENARYO_CALISTIR);
        textLabel.setVisible(type == ActionType.BILDIRIM);
        textField.setVisible(type == ActionType.BILDIRIM);
        if (device) {
            rebuildTargets(type);
        }
        revalidate();
        repaint();
    }

    /** Eylem türüne uygun hedefleri listeler (ör. "Kilitle" için yalnızca kilitler). */
    private void rebuildTargets(ActionType type) {
        DefaultComboBoxModel<Target> model = new DefaultComboBoxModel<>();
        for (DeviceType group : DeviceType.values()) {
            if (accepts(type, group, null) && !home.getDevicesByType(group).isEmpty()) {
                model.addElement(new Target("Tüm " + group.getDisplayName() + " cihazları", null, group));
            }
        }
        for (Device d : home.getDevices()) {
            if (accepts(type, d.getType(), d)) {
                model.addElement(new Target(d.getRoomName() + " • " + d.getName(), d.getId(), null));
            }
        }
        targetCombo.setModel(model);
    }

    private boolean accepts(ActionType type, DeviceType group, Device device) {
        switch (type) {
            case SEVIYE_AYARLA:
                return device != null ? device instanceof Adjustable
                        : group == DeviceType.LIGHT || group == DeviceType.CURTAIN || group == DeviceType.THERMOSTAT;
            case KILITLE:
                return group == DeviceType.LOCK;
            case KAYDI_BASLAT:
            case KAYDI_DURDUR:
                return group == DeviceType.CAMERA;
            default:
                return true;
        }
    }

    /** Formdaki seçimlerden bir HomeAction nesnesi üretir; eksik / hatalı alan varsa istisna fırlatır. */
    public HomeAction build() throws SmartHomeException {
        ActionType type = (ActionType) typeCombo.getSelectedItem();
        if (type == null) {
            throw new InvalidValueException("Eylem türü seçilmelidir.");
        }
        switch (type) {
            case SENARYO_CALISTIR:
                if (sceneCombo.getSelectedItem() == null) {
                    throw new InvalidValueException("Çalıştırılacak senaryo seçilmelidir.");
                }
                return HomeAction.runScene((String) sceneCombo.getSelectedItem());
            case GUVENLIK_MODU:
                return HomeAction.setSecurity((SecurityMode) modeCombo.getSelectedItem());
            case BILDIRIM:
                return HomeAction.notify(textField.getText());
            default:
                break;
        }
        Target target = (Target) targetCombo.getSelectedItem();
        if (target == null) {
            throw new InvalidValueException("Bu eylem için uygun bir hedef cihaz bulunamadı.");
        }
        int value = 0;
        if (type.needsValue()) {
            value = Validator.parseInt(valueField.getText(), "Değer");
            boolean thermostat = target.group == DeviceType.THERMOSTAT
                    || (target.deviceId != null && home.findDevice(target.deviceId).getType() == DeviceType.THERMOSTAT);
            if (thermostat) {
                Validator.requireRange(value, 5, 35, "Termostat sıcaklığı");
            } else {
                Validator.requireRange(value, 0, 100, "Seviye (%)");
            }
        }
        if (target.deviceId != null) {
            return HomeAction.forDevice(type, target.deviceId, value);
        }
        return HomeAction.forGroup(type, target.group, value);
    }
}
