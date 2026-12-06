package dev.adaml.bwstats;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

/** {@code config/bwstats.cfg}. The API key lives only here, on this computer. */
public class BwStatsConfig {

    public static File file;

    public static String apiKey = "";
    public static boolean tab = true;
    public static boolean head = true;
    public static boolean fkdr = true;

    public static void load() {
        if (file == null || !file.isFile()) {
            return;
        }
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            p.load(in);
            apiKey = p.getProperty("apiKey", "").trim();
            tab = Boolean.parseBoolean(p.getProperty("tab", "true"));
            head = Boolean.parseBoolean(p.getProperty("head", "true"));
            fkdr = Boolean.parseBoolean(p.getProperty("fkdr", "true"));
        } catch (IOException ignored) {
            // defaults
        }
    }

    public static void save() {
        if (file == null) {
            return;
        }
        Properties p = new Properties();
        p.setProperty("apiKey", apiKey);
        p.setProperty("tab", Boolean.toString(tab));
        p.setProperty("head", Boolean.toString(head));
        p.setProperty("fkdr", Boolean.toString(fkdr));
        file.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(file)) {
            p.store(out, "BedWars Stats");
        } catch (IOException ignored) {
            // nothing useful to do
        }
    }
}
