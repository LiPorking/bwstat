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
    /** true = its own line above the name tag, false = right after the name. */
    public static boolean headAbove = true;
    public static boolean self = true;
    /** How many lines above the name the star sits; 2 clears Lunar's "Level:" line. */
    public static int headLines = 2;
    /** true = everywhere on Hypixel (lobbies too), false = only where the sidebar says BED WARS. */
    public static boolean everywhere = true;
    public static boolean fitTab = true;
    public static boolean hideNpcs = true;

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
            headAbove = Boolean.parseBoolean(p.getProperty("headAbove", "true"));
            self = Boolean.parseBoolean(p.getProperty("self", "true"));
            try {
                headLines = Math.max(1, Math.min(4, Integer.parseInt(p.getProperty("headLines", "2").trim())));
            } catch (NumberFormatException e) {
                headLines = 2;
            }
            everywhere = Boolean.parseBoolean(p.getProperty("everywhere", "true"));
            fitTab = Boolean.parseBoolean(p.getProperty("fitTab", "true"));
            hideNpcs = Boolean.parseBoolean(p.getProperty("hideNpcs", "true"));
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
        p.setProperty("headAbove", Boolean.toString(headAbove));
        p.setProperty("self", Boolean.toString(self));
        p.setProperty("headLines", Integer.toString(headLines));
        p.setProperty("everywhere", Boolean.toString(everywhere));
        p.setProperty("fitTab", Boolean.toString(fitTab));
        p.setProperty("hideNpcs", Boolean.toString(hideNpcs));
        file.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(file)) {
            p.store(out, "BedWars Stats");
        } catch (IOException ignored) {
            // nothing useful to do
        }
    }
}
