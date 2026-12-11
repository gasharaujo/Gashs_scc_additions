package net.gasharaujo.sccadditions;

import de.scc.calculator.calc.StackKey;
import de.scc.calculator.client.screen.NetworkTerminalScreen;
import de.scc.calculator.network.WirelessAccess;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

public final class WirelessClient {
    private static final int REFRESH_TICKS = 40;
    private static final int EXPIRE_TICKS = 80;
    private static final int RETRY_TICKS = 20;
    private static final Map<String, Count> COUNTS = new LinkedHashMap<>();
    private static final Set<String> WANTED = new LinkedHashSet<>();
    private static Object connection;
    private static ResourceKey<Level> dimension;
    private static BlockPos antenna;
    private static int generation;
    private static int ticks;

    private WirelessClient() {}

    public static boolean active() {
        return antenna != null && Minecraft.getInstance().screen != null;
    }

    public static long count(ItemStack stack) {
        if (!active() || stack.isEmpty()) return -1;
        String key = key(stack);
        if (key == null) return -1;
        Count count = COUNTS.get(key);
        if ((count == null || ticks >= count.refreshAt()) && WANTED.size() < 2048) WANTED.add(key);
        return count == null || ticks >= count.expireAt() ? -1 : count.value();
    }

    static boolean request(ItemStack stack, WirelessPackets.Click click) {
        if (!active() || stack.isEmpty()) return false;
        String key = key(stack);
        if (key == null) return false;
        return switch (click) {
            case STACK -> send(new WirelessPackets.Action(key, false));
            case SINGLE -> send(new WirelessPackets.TakeOne(key));
            case ORDER -> send(new WirelessPackets.Action(key, true));
        };
    }

    static void tick() {
        ++ticks;
        var minecraft = Minecraft.getInstance();
        var listener = minecraft.getConnection();
        var player = minecraft.player;
        ItemStack terminal = player != null && !player.isSpectator() && listener != null
            && NetworkRegistry.hasChannel(listener, WirelessPackets.Action.TYPE.id())
            ? WirelessAccess.findAny(player) : ItemStack.EMPTY;
        var pos = terminal.isEmpty() ? null : WirelessAccess.linkedPos(terminal);
        var dim = terminal.isEmpty() ? null : WirelessAccess.linkedDim(terminal);
        if (connection != listener || !java.util.Objects.equals(antenna, pos) || !java.util.Objects.equals(dimension, dim)) {
            connection = listener;
            antenna = pos;
            dimension = dim;
            generation++;
            COUNTS.clear();
            WANTED.clear();
        }
        if (!active()) {
            WANTED.clear();
        } else if (ticks % 5 == 0 && !WANTED.isEmpty()) {
            List<String> keys = new ArrayList<>(WirelessPackets.BATCH_SIZE);
            for (String key : WANTED) {
                Count previous = COUNTS.get(key);
                remember(key, previous == null ? new Count(-1, ticks + RETRY_TICKS, ticks)
                    : new Count(previous.value(), ticks + RETRY_TICKS, previous.expireAt()));
                keys.add(key);
                if (keys.size() == WirelessPackets.BATCH_SIZE) break;
            }
            WANTED.clear();
            send(new WirelessPackets.Query(generation, keys));
        }
    }

    static void receive(WirelessPackets.Stock payload) {
        if (payload.generation() != generation || payload.keys().size() != payload.counts().size()) return;
        for (int i = 0; i < payload.keys().size(); i++) {
            String key = payload.keys().get(i);
            WANTED.remove(key);
            remember(key, new Count(payload.counts().get(i), ticks + REFRESH_TICKS, ticks + EXPIRE_TICKS));
        }
    }

    static void openOrder(WirelessPackets.OpenOrder payload) {
        if (Minecraft.getInstance().screen instanceof NetworkTerminalScreen<?> terminal) {
            terminal.openOrderFor(StackKey.decode(payload.key()));
        }
    }

    private static void remember(String key, Count count) {
        COUNTS.put(key, count);
        if (COUNTS.size() > 4096) COUNTS.remove(COUNTS.keySet().iterator().next());
    }

    private static String key(ItemStack stack) {
        StackKey key = StackKey.of(stack);
        if (key == null) return null;
        String encoded = key.encode();
        return encoded.length() <= WirelessPackets.KEY_LENGTH ? encoded : null;
    }

    private static boolean send(CustomPacketPayload payload) {
        var listener = Minecraft.getInstance().getConnection();
        if (listener == null || !NetworkRegistry.hasChannel(listener, payload.type().id())) return false;
        listener.send(new ServerboundCustomPayloadPacket(payload));
        return true;
    }

    private record Count(long value, int refreshAt, int expireAt) {}
}
