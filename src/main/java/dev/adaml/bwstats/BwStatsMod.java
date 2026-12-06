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
    public static final String VERSION = "1.3.0";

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
            return "/bwstats (opens the menu) | /bwstats key <key>";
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
            } else {
                // the chat screen is still closing - open the menu on the next tick
                BwStatsHandler.INSTANCE.openMenuNextTick = true;
            }
        }

        private static void say(ICommandSender sender, String text) {
            sender.addChatMessage(new ChatComponentText("§6[BW Stats] " + text));
        }
    }
}
