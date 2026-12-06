package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.network.CraftStep;
import de.scc.calculator.network.CustomProcessingCalculatorBlockEntity;
import de.scc.calculator.network.CustomRecipe;
import net.gasharaujo.sccadditions.RecipeTags;
import net.gasharaujo.sccadditions.RoutedRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = CustomProcessingCalculatorBlockEntity.class, remap = false)
abstract class CustomCalculatorMixin {
    @Redirect(method = "checkPlan", at = @At(value = "INVOKE",
        target = "Lde/scc/calculator/network/CustomProcessingCalculatorBlockEntity;matches(Lde/scc/calculator/network/CustomRecipe;Lde/scc/calculator/network/CraftStep;)Z"))
    private static boolean sccAdditions$validate(CustomRecipe recipe, CraftStep step) {
        CustomRecipe concrete = RecipeTags.bind(recipe, step);
        return concrete != null && sccAdditions$matches(concrete, step);
    }

    @org.spongepowered.asm.mixin.gen.Invoker("matches")
    static boolean sccAdditions$matches(CustomRecipe recipe, CraftStep step) {
        throw new AssertionError();
    }

    @Redirect(method = "runCap", at = @At(value = "INVOKE",
        target = "Lde/scc/calculator/network/CustomRouting;resolve(Ljava/lang/String;Ljava/lang/String;)Lde/scc/calculator/network/CustomRecipe;"))
    private CustomRecipe sccAdditions$bind(@Coerce Object routing, String category, String id, CraftStep step) {
        return ((RoutedRecipe) routing).sccAdditions$use(category, id, step);
    }
}
