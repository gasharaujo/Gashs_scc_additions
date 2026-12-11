package net.gasharaujo.sccadditions.mixin;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.runtime.EmiDrawContext;
import java.util.List;
import net.gasharaujo.sccadditions.EmiIngredients;
import net.gasharaujo.sccadditions.RecipeGraphics;
import net.gasharaujo.sccadditions.WirelessClient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.emi.emi.screen.EmiScreenManager$ScreenSpace", remap = false)
abstract class EmiWirelessStockMixin {
    @Shadow @Final public int th;
    @Shadow public abstract List<? extends EmiIngredient> getStacks();
    @Shadow public abstract SidebarType getType();
    @Shadow public abstract int getWidth(int row);
    @Shadow public abstract int getX(int column, int row);
    @Shadow public abstract int getY(int column, int row);

    @Inject(method = "render", at = @At("TAIL"))
    private void sccAdditions$stock(EmiDrawContext context, int mouseX, int mouseY, float delta, int offset,
            CallbackInfo info) {
        if (!WirelessClient.active() || (getType() != SidebarType.INDEX && getType() != SidebarType.FAVORITES)) return;
        var stacks = getStacks();
        int slot = offset;
        for (int row = 0; row < th && slot < stacks.size(); row++) {
            int width = getWidth(row);
            for (int column = 0; column < width && slot < stacks.size(); column++) {
                long count = WirelessClient.count(EmiIngredients.item(stacks.get(slot++)));
                if (count > 0) RecipeGraphics.stockCount(context.raw(), getX(column, row) + 1, getY(column, row) + 1, count);
            }
        }
    }
}
