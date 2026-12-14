package akilliev.model;

/**
 * Açılıp kapatılabilen her nesnenin uyması gereken sözleşme (arayüz).
 * Varsayılan (default) toggle metodu, arayüzlerde de davranış tanımlanabileceğini gösterir.
 */
public interface Controllable {
    void turnOn();

    void turnOff();

    boolean isOn();

    default void toggle() {
        if (isOn()) {
            turnOff();
        } else {
            turnOn();
        }
    }
}
