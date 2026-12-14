package akilliev.automation;

import akilliev.exceptions.InvalidValueException;
import akilliev.model.Validator;
import akilliev.service.SmartHome;

import java.time.LocalDateTime;

/** İç veya dış sıcaklık bir eşik değeri geçtiğinde çalışan kural. */
public class TemperatureRule extends AutomationRule {
    private static final long serialVersionUID = 1L;

    /** Karşılaştırma yönü. */
    public enum Comparison {
        USTUNE_CIKARSA("üstüne çıkarsa"), ALTINA_DUSERSE("altına düşerse");

        private final String label;

        Comparison(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Hangi sıcaklığın izleneceği. */
    public enum Source {
        IC_ORTAM("İç sıcaklık"), DIS_ORTAM("Dış sıcaklık");

        private final String label;

        Source(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final Source source;
    private final Comparison comparison;
    private final double threshold;

    public TemperatureRule(int id, String name, Source source, Comparison comparison, double threshold,
                           HomeAction action) throws InvalidValueException {
        super(id, name, action);
        if (source == null || comparison == null) {
            throw new InvalidValueException("Sıcaklık kaynağı ve karşılaştırma türü seçilmelidir.");
        }
        this.source = source;
        this.comparison = comparison;
        this.threshold = Validator.requireRange(threshold, -20, 50, "Eşik sıcaklığı");
    }

    @Override
    protected boolean checkCondition(SmartHome home, LocalDateTime now) {
        double value = source == Source.IC_ORTAM ? home.getAverageIndoorTemperature() : home.getOutdoorTemperature();
        if (comparison == Comparison.USTUNE_CIKARSA) {
            return value > threshold;
        }
        return value < threshold;
    }

    @Override
    public String getTriggerDescription() {
        return String.format("%s %.1f°C %s", source, threshold, comparison);
    }

    @Override
    public String getTypeName() {
        return "Sıcaklık";
    }
}
