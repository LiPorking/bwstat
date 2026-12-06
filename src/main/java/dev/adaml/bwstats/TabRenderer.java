package dev.adaml.bwstats;

import com.google.common.collect.Ordering;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tab list that fills the screen but otherwise looks exactly like vanilla's - because vanilla draws it.
 *
 * <p>Vanilla starts a new column every 20 players and, past the screen width, squeezes the columns
 * together. Here the mixin lets us choose rows per column: every row count is tried and the one that
 * lets the whole list be drawn biggest wins; if it still does not fit, the list is scaled down.
 * Anything other mods add to the tab (Lunar's icon) keeps working. NPC entries can be left out by
 * taking them out of the player map for the duration of the draw.
 */
public final class TabRenderer {

    private static final int ROW = 9;
    private static final int VANILLA_ROWS = 20;
    /** Room for icons other mods draw in an entry (Lunar's moon) plus vanilla's 5 px column gap. */
    private static final int EXTRA = 15;

    private static Ordering<NetworkPlayerInfo> ordering;
    private static Field footerField;
    private static Field headerField;
    private static Field playerMapField;
    private static boolean reflected;

    private TabRenderer() {
    }

    @SuppressWarnings("unchecked")
    private static void reflect() {
        if (reflected) {
            return;
        }
        reflected = true;
        // looked up by type so it works with obfuscated names
        List<Field> components = new ArrayList<Field>();
        for (Field f : GuiPlayerTabOverlay.class.getDeclaredFields()) {
            try {
                f.setAccessible(true);
                if (Modifier.isStatic(f.getModifiers()) && Ordering.class.isAssignableFrom(f.getType())) {
                    ordering = (Ordering<NetworkPlayerInfo>) f.get(null);
                } else if (IChatComponent.class.isAssignableFrom(f.getType())) {
                    components.add(f); // declared footer, then header
                }
            } catch (Exception ignored) {
                // fallback below
            }
        }
        if (components.size() >= 2) {
            footerField = components.get(0);
            headerField = components.get(1);
        }
        for (Field f : NetHandlerPlayClient.class.getDeclaredFields()) {
            if (Map.class.isAssignableFrom(f.getType()) && !Modifier.isStatic(f.getModifiers())) {
                f.setAccessible(true);
                playerMapField = f;
                break;
            }
        }
    }

    /** False if something could not be found; the caller then leaves vanilla's tab alone. */
    public static boolean available() {
        reflect();
        return ordering != null && footerField != null && headerField != null && playerMapField != null;
    }

    private static IChatComponent get(Field f, GuiPlayerTabOverlay tab) {
        try {
            return (IChatComponent) f.get(tab);
        } catch (Exception e) {
            return null;
        }
    }

    private static void set(Field f, GuiPlayerTabOverlay tab, IChatComponent value) {
        try {
            f.set(tab, value);
        } catch (Exception ignored) {
            // nothing to do
        }
    }

    private static List<String> lines(IChatComponent c, FontRenderer font, int width) {
        return c == null ? Collections.<String>emptyList() : font.listFormattedStringToWidth(c.getFormattedText(), width);
    }

    private static boolean triedMixin;

    @SuppressWarnings("unchecked")
    public static void render(int screenW, int screenH, Scoreboard board, ScoreObjective objective) {
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRendererObj;
        GuiPlayerTabOverlay tab = mc.ingameGUI.getTabList();
        NetHandlerPlayClient net = mc.getNetHandler();

        Map<UUID, NetworkPlayerInfo> map;
        try {
            map = (Map<UUID, NetworkPlayerInfo>) playerMapField.get(net);
        } catch (Exception e) {
            return;
        }

        List<NetworkPlayerInfo> shown = new ArrayList<NetworkPlayerInfo>();
        for (NetworkPlayerInfo info : ordering.sortedCopy(map.values())) {
            if (!(BwStatsConfig.hideNpcs && isNpc(info, tab))) {
                shown.add(info);
            }
        }
        int n = Math.min(80, shown.size()); // vanilla never shows more than 80
        if (n == 0) {
            return;
        }

        boolean hearts = objective != null && objective.getRenderType() == IScoreObjectiveCriteria.EnumRenderType.HEARTS;
        int nameW = 0;
        int scoreW = 0;
        for (NetworkPlayerInfo info : shown.subList(0, n)) {
            nameW = Math.max(nameW, font.getStringWidth(tab.getPlayerName(info)));
            if (objective != null && !hearts) {
                int score = board.getValueFromObjective(info.getGameProfile().getName(), objective).getScorePoints();
                scoreW = Math.max(scoreW, font.getStringWidth(" " + score));
            }
        }
        int objW = objective == null ? 0 : hearts ? 90 : scoreW;
        int colW = 9 + nameW + objW + 13 + EXTRA;

        int headerH = lines(get(headerField, tab), font, screenW - 50).size();
        int footerH = lines(get(footerField, tab), font, screenW - 50).size();
        int fixedH = 10 + (headerH > 0 ? headerH * ROW + 1 : 0) + (footerH > 0 ? footerH * ROW + 1 : 0) + 4;

        // without the mixin vanilla always uses 20 rows, so only that layout can be sized correctly
        boolean free = TabRows.mixinWorks || !triedMixin;
        int best = VANILLA_ROWS;
        float bestScale = -1.0F;
        for (int rows = 1; rows <= n; rows++) {
            if (!free && rows != VANILLA_ROWS) {
                continue;
            }
            int cols = (n + rows - 1) / rows;
            int realRows = (n + cols - 1) / cols;
            float sw = screenW / (float) (cols * colW + 50);
            float sh = screenH / (float) (fixedH + realRows * ROW);
            float s = Math.min(1.0F, Math.min(sw, sh));
            if (s > bestScale + 0.001F) {
                bestScale = s;
                best = rows;
            }
        }
        float scale = bestScale;
        int cols = (n + best - 1) / best;
        int virtualW = Math.max(screenW, Math.round(screenW / scale));

        Map<UUID, NetworkPlayerInfo> backup = null;
        if (shown.size() != map.size()) {
            backup = new HashMap<UUID, NetworkPlayerInfo>(map);
            map.clear();
            for (NetworkPlayerInfo info : shown) {
                map.put(info.getGameProfile().getId(), info);
            }
        }
        TabRows.rows = best;
        triedMixin = true;
        try {
            GlStateManager.pushMatrix();
            GlStateManager.scale(scale, scale, 1.0F);
            // vanilla caps the list at width - 50; give it room for every column we planned
            tab.renderPlayerlist(Math.max(virtualW, cols * colW + 50), board, objective);
            GlStateManager.popMatrix();
        } finally {
            TabRows.rows = 0;
            if (backup != null) {
                map.clear();
                map.putAll(backup);
            }
        }
    }

    private static boolean isNpc(NetworkPlayerInfo info, GuiPlayerTabOverlay tab) {
        UUID id = info.getGameProfile().getId();
        if (id != null && id.version() == 2) {
            return true; // Hypixel's tab NPCs use version-2 UUIDs
        }
        String shown = EnumChatFormatting.getTextWithoutFormattingCodes(tab.getPlayerName(info));
        return shown != null && shown.contains("[NPC]");
    }
}
