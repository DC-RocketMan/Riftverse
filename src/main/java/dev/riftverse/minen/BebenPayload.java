package dev.riftverse.minen;

import dev.riftverse.Riftverse;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Der Boden bebt (M13-21): lässt beim Spieler das Bild wackeln. */
public record BebenPayload(float staerke, int dauer) implements CustomPacketPayload {
    public static final Type<BebenPayload> TYPE = new Type<>(Riftverse.id("beben"));
    public static final StreamCodec<ByteBuf, BebenPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, BebenPayload::staerke, ByteBufCodecs.VAR_INT, BebenPayload::dauer, BebenPayload::new);

    /** Laufendes Beben auf dem Client: Stärke, Restdauer, Gesamtdauer. */
    private static float staerke;
    private static int rest, gesamt = 1;

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (p, c) -> c.enqueueWork(() -> {
            if (p.staerke >= jetzt(0)) {
                staerke = p.staerke;
                rest = gesamt = Math.max(1, p.dauer);
            }
        }));
    }

    public static void clientTick() {
        if (rest > 0) rest--;
    }

    /** Stärke in diesem Bild, klingt zum Ende hin aus. */
    public static float jetzt(float partial) {
        return rest <= 0 ? 0 : staerke * Math.min(1, (rest - partial) / gesamt * 1.6f);
    }
}
