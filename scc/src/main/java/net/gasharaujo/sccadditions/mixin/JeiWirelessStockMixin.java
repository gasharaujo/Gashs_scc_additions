package net.gasharaujo.sccadditions.mixin;

import java.util.List;
import java.util.Map;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.rendering.BatchRenderElement;
import net.gasharaujo.sccadditions.RecipeGraphics;
import net.gasharaujo.sccadditions.WirelessClient;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mezz.jei.gui.overlay.ingredients.IngredientListRenderer", remap = false)
abstract class JeiWirelessStockMixin {
    @Inject(method = "renderBatch", at = @At("TAIL"))
    private void sccAdditions$stock(@Coerce Object graphics,
            Map.Entry<IIngredientType<?>, List<BatchRenderElement<?>>> batch, CallbackInfo info) {
        if (!WirelessClient.active() || batch.getKey() != VanillaTypes.ITEM_STACK) return;
        for (var entry : batch.getValue()) {
            if (entry.ingredient() instanceof ItemStack stack) {
                long count = WirelessClient.count(stack);
                if (count > 0) RecipeGraphics.stockCount(graphics, entry.x(), entry.y(), count);
            }
        }
    }
}
