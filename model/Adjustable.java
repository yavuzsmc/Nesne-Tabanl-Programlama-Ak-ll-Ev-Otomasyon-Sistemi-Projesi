package akilliev.model;

import akilliev.exceptions.InvalidValueException;

/**
 * Bir seviyesi (parlaklık, sıcaklık, açıklık oranı...) ayarlanabilen cihazlar için arayüz.
 * Arayüz paneli bu arayüzü uygulayan HER cihaz için otomatik olarak bir kaydırıcı üretir
 * (çok biçimlilik / polymorphism örneği).
 */
public interface Adjustable {
    int getLevel();

    void setLevel(int level) throws InvalidValueException;

    int getMinLevel();

    int getMaxLevel();

    String getLevelLabel();

    String getLevelUnit();
}
