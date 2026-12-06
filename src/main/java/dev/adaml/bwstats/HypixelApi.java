package dev.adaml.bwstats;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;

import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Looks players up on api.hypixel.net with the user's own key, off the game thread, cached. */
public final class HypixelApi {

    private static final long CACHE_MS = 15L * 60L * 1000L;

    private static final Map<UUID, PlayerStats> CACHE = new ConcurrentHashMap<UUID, PlayerStats>();
    private static final Map<UUID, Long> FETCHED_AT = new ConcurrentHashMap<UUID, Long>();
    private static final Set<UUID> PENDING = ConcurrentHashMap.newKeySet();
    private static final ExecutorService POOL = Executors.newFixedThreadPool(3, r -> {
        Thread t = new Thread(r, "BedWarsStats-API");
        t.setDaemon(true);
        return t;
    });

    private static volatile long pausedUntil;
    private static volatile boolean warnedKey;

    /** Bumped whenever new stats land, so the renderers know to refresh. */
    public static volatile int generation;

    private HypixelApi() {
    }

    public static void clear() {
        CACHE.clear();
        FETCHED_AT.clear();
        warnedKey = false;
        pausedUntil = 0L;
        generation++;
    }

    /** Cached stats, or null; asks for them in the background if missing or stale. */
    public static PlayerStats get(UUID uuid) {
        if (uuid == null || uuid.version() != 4) {
            return null; // Hypixel's NPCs and tab fillers are not version-4 UUIDs
        }
        PlayerStats stats = CACHE.get(uuid);
        Long at = FETCHED_AT.get(uuid);
        boolean stale = at == null || System.currentTimeMillis() - at > CACHE_MS;
        if (stale && !BwStatsConfig.apiKey.isEmpty() && System.currentTimeMillis() > pausedUntil && PENDING.add(uuid)) {
            POOL.execute(() -> {
                try {
                    fetch(uuid);
                } finally {
                    PENDING.remove(uuid);
                }
            });
        }
        return stats;
    }

    private static void fetch(UUID uuid) {
        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) new URL("https://api.hypixel.net/v2/player?uuid="
                    + uuid.toString().replace("-", "")).openConnection();
            con.setRequestProperty("API-Key", BwStatsConfig.apiKey);
            con.setRequestProperty("User-Agent", "BedWarsStats/1.0");
            con.setConnectTimeout(8000);
            con.setReadTimeout(8000);
            int code = con.getResponseCode();
            if (code == 403) {
                pausedUntil = System.currentTimeMillis() + 60000L;
                warn("§cHypixel rejected the API key. Get a new one at developer.hypixel.net, then §f/bwstats key <key>");
                return;
            }
            if (code == 429) {
                String reset = con.getHeaderField("RateLimit-Reset");
                long seconds = 30L;
                try {
                    seconds = Math.max(5L, Long.parseLong(reset.trim()));
                } catch (Exception ignored) {
                    // keep 30
                }
                pausedUntil = System.currentTimeMillis() + seconds * 1000L;
                return;
            }
            if (code != 200) {
                return;
            }
            try (Reader in = new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8)) {
                JsonObject root = new JsonParser().parse(in).getAsJsonObject();
                JsonElement player = root.get("player");
                PlayerStats stats;
                if (player == null || player.isJsonNull()) {
                    stats = new PlayerStats(true, 0, 0, 0);
                } else {
                    JsonObject p = player.getAsJsonObject();
                    int star = getInt(obj(p, "achievements"), "bedwars_level");
                    JsonObject bw = obj(obj(p, "stats"), "Bedwars");
                    stats = new PlayerStats(false, star, getInt(bw, "final_kills_bedwars"), getInt(bw, "final_deaths_bedwars"));
                }
                CACHE.put(uuid, stats);
                FETCHED_AT.put(uuid, System.currentTimeMillis());
                generation++;
            }
        } catch (Exception ignored) {
            // network hiccup: it will be retried next time the player is seen
        } finally {
            if (con != null) {
                con.disconnect();
            }
        }
    }

    private static JsonObject obj(JsonObject parent, String key) {
        if (parent == null) {
            return null;
        }
        JsonElement e = parent.get(key);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
    }

    private static int getInt(JsonObject parent, String key) {
        if (parent == null) {
            return 0;
        }
        JsonElement e = parent.get(key);
        try {
            return e == null || e.isJsonNull() ? 0 : e.getAsInt();
        } catch (Exception ex) {
            return 0;
        }
    }

    public static void warn(String message) {
        if (warnedKey) {
            return;
        }
        warnedKey = true;
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.thePlayer != null) {
                mc.thePlayer.addChatMessage(new ChatComponentText("§6[BW Stats] " + message));
            }
        });
    }
}
