package akilliev.ui.dialogs;

import akilliev.model.LogLevel;
import akilliev.model.devices.SecurityCamera;
import akilliev.ui.AppContext;
import akilliev.ui.Theme;
import akilliev.ui.UiActions;
import akilliev.ui.components.CameraFeed;
import akilliev.ui.components.ModernButton;
import akilliev.ui.components.VectorIcon;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.io.File;

/** Kamerayı büyük ekranda izleme penceresi. */
public class CameraViewerDialog extends BaseDialog {
    private static final long serialVersionUID = 1L;

    public CameraViewerDialog(Component parent, AppContext ctx, SecurityCamera camera) {
        super(parent, camera.getName() + " — Canlı Görüntü", VectorIcon.Kind.CAMERA, Theme.CYAN);
        CameraFeed feed = new CameraFeed(camera, () -> ctx.engine().getDisplayTime());
        feed.setPreferredSize(new Dimension(960, 540));
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(feed, BorderLayout.CENTER);
        setBody(body);

        addFooterButton("Kayıt Aç / Kapat", ModernButton.Variant.SECONDARY, () -> {
            if (UiActions.run(this, () -> camera.setRecording(!camera.isRecording()))) {
                ctx.changed();
            }
        });
        addFooterButton("Gece Görüşü", ModernButton.Variant.SECONDARY, () -> {
            if (UiActions.run(this, () -> camera.setNightVision(!camera.isNightVision()))) {
                ctx.changed();
            }
        });
        addFooterButton("Fotoğraf Çek", ModernButton.Variant.PRIMARY, () -> takeSnapshot(this, ctx, feed));
        addFooterButton("Kapat", ModernButton.Variant.GHOST, this::dispose);
    }

    /** Kameradan anlık görüntü alır ve PNG olarak kaydeder. */
    public static void takeSnapshot(Component parent, AppContext ctx, CameraFeed feed) {
        final File[] saved = new File[1];
        boolean ok = UiActions.run(parent, () -> {
            feed.getCamera().registerSnapshot();
            saved[0] = ctx.store().saveSnapshot(feed.capture(1280, 720), feed.getCamera().getName());
        });
        if (ok) {
            ctx.home().log(LogLevel.SUCCESS, feed.getCamera().getName() + ": fotoğraf kaydedildi (" + saved[0].getName() + ").");
            Dialogs.success(parent, "Fotoğraf Kaydedildi", "Görüntü şu konuma kaydedildi:\n" + saved[0].getAbsolutePath());
        }
    }
}
