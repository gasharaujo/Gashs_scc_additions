package net.gasharaujo.sccadditions;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class WirelessPackets {
    static final int BATCH_SIZE = 96;
    static final int KEY_LENGTH = 1024;

    private WirelessPackets() {}

    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToServer(Action.TYPE, Action.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                WirelessNetwork.act(player, payload.key(), payload.order() ? Click.ORDER : Click.STACK);
            }
        });
        registrar.playToServer(TakeOne.TYPE, TakeOne.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) WirelessNetwork.act(player, payload.key(), Click.SINGLE);
        });
        registrar.playToServer(Query.TYPE, Query.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) WirelessNetwork.answer(player, payload);
        });
        registrar.playToClient(Stock.TYPE, Stock.CODEC, (payload, context) -> WirelessClient.receive(payload));
        registrar.playToClient(OpenOrder.TYPE, OpenOrder.CODEC, (payload, context) -> WirelessClient.openOrder(payload));
    }

    enum Click { STACK, SINGLE, ORDER }

    record Action(String key, boolean order) implements CustomPacketPayload {
        static final Type<Action> TYPE = new Type<>(SccAdditions.id("wireless_action"));
        static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(KEY_LENGTH), Action::key, ByteBufCodecs.BOOL, Action::order, Action::new);

        @Override public Type<Action> type() { return TYPE; }
    }

    record TakeOne(String key) implements CustomPacketPayload {
        static final Type<TakeOne> TYPE = new Type<>(SccAdditions.id("wireless_take_one"));
        static final StreamCodec<RegistryFriendlyByteBuf, TakeOne> CODEC =
            ByteBufCodecs.stringUtf8(KEY_LENGTH).map(TakeOne::new, TakeOne::key).cast();

        @Override public Type<TakeOne> type() { return TYPE; }
    }

    record Query(int generation, List<String> keys) implements CustomPacketPayload {
        static final Type<Query> TYPE = new Type<>(SccAdditions.id("wireless_query"));
        static final StreamCodec<RegistryFriendlyByteBuf, Query> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Query::generation,
            ByteBufCodecs.stringUtf8(KEY_LENGTH).apply(ByteBufCodecs.list(BATCH_SIZE)), Query::keys, Query::new);

        @Override public Type<Query> type() { return TYPE; }
    }

    record Stock(int generation, List<String> keys, List<Long> counts) implements CustomPacketPayload {
        static final Type<Stock> TYPE = new Type<>(SccAdditions.id("wireless_stock"));
        static final StreamCodec<RegistryFriendlyByteBuf, Stock> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Stock::generation,
            ByteBufCodecs.stringUtf8(KEY_LENGTH).apply(ByteBufCodecs.list(BATCH_SIZE)), Stock::keys,
            ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list(BATCH_SIZE)), Stock::counts, Stock::new);

        @Override public Type<Stock> type() { return TYPE; }
    }

    record OpenOrder(String key) implements CustomPacketPayload {
        static final Type<OpenOrder> TYPE = new Type<>(SccAdditions.id("wireless_order"));
        static final StreamCodec<RegistryFriendlyByteBuf, OpenOrder> CODEC =
            ByteBufCodecs.stringUtf8(KEY_LENGTH).map(OpenOrder::new, OpenOrder::key).cast();

        @Override public Type<OpenOrder> type() { return TYPE; }
    }
}
