package dev.riftverse.client.minen;

import dev.riftverse.Riftverse;
import dev.riftverse.minen.steiger.MusikPayload;
import dev.riftverse.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

/** Spielt die Spieluhr und die Kampfmusik des Steigers, mit weichem Übergang. Steht er hinter einem, bricht sie ab. */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class SteigerMusik {
    @Nullable
    private static Stueck leise, kampf;

    private SteigerMusik() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            leise = kampf = null;
            return;
        }
        if (mc.isPaused()) return;
        MusikPayload.clientTick();
        MusikPayload m = MusikPayload.aktuell();
        if (m.art() != MusikPayload.STILLE) mc.getMusicManager().stopPlaying();
        leise = fuehren(mc, leise, ModSounds.STEIGER_LEISE.get(), MusikPayload.LEISE, m);
        kampf = fuehren(mc, kampf, ModSounds.STEIGER_KAMPF.get(), MusikPayload.KAMPF, m);
    }

    @Nullable
    private static Stueck fuehren(Minecraft mc, @Nullable Stueck s, SoundEvent klang, int art, MusikPayload m) {
        float soll = m.art() == art ? m.staerke() : 0;
        if (s != null && !mc.getSoundManager().isActive(s) && s.alt > 20) s = null;
        if (s == null) {
            if (soll <= 0) return null;
            s = new Stueck(klang);
            mc.getSoundManager().play(s);
        }
        s.soll = soll;
        // Die Kampfmusik beginnt mit einem Schlag und ist sofort da, die Spieluhr schleicht sich an, und Stille kommt plötzlich
        s.tempo = soll > 0 ? art == MusikPayload.KAMPF ? 1f : 0.008f : m.art() == MusikPayload.STILLE ? 0.12f : 0.05f;
        return s;
    }

    private static final class Stueck extends AbstractTickableSoundInstance {
        private float soll, tempo = 0.01f;
        private int alt;

        private Stueck(SoundEvent klang) {
            super(klang, SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            volume = 0.001f;
            relative = true;
            attenuation = Attenuation.NONE;
        }

        @Override
        public void tick() {
            alt++;
            volume = soll > volume ? Math.min(soll, volume + tempo) : Math.max(soll, volume - tempo);
            if (soll <= 0 && volume <= 0.001f) stop();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
