package akilliev.ui.dialogs;

import akilliev.automation.HomeAction;
import akilliev.automation.Scene;
import akilliev.exceptions.InvalidValueException;
import akilliev.ui.AppContext;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.VectorIcon;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/** Kullanıcının kendi senaryosunu oluşturduğu pencere. */
public class SceneEditorDialog extends BaseDialog {
    private static final long serialVersionUID = 1L;

    private static final String[] ICON_KEYS = {"SCENE", "SUN", "MOON", "HOME", "AWAY", "FILM"};
    private static final String[] ICON_NAMES = {"Yıldız", "Güneş", "Ay", "Ev", "Çıkış", "Film"};

    private final List<HomeAction> actions = new ArrayList<>();
    private final DefaultListModel<String> listModel = new DefaultListModel<>();

    public SceneEditorDialog(Component parent, AppContext ctx) {
        super(parent, "Yeni Senaryo Oluştur", VectorIcon.Kind.SCENE, Theme.PURPLE);

        JPanel body = new JPanel(new GridLayout(1, 2, 22, 0));
        body.setOpaque(false);
        body.setPreferredSize(new Dimension(820, 470));

        FormPanel left = new FormPanel();
        JTextField name = Theme.textField(20);
        left.addRow("Senaryo adı", name);
        JTextField desc = Theme.textField(20);
        left.addRow("Açıklama", desc);
        JComboBox<String> icon = Theme.combo(ICON_NAMES);
        left.addRow("Simge", icon);

        ActionBuilderPanel builder = new ActionBuilderPanel(ctx.home(), false);
        left.addFull(Theme.label("Eylem ekle", Theme.semibold(14), Theme.TEXT));
        left.addFull(builder);
        ModernButton addAction = new ModernButton("Listeye Ekle", ModernButton.Variant.SECONDARY, VectorIcon.Kind.PLUS);
        addAction.addActionListener(e -> UiActions.run(this, () -> {
            HomeAction a = builder.build();
            if (actions.size() >= Scene.MAX_ACTIONS) {
                throw new InvalidValueException("En fazla " + Scene.MAX_ACTIONS + " eylem eklenebilir.");
            }
            actions.add(a);
            listModel.addElement((actions.size()) + ". " + a.describe(ctx.home()));
        }));
        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        addRow.setOpaque(false);
        addRow.add(addAction);
        left.addFull(addRow);
        JScrollPane leftScroll = Theme.scroll(left);
        body.add(leftScroll);

        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.setOpaque(false);
        right.add(Theme.label("Senaryodaki eylemler (sırayla çalışır)", Theme.semibold(14), Theme.TEXT), BorderLayout.NORTH);
        JList<String> list = new JList<>(listModel);
        list.setBackground(Theme.INPUT);
        list.setForeground(Theme.TEXT);
        list.setFont(Theme.font(13));
        list.setFixedCellHeight(30);
        list.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane sp = Theme.scroll(list);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));
        right.add(sp, BorderLayout.CENTER);
        ModernButton remove = new ModernButton("Seçili Eylemi Kaldır", ModernButton.Variant.GHOST, VectorIcon.Kind.TRASH);
        remove.addActionListener(e -> {
            int idx = list.getSelectedIndex();
            if (idx >= 0) {
                actions.remove(idx);
                listModel.clear();
                for (int i = 0; i < actions.size(); i++) {
                    listModel.addElement((i + 1) + ". " + actions.get(i).describe(ctx.home()));
                }
            }
        });
        JPanel rb = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        rb.setOpaque(false);
        rb.add(remove);
        right.add(rb, BorderLayout.SOUTH);
        body.add(right);
        setBody(body);

        addFooterButton("Vazgeç", ModernButton.Variant.GHOST, this::dispose);
        ModernButton save = addFooterButton("Senaryoyu Kaydet", ModernButton.Variant.PRIMARY, () -> {
            boolean ok = UiActions.run(this, () -> {
                Scene scene = new Scene(name.getText(), desc.getText(), ICON_KEYS[icon.getSelectedIndex()], false);
                for (HomeAction a : actions) {
                    scene.addAction(a);
                }
                ctx.home().addScene(scene);
            });
            if (ok) {
                dispose();
            }
        });
        setDefaultButton(save);
    }
}
