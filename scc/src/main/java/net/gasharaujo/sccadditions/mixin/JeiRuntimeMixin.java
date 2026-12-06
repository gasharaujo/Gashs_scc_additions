package net.gasharaujo.sccadditions.mixin;

import net.gasharaujo.sccadditions.JeiIngredients;
import mezz.jei.api.runtime.IJeiRuntime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "de.scc.calculator.compat.jei.JeiIntegration", remap = false)
abstract class JeiRuntimeMixin {
    @Inject(method = "setRuntime", at = @At("TAIL"))
    private static void sccAdditions$captureRuntime(IJeiRuntime runtime, CallbackInfo info) {
        JeiIngredients.runtime(runtime);
    }
}
