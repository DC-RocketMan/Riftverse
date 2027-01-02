package dev.riftverse.client.fern;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Grafikeinstellungen nur für diesen Rechner (riftverse-client.toml). */
public final class FernConfig {
    public enum Stufe {
        /** Wählt nach der Grafikkarte: eingebaute Grafik bekommt NIEDRIG, alles andere HOCH. */
        AUTO,
        AUS, NIEDRIG, MITTEL, HOCH
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<Stufe> FERNSICHT;
    public static final ModConfigSpec.IntValue DUNST;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Fernsicht in Steppe und Doppelsonnen-Wüste: Das ganze Universum ist bis zum Rand zu sehen, auch ohne geladene Chunks.",
                "Distant view in the Steppe and the Twin Sun Desert: you can see the whole universe, even where no chunks are loaded.").push("fernsicht");
        FERNSICHT = b.comment("AUTO, AUS (off), NIEDRIG (low), MITTEL (medium), HOCH (high)").defineEnum("stufe", Stufe.AUTO);
        DUNST = b.comment("Entfernung in Blöcken, in der alles im Dunst verschwindet / distance in blocks at which everything fades into haze").defineInRange("dunst", 13000, 1000, 30000);
        b.pop();
        SPEC = b.build();
    }

    private FernConfig() {
    }
}
