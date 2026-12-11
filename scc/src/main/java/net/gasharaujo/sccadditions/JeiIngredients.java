package net.gasharaujo.sccadditions;

import de.scc.calculator.calc.StackKey;
import de.scc.calculator.compat.mekanism.MekChemicals;
import de.scc.calculator.network.SubstanceItem;
import java.util.stream.Stream;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public final class JeiIngredients {
    private static IJeiRuntime runtime;

    private JeiIngredients() {}

    public static void runtime(IJeiRuntime active) {
        runtime = active;
    }

    static ItemStack hoveredItem() {
        IJeiRuntime jei = runtime;
        if (jei == null) return ItemStack.EMPTY;
        return jei.getIngredientListOverlay().getIngredientUnderMouse()
            .or(() -> jei.getBookmarkOverlay().getIngredientUnderMouse())
            .flatMap(ingredient -> ingredient.getIngredient(VanillaTypes.ITEM_STACK))
            .or(() -> jei.getRecipesGui().getIngredientUnderMouse(VanillaTypes.ITEM_STACK))
            .orElse(ItemStack.EMPTY);
    }

    public static Object hoveredSubstance(boolean recipeScreen) {
        IJeiRuntime jei = runtime;
        if (jei == null) return null;
        var overlay = jei.getIngredientListOverlay().getIngredientUnderMouse()
            .or(() -> jei.getBookmarkOverlay().getIngredientUnderMouse());
        if (overlay.isPresent()) {
            Object ingredient = overlay.get().getIngredient();
            return ingredient instanceof FluidStack || MekChemicals.idOfAny(ingredient) != null ? ingredient : null;
        }

        if (!recipeScreen) return null;
        var recipes = jei.getRecipesGui();
        var fluid = recipes.getIngredientUnderMouse(NeoForgeTypes.FLUID_STACK);
        if (fluid.isPresent()) return fluid.get();
        if (!MekChemicals.loaded()) return null;
        return jei.getIngredientManager().getRegisteredIngredientTypes().stream()
            .filter(type -> type.getIngredientClass().getName().equals("mekanism.api.chemical.ChemicalStack"))
            .flatMap(type -> hovered(jei, type)).findFirst().orElse(null);
    }

    private static <T> Stream<?> hovered(IJeiRuntime jei, IIngredientType<T> type) {
        return jei.getRecipesGui().getIngredientUnderMouse(type).stream();
    }

    public static Chemical chemical(ITypedIngredient<?> typed) {
        if (typed == null) return null;
        Object ingredient = typed.getIngredient();
        String id = MekChemicals.idOfAny(ingredient);
        StackKey key = id == null ? null : SubstanceItem.chemicalKey(id);
        if (key == null) return null;
        try {
            Number amount = (Number) ingredient.getClass().getMethod("getAmount").invoke(ingredient);
            return new Chemical(key, Math.clamp(amount.longValue(), 1, 1_000_000));
        } catch (ReflectiveOperationException | ClassCastException unavailable) {
            return new Chemical(key, 1000);
        }
    }

    public record Chemical(StackKey key, int amount) {}
}
