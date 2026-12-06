package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.calc.SccRecipe;
import de.scc.calculator.network.CustomRecipe;
import de.scc.calculator.network.SubstanceItem;
import net.gasharaujo.sccadditions.RecipeTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = CustomRecipe.class, remap = false)
abstract class CustomRecipeMixin {
    @ModifyConstant(method = "decode", constant = @Constant(intValue = 18))
    private static int sccAdditions$extraInputs(int original) {
        return original + 2;
    }

    @ModifyConstant(method = "decode", constant = @Constant(intValue = 9999, ordinal = 1))
    private static int sccAdditions$maxChemicalAmount(int original) {
        return CustomRecipe.MAX_MB;
    }

    @Inject(method = "decode", at = @At("RETURN"), cancellable = true)
    private static void sccAdditions$keepItemLimits(CallbackInfoReturnable<CustomRecipe> result) {
        CustomRecipe recipe = result.getReturnValue();
        if (recipe == null) return;
        var inputs = new java.util.ArrayList<>(recipe.inputs());
        int itemSlots = 0;
        for (int index = 0; index < inputs.size(); index++) {
            var input = inputs.get(index);
            if (input.consumed() && SubstanceItem.chemicalOf(input.item()) != null) continue;
            if (++itemSlots > CustomRecipe.MAX_INPUTS) {
                result.setReturnValue(null);
                return;
            }
            if (input.count() > CustomRecipe.MAX_COUNT) {
                inputs.set(index, new CustomRecipe.In(input.item(), CustomRecipe.MAX_COUNT, input.consumed()));
            }
        }
        if (!inputs.equals(recipe.inputs())) {
            result.setReturnValue(new CustomRecipe(recipe.outputs(), inputs, recipe.fluids(), recipe.reversed(), recipe.options()));
        }
    }

    @Inject(method = "toSccRecipe", at = @At("RETURN"), cancellable = true)
    private void sccAdditions$expandTags(CallbackInfoReturnable<SccRecipe> result) {
        result.setReturnValue(RecipeTags.expand(result.getReturnValue()));
    }
}
