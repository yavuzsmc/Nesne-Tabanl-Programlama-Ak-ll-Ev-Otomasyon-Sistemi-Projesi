package akilliev.ui;

import akilliev.model.DeviceType;
import akilliev.ui.components.VectorIcon;

import java.awt.Color;

/** Her cihaz tipinin arayüzdeki ikonu ve rengi. */
public final class DeviceStyle {

    private DeviceStyle() {
    }

    public static VectorIcon.Kind icon(DeviceType type) {
        switch (type) {
            case LIGHT:
                return VectorIcon.Kind.BULB;
            case THERMOSTAT:
                return VectorIcon.Kind.THERMO;
            case CAMERA:
                return VectorIcon.Kind.CAMERA;
            case LOCK:
                return VectorIcon.Kind.LOCK;
            case CURTAIN:
                return VectorIcon.Kind.CURTAIN;
            case PLUG:
                return VectorIcon.Kind.PLUG;
            case SMOKE_DETECTOR:
                return VectorIcon.Kind.SMOKE;
            case MOTION_SENSOR:
                return VectorIcon.Kind.MOTION;
            case ROBOT_VACUUM:
                return VectorIcon.Kind.VACUUM;
            default:
                return VectorIcon.Kind.GRID;
        }
    }

    public static Color color(DeviceType type) {
        switch (type) {
            case LIGHT:
                return Theme.YELLOW;
            case THERMOSTAT:
                return Theme.ORANGE;
            case CAMERA:
                return Theme.CYAN;
            case LOCK:
                return Theme.PURPLE;
            case CURTAIN:
                return Theme.TEAL;
            case PLUG:
                return Theme.GREEN;
            case SMOKE_DETECTOR:
                return Theme.RED;
            case MOTION_SENSOR:
                return Theme.PINK;
            case ROBOT_VACUUM:
                return Theme.ACCENT;
            default:
                return Theme.ACCENT;
        }
    }

    public static VectorIcon.Kind sceneIcon(String key) {
        if (key == null) {
            return VectorIcon.Kind.SCENE;
        }
        switch (key) {
            case "SUN":
                return VectorIcon.Kind.SUN;
            case "MOON":
                return VectorIcon.Kind.MOON;
            case "HOME":
                return VectorIcon.Kind.HOME;
            case "AWAY":
                return VectorIcon.Kind.AWAY;
            case "FILM":
                return VectorIcon.Kind.FILM;
            default:
                return VectorIcon.Kind.SCENE;
        }
    }

    public static Color sceneColor(String key) {
        if (key == null) {
            return Theme.PURPLE;
        }
        switch (key) {
            case "SUN":
                return Theme.ORANGE;
            case "MOON":
                return Theme.ACCENT;
            case "HOME":
                return Theme.GREEN;
            case "AWAY":
                return Theme.PINK;
            case "FILM":
                return Theme.CYAN;
            default:
                return Theme.PURPLE;
        }
    }
}
