package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.network.CraftStep;
import de.scc.calculator.network.CustomRecipe;
import net.gasharaujo.sccadditions.RecipeTags;
import net.gasharaujo.sccadditions.RoutedRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "de.scc.calculator.network.CustomRouting", remap = false)
abstract class CustomRoutingMixin implements RoutedRecipe {
    @Shadow abstract CustomRecipe resolve(String category, String id);
    @Shadow private String recipeId;

    @Unique private CraftStep sccAdditions$step;
    @Unique private CustomRecipe sccAdditions$bound;

    @Override
    public CustomRecipe sccAdditions$use(String category, String id, CraftStep step) {
        CustomRecipe recipe = resolve(category, id);
        sccAdditions$step = step;
        sccAdditions$bound = RecipeTags.hasTags(recipe) ? RecipeTags.bind(recipe, step) : null;
        return recipe;
    }

    @Inject(method = "recipe", at = @At("RETURN"), cancellable = true)
    private void sccAdditions$activeRecipe(CallbackInfoReturnable<CustomRecipe> result) {
        if (sccAdditions$bound != null && sccAdditions$step.recipeId().equals(recipeId)) {
            result.setReturnValue(sccAdditions$bound);
        }
    }
}
