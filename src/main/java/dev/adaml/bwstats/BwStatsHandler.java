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
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Tab list: writes "[star] name | fkdr" into each entry's tab display name (and puts the server's own
 * name back when it is switched off or you leave Bed Wars).
 * Above the head: adds the star after the name through Forge's NameFormat event.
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
        if (event.phase != TickEvent.Phase.END || ++this.ticks % 5 != 0) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        NetHandlerPlayClient net = mc.getNetHandler();
        if (mc.theWorld == null || net == null) {
            this.original.clear();
            this.ours.clear();
            this.headTags.clear();
            return;
        }
        boolean active = onHypixel() && inBedWars();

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
            PlayerStats stats = active && BwStatsConfig.head ? HypixelApi.get(id) : null;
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
        if (BwStatsConfig.fkdr && !stats.nicked) {
            text += " §8| " + stats.fkdrTag();
        }
        if (mine != null && current == mine && text.equals(mine.getFormattedText())) {
            return;
        }
        ChatComponentText next = new ChatComponentText(text);
        info.setDisplayName(next);
        this.ours.put(id, next);
    }

    /** Fires when vanilla asks for a player's name above the head. */
    @SubscribeEvent
    public void onNameFormat(PlayerEvent.NameFormat event) {
        String tag = this.headTags.get(event.entityPlayer.getUniqueID());
        if (tag != null) {
            event.displayname = event.displayname + " " + tag;
        }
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
