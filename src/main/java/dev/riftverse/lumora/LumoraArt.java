package dev.riftverse.lumora;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * Die Pflanzenarten von Lumora (Meilenstein 12a, P01 bis P36), soweit sie eigene Blöcke mit Tag- und Nachtzustand
 * sind. Bäume, Pilze und andere Bauten bestehen aus einfachen Blöcken (siehe {@code ModLumora}).
 */
public enum LumoraArt implements StringRepresentable {
    // Bodenpflanzen, ein Block hoch
    GLOCKENBUSCH(10, 0, 0xFF4AD8, 0.8),
    DORNENLICHT(8, 0, 0xFF3A3A, 0.8),
    FEDERBUSCH(5, 1, 0xE8F0FF, 0.7),
    STERNENKLEE(6, 0, 0xA0FFE8, 0.3),
    KUGELPILZ(9, 3, 0x6AFF6A, 0.4),
    WIRBELBLUETE(9, 0, 0xFFB040, 0.7),
    KRISTALLROSE(11, 4, 0xF0C8FF, 0.7),
    TAUGLOCKE(7, 0, 0x80D8FF, 0.7),
    SCHWEBSAMEN(6, 0, 0xFFFFFF, 0.6),
    FANGKELCH(7, 0, 0xC0FF40, 0.6),
    // zwei Blöcke hoch
    FAECHERFARN(6, 0, 0x40FFF0, 1.6),
    LATERNENGRAS(9, 0, 0xFFE060, 1.8),
    LEUCHTSCHILF(9, 0, 0xFFF040, 1.8),
    ATEMBLATT(5, 0, 0x80FF90, 1.4),
    SONNENKELCH(12, 0, 0xFFA030, 1.6),
    MONDLILIE(11, 0, 0xD0E0FF, 1.7),
    // hängend
    SEUFZERBLUETE(8, 0, 0xFF80C0, 0.8),
    LUFTKNOLLE(6, 0, 0x80E0FF, 0.8),
    PERLENRANKE(7, 0, 0xFFE0A0, 0.8),
    TRAENENRANKE(6, 0, 0x80FFE8, 0.8),
    LICHTLIANE(9, 0, 0x60FFD8, 0.8),
    // am Boden und an Wänden
    PULSMOOS(3, 0, 0x40FFB0, 0.1),
    TEPPICHFLECHTE(7, 2, 0x40F0FF, 0.2),
    FUNKENORCHIDEE(9, 0, 0xFF6AE0, 0.6),
    WUERGRANKE(4, 0, 0x9AFF60, 0.6),
    // im und auf dem Wasser
    SPIEGELSEEROSE(8, 0, 0xA0F0FF, 0.2),
    SCHLEIERTANG(8, 3, 0x30FFD8, 0.8);

    public static final Codec<LumoraArt> CODEC = StringRepresentable.fromEnum(LumoraArt::values);

    /** Licht nachts und am Tag. */
    public final int nacht, tag;
    /** Leuchtfarbe (für Partikel). */
    public final int farbe;
    /** Höhe der Partikelwolke über dem Block. */
    public final double hoehe;

    LumoraArt(int nacht, int tag, int farbe, double hoehe) {
        this.nacht = nacht;
        this.tag = tag;
        this.farbe = farbe;
        this.hoehe = hoehe;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }
}
