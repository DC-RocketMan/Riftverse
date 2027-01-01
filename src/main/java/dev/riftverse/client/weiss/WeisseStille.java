package dev.riftverse.client.weiss;

import dev.riftverse.Riftverse;
import dev.riftverse.universe.UniverseType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Was in der Weißen Ebene fehlt (M14-08): Farbe, Horizont, jedes Geräusch und der eigene Schatten. Hörbar bleiben nur die
 * Klicks in Menüs und der Herzschlag in der Nähe eines Würfels.
 */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class WeisseStille {
    /** So weit sieht man einen schwarzen Würfel als grauen Punkt im Weiß. */
    private static final float SICHT = 190;
    private static final float WEISS = dev.riftverse.client.himmel.HimmelClient.WeisserHimmel.WEISS;
    private static boolean drin;

    private WeisseStille() {
    }

    static boolean weiss(ClientLevel level) {
        return level != null && level.dimension() == UniverseType.WEISSE_EBENE.dimension();
    }

    @SubscribeEvent
    public static void klang(PlaySoundEvent event) {
        SoundInstance s = event.getSound();
        if (s == null || !weiss(Minecraft.getInstance().level)) return;
        if (s.getSource() == SoundSource.MASTER) return;
        if (s.getLocation().getNamespace().equals(Riftverse.MODID) && s.getLocation().getPath().startsWith("weiss.")) return;
        event.setSound(null);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        boolean jetzt = weiss(mc.level);
        // Mit dem ersten Schritt bricht alles ab, auch die Musik und das Rauschen des Rifts
        if (jetzt && !drin) mc.getSoundManager().stop();
        if (!jetzt && drin) mc.getEntityRenderDispatcher().setRenderShadow(true);
        drin = jetzt;
    }

    /** Vor jedem Bild, weil das Inventar die Schatten wieder einschaltet. */
    @SubscribeEvent
    public static void schatten(RenderLevelStageEvent event) {
        if (drin && event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) Minecraft.getInstance().getEntityRenderDispatcher().setRenderShadow(false);
    }

    @SubscribeEvent
    public static void nebelfarbe(ViewportEvent.ComputeFogColor event) {
        if (!weiss(Minecraft.getInstance().level) || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        event.setRed(WEISS);
        event.setGreen(WEISS);
        event.setBlue(WEISS);
    }

    @SubscribeEvent
    public static void nebel(ViewportEvent.RenderFog event) {
        if (!weiss(Minecraft.getInstance().level) || event.getType() != FogType.NONE) return;
        float weit = Math.min(SICHT, event.getFarPlaneDistance());
        event.setNearPlaneDistance(weit * 0.15f);
        event.setFarPlaneDistance(weit);
        event.setCanceled(true);
    }
}
