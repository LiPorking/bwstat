package dev.adaml.bwstats;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

import java.io.File;

@Mod(modid = BwStatsMod.MODID, name = BwStatsMod.NAME, version = BwStatsMod.VERSION, clientSideOnly = true)
public class BwStatsMod {

    public static final String MODID = "bwstats";
    public static final String NAME = "BedWars Stats";
    public static final String VERSION = "1.0.0";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        BwStatsConfig.file = new File(event.getModConfigurationDirectory(), "bwstats.cfg");
        BwStatsConfig.load();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(BwStatsHandler.INSTANCE);
        FMLCommonHandler.instance().bus().register(BwStatsHandler.INSTANCE);
        ClientCommandHandler.instance.registerCommand(new Command());
    }

    private static class Command extends CommandBase {
        @Override
        public String getCommandName() {
            return "bwstats";
        }

        @Override
        public String getCommandUsage(ICommandSender sender) {
            return "/bwstats key <key> | tab | head | fkdr | clear";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public boolean canCommandSenderUseCommand(ICommandSender sender) {
            return true;
        }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
            String sub = args.length == 0 ? "" : args[0].toLowerCase();
            if (sub.equals("key") && args.length >= 2) {
                BwStatsConfig.apiKey = args[1].trim();
                BwStatsConfig.save();
                HypixelApi.clear();
                say(sender, "§aAPI key saved §7(ends in ..."
                        + BwStatsConfig.apiKey.substring(Math.max(0, BwStatsConfig.apiKey.length() - 4)) + ")");
            } else if (sub.equals("tab")) {
                BwStatsConfig.tab = !BwStatsConfig.tab;
                done(sender, "Stats in tab", BwStatsConfig.tab);
            } else if (sub.equals("head")) {
                BwStatsConfig.head = !BwStatsConfig.head;
                done(sender, "Stars above heads", BwStatsConfig.head);
            } else if (sub.equals("fkdr")) {
                BwStatsConfig.fkdr = !BwStatsConfig.fkdr;
                done(sender, "FKDR in tab", BwStatsConfig.fkdr);
            } else if (sub.equals("clear")) {
                HypixelApi.clear();
                BwStatsHandler.INSTANCE.refreshAll();
                say(sender, "§aCache cleared, stats will reload.");
            } else {
                say(sender, "§eKey: " + (BwStatsConfig.apiKey.isEmpty() ? "§cnot set" : "§aset")
                        + "§e  Tab: " + onOff(BwStatsConfig.tab) + "§e  Head: " + onOff(BwStatsConfig.head)
                        + "§e  FKDR: " + onOff(BwStatsConfig.fkdr));
                say(sender, "§7/bwstats key <key> §8- §7key from developer.hypixel.net");
                say(sender, "§7/bwstats tab | head | fkdr | clear");
            }
        }

        private static void done(ICommandSender sender, String what, boolean on) {
            BwStatsConfig.save();
            BwStatsHandler.INSTANCE.refreshAll();
            say(sender, "§e" + what + ": " + onOff(on));
        }

        private static String onOff(boolean on) {
            return on ? "§aON" : "§cOFF";
        }

        private static void say(ICommandSender sender, String text) {
            sender.addChatMessage(new ChatComponentText("§6[BW Stats] " + text));
        }
    }
}
