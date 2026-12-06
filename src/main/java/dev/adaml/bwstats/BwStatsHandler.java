package dev.adaml.bwstats;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Tab list: writes "[star] name" into each entry's tab display name (and puts the server's own
 * name back when it is switched off or you leave Bed Wars).
 * Above the head: drawn by the mod after the world (Lunar draws name tags itself, so name hooks
 * never fire), either on its own line above the name tag or right next to the name. Invisible players are skipped and the line does not show through walls.
 */
public class BwStatsHandler {

    public static final BwStatsHandler INSTANCE = new BwStatsHandler();

    /** What the server had in each tab entry before we touched it (may be null). */
    private final Map<UUID, IChatComponent> original = new HashMap<UUID, IChatComponent>();
    /** The component we last put there, to tell our text from a server update. */
    private final Map<UUID, IChatComponent> ours = new HashMap<UUID, IChatComponent>();
    /** Star tag currently shown above each player's head. */
    private final Map<UUID, String> headTags = new HashMap<UUID, String>();

    private int ticks;
    public boolean openMenuNextTick;

    private BwStatsHandler() {
    }

    public static boolean onHypixel() {
        ServerData data = Minecraft.getMinecraft().getCurrentServerData();
        return data != null && data.serverIP != null && data.serverIP.toLowerCase().contains("hypixel");
    }

