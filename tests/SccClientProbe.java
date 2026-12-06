package net.gasharaujo.sccadditions.probe;

import de.scc.calculator.calc.RecipeBook;
import de.scc.calculator.calc.StackKey;
import de.scc.calculator.client.CustomRecipeBook;
import de.scc.calculator.client.screen.CustomRecipeScreen;
import de.scc.calculator.compat.mekanism.MekChemicals;
import de.scc.calculator.network.CustomRecipe;
import de.scc.calculator.network.CustomRecipeMenu;
import de.scc.calculator.network.SubstanceItem;
import java.lang.reflect.Proxy;
import java.util.Optional;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.runtime.IIngredientListOverlay;
import mezz.jei.api.runtime.IJeiRuntime;
import net.gasharaujo.sccadditions.JeiIngredients;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;

@Mod(value = "sccadditionsclientprobe", dist = Dist.CLIENT)
public final class SccClientProbe {
    private boolean checked;
    private CustomRecipeScreen renderedEditor;
    private int renderTicks;

    public SccClientProbe() {
        NeoForge.EVENT_BUS.addListener(this::tick);
    }

    private void tick(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        if (renderedEditor != null) {
            require(minecraft.screen == renderedEditor, "chemical editor is open");
            if (--renderTicks == 0) {
                renderedEditor = null;
                Screenshot.grab(minecraft.gameDirectory, minecraft.getMainRenderTarget(), message -> {
                    var directory = new java.io.File(minecraft.gameDirectory, "screenshots");
                    String[] images = directory.list((parent, name) -> name.endsWith(".png"));
                    require(images != null && images.length > 0, "chemical editor screenshot saved: " + message.getString());
                    System.out.println("[scc-additions-client-probe] PASS JEI fluid, chemical editor slots, recipe import and rendering");
                });
            }
            return;
        }
        if (checked || minecraft.level == null || minecraft.player == null) return;
        checked = true;
        try {
            Class.forName("de.scc.calculator.client.SccClientEvents");
            Class.forName("de.scc.calculator.client.screen.NetworkTerminalScreen");
            Class.forName("de.scc.calculator.compat.jei.CustomRecipeTransferHandler");
            Class<?> integration = Class.forName("de.scc.calculator.compat.jei.JeiIntegration");
            var runtimeField = integration.getDeclaredField("runtime");
            runtimeField.setAccessible(true);
            var previous = (IJeiRuntime) runtimeField.get(null);
            var water = new FluidStack(Fluids.WATER, 1000);
            var fluid = proxy(ITypedIngredient.class, "getIngredient", water, "getType", NeoForgeTypes.FLUID_STACK);
            var list = proxy(IIngredientListOverlay.class, "getIngredientUnderMouse", Optional.of(fluid), "", null);
            try {
                var runtime = proxy(IJeiRuntime.class, "getIngredientListOverlay", list, "", null);
                integration.getMethod("setRuntime", IJeiRuntime.class).invoke(null, runtime);
                require(JeiIngredients.hoveredSubstance(false) == water, "SCC JEI runtime exposes hovered water");
            } finally {
                integration.getMethod("setRuntime", IJeiRuntime.class).invoke(null, previous);
            }

            require(MekChemicals.loaded(), "Mekanism API active");
            Inventory inventory = minecraft.player.getInventory();
            var screen = new CustomRecipeScreen(new CustomRecipeMenu(1, inventory, BlockPos.ZERO), inventory, Component.empty());
            minecraft.setScreen(screen);
            var slots = screen.sccGhostSlots();
            var gas = slots.stream().filter(slot -> slot.acceptChemical() != null && slot.acceptFluid() == null).toList();
            require(gas.size() == 2, "two dedicated chemical ghost slots");
            var fluidSlot = slots.stream().filter(slot -> slot.area().getX() == gas.getFirst().area().getX() - 20
                && slot.area().getY() == gas.getFirst().area().getY() && slot.acceptFluid() != null).findFirst();
            require(fluidSlot.isPresent(), "fluid and chemical columns are adjacent");
            fluidSlot.get().acceptFluid().accept(water);
            gas.getFirst().acceptChemical().accept("mekanism:hydrogen");
            var draftMethod = CustomRecipeScreen.class.getDeclaredMethod("draft");
            draftMethod.setAccessible(true);
            var draft = (CustomRecipe) draftMethod.invoke(screen);
            require(draft.chemicalNotes().get("mekanism:hydrogen") == 1000, "ghost gas goes into the saved input");
            require(draft.fluids().getFirst().fluid().equals("minecraft:water"), "ghost fluid stays a fluid input");

            StackKey output = SubstanceItem.chemicalKey("mekanism:oxygen");
            ItemStack oxygen = output.stack(125);
            screen.takeFromJei(java.util.List.of(oxygen), java.util.List.of(oxygen), java.util.List.of());
            draft = (CustomRecipe) draftMethod.invoke(screen);
            require(output.equals(draft.main().item()) && draft.main().count() == 125, "chemical import keeps output and amount");
            require(draft.chemicalNotes().get("mekanism:oxygen") == 125, "chemical import keeps input and amount");
            CustomRecipeBook.set("scc:custom/probe\tscc:custom/probe\t" + draft.encode());
            require(CustomRecipeBook.forOutput(output).getFirst().outputCount() == 125,
                "SCC planner registers a custom gas output");
            require(new RecipeBook().chemicalInputsOf("scc:custom/probe").stream()
                .anyMatch(note -> note.chemical().equals("mekanism:oxygen") && note.mbPerRun() == 125),
                "SCC planner registers the custom gas input");

            var input = gas.getFirst().area();
            var result = slots.getFirst().area();
            var window = minecraft.getWindow();
            System.out.printf("[scc-additions-client-probe] icon coordinates %d %d %d %d %d %d%n",
                input.getX() + 1, input.getY() + 1, result.getX() + 1, result.getY() + 1,
                window.getGuiScaledWidth(), window.getGuiScaledHeight());
            renderedEditor = screen;
            renderTicks = 10;
        } catch (ReflectiveOperationException | RuntimeException problem) {
            throw new AssertionError("[scc-additions-client-probe] verification failed", problem);
        }
    }

    private static <T> T proxy(Class<T> type, String first, Object firstValue, String second, Object secondValue) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (object, method, args) -> {
            if (method.getName().equals(first)) return firstValue;
            if (method.getName().equals(second)) return secondValue;
            throw new UnsupportedOperationException(method.toString());
        }));
    }

    private static void require(boolean condition, String label) {
        if (!condition) throw new AssertionError("[scc-additions-client-probe] " + label);
    }
}
