package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.calc.StackKey;
import de.scc.calculator.client.JeiTransfer;
import java.util.ArrayList;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.gasharaujo.sccadditions.JeiIngredients;
import net.gasharaujo.sccadditions.RecipeTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "de.scc.calculator.compat.jei.CustomRecipeTransferHandler", remap = false)
abstract class JeiTransferMixin {
    @Redirect(method = "transferRecipe", at = @At(value = "INVOKE",
        target = "Lde/scc/calculator/client/JeiTransfer;offer(Lde/scc/calculator/client/JeiTransfer$Recipe;)V"))
    private void sccAdditions$transfer(JeiTransfer.Recipe draft, AbstractContainerMenu menu, Object recipe,
                                       IRecipeSlotsView layout, Player player, boolean max, boolean execute) {
        var inputs = new ArrayList<>(draft.inputs());
        var outputs = new ArrayList<>(draft.outputs());
        var gasInputs = new ArrayList<ItemStack>();
        var gasSlots = new ArrayList<Integer>();
        int inputIndex = 0;
        for (var slot : layout.getSlotViews()) {
            var role = slot.getRole();
            if (role != RecipeIngredientRole.OUTPUT && role != RecipeIngredientRole.INPUT) continue;
            var chemical = JeiIngredients.chemical(slot.getDisplayedIngredient().orElse(null));
            if (role == RecipeIngredientRole.OUTPUT) {
                if (chemical != null) outputs.add(chemical.key().stack(chemical.amount()));
            } else if (slot.getDisplayedItemStack().isPresent() || slot.getDisplayedIngredient(NeoForgeTypes.FLUID_STACK).isEmpty()) {
                if (inputIndex >= inputs.size()) break;
                if (chemical != null) {
                    gasInputs.add(chemical.key().stack(chemical.amount()));
                    gasSlots.add(inputIndex);
                } else {
                    var stack = inputs.get(inputIndex);
                    var tag = slot.getTagKey().orElse(null);
                    if (!stack.isEmpty() && tag != null && tag.isFor(Registries.ITEM)) {
                        var tagged = RecipeTags.withTag(StackKey.of(stack), tag.location().toString());
                        inputs.set(inputIndex, tagged.stack(stack.getCount()));
                    }
                }
                inputIndex++;
            }
        }
        for (int index = gasSlots.size() - 1; index >= 0; index--) {
            inputs.remove(gasSlots.get(index).intValue());
        }
        inputs.addAll(gasInputs);
        JeiTransfer.offer(new JeiTransfer.Recipe(draft.containerId(), outputs, inputs, draft.fluids(), draft.shift()));
    }
}
