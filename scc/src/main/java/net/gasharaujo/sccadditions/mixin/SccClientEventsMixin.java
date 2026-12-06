package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.client.screen.NetworkTerminalScreen;
import de.scc.calculator.compat.mekanism.MekChemicals;
import de.scc.calculator.network.SubstanceItem;
import net.gasharaujo.sccadditions.JeiIngredients;
import net.gasharaujo.sccadditions.RecipeGraphics;
import net.gasharaujo.sccadditions.TerminalOrders;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "de.scc.calculator.client.SccClientEvents", remap = false)
abstract class SccClientEventsMixin {
    @Inject(method = "onScreenMousePressed", at = @At("HEAD"), cancellable = true)
    private static void sccAdditions$ctrlOrder(ScreenEvent.MouseButtonPressed.Pre event, CallbackInfo info) {
        if (event.getButton() != 0 || !RecipeGraphics.control()) return;
        var screen = event.getScreen();
        var terminal = screen instanceof NetworkTerminalScreen<?> current
            ? current : NetworkTerminalScreen.behindRecipeScreen();
        if (terminal == null || ((TerminalOrders) terminal).sccAdditions$modalOpen()) return;
        Object ingredient = JeiIngredients.hoveredSubstance(screen != terminal);
        if (ingredient == null) return;
        if (ingredient instanceof FluidStack fluid) {
            if (fluid.isEmpty()) return;
            if (screen != terminal) Minecraft.getInstance().setScreen(terminal);
            ((TerminalOrders) terminal).sccAdditions$orderFluid(fluid.getFluid());
        } else {
            String id = MekChemicals.idOfAny(ingredient);
            var key = id == null ? null : SubstanceItem.chemicalKey(id);
            if (key == null) return;
            if (screen != terminal) Minecraft.getInstance().setScreen(terminal);
            terminal.openOrderFor(key);
        }
        event.setCanceled(true);
        info.cancel();
    }
}
