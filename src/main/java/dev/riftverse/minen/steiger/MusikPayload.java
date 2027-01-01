package dev.riftverse.minen.steiger;

import dev.riftverse.Riftverse;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Die Musik des Steigers (K-02): leise, wenn er in der Nähe ist, still, wenn er hinter einem steht, und laut, wenn man sich wehrt.
 *
 * @param art     0 Stille, 1 Spieluhr, 2 Kampf
 * @param staerke 0 bis 1
 */
public record MusikPayload(int art, float staerke) implements CustomPacketPayload {
    public static final int STILLE = 0, LEISE = 1, KAMPF = 2;
    public static final Type<MusikPayload> TYPE = new Type<>(Riftverse.id("steiger_musik"));
    public static final StreamCodec<ByteBuf, MusikPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MusikPayload::art, ByteBufCodecs.FLOAT, MusikPayload::staerke, MusikPayload::new);

    /** Was der Client gerade spielen soll; {@code SteigerMusik} liest es jeden Tick. */
    private static volatile MusikPayload jetzt = new MusikPayload(STILLE, 0);
    private static volatile int alter;

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (p, c) -> c.enqueueWork(() -> {
            jetzt = p;
            alter = 0;
        }));
    }

    /** Ohne neue Nachricht verklingt die Musik nach drei Sekunden von selbst. */
    public static void clientTick() {
        if (++alter > 60 && jetzt.art != STILLE) jetzt = new MusikPayload(STILLE, 0);
    }

    public static MusikPayload aktuell() {
        return jetzt;
    }
}
