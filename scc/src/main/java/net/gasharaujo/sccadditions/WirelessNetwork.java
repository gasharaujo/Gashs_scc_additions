package net.gasharaujo.sccadditions;

import de.scc.calculator.SccServerConfig;
import de.scc.calculator.calc.StackKey;
import de.scc.calculator.network.CraftingTerminalMenu;
import de.scc.calculator.network.NetworkAntennaBlockEntity;
import de.scc.calculator.network.NetworkView;
import de.scc.calculator.network.SccNotices;
import de.scc.calculator.network.SccSecurity;
import de.scc.calculator.network.SubstanceItem;
import de.scc.calculator.network.TerminalMenu;
import de.scc.calculator.network.WirelessAccess;
import de.scc.calculator.network.WirelessTerminalItem;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

final class WirelessNetwork {
    private static final Map<ServerPlayer, Integer> LAST_QUERY = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> LAST_ACTION = new WeakHashMap<>();

    private WirelessNetwork() {}

    static void answer(ServerPlayer player, WirelessPackets.Query query) {
        if (query.keys().isEmpty() || !NetworkRegistry.hasChannel(player.connection, WirelessPackets.Stock.TYPE.id())
                || !ready(LAST_QUERY, player, 4)) return;
        var counts = new ArrayList<Long>(query.keys().size());
        var antenna = antenna(player, WirelessAccess.findAny(player), false);
        NetworkView network = antenna == null ? null : antenna.network();
        if (!SccServerConfig.get().stockTooltips || network == null || !network.online()
                || !SccSecurity.may(player, network, SccSecurity.Right.TAKE)) {
            for (String ignored : query.keys()) counts.add(-1L);
        } else {
            var stock = network.stockLookup(network.level().getGameTime(), 20);
            for (String encoded : query.keys()) {
                StackKey key = itemKey(encoded);
                counts.add(key == null ? -1L : stock.getOrDefault(key, 0L));
            }
        }
        PacketDistributor.sendToPlayer(player, new WirelessPackets.Stock(query.generation(), query.keys(), counts));
    }

    static void act(ServerPlayer player, String encoded, WirelessPackets.Click click) {
        if (!ready(LAST_ACTION, player, 3)) return;
        StackKey key = itemKey(encoded);
        if (key == null) return;
        ItemStack terminal = WirelessAccess.findAny(player);
        var antenna = antenna(player, terminal, true);
        if (antenna == null) {
            SccNotices.say(player, Component.translatable("gash_scc_additions.wireless.unavailable"));
            return;
        }
        NetworkView network = antenna.network();
        if (network == null || !network.online()) {
            SccNotices.say(player, Component.translatable("gash_scc_additions.wireless.offline"));
            return;
        }
        if (!SccSecurity.check(player, network, SccSecurity.Right.TAKE)) return;

        if (click != WirelessPackets.Click.ORDER) {
            int limit = click == WirelessPackets.Click.SINGLE ? 1 : key.display().getMaxStackSize();
            ItemStack available = network.extractFree(key, limit, true);
            if (!available.isEmpty()) {
                Inventory inventory = player.getInventory();
                int amount = Math.min(available.getCount(), roomFor(inventory, available));
                if (amount == 0) {
                    SccNotices.say(player, Component.translatable("gash_scc_additions.wireless.full"));
                    return;
                }
                ItemStack taken = network.extractFree(key, amount, false);
                inventory.add(taken);
                if (!taken.isEmpty()) {
                    ItemStack remainder = network.insertSafe(taken, false);
                    if (!remainder.isEmpty()) player.drop(remainder, false);
                }
                antenna.refresh();
                player.containerMenu.broadcastChanges();
                return;
            }
        }

        if (!NetworkRegistry.hasChannel(player.connection, WirelessPackets.OpenOrder.TYPE.id())
                || !SccSecurity.check(player, network, SccSecurity.Right.ORDER)) return;
        WirelessAccess.open(player, terminal, ((WirelessTerminalItem) terminal.getItem()).crafting());
        var pos = antenna.getBlockPos();
        var dim = WirelessAccess.linkedDim(terminal);
        if (player.containerMenu instanceof TerminalMenu menu && menu.wireless() && pos.equals(menu.pos()) && dim.equals(menu.dim())
                || player.containerMenu instanceof CraftingTerminalMenu crafting && crafting.wireless()
                    && pos.equals(crafting.pos()) && dim.equals(crafting.dim())) {
            PacketDistributor.sendToPlayer(player, new WirelessPackets.OpenOrder(encoded));
        }
    }

    private static NetworkAntennaBlockEntity antenna(ServerPlayer player, ItemStack terminal, boolean load) {
        if (terminal.isEmpty()) return null;
        var dim = WirelessAccess.linkedDim(terminal);
        var antenna = dim == null ? null : WirelessAccess.antenna(player, terminal, load);
        return antenna != null && WirelessAccess.inRange(player, antenna, dim) ? antenna : null;
    }

    private static boolean ready(Map<ServerPlayer, Integer> last, ServerPlayer player, int interval) {
        if (player.isSpectator() || player.tickCount - last.getOrDefault(player, -interval) < interval) return false;
        last.put(player, player.tickCount);
        return true;
    }

    private static StackKey itemKey(String encoded) {
        StackKey key = StackKey.decode(encoded);
        return key != null && !(key.item() instanceof SubstanceItem) && !key.display().isEmpty() ? key : null;
    }

    private static int roomFor(Inventory inventory, ItemStack stack) {
        int room = 0;
        int limit = Math.min(inventory.getMaxStackSize(), stack.getMaxStackSize());
        for (int slot = 0; slot < 36 && room < stack.getCount(); slot++) {
            ItemStack existing = inventory.getItem(slot);
            if (existing.isEmpty() || ItemStack.isSameItemSameComponents(existing, stack)) {
                room += Math.max(0, limit - existing.getCount());
            }
        }
        return room;
    }
}
