package net.gasharaujo.sccadditions.probe;

import com.mojang.blaze3d.platform.InputConstants;
import de.scc.calculator.SccConfig;
import de.scc.calculator.client.SccSettingsScreen;
import de.scc.calculator.client.screen.NetworkTerminalScreen;
import de.scc.calculator.calc.StackKey;
import de.scc.calculator.network.CalculatorControllerBlockEntity;
import de.scc.calculator.network.NetworkCache;
import de.scc.calculator.network.SccRegistry;
import de.scc.calculator.network.SccStorageBlockEntity;
import de.scc.calculator.network.StorageTier;
import de.scc.calculator.network.WirelessAccess;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.runtime.EmiFavorites;
import dev.emi.emi.screen.EmiScreenManager;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.gasharaujo.sccadditions.TerminalOrders;
import net.gasharaujo.sccadditions.WirelessClient;
import net.gasharaujo.sccadditions.WirelessModifier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import top.theillusivec4.curios.api.CuriosApi;

@Mod(value = "sccadditionswirelessprobe", dist = Dist.CLIENT)
public final class SccWirelessProbe {
    private static ItemStack item;
    private final boolean emi = ModList.get().isLoaded("emi");
    private final Method requestAt;
    private final Field counts;
    private int stage;
    private int ticks;
    private int stageAt;
    private boolean configuredViewer;
    private boolean stockReady;

    public SccWirelessProbe() throws ReflectiveOperationException {
        var events = Class.forName("net.gasharaujo.sccadditions.WirelessClientEvents");
        requestAt = events.getDeclaredMethod("requestAt", int.class, int.class, int.class, int.class);
        requestAt.setAccessible(true);
        counts = field(WirelessClient.class, "COUNTS");
        NeoForge.EVENT_BUS.addListener(this::tick);
    }

