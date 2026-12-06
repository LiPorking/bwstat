package dev.adaml.bwstats.mixin;

import dev.adaml.bwstats.TabRows;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Vanilla starts a new column every 20 players; let the mod choose that number so the list can grow downwards. */
@Mixin(GuiPlayerTabOverlay.class)
public abstract class MixinGuiPlayerTabOverlay {

    @ModifyConstant(method = "renderPlayerlist", constant = @Constant(intValue = 20))
    private int bwstats$rowsPerColumn(int vanilla) {
        return TabRows.rowsPerColumn(vanilla);
    }
}
