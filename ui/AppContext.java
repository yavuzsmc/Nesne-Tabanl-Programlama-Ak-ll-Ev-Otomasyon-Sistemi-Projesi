package akilliev.ui;

import akilliev.model.users.User;
import akilliev.service.DataStore;
import akilliev.service.SimulationEngine;
import akilliev.service.SmartHome;

/** Arayüz sayfalarının ihtiyaç duyduğu ortak nesneleri (ev, kullanıcı, motor, kayıt) taşıyan bağlam. */
public class AppContext {
    private final SmartHome home;
    private final User user;
    private final SimulationEngine engine;
    private final DataStore store;
    private MainFrame frame;

    public AppContext(SmartHome home, User user, SimulationEngine engine, DataStore store) {
        this.home = home;
        this.user = user;
        this.engine = engine;
        this.store = store;
    }

    public SmartHome home() {
        return home;
    }

    public User user() {
        return user;
    }

    public SimulationEngine engine() {
        return engine;
    }

    public DataStore store() {
        return store;
    }

    public MainFrame frame() {
        return frame;
    }

    void setFrame(MainFrame frame) {
        this.frame = frame;
    }

    public boolean canManageDevices() {
        return user.canManageDevices();
    }

    public boolean canManageAutomation() {
        return user.canManageAutomation();
    }

    public boolean canChangeSettings() {
        return user.canChangeSettings();
    }

    public void navigate(PageKey key) {
        if (frame != null) {
            frame.showPage(key);
        }
    }

    public void showRoom(String room) {
        if (frame != null) {
            frame.showRoom(room);
        }
    }

    /** Model değişti: tüm görünür bileşenleri yenile. */
    public void changed() {
        home.fireStateChanged();
    }
}
