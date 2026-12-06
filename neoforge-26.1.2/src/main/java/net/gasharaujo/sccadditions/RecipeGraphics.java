package net.gasharaujo.sccadditions;

import de.scc.calculator.client.screen.SccGui;
import de.scc.calculator.compat.mekanism.MekChemicals;
import de.scc.calculator.network.CustomRecipe;
import de.scc.calculator.network.SubstanceItem;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class RecipeGraphics {
    private RecipeGraphics() {}

    public static boolean control() { return Minecraft.getInstance().hasControlDown(); }
    public static boolean shift() { return Minecraft.getInstance().hasShiftDown(); }

    public static void gas(Object graphics, Font font, int x, int y, CustomRecipe.In input) {
        var gui = (GuiGraphicsExtractor) graphics;
        SccGui.slotAround(gui, x, y);
        gui.fill(x - 1, y - 1, x + 17, y, 0xffb492dc);
        if (input != null) {
            SccGui.chemicalIcon(gui, font, SubstanceItem.chemicalOf(input.item()), x, y, input.count());
        }
    }

    public static void gasTooltip(Object graphics, Font font, int x, int y, CustomRecipe.In input) {
        Component name = input == null ? Component.translatable("gash_scc_additions.gas")
            : Component.literal(MekChemicals.nameOf(SubstanceItem.chemicalOf(input.item())));
        if (input == null) {
            SccGui.tooltip((GuiGraphicsExtractor) graphics, font, List.of(name, Component.translatable("gash_scc_additions.gas.pick")), x, y);
        } else {
            SccGui.tooltip((GuiGraphicsExtractor) graphics, font, List.of(name, Component.literal(input.count() + " mB"),
                Component.translatable("gash_scc_additions.gas.amount"), Component.translatable("scc.gui.custom.clearfield")), x, y);
        }
    }

    public static void tagTooltip(Object graphics, Font font, int x, int y, String tag, int count) {
        SccGui.tooltip((GuiGraphicsExtractor) graphics, font, List.of(Component.literal("#" + tag),
            Component.literal(count + "Ã—"), Component.translatable("gash_scc_additions.tag.cycle")), x, y);
    }
}
