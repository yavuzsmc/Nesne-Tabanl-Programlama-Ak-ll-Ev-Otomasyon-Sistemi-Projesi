package akilliev.ui.pages;

import akilliev.automation.HomeAction;
import akilliev.automation.Scene;
import akilliev.service.SmartHome;
import akilliev.ui.AppContext;
import akilliev.ui.DeviceStyle;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.RoundedPanel;
import akilliev.ui.components.StatCard;
import akilliev.ui.components.VectorIcon;
import akilliev.ui.components.WrapLayout;
import akilliev.ui.dialogs.Dialogs;
import akilliev.ui.dialogs.SceneEditorDialog;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Senaryolar: hazır ve kullanıcı tanımlı senaryoları çalıştırma, oluşturma ve silme. */
public class ScenesPage extends BasePage {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final List<Runnable> updaters = new ArrayList<>();

    public ScenesPage(AppContext ctx) {
        super(ctx);
    }

    @Override
    protected void build() {
        SmartHome home = ctx.home();
        updaters.clear();

        ModernButton create = new ModernButton("Yeni Senaryo", ModernButton.Variant.PRIMARY, VectorIcon.Kind.PLUS);
        create.setEnabled(ctx.canManageAutomation());
        if (!ctx.canManageAutomation()) {
            create.setToolTipText(ctx.user().getRoleName() + " rolü senaryo oluşturamaz");
        }
        create.addActionListener(e -> new SceneEditorDialog(this, ctx).showDialog());
        JLabel info = new JLabel(Dialogs.html("Senaryolar, birden fazla cihazı tek tıkla istenen duruma getirir. "
                + "Bir eylem hata verse bile (ör. cihaz silinmişse) diğer eylemler çalışmaya devam eder.", 700));
        info.setFont(Theme.font(13));
        info.setForeground(Theme.TEXT_MUTED);
        JPanel top = new JPanel(new BorderLayout(20, 0));
        top.setOpaque(false);
        top.add(info, BorderLayout.CENTER);
        top.add(flow(FlowLayout.RIGHT, 0, create), BorderLayout.EAST);
        addSection(top);

        JPanel grid = new JPanel(new WrapLayout(FlowLayout.LEFT, 16, 16));
        grid.setOpaque(false);
        for (Scene scene : home.getScenes()) {
            grid.add(sceneCard(scene));
        }
        addSection(grid);
    }

    private RoundedPanel sceneCard(Scene scene) {
        Color color = DeviceStyle.sceneColor(scene.getIconKey());
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setAccentGlow(color);
        card.setBorder(new EmptyBorder(18, 18, 16, 18));
        card.setPreferredSize(new Dimension(330, 236));

        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.add(new StatCard.IconBadge(DeviceStyle.sceneIcon(scene.getIconKey()), color, 46), BorderLayout.WEST);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(Theme.label(scene.getName(), Theme.semibold(16), Theme.TEXT));
        titles.add(Theme.label(scene.isBuiltIn() ? "Hazır senaryo" : "Özel senaryo", Theme.font(12),
                scene.isBuiltIn() ? Theme.TEXT_DIM : Theme.PURPLE));
        head.add(titles, BorderLayout.CENTER);
        card.add(head, BorderLayout.NORTH);

        JPanel middle = new JPanel();
        middle.setOpaque(false);
        middle.setLayout(new BoxLayout(middle, BoxLayout.Y_AXIS));
        JLabel desc = new JLabel(Dialogs.html(scene.getDescription(), 280));
        desc.setFont(Theme.font(12.5f));
        desc.setForeground(Theme.TEXT_MUTED);
        middle.add(desc);
        middle.add(javax.swing.Box.createVerticalStrut(8));
        JLabel stats = Theme.label("", Theme.font(12), Theme.TEXT_DIM);
        middle.add(stats);
        card.add(middle, BorderLayout.CENTER);
        updaters.add(() -> stats.setText(scene.getActions().size() + " eylem • " + scene.getActivationCount()
                + " kez çalıştırıldı" + (scene.getLastActivatedAt() == null ? ""
                : " • son: " + scene.getLastActivatedAt().format(TIME))));

        ModernButton run = new ModernButton("Çalıştır", ModernButton.Variant.PRIMARY, VectorIcon.Kind.PLAY);
        run.setCustomColor(Theme.mix(color, Theme.BG, 0.25));
        run.addActionListener(e -> UiActions.run(this, () -> {
            Scene.Result r = ctx.home().activateScene(scene.getName());
            if (!r.getErrors().isEmpty()) {
                Dialogs.info(this, "Senaryo Kısmen Çalıştı", r.getSuccessCount() + " eylem başarılı, "
                        + r.getErrors().size() + " eylem çalıştırılamadı:\n• " + String.join("\n• ", r.getErrors()));
            }
        }));
        ModernButton details = new ModernButton("Eylemler", ModernButton.Variant.GHOST, VectorIcon.Kind.LIST);
        details.addActionListener(e -> {
            StringBuilder sb = new StringBuilder();
            int i = 1;
            for (HomeAction a : scene.getActions()) {
                sb.append(i++).append(". ").append(a.describe(ctx.home())).append('\n');
            }
            Dialogs.info(this, scene.getName() + " — Eylemler", sb.toString().trim());
        });
        JPanel buttons = flow(FlowLayout.LEFT, 8, run, details);
        if (!scene.isBuiltIn()) {
            ModernButton delete = new ModernButton("", ModernButton.Variant.GHOST, VectorIcon.Kind.TRASH);
            delete.setToolTipText("Senaryoyu sil");
            delete.setEnabled(ctx.canManageAutomation());
            delete.addActionListener(e -> {
                if (Dialogs.confirm(this, "Senaryoyu Sil", "\"" + scene.getName() + "\" senaryosu silinsin mi?", "Sil", true)) {
                    UiActions.run(this, () -> ctx.home().removeScene(scene.getName()));
                }
            });
            buttons.add(delete);
        }
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    @Override
    public void refreshState() {
        for (Runnable r : updaters) {
            r.run();
        }
    }
}
