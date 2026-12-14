package akilliev.automation;

import akilliev.exceptions.InvalidValueException;
import akilliev.model.Validator;
import akilliev.service.SmartHome;

import java.time.DayOfWeek;
import java.time.LocalDateTime;

/** Belirli bir saatte (ör. her gün 07:30) çalışan zaman tabanlı kural. */
public class TimeRule extends AutomationRule {
    private static final long serialVersionUID = 1L;

    /** Kuralın hangi günlerde çalışacağı. */
    public enum DayFilter {
        HER_GUN("Her gün"), HAFTA_ICI("Hafta içi"), HAFTA_SONU("Hafta sonu");

        private final String label;

        DayFilter(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final int hour;
    private final int minute;
    private final DayFilter dayFilter;

    public TimeRule(int id, String name, int hour, int minute, DayFilter dayFilter, HomeAction action) throws InvalidValueException {
        super(id, name, action);
        this.hour = Validator.requireRange(hour, 0, 23, "Saat");
        this.minute = Validator.requireRange(minute, 0, 59, "Dakika");
        this.dayFilter = dayFilter == null ? DayFilter.HER_GUN : dayFilter;
    }

    @Override
    protected boolean checkCondition(SmartHome home, LocalDateTime now) {
        if (now.getHour() != hour || now.getMinute() != minute) {
            return false;
        }
        DayOfWeek day = now.getDayOfWeek();
        boolean weekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
        switch (dayFilter) {
            case HAFTA_ICI:
                return !weekend;
            case HAFTA_SONU:
                return weekend;
            case HER_GUN:
            default:
                return true;
        }
    }

    @Override
    public String getTriggerDescription() {
        return String.format("%s %02d:%02d", dayFilter.getLabel(), hour, minute);
    }

    @Override
    public String getTypeName() {
        return "Zaman";
    }

    public int getHour() {
        return hour;
    }

    public int getMinute() {
        return minute;
    }
}
