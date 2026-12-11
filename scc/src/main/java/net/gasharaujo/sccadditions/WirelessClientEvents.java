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
        if (!SCC || !WirelessClient.active()) return;
        int pressed = (RecipeGraphics.shift() ? GLFW.GLFW_MOD_SHIFT : 0)
            | (RecipeGraphics.control() ? GLFW.GLFW_MOD_CONTROL : 0)
            | (RecipeGraphics.alt() ? GLFW.GLFW_MOD_ALT : 0);
        if (requestAt((int) event.getMouseX(), (int) event.getMouseY(), event.getButton(), pressed)) event.setCanceled(true);
    }

    static boolean requestAt(int x, int y, int button, int pressed) {
        if (!WirelessClient.active()) return false;
        var action = actionFor(button, pressed);
        if (action == null) return false;
        ItemStack stack = EMI ? EmiIngredients.hoveredItem(x, y) : ItemStack.EMPTY;
        if (stack.isEmpty() && JEI) stack = JeiIngredients.hoveredItem();
        return WirelessClient.request(stack, action);
    }

    private static WirelessPackets.Click actionFor(int button, int pressed) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE && (pressed & GLFW.GLFW_MOD_CONTROL) != 0) {
            return WirelessPackets.Click.ORDER;
        }
        if (!WirelessModifier.matches(pressed)) return null;
        return switch (button) {
            case GLFW.GLFW_MOUSE_BUTTON_LEFT -> WirelessPackets.Click.STACK;
            case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> WirelessPackets.Click.SINGLE;
            default -> null;
        };
    }
}
