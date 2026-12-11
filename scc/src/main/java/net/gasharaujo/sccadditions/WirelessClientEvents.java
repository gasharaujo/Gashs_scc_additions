package net.gasharaujo.sccadditions;

import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "gash_scc_additions", value = Dist.CLIENT)
final class WirelessClientEvents {
    private static final boolean SCC = ModList.get().isLoaded("scc");
    private static final boolean EMI = ModList.get().isLoaded("emi");
    private static final boolean JEI = ModList.get().isLoaded("jei");

    private WirelessClientEvents() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (SCC && (EMI || JEI)) WirelessClient.tick();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!SCC || !RecipeGraphics.control()) return;
        boolean order = event.getButton() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE;
        boolean pull = event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT && RecipeGraphics.shift();
        if ((order || pull) && requestAt((int) event.getMouseX(), (int) event.getMouseY(), order)) event.setCanceled(true);
    }

    static boolean requestAt(int x, int y, boolean order) {
        if (!WirelessClient.active()) return false;
        ItemStack stack = EMI ? EmiIngredients.hoveredItem(x, y) : ItemStack.EMPTY;
        if (stack.isEmpty() && JEI) stack = JeiIngredients.hoveredItem();
        return WirelessClient.request(stack, order);
    }
}
