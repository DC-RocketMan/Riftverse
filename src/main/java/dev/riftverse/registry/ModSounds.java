package dev.riftverse.registry;

import dev.riftverse.Riftverse;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Eigene Klänge; die Dateien erzeugt {@code tools/klang/steiger.py}. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Riftverse.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> STEIGER_LEISE = klang("steiger.leise");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEIGER_KAMPF = klang("steiger.kampf");
    /** Atem ganz nah am Ohr. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STEIGER_ATEM = klang("steiger.atem");
    /** Der Schrei, wenn er zupackt. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STEIGER_SCHREI = klang("steiger.schrei");

    /** Der eigene Herzschlag in der Weißen Ebene (M14-10); nutzt die Herzschläge des Wärters. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WEISS_HERZ = klang("weiss.herz");

    /** Klänge der Klippenwelt ({@code tools/klang/klippen.py}). */
    public static final DeferredHolder<SoundEvent, SoundEvent> KLIPPEN_BRANDUNG = klang("klippen.brandung"), KLIPPEN_BOE = klang("klippen.boe"), KLIPPEN_BANSHEE = klang("klippen.banshee");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> klang(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Riftverse.id(name)));
    }
}
