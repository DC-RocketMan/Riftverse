package dev.riftverse.wueste;

import dev.riftverse.Riftverse;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Sagt dem Spieler, wie sehr ihm die Hitze zusetzt (0 bis 100); danach richtet sich das Flimmern. */
public record HitzePayload(int hitze) implements CustomPacketPayload {
    public static final Type<HitzePayload> TYPE = new Type<>(Riftverse.id("hitze"));
    public static final StreamCodec<ByteBuf, HitzePayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, HitzePayload::hitze, HitzePayload::new);

    private static float ziel, jetzt, vorher;

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (p, c) -> c.enqueueWork(() -> ziel = p.hitze / 100f));
    }

    public static void clientTick(boolean inDerWueste) {
        if (!inDerWueste) ziel = 0;
        vorher = jetzt;
        jetzt += Math.max(-0.02f, Math.min(0.02f, ziel - jetzt));
    }

    public static float jetzt(float partial) {
        return vorher + (jetzt - vorher) * partial;
    }
}
