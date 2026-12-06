package dev.adaml.bwstats;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import java.util.Map;

/**
 * Does no transforming - it exists so the jar carries an {@code FMLCorePlugin} manifest entry.
 *
 * <p>Lunar Client's Forge implementation hands external mod jars to the classpath instead of
 * feeding them to FML's mod discoverer, so a plain {@code @Mod} jar is silently ignored. A
 * coremod entry plus {@code ForceLoadAsMod}/{@code FMLCorePluginContainsFMLMod} is what makes
 * FML pick the jar up in that setup, and it is harmless on regular Forge.
 *
 * <p>Loaded before Minecraft exists, so nothing here may touch a game class.
 */
@IFMLLoadingPlugin.MCVersion("1.8.9")
@IFMLLoadingPlugin.Name(BwStatsMod.NAME)
@IFMLLoadingPlugin.SortingIndex(1001)
public class BwStatsLoadingPlugin implements IFMLLoadingPlugin {

    @Override
    public String[] getASMTransformerClass() {
        return new String[0];
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
