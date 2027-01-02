package dev.riftverse.universe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

/**
 * Adresse eines Universums: Typ (= Dimension) und Zelle im Raster. Jede Zelle ist ein eigenes Universum
 * mit eigenem Seed und eigenen Modifikatoren.
 */
public record UniverseId(UniverseType type, int cellX, int cellZ) {

    /** Für Data Components (Universumsprobe, Koordinatenkarte). */
    public static final Codec<UniverseId> CODEC = RecordCodecBuilder.create(i -> i.group(
            UniverseType.CODEC.fieldOf("type").forGetter(UniverseId::type),
            Codec.INT.fieldOf("x").forGetter(UniverseId::cellX),
            Codec.INT.fieldOf("z").forGetter(UniverseId::cellZ)
    ).apply(i, UniverseId::new));

    public static final StreamCodec<ByteBuf, UniverseId> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(o -> UniverseType.values()[Math.floorMod(o, UniverseType.values().length)], UniverseType::ordinal),
            UniverseId::type,
            ByteBufCodecs.VAR_INT, UniverseId::cellX,
            ByteBufCodecs.VAR_INT, UniverseId::cellZ,
            UniverseId::new);

    private static final String LETTERS = "ABCDEFGHJKLMNPRSTVWXZ";

    /** Deterministischer 64-Bit-Seed dieses Universums. */
    public long seed() {
        long h = 0x9E3779B97F4A7C15L;
        h = mix(h ^ ((type.ordinal() + 1L) * 0xBF58476D1CE4E5B9L));
        h = mix(h ^ (cellX * 0x94D049BB133111EBL));
        h = mix(h ^ (cellZ * 0xD6E8FEB86659FD93L));
        return h;
    }

    /** Mitte des Universums, dort kommt man an. */
    public int mitteX() {
        return Multiverse.cellCenter(type, cellX);
    }

    public int mitteZ() {
        return Multiverse.cellCenter(type, cellZ);
    }

    /** Kleinste Koordinate des Universums, samt leerem Rand. */
    public int minX() {
        return cellX * type.groesse();
    }

    public int minZ() {
        return cellZ * type.groesse();
    }

    /** Kurzcode im Stil „Universum K-412“. */
    public String code() {
        long s = seed();
        char letter = LETTERS.charAt((int) Math.floorMod(s, LETTERS.length()));
        int number = (int) Math.floorMod(s >>> 17, 900) + 100;
        return letter + "-" + number;
    }

    /** Anzeigename: „Universum K-412“, bei einzigartigen Universen ihr Name aus der Sprachdatei. */
    public Component label() {
        return type.einzigartig() ? type.displayName() : Component.literal("Universum " + code());
    }

    /** Schlüssel für Speicherdaten, z. B. {@code schrottwelt:3:-12}. */
    public String key() {
        return type.getSerializedName() + ":" + cellX + ":" + cellZ;
    }

    @Nullable
    public static UniverseId fromKey(String key) {
        String[] parts = key.split(":");
        if (parts.length != 3) return null;
        UniverseType type = UniverseType.byId(parts[0]);
        if (type == null) return null;
        try {
            return new UniverseId(type, Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Type", type.getSerializedName());
        tag.putInt("X", cellX);
        tag.putInt("Z", cellZ);
        return tag;
    }

    @Nullable
    public static UniverseId load(@Nullable CompoundTag tag) {
        if (tag == null || !tag.contains("Type")) return null;
        UniverseType type = UniverseType.byId(tag.getString("Type"));
        return type == null ? null : new UniverseId(type, tag.getInt("X"), tag.getInt("Z"));
    }

    public static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
