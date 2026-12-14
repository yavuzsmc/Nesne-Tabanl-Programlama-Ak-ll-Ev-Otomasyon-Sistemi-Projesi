package akilliev.model;

/** Elektrik tüketen cihazların anlık gücünü (Watt) raporlaması için arayüz. */
public interface EnergyConsumer {
    double getPowerUsage();
}
