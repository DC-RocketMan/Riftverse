package dev.riftverse.client.himmel;

import dev.riftverse.Riftverse;
import dev.riftverse.himmel.Himmelsbild;
import dev.riftverse.himmel.Himmelsereignis;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.SpiegelZeit;
import dev.riftverse.universe.UniverseId;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Meldet den Himmel der Universen an (Meilenstein 14a) und lässt bei einer Finsternis auch Licht und Nebel dunkel werden.
 * Welten ohne {@link Himmelsbild} behalten den Himmel von Minecraft.
 */
public final class HimmelClient {
    private HimmelClient() {
    }

    /** Das Universum an dieser Stelle, oder null außerhalb des Multiversums. */
    @Nullable
    static UniverseId hier(@Nullable ClientLevel level, BlockPos pos) {
        return level == null ? null : Multiverse.at(level, pos);
    }

    /** Blickrichtung (Drehung, Neigung) zu einem Himmelskörper, oder null, wenn es ihn hier nicht gibt. Für das Fotostudio. */
    @Nullable
    public static float[] blick(ClientLevel level, BlockPos pos, String was) {
        UniverseId id = hier(level, pos);
        Himmelsbild b = id == null ? null : Himmelsbild.von(id);
        Vector3f r = b == null ? null : HimmelMaler.ort(level, b, was);
        if (r == null) return null;
        return new float[]{(float) Math.toDegrees(Math.atan2(-r.x, r.z)), (float) -Math.toDegrees(Math.asin(r.y))};
    }

    static float dunkel(ClientLevel level, BlockPos pos) {
        UniverseId id = hier(level, pos);
        return id == null ? 0 : Himmelsereignis.dunkel(id, Himmelsereignis.zeit(level));
    }

    /** Himmel nach {@link Himmelsbild}; sonst wie die Oberwelt. */
    static class RiftHimmel extends DimensionSpecialEffects.OverworldEffects {
        private final float wolken;

        RiftHimmel() {
            this(192);
        }

        /** @param wolken Höhe der Wolken, {@link Float#NaN} für keine */
        RiftHimmel(float wolken) {
            this.wolken = wolken;
        }

        @Override
        public float getCloudHeight() {
            return wolken;
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float teil, Matrix4f sicht, Camera kamera, Matrix4f projektion, boolean neblig, Runnable nebel) {
            UniverseId id = hier(level, kamera.getBlockPosition());
            Himmelsbild b = id == null ? null : Himmelsbild.von(id);
            return b != null && HimmelMaler.malen(level, teil, sicht, kamera, projektion, neblig, nebel, b);
        }

        @Override
        public void adjustLightmapColors(ClientLevel level, float teil, float himmel, float flackern, float himmelslicht, int block, int oben, Vector3f farben) {
            if (oben == 0) return;
            float d = dunkel(level, Minecraft.getInstance().gameRenderer.getMainCamera().getBlockPosition());
            if (d <= 0) return;
            // Himmelslicht schwindet, das Licht von Fackeln bleibt
            float k = 1 - 0.8f * d * (oben / 15f) * (1 - block / 15f);
            farben.mul(k, k, Math.min(1, k * 1.12f));
        }
    }

    /** Die Weiße Ebene hat keinen Himmel: nichts wird gezeichnet, also bleibt das Weiß des Nebels stehen (M14-08). */
    public static final class WeisserHimmel extends DimensionSpecialEffects {
        /** So hell kommt der Boden aus der Lichtberechnung von Minecraft (1 × 0,96 + 0,75 × 0,04); alles andere passt sich an. */
        public static final float WEISS = 252 / 255f;

        WeisserHimmel() {
            super(Float.NaN, true, SkyType.NONE, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 farbe, float hell) {
            return new Vec3(WEISS, WEISS, WEISS);
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }

        @Override
        @Nullable
        public float[] getSunriseColor(float zeit, float teil) {
            return null;
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float teil, Matrix4f sicht, Camera kamera, Matrix4f projektion, boolean neblig, Runnable nebel) {
            nebel.run();
            return true;
        }

        @Override
        public boolean renderSnowAndRain(ClientLevel level, int ticks, float teil, net.minecraft.client.renderer.LightTexture licht, double x, double y, double z) {
            return true;
        }

        @Override
        public boolean tickRain(ClientLevel level, int ticks, Camera kamera) {
            return true;
        }

        @Override
        public void adjustLightmapColors(ClientLevel level, float teil, float himmel, float flackern, float himmelslicht, int block, int oben, Vector3f farben) {
            farben.set(1, 1, 1);
        }
    }

    @EventBusSubscriber(modid = Riftverse.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Anmeldung {
        private Anmeldung() {
        }

        @SubscribeEvent
        public static void himmel(RegisterDimensionSpecialEffectsEvent event) {
            event.register(Riftverse.id("himmel"), new RiftHimmel());
            event.register(SpiegelZeit.EFFECTS, new RiftHimmel());
            event.register(Riftverse.id("weite"), new RiftHimmel(300));   // Steppe: hoher Himmel (M14-13)
            event.register(SpiegelZeit.DOPPELSONNE, new RiftHimmel(Float.NaN));
            event.register(Riftverse.id("lumora"), new RiftHimmel());
            event.register(Riftverse.id("weisse_ebene"), new WeisserHimmel());
        }
    }

    @EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
    public static final class Ereignisse {
        @Nullable
        private static Himmelsereignis gemeldet;
        @Nullable
        private static UniverseId wo;

        private Ereignisse() {
        }

        @SubscribeEvent
        public static void nebelfarbe(ViewportEvent.ComputeFogColor event) {
            ClientLevel level = Minecraft.getInstance().level;
            float d = level == null ? 0 : dunkel(level, event.getCamera().getBlockPosition());
            if (d <= 0) return;
            float k = 1 - 0.88f * d;
            event.setRed(event.getRed() * k);
            event.setGreen(event.getGreen() * k);
            event.setBlue(event.getBlue() * k);
        }

        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null || mc.isPaused()) return;
            UniverseId id = hier(mc.level, mc.player.blockPosition());
            if (id == null || Himmelsbild.von(id) == null) {
                Sternschnuppen.leeren();
                gemeldet = null;
                wo = null;
                return;
            }
            double zeit = Himmelsereignis.zeit(mc.level);
            boolean schnuppen = Himmelsereignis.STERNSCHNUPPEN.fortschritt(id, zeit) >= 0;
            Sternschnuppen.tick(schnuppen, mc.level.getStarBrightness(1) > 0.1f && mc.level.getRainLevel(1) < 0.5f);
            Himmelsereignis jetzt = schnuppen ? Himmelsereignis.STERNSCHNUPPEN
                    : Himmelsereignis.FINSTERNIS.fortschritt(id, zeit) >= 0 ? Himmelsereignis.FINSTERNIS : null;
            // Einmal Bescheid sagen, sonst verpasst man es mit dem Blick am Boden
            if (jetzt != null && (jetzt != gemeldet || !id.equals(wo)) && mc.level.canSeeSky(mc.player.blockPosition().above())) {
                mc.gui.setOverlayMessage(Component.translatable("meldung.riftverse.himmel." + jetzt.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.LIGHT_PURPLE), false);
                gemeldet = jetzt;
                wo = id;
            }
            if (jetzt == null) gemeldet = null;
        }
    }
}
