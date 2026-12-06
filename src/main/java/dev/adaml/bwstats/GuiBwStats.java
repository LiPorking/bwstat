package dev.adaml.bwstats;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

/** Opened with /bwstats: pick what shows where. */
public class GuiBwStats extends GuiScreen {

    private static final int TAB = 0;
    private static final int HEAD = 1;
    private static final int POSITION = 2;
    private static final int SELF = 3;
    private static final int PASTE_KEY = 4;
    private static final int RELOAD = 5;
    private static final int DONE = 6;
    private static final int WHERE = 7;
    private static final int FIT = 8;
    private static final int NPCS = 9;
    private static final int HEIGHT = 10;

    private String status = "";

    @Override
    public void initGui() {
        this.buttonList.clear();
        int l = this.width / 2 - 152;
        int r = this.width / 2 + 2;
        int y = this.height / 4 - 4;
        this.buttonList.add(new GuiButton(TAB, l, y, 150, 20, ""));
        this.buttonList.add(new GuiButton(HEAD, r, y, 150, 20, ""));
        this.buttonList.add(new GuiButton(FIT, l, y + 24, 150, 20, ""));
        this.buttonList.add(new GuiButton(POSITION, r, y + 24, 150, 20, ""));
        this.buttonList.add(new GuiButton(NPCS, l, y + 48, 150, 20, ""));
        this.buttonList.add(new GuiButton(SELF, r, y + 48, 150, 20, ""));
        this.buttonList.add(new GuiButton(WHERE, l, y + 72, 150, 20, ""));
        this.buttonList.add(new GuiButton(HEIGHT, r, y + 72, 150, 20, ""));
        this.buttonList.add(new GuiButton(PASTE_KEY, l, y + 108, 150, 20, "Paste API key"));
        this.buttonList.add(new GuiButton(RELOAD, r, y + 108, 150, 20, "Reload stats"));
        this.buttonList.add(new GuiButton(DONE, this.width / 2 - 100, y + 144, 200, 20, "Done"));
        refresh();
    }

    private void refresh() {
        label(TAB, "Stars in Tab: " + onOff(BwStatsConfig.tab));
        label(HEAD, "Stars Above Head: " + onOff(BwStatsConfig.head));
        label(POSITION, "Head: §e" + (BwStatsConfig.headAbove ? "Above name" : "Next to name"));
        label(SELF, "Show On Me (F5): " + onOff(BwStatsConfig.self));
        label(FIT, "Tab Fits Screen: " + onOff(BwStatsConfig.fitTab));
        label(NPCS, "Hide NPCs in Tab: " + onOff(BwStatsConfig.hideNpcs));
        label(HEIGHT, "Star Height: §e" + BwStatsConfig.headLines + (BwStatsConfig.headLines == 1 ? " line" : " lines") + " up");
        button(NPCS).enabled = BwStatsConfig.fitTab;
        button(HEIGHT).enabled = BwStatsConfig.head && BwStatsConfig.headAbove;
        label(WHERE, "Show In: §e" + (BwStatsConfig.everywhere ? "All Hypixel" : "Bed Wars only"));
        button(POSITION).enabled = BwStatsConfig.head;
        button(SELF).enabled = BwStatsConfig.head && BwStatsConfig.headAbove;
    }

    private void label(int id, String text) {
        button(id).displayString = text;
    }

    private GuiButton button(int id) {
        for (GuiButton b : this.buttonList) {
            if (b.id == id) {
                return b;
            }
        }
        throw new IllegalStateException("no button " + id);
    }

    private static String onOff(boolean on) {
        return on ? "§aON" : "§cOFF";
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        switch (b.id) {
            case TAB:
                BwStatsConfig.tab = !BwStatsConfig.tab;
                break;
            case HEAD:
                BwStatsConfig.head = !BwStatsConfig.head;
                break;
            case POSITION:
                BwStatsConfig.headAbove = !BwStatsConfig.headAbove;
                break;
            case SELF:
                BwStatsConfig.self = !BwStatsConfig.self;
                break;
            case FIT:
                BwStatsConfig.fitTab = !BwStatsConfig.fitTab;
                break;
            case NPCS:
                BwStatsConfig.hideNpcs = !BwStatsConfig.hideNpcs;
                break;
            case HEIGHT:
                BwStatsConfig.headLines = BwStatsConfig.headLines % 4 + 1;
                break;
            case WHERE:
                BwStatsConfig.everywhere = !BwStatsConfig.everywhere;
                break;
            case PASTE_KEY: {
                String key = getClipboardString().trim();
                if (key.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")) {
                    BwStatsConfig.apiKey = key;
                    HypixelApi.clear();
                    this.status = "§aKey saved (ends in ..." + key.substring(key.length() - 4) + ")";
                } else {
                    this.status = "§cClipboard has no API key - copy it from developer.hypixel.net first";
                }
                break;
            }
            case RELOAD:
                HypixelApi.clear();
                this.status = "§aStats will reload";
                break;
            case DONE:
                this.mc.displayGuiScreen(null);
                return;
            default:
                break;
        }
        BwStatsConfig.save();
        BwStatsHandler.INSTANCE.refreshAll();
        refresh();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(this.fontRendererObj, "§6§lBedWars Stats", this.width / 2, this.height / 4 - 36, 0xFFFFFF);
        String key = BwStatsConfig.apiKey.isEmpty() ? "§cnot set"
                : "§aset §7(..." + BwStatsConfig.apiKey.substring(Math.max(0, BwStatsConfig.apiKey.length() - 4)) + ")";
        drawCenteredString(this.fontRendererObj, "§7API key: " + key, this.width / 2, this.height / 4 - 22, 0xFFFFFF);
        drawCenteredString(this.fontRendererObj, this.status, this.width / 2, this.height / 4 + 93, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void onGuiClosed() {
        BwStatsConfig.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