    /** Bed Wars games and lobbies both put "BED WARS" in the sidebar title. */
    public static boolean inBedWars() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            return false;
        }
        ScoreObjective sidebar = mc.theWorld.getScoreboard().getObjectiveInDisplaySlot(1);
        if (sidebar == null) {
            return false;
        }
        String title = EnumChatFormatting.getTextWithoutFormattingCodes(sidebar.getDisplayName());
        return title != null && title.toUpperCase().contains("BED WARS");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (this.openMenuNextTick) {
            this.openMenuNextTick = false;
            mc.displayGuiScreen(new GuiBwStats());
        }
        if (++this.ticks % 5 != 0) {
            return;
        }
        NetHandlerPlayClient net = mc.getNetHandler();
        if (mc.theWorld == null || net == null) {
            this.original.clear();
            this.ours.clear();
            this.headTags.clear();
            return;
        }
        boolean active = onHypixel() && (BwStatsConfig.everywhere || inBedWars());

        if (active && BwStatsConfig.apiKey.isEmpty()) {
            HypixelApi.warn("§eNo Hypixel API key yet. Get one at §fdeveloper.hypixel.net§e, then type §f/bwstats key <key>");
        }

        Set<UUID> seen = new HashSet<UUID>();
        for (NetworkPlayerInfo info : net.getPlayerInfoMap()) {
            UUID id = info.getGameProfile().getId();
            if (id == null) {
                continue;
            }
            seen.add(id);
            PlayerStats stats = active ? HypixelApi.get(id) : null;
            updateTab(info, id, active && BwStatsConfig.tab ? stats : null);
        }
        // forget entries that left the tab list
        this.original.keySet().retainAll(seen);
        this.ours.keySet().retainAll(seen);

        for (EntityPlayer player : mc.theWorld.playerEntities) {
            UUID id = player.getUniqueID();
            boolean wanted = active && BwStatsConfig.head && (player != mc.thePlayer || BwStatsConfig.self);
            PlayerStats stats = wanted ? HypixelApi.get(id) : null;
            String tag = stats == null ? null : stats.starTag();
            String old = this.headTags.get(id);
            if (tag == null ? old != null : !tag.equals(old)) {
                if (tag == null) {
                    this.headTags.remove(id);
                } else {
                    this.headTags.put(id, tag);
                }
                player.refreshDisplayName();
            }
        }
        Iterator<UUID> it = this.headTags.keySet().iterator();
        while (it.hasNext()) {
            if (mc.theWorld.getPlayerEntityByUUID(it.next()) == null) {
                it.remove();
            }
        }
    }

    private void updateTab(NetworkPlayerInfo info, UUID id, PlayerStats stats) {
        IChatComponent current = info.getDisplayName();
        IChatComponent mine = this.ours.get(id);
        boolean touched = this.ours.containsKey(id);

        if (stats == null) {
            if (touched) {
                if (current == mine) {
                    info.setDisplayName(this.original.get(id));
                }
                this.ours.remove(id);
                this.original.remove(id);
            }
            return;
        }

        if (!touched || current != mine) {
            this.original.put(id, current); // a fresh entry or the server changed it
        }
        IChatComponent base = this.original.get(id);
        String name = base != null ? base.getFormattedText()
                : ScorePlayerTeam.formatPlayerName(info.getPlayerTeam(), info.getGameProfile().getName());
        String text = stats.starTag() + " §r" + name;
        if (mine != null && current == mine && text.equals(mine.getFormattedText())) {
            return;
        }
        ChatComponentText next = new ChatComponentText(text);
        info.setDisplayName(next);
        this.ours.put(id, next);
    }


    /** Replaces the vanilla tab list with one laid out to fill the screen (see {@link TabRenderer}). */
    @SubscribeEvent
    public void onTabPre(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.PLAYER_LIST || !BwStatsConfig.fitTab
                || !onHypixel() || !(BwStatsConfig.everywhere || inBedWars())) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.getNetHandler() == null || !TabRenderer.available()) {
            return;
        }
        event.setCanceled(true);
        Scoreboard board = mc.theWorld.getScoreboard();
        TabRenderer.render(event.resolution.getScaledWidth(), event.resolution.getScaledHeight(),
                board, board.getObjectiveInDisplaySlot(0));
    }

    /**
     * Own line above the name tag ("Above name" mode). Drawn after the world rather than from the
     * name-tag hook, because Lunar draws name tags itself and never fires that hook.
     */
    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent event) {
        if (!BwStatsConfig.head || this.headTags.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (mc.theWorld == null || mc.thePlayer == null || view == null) {
            return;
        }
        RenderManager rm = mc.getRenderManager();
        float pt = event.partialTicks;
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            String tag = this.headTags.get(player.getUniqueID());
            if (tag == null || player.isInvisibleToPlayer(mc.thePlayer) || player.isPlayerSleeping() || player.isDead) {
                continue;
            }
            if (player == view && mc.gameSettings.thirdPersonView == 0) {
                continue;
            }
            if (player.getDistanceSqToEntity(view) > 64.0D * 64.0D) {
                continue;
            }
            double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * pt - rm.viewerPosX;
            double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * pt - rm.viewerPosY;
            double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * pt - rm.viewerPosZ;
            double lift = player.height + 0.5D - (player.isSneaking() ? 0.25D : 0.0D);
            if (BwStatsConfig.headAbove) {
                drawTag(mc, rm, tag, 0, x, y + lift + 0.27D * BwStatsConfig.headLines, z);
            } else {
                // same line as the name tag, just to the right of it (+5 for Lunar's icon on the left)
                int nameW = mc.fontRendererObj.getStringWidth(player.getDisplayName().getFormattedText());
                int tagW = mc.fontRendererObj.getStringWidth(tag);
                drawTag(mc, rm, tag, (nameW + 5) / 2 + 4 + tagW / 2, x, y + lift, z);
            }
        }
    }

    private static void drawTag(Minecraft mc, RenderManager rm, String tag, int shiftX, double x, double y, double z) {
        FontRenderer font = mc.fontRendererObj;
        float scale = 0.016666668F * 1.6F;

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, (float) z);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-rm.playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(rm.playerViewX, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(-scale, -scale, scale);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false); // depth test stays on: hidden behind walls like any block
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

        GlStateManager.translate(shiftX, 0.0F, 0.0F);
        int half = font.getStringWidth(tag) / 2;
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        GlStateManager.disableTexture2D();
        wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
        wr.pos(-half - 1, -1, 0.0D).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
        wr.pos(-half - 1, 8, 0.0D).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
        wr.pos(half + 1, 8, 0.0D).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
        wr.pos(half + 1, -1, 0.0D).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
        tess.draw();
        GlStateManager.enableTexture2D();
        font.drawString(tag, -half, 0, 0xFFFFFFFF);

        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    /** Drop every tag and put the server's tab names back (used when settings change). */
    public void refreshAll() {
        Minecraft mc = Minecraft.getMinecraft();
        this.headTags.clear();
        if (mc.theWorld != null) {
            for (EntityPlayer player : mc.theWorld.playerEntities) {
                player.refreshDisplayName();
            }
        }
        if (mc.getNetHandler() != null) {
            for (NetworkPlayerInfo info : mc.getNetHandler().getPlayerInfoMap()) {
                UUID id = info.getGameProfile().getId();
                if (this.ours.containsKey(id) && info.getDisplayName() == this.ours.get(id)) {
                    info.setDisplayName(this.original.get(id));
                }
            }
        }
        this.ours.clear();
        this.original.clear();
    }
}
