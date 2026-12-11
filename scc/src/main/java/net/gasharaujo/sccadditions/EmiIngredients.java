package net.gasharaujo.sccadditions;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.screen.EmiScreenManager;
import net.minecraft.world.item.ItemStack;

public final class EmiIngredients {
    private EmiIngredients() {}

    static ItemStack hoveredItem(int x, int y) {
        if (EmiScreenManager.isDisabled()) return ItemStack.EMPTY;
        var interaction = EmiApi.getHoveredStack(x, y, false);
        return interaction.isClickable() ? item(interaction.getStack()) : ItemStack.EMPTY;
    }

    public static ItemStack item(EmiIngredient ingredient) {
        var stacks = ingredient.getEmiStacks();
        return stacks.size() == 1 ? stacks.getFirst().getItemStack() : ItemStack.EMPTY;
    }
}
