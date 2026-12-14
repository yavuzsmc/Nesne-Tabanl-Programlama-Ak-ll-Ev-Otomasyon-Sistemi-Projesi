package akilliev.service;

import akilliev.exceptions.SmartHomeException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.BufferedInputStream;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Kalıcı veri katmanı: evin tüm durumu (cihazlar, kurallar, günlük...) dosyaya kaydedilir.
 * Tüm dosya işlemleri try-catch ile korunur; hata olursa anlaşılır bir SmartHomeException üretilir.
 */
public class DataStore {
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final File baseDir;
    private final File dataFile;

    public DataStore() {
        this(new File(System.getProperty("user.dir")));
    }

    public DataStore(File baseDir) {
        this.baseDir = baseDir;
        this.dataFile = new File(new File(baseDir, "data"), "akilli_ev_verileri.dat");
    }

    public File getDataFile() {
        return dataFile;
    }

    public void save(SmartHome home) throws SmartHomeException {
        File dir = dataFile.getParentFile();
        if (!dir.exists() && !dir.mkdirs()) {
            throw new SmartHomeException("Veri klasörü oluşturulamadı: " + dir.getAbsolutePath());
        }
        File temp = new File(dir, dataFile.getName() + ".tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(new FileOutputStream(temp)))) {
            out.writeObject(home);
        } catch (IOException e) {
            throw new SmartHomeException("Veriler kaydedilemedi: " + e.getMessage(), e);
        }
        try {
            // Önce geçici dosyaya yazıp sonra taşımak, yazma sırasında kapanırsa veri bozulmasını önler.
            Files.move(temp.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new SmartHomeException("Kayıt dosyası güncellenemedi: " + e.getMessage(), e);
        }
    }

    /** Kayıtlı evi yükler. Dosya yoksa null döner, bozuksa SmartHomeException fırlatır. */
    public SmartHome load() throws SmartHomeException {
        if (!dataFile.exists()) {
            return null;
        }
        try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(new FileInputStream(dataFile)))) {
            Object obj = in.readObject();
            if (!(obj instanceof SmartHome)) {
                throw new SmartHomeException("Veri dosyası beklenen formatta değil.");
            }
            return (SmartHome) obj;
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            backupCorruptFile();
            throw new SmartHomeException("Kayıtlı veriler okunamadı (" + e.getClass().getSimpleName()
                    + "). Varsayılan ev yüklendi, eski dosya yedeklendi.", e);
        }
    }

    private void backupCorruptFile() {
        File backup = new File(dataFile.getParentFile(), "bozuk_yedek_" + LocalDateTime.now().format(FILE_STAMP) + ".dat");
        if (!dataFile.renameTo(backup)) {
            // Yeniden adlandırılamazsa sorun değil; dosya bir sonraki kayıtta üzerine yazılır.
            System.err.println("Bozuk veri dosyası yedeklenemedi: " + dataFile.getAbsolutePath());
        }
    }

    public void deleteSavedData() {
        if (dataFile.exists() && !dataFile.delete()) {
            System.err.println("Veri dosyası silinemedi: " + dataFile.getAbsolutePath());
        }
    }

    /** Olay günlüğünü UTF-8 metin dosyası olarak dışa aktarır. */
    public File exportLog(SmartHome home) throws SmartHomeException {
        File dir = new File(baseDir, "disa_aktarim");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new SmartHomeException("Dışa aktarım klasörü oluşturulamadı.");
        }
        File file = new File(dir, "olay_gunlugu_" + LocalDateTime.now().format(FILE_STAMP) + ".txt");
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write("AKILLI EV OTOMASYONU - OLAY GÜNLÜĞÜ");
            writer.newLine();
            writer.write("Ev: " + home.getHomeName() + "   |   Kayıt sayısı: " + home.getEventLog().size());
            writer.newLine();
            writer.write("--------------------------------------------------------------------------");
            writer.newLine();
            for (LogEntry entry : home.getEventLog().getEntries()) {
                writer.write(entry.toString());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new SmartHomeException("Günlük dışa aktarılamadı: " + e.getMessage(), e);
        }
        return file;
    }

    /** Kamera görüntüsünü PNG olarak kaydeder. */
    public File saveSnapshot(BufferedImage image, String cameraName) throws SmartHomeException {
        if (image == null) {
            throw new SmartHomeException("Kaydedilecek görüntü yok.");
        }
        File dir = new File(baseDir, "kamera_kayitlari");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new SmartHomeException("Kamera kayıt klasörü oluşturulamadı.");
        }
        String safeName = cameraName.replaceAll("[^A-Za-z0-9ğüşıöçĞÜŞİÖÇ]+", "_");
        File file = new File(dir, safeName + "_" + LocalDateTime.now().format(FILE_STAMP) + ".png");
        try {
            if (!ImageIO.write(image, "png", file)) {
                throw new SmartHomeException("PNG yazıcı bulunamadı.");
            }
        } catch (IOException e) {
            throw new SmartHomeException("Fotoğraf kaydedilemedi: " + e.getMessage(), e);
        }
        return file;
    }
}