    private void tick(ClientTickEvent.Post event) {
        var game = Minecraft.getInstance();
        var server = game.getSingleplayerServer();
        if (server == null || game.player == null || stage == 9) return;
        ticks++;
        try {
            var player = server.getPlayerList().getPlayer(game.player.getUUID());
            if (player == null) return;
            if (ticks - stageAt >= 500) {
                String network = server.submit(() -> stockDiagnostics(player)).join();
                require(false, "timeout at stage " + stage + ", screen=" + game.screen + ", wireless=" + WirelessClient.active()
                    + ", viewer=" + configuredViewer + ", stock=" + stockReady + ", inventory=" + inventoryCount(game)
                    + ", count=" + (item == null ? -1 : WirelessClient.count(item)) + ", keys=" + ((Map<?, ?>) counts.get(null)).size()
                    + network + (emi ? Emi.diagnostics() : ""));
            }
            switch (stage) {
                case 0 -> {
                    if (game.screen != null) return;
                    KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F7));
                    advance();
                }
                case 1 -> {
                    if (!(game.screen instanceof SccSettingsScreen settings) || ticks - stageAt < 4) return;
                    verifySettings(settings);
                    settings.onClose();
                    item = new ItemStack(Items.DIAMOND);
                    server.execute(() -> setup(player));
                    advance();
                }
                case 2 -> {
                    if (!(game.screen instanceof ContainerScreen) || !WirelessClient.active()) return;
                    if (!configuredViewer) {
                        if (emi ? !Emi.setup() : !Jei.setup()) return;
                        configuredViewer = true;
                    }
                    if (!hasStock(96)) return;
                    stockReady = true;
                    require(!click(game, false, GLFW.GLFW_MOUSE_BUTTON_LEFT, 0), "plain click is available by default");
                    if (click(game, false, GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_MOD_SHIFT)) advance();
                }
                case 3 -> {
                    if (inventoryCount(game) != 64 || !hasStock(32)) return;
                    require(game.screen instanceof ContainerScreen, "pull keeps the original chest open");
                    server.execute(() -> {
                        var terminal = player.getInventory().getItem(10);
                        player.getInventory().setItem(10, ItemStack.EMPTY);
                        CuriosApi.getCuriosInventory(player).orElseThrow().setEquippedCurio("belt", 0, terminal);
                        require(!WirelessAccess.findAny(player).isEmpty(), "server discovers the terminal in Curios");
                        player.containerMenu.broadcastChanges();
                    });
                    WirelessModifier.CTRL.setSelected(true);
                    advance();
                }
                case 4 -> {
                    if (!game.player.getInventory().getItem(10).isEmpty() || !WirelessClient.active()) return;
                    require(!click(game, true, GLFW.GLFW_MOUSE_BUTTON_RIGHT, GLFW.GLFW_MOD_SHIFT),
                        "Shift alone does not match Shift + Ctrl");
                    require(!click(game, true, GLFW.GLFW_MOUSE_BUTTON_RIGHT, GLFW.GLFW_MOD_SHIFT | GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT),
                        "extra modifiers do not match Shift + Ctrl");
                    if (click(game, true, GLFW.GLFW_MOUSE_BUTTON_RIGHT, GLFW.GLFW_MOD_SHIFT | GLFW.GLFW_MOD_CONTROL)) advance();
                }
                case 5 -> {
                    if (inventoryCount(game) != 65 || !hasStock(31)) return;
                    require(game.screen instanceof ContainerScreen, "single-item pull keeps the chest open");
                    if (click(game, true, GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_MOD_SHIFT | GLFW.GLFW_MOD_CONTROL)) advance();
                }
                case 6 -> {
                    if (inventoryCount(game) != 96 || !hasStock(0)) return;
                    require(game.screen instanceof ContainerScreen, "bookmark pull keeps the chest open");
                    if (click(game, true, GLFW.GLFW_MOUSE_BUTTON_MIDDLE, GLFW.GLFW_MOD_CONTROL)) advance();
                }
                case 7 -> {
                    if (!(game.screen instanceof NetworkTerminalScreen<?> terminal)
                            || !((TerminalOrders) terminal).sccAdditions$modalOpen()) return;
                    advance();
                }
                case 8 -> {
                    System.out.println("[scc-wireless-probe] PASS " + (emi ? "EMI" : "JEI")
                        + " F7 checkboxes and persistence, exact modifiers, stack and single-item withdrawal, inventory and Curios, SCC order dialog");
                    advance();
                }
                default -> throw new AssertionError(stage);
            }
        } catch (ReflectiveOperationException | RuntimeException problem) {
            throw new AssertionError("[scc-wireless-probe] verification failed at stage " + stage, problem);
        }
    }

    private void advance() {
        stage++;
        stageAt = ticks;
    }

    private boolean hasStock(long amount) throws IllegalAccessException {
        // Let the overlay enqueue the initial query so missing render hooks fail this probe.
        return ((Map<?, ?>) counts.get(null)).containsKey("minecraft:diamond") && WirelessClient.count(item) == amount;
    }

    private boolean click(Minecraft game, boolean bookmark, int button, int pressed) throws ReflectiveOperationException {
        var window = game.getWindow();
        for (int y = 4; y < window.getGuiScaledHeight(); y += 8) {
            for (int x = 4; x < window.getGuiScaledWidth(); x += 8) {
                boolean matches = emi ? Emi.matches(x, y, bookmark) : Jei.matches(game, x, y, bookmark);
                if (matches) return (boolean) requestAt.invoke(null, x, y, button, pressed);
            }
        }
        return false;
    }

    private static void verifySettings(SccSettingsScreen settings) throws ReflectiveOperationException {
        require(WirelessModifier.SHIFT.selected() && !WirelessModifier.CTRL.selected() && !WirelessModifier.ALT.selected(),
            "Shift is the only default modifier");
        var listTop = SccSettingsScreen.class.getDeclaredMethod("listTop");
        listTop.setAccessible(true);
        int y = (int) listTop.invoke(settings) + 10;
        int x = field(SccSettingsScreen.class, "left").getInt(settings) + field(SccSettingsScreen.class, "W").getInt(settings) - 22;
        clickCheckbox(settings, x, y + 40);
        clickCheckbox(settings, x, y + 60);
        require(WirelessModifier.CTRL.selected() && WirelessModifier.ALT.selected(), "F7 enables Ctrl and Alt");
        clickCheckbox(settings, x, y + 20);
        SccConfig.load();
        require(!WirelessModifier.SHIFT.selected() && WirelessModifier.CTRL.selected() && WirelessModifier.ALT.selected(),
            "F7 modifier changes survive reload");
        clickCheckbox(settings, x, y + 40);
        clickCheckbox(settings, x, y + 60);
        require(!WirelessModifier.SHIFT.selected() && !WirelessModifier.CTRL.selected() && !WirelessModifier.ALT.selected(),
            "all checkboxes can be unchecked");
        clickCheckbox(settings, x, y + 20);
        require(WirelessModifier.SHIFT.selected(), "F7 restores the default");
    }

    private static void clickCheckbox(SccSettingsScreen settings, double x, double y) throws ReflectiveOperationException {
        Class<SccSettingsScreen> type = SccSettingsScreen.class;
        boolean clicked;
        try {
            clicked = (boolean) type.getMethod("mouseClicked", double.class, double.class, int.class)
                .invoke(settings, x, y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        } catch (NoSuchMethodException modernInput) {
            var info = Class.forName("net.minecraft.client.input.MouseButtonInfo");
            var event = Class.forName("net.minecraft.client.input.MouseButtonEvent");
            var button = info.getConstructor(int.class, int.class).newInstance(GLFW.GLFW_MOUSE_BUTTON_LEFT, 0);
            var mouse = event.getConstructor(double.class, double.class, info).newInstance(x, y, button);
            clicked = (boolean) type.getMethod("mouseClicked", event, boolean.class).invoke(settings, mouse, false);
        }
        require(clicked, "F7 checkbox click was handled");
    }

    private static int inventoryCount(Minecraft game) {
        return game.player.getInventory().countItem(Items.DIAMOND);
    }

    private static void setup(ServerPlayer player) {
        var level = player.level();
        var antenna = player.blockPosition().south(3);
        var storage = antenna.east();
        var controller = antenna.west();
        level.setBlockAndUpdate(antenna, SccRegistry.NETWORK_ANTENNA.get().defaultBlockState());
        level.setBlockAndUpdate(storage, SccRegistry.ITEM_STORAGES.get(StorageTier.BASIC).get().defaultBlockState());
        level.setBlockAndUpdate(controller, SccRegistry.CALCULATOR_CONTROLLER.get().defaultBlockState());
        var power = (CalculatorControllerBlockEntity) level.getBlockEntity(controller);
        require(power.acceptFromNetwork(Integer.MAX_VALUE, false) > 0, "controller is charged");
        NetworkCache.invalidate(level);
        var store = (SccStorageBlockEntity) level.getBlockEntity(storage);
        require(store.insert(item.copyWithCount(96), false).isEmpty(), "stock seeded");
        var terminal = new ItemStack(SccRegistry.WIRELESS_TERMINAL.get());
        WirelessAccess.link(terminal, antenna, level.dimension());
        player.getInventory().setItem(10, terminal);
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
            ChestMenu.threeRows(id, inventory, new SimpleContainer(27)), Component.literal("Wireless verification")));
    }

    private static String stockDiagnostics(ServerPlayer player) {
        var terminal = WirelessAccess.findAny(player);
        var antenna = WirelessAccess.antenna(player, terminal, false);
        if (antenna == null) return ", no server antenna";
        var storage = (SccStorageBlockEntity) player.level().getBlockEntity(antenna.getBlockPos().east());
        var network = antenna.network();
        var key = StackKey.of(item);
        return ", storage=" + storage.count(key) + ", network=" + network.count(key) + ", offline=" + network.offlineReason()
            + ", snapshot=" + network.stockLookup(player.level().getGameTime(), 20).get(key);
    }

    private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void require(boolean condition, String reason) {
        if (!condition) throw new AssertionError("[scc-wireless-probe] verification failed: " + reason);
    }

    private static final class Jei {
        private static IJeiRuntime runtime;
        private static Field mouseX;
        private static Field mouseY;

        static boolean setup() throws ReflectiveOperationException {
            runtime = (IJeiRuntime) field(Class.forName("de.scc.calculator.compat.jei.JeiIntegration"), "runtime").get(null);
            if (runtime == null) return false;
            var mouse = Minecraft.getInstance().mouseHandler.getClass();
            mouseX = field(mouse, "xpos");
            mouseY = field(mouse, "ypos");
            runtime.getIngredientFilter().setFilterText(item.getHoverName().getString());
            runtime.getIngredientManager().createTypedIngredient(VanillaTypes.ITEM_STACK, item)
                .ifPresent(runtime.getBookmarkManager()::add);
            return true;
        }

        static boolean matches(Minecraft game, int x, int y, boolean bookmark) throws IllegalAccessException {
            var window = game.getWindow();
            mouseX.setDouble(game.mouseHandler, (double) x * window.getScreenWidth() / window.getGuiScaledWidth());
            mouseY.setDouble(game.mouseHandler, (double) y * window.getScreenHeight() / window.getGuiScaledHeight());
            ItemStack stack = bookmark ? runtime.getBookmarkOverlay().getIngredientUnderMouse(VanillaTypes.ITEM_STACK)
                : runtime.getIngredientListOverlay().getIngredientUnderMouse(VanillaTypes.ITEM_STACK);
            return stack != null && stack.is(item.getItem());
        }
    }

    private static final class Emi {
        static boolean setup() {
            if (EmiApi.getIndexStacks().isEmpty() || EmiScreenManager.isDisabled()) return false;
            EmiApi.setSearchText(item.getHoverName().getString());
            EmiFavorites.addFavorite(EmiStack.of(item));
            return true;
        }

        static boolean matches(int x, int y, boolean bookmark) {
            var hovered = EmiApi.getHoveredStack(x, y, false);
            if (!(hovered instanceof EmiScreenManager.SidebarEmiStackInteraction sidebar)
                    || sidebar.getType() != (bookmark ? SidebarType.FAVORITES : SidebarType.INDEX)) return false;
            var stacks = sidebar.getStack().getEmiStacks();
            return stacks.size() == 1 && stacks.getFirst().getItemStack().is(item.getItem());
        }

        static String diagnostics() {
            var index = EmiScreenManager.getSearchPanel();
            return ", EMI index=" + EmiApi.getIndexStacks().size() + ", search=" + EmiScreenManager.getSearchSource().size()
                + ", sidebar=" + (index != null && index.isVisible()) + ", search text=" + EmiApi.getSearchText();
        }
    }
}
