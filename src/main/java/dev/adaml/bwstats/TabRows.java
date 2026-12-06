package dev.adaml.bwstats;

/** Rows per tab column, read by the tab mixin. */
public final class TabRows {

    /** 0 = vanilla's 20. Set right before the tab list is drawn. */
    public static volatile int rows;
    /** Set once the mixin has run, i.e. Lunar applied it. */
    public static volatile boolean mixinWorks;

    private TabRows() {
    }

    public static int rowsPerColumn(int vanilla) {
        mixinWorks = true;
        return rows > 0 ? rows : vanilla;
    }
}
