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

    public static void stockCount(Object graphics, int x, int y, long count) {
        SccGui.count((GuiGraphicsExtractor) graphics, Minecraft.getInstance().font, x - 1, y - 1, SccGui.shortNumber(count));
    }

    public static void gasSlot(Object graphics, int x, int y) {
        SccGui.slotAround((GuiGraphicsExtractor) graphics, x, y);
    }

    public static void gasIcon(Object graphics, Font font, int x, int y, CustomRecipe.In input) {
        var gui = (GuiGraphicsExtractor) graphics;
        gui.item(input.item().display(), x, y);
        if (input.count() > 1) {
            SccGui.count(gui, font, x - 1, y - 1, SccGui.shortNumber(input.count()));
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
            Component.literal(count + "×"), Component.translatable("gash_scc_additions.tag.cycle")), x, y);
    }
}
