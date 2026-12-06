package dev.adaml.bwstats;

/** One player's Bed Wars numbers. {@code nicked} means Hypixel has no such player (a nick). */
public final class PlayerStats {

    public final boolean nicked;
    public final int star;
    public final int finalKills;
    public final int finalDeaths;

    public PlayerStats(boolean nicked, int star, int finalKills, int finalDeaths) {
        this.nicked = nicked;
        this.star = star;
        this.finalKills = finalKills;
        this.finalDeaths = finalDeaths;
    }

    public double fkdr() {
        return this.finalDeaths == 0 ? this.finalKills : (double) this.finalKills / this.finalDeaths;
    }

    private static final String[] PRESTIGE = {
            "§7", "§f", "§6", "§b", "§2", "§3", "§4", "§d", "§9", "§5"};
    private static final String RAINBOW = "c6eabd5";

    /** "[123✫]" coloured by prestige; 1000+ is drawn rainbow. */
    public String starTag() {
        if (this.nicked) {
            return "§c[NICK]";
        }
        char symbol = this.star >= 2100 ? '⚝' : this.star >= 1100 ? '✪' : '✫';
        String text = "[" + this.star + symbol + "]";
        if (this.star < 1000) {
            return PRESTIGE[this.star / 100] + text;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            sb.append('§').append(RAINBOW.charAt(i % RAINBOW.length())).append(text.charAt(i));
        }
        return sb.toString();
    }

    public String fkdrTag() {
        if (this.nicked) {
            return "";
        }
        double v = fkdr();
        String color = v < 1 ? "§7" : v < 2 ? "§f" : v < 3 ? "§e" : v < 5 ? "§6" : v < 10 ? "§c" : "§4";
        return color + String.format(java.util.Locale.ROOT, "%.2f", v);
    }
}
