package akilliev.ui.dialogs;

import akilliev.automation.AutomationRule;
import akilliev.automation.EnergyRule;
import akilliev.automation.HomeAction;
import akilliev.automation.TemperatureRule;
import akilliev.automation.TimeRule;
import akilliev.exceptions.InvalidValueException;
import akilliev.model.Validator;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.VectorIcon;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;

/** Yeni otomasyon kuralı oluşturma penceresi: EĞER (tetikleyici) İSE (eylem). */
public class RuleEditorDialog extends BaseDialog {
    private static final long serialVersionUID = 1L;

    private static final String[] TRIGGER_TYPES = {"Zaman (her gün belirli saatte)", "Sıcaklık eşiği", "Enerji limiti"};

    public RuleEditorDialog(Component parent, AppContext ctx) {
        super(parent, "Yeni Otomasyon Kuralı", VectorIcon.Kind.AUTOMATION, Theme.CYAN);
        SmartHome home = ctx.home();

        JPanel body = new JPanel(new GridLayout(1, 2, 22, 0));
        body.setOpaque(false);
        body.setPreferredSize(new Dimension(780, 430));

        // ---------------- EĞER
        FormPanel left = new FormPanel();
        left.addFull(Theme.label("EĞER (tetikleyici)", Theme.semibold(14), Theme.CYAN));
        JTextField name = Theme.textField(20);
        left.addRow("Kural adı", name);
        JComboBox<String> triggerType = Theme.combo(TRIGGER_TYPES);
        left.addRow("Tetikleyici türü", triggerType);

        JTextField time = Theme.textField(6);
        time.setText("07:30");
        JLabel timeLabel = left.addRow("Saat (SS:DD)", time);
        JComboBox<TimeRule.DayFilter> days = Theme.combo(TimeRule.DayFilter.values());
        JLabel daysLabel = left.addRow("Günler", days);

        JComboBox<TemperatureRule.Source> source = Theme.combo(TemperatureRule.Source.values());
        JLabel sourceLabel = left.addRow("İzlenen sıcaklık", source);
        JComboBox<TemperatureRule.Comparison> comparison = Theme.combo(TemperatureRule.Comparison.values());
        JLabel compLabel = left.addRow("Koşul", comparison);
        JTextField threshold = Theme.textField(6);
        threshold.setText("26");
        JLabel thresholdLabel = left.addRow("Eşik sıcaklığı (°C)", threshold);

        JTextField limit = Theme.textField(6);
        limit.setText("3000");
        JLabel limitLabel = left.addRow("Güç limiti (W)", limit);
        left.addHint("İpucu: Ayarlar veya üst çubuktan simülasyonu hızlandırarak kuralın çalışmasını birkaç saniyede izleyebilirsiniz.");

        Runnable updateTrigger = () -> {
            int t = triggerType.getSelectedIndex();
            timeLabel.setVisible(t == 0);
            time.setVisible(t == 0);
            daysLabel.setVisible(t == 0);
            days.setVisible(t == 0);
            sourceLabel.setVisible(t == 1);
            source.setVisible(t == 1);
            compLabel.setVisible(t == 1);
            comparison.setVisible(t == 1);
            thresholdLabel.setVisible(t == 1);
            threshold.setVisible(t == 1);
            limitLabel.setVisible(t == 2);
            limit.setVisible(t == 2);
            left.revalidate();
            left.repaint();
        };
        triggerType.addActionListener(e -> updateTrigger.run());
        updateTrigger.run();
        // Uzun seçenek metinleri sütunu taşırmasın: alanlar sütun genişliğine yayılır.
        for (JComponent c : new JComponent[]{name, triggerType, time, days, source, comparison, threshold, limit}) {
            c.setPreferredSize(new Dimension(120, 36));
        }
        body.add(left);

        // ---------------- İSE
        FormPanel right = new FormPanel();
        right.addFull(Theme.label("İSE (yapılacak eylem)", Theme.semibold(14), Theme.GREEN));
        ActionBuilderPanel builder = new ActionBuilderPanel(home, true);
        right.addFull(builder);
        body.add(right);
        setBody(body);

        addFooterButton("Vazgeç", ModernButton.Variant.GHOST, this::dispose);
        ModernButton save = addFooterButton("Kuralı Kaydet", ModernButton.Variant.PRIMARY, () -> {
            boolean ok = UiActions.run(this, () -> {
                HomeAction action = builder.build();
                AutomationRule rule;
                switch (triggerType.getSelectedIndex()) {
                    case 0: {
                        String[] parts = Validator.requireText(time.getText(), "Saat", 5).split(":");
                        if (parts.length != 2) {
                            throw new InvalidValueException("Saat SS:DD biçiminde olmalıdır (ör. 07:30).");
                        }
                        int h = Validator.parseInt(parts[0], "Saat");
                        int m = Validator.parseInt(parts[1], "Dakika");
                        rule = new TimeRule(home.nextRuleId(), name.getText(), h, m,
                                (TimeRule.DayFilter) days.getSelectedItem(), action);
                        break;
                    }
                    case 1:
                        rule = new TemperatureRule(home.nextRuleId(), name.getText(),
                                (TemperatureRule.Source) source.getSelectedItem(),
                                (TemperatureRule.Comparison) comparison.getSelectedItem(),
                                Validator.parseDouble(threshold.getText(), "Eşik sıcaklığı"), action);
                        break;
                    default:
                        rule = new EnergyRule(home.nextRuleId(), name.getText(),
                                Validator.parseInt(limit.getText(), "Güç limiti"), action);
                        break;
                }
                home.addRule(rule);
            });
            if (ok) {
                dispose();
            }
        });
        setDefaultButton(save);
    }
}
