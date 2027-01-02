package dev.riftverse.client.klippen;

import dev.riftverse.Riftverse;
import dev.riftverse.klippen.Klippenwetter;
import dev.riftverse.registry.ModSounds;
import dev.riftverse.universe.weite.KlippenPlan;
import dev.riftverse.universe.weite.Klippenland;
import dev.riftverse.universe.weite.Landschaft.Ort;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Was man in der Klippenwelt spürt: Nebelbänke, Gischt am Fuß der Felsen, das Rauschen der Brandung und Böen an der Kante. */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class KlippenStimmung {
    private static int rauschen, hinweis;
    private static boolean inBoe;

    private KlippenStimmung() {
    }

    /** Im Nebel sieht man kaum hundert Blöcke weit, oben auf den Bergen etwas mehr. */
    public static float sicht(ClientLevel l, double y, float teil) {
        float n = Klippenwetter.stand(l, teil).nebel();
        return n < 0.01f ? 1e6f : (float) (95 * Math.pow(75, 1 - n) * (1 + Math.max(0, y - 150) / 160));
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void nebel(ViewportEvent.RenderFog e) {
        ClientLevel l = Minecraft.getInstance().level;
        if (e.getType() != FogType.NONE || !Klippenwetter.klippen(l)) return;
        float s = sicht(l, e.getCamera().getPosition().y, (float) e.getPartialTick());
        if (s >= e.getFarPlaneDistance()) return;
        e.setFarPlaneDistance(s);
        e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(), e.getMode() == FogRenderer.FogMode.FOG_SKY ? 0 : s * 0.04f));
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        LocalPlayer p = mc.player;
        if (l == null || p == null || mc.isPaused() || !Klippenwetter.klippen(l)) return;
        // Der Server schickt den Regen nur ungefähr; hier gilt derselbe Plan
        Klippenwetter.Stand s = Klippenwetter.stand(l, 0);
        l.setRainLevel(s.regen());
        l.setThunderLevel(s.wind() > 0.95f ? 1 : 0);
        KlippenPlan plan = Klippenwetter.plan(l, p.blockPosition());
        if (plan == null) return;
        Klippenland land = plan.land();
        gischt(mc, l, land, s.wind());
        brandung(l, p, land, s.wind());
        boe(l, p, land, s);
        strom(l, p);
    }

    /** Weit draußen treibt die Strömung jeden zurück, bevor das Universum zu Ende ist. */
    private static void strom(ClientLevel l, LocalPlayer p) {
        var id = dev.riftverse.universe.Multiverse.at(l, p.blockPosition());
        if (id == null || p.isSpectator() || p.getAbilities().flying) return;
        final double rand = 150;
        int g = dev.riftverse.universe.Multiverse.WEIT, b = dev.riftverse.universe.Multiverse.BORDER;
        double w = p.getX() - id.minX() - b, o = id.minX() + g - b - p.getX(), n = p.getZ() - id.minZ() - b, s = id.minZ() + g - b - p.getZ();
        double x = Math.max(0, 1 - w / rand) - Math.max(0, 1 - o / rand), z = Math.max(0, 1 - n / rand) - Math.max(0, 1 - s / rand);
        net.minecraft.world.entity.Entity e = p.getVehicle() != null ? p.getVehicle() : p;
        if (x == 0 && z == 0 || !e.isInWater()) return;
        e.setDeltaMovement(e.getDeltaMovement().add(x * 0.11, 0, z * 0.11));
        if (l.getGameTime() % 60 == 0) p.displayClientMessage(Component.translatable("meldung.riftverse.klippen.strom"), true);
    }

    private static void gischt(Minecraft mc, ClientLevel l, Klippenland land, float wind) {
        if (mc.options.particles().get() == ParticleStatus.MINIMAL) return;
        RandomSource r = l.random;
        Vec3 k = mc.gameRenderer.getMainCamera().getPosition();
        if (k.y > land.spiegel + 190) return;
        int versuche = mc.options.particles().get() == ParticleStatus.ALL ? 46 : 18;
        double welle = 0.5 + 0.5 * Math.sin(l.getGameTime() / 23.0);
        for (int i = 0; i < versuche; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 4 + 74 * Math.sqrt(r.nextDouble()), x = k.x + Math.cos(a) * d, z = k.z + Math.sin(a) * d, ku = land.kueste(x, z);
            boolean insel = ku < -20 && land.hoehe(x, z) < land.spiegel && (land.hoehe(x + 3, z) > land.spiegel + 3 || land.hoehe(x - 3, z) > land.spiegel + 3 || land.hoehe(x, z + 3) > land.spiegel + 3 || land.hoehe(x, z - 3) > land.spiegel + 3);
            if (!insel && (ku > 0.5 || ku < -4) || r.nextDouble() > 0.25 + 0.75 * welle) continue;
            double y = land.spiegel + 1;
            if (!l.getFluidState(BlockPos.containing(x, y - 0.5, z)).is(net.minecraft.tags.FluidTags.WATER)) continue;
            double hoch = (0.05 + 0.20 * r.nextDouble() * r.nextDouble()) * (1 + wind);
            l.addParticle(r.nextInt(3) == 0 ? ParticleTypes.CLOUD : ParticleTypes.POOF, true, x, y, z, r.nextGaussian() * 0.02, hoch, r.nextGaussian() * 0.02);
            if (r.nextInt(3) == 0) l.addParticle(ParticleTypes.SPLASH, x, y + 0.3, z, 0, 0.2, 0);
        }
    }

    private static void brandung(ClientLevel l, LocalPlayer p, Klippenland land, float wind) {
        if (--rauschen > 0) return;
        rauschen = 90 + l.random.nextInt(50);
        // die nächste Stelle suchen, an der Wellen auf Land treffen
        double best = 1e9, bx = 0, bz = 0;
        for (int i = 0; i < 16; i++) for (int d = 6; d <= 90; d += 12) {
            double w = i * Math.PI / 8, x = p.getX() + Math.cos(w) * d, z = p.getZ() + Math.sin(w) * d;
            if (Math.abs(land.kueste(x, z) + 2) < 7 && d < best) {
                best = d;
                bx = x;
                bz = z;
            }
        }
        if (best > 90) return;
        double hoch = p.getY() - land.spiegel;
        float laut = (float) ((1 - best / 110) * Math.max(0.15, 1 - hoch / 210) * (0.5 + 0.5 * wind));
        l.playLocalSound(bx, Math.max(land.spiegel + 1, p.getY() - 22), bz, ModSounds.KLIPPEN_BRANDUNG.get(), SoundSource.AMBIENT, laut * 2.2f, 0.85f + l.random.nextFloat() * 0.25f, false);
    }

    private static void boe(ClientLevel l, LocalPlayer p, Klippenland land, Klippenwetter.Stand s) {
        float b = Klippenwetter.boe(l);
        if (b > 0.02f && !inBoe && l.canSeeSky(p.blockPosition())) {
            l.playLocalSound(p.getX(), p.getY() + 3, p.getZ(), ModSounds.KLIPPEN_BOE.get(), SoundSource.WEATHER, 0.7f, 0.9f + l.random.nextFloat() * 0.2f, false);
        }
        inBoe = b > 0.02f;
        if (hinweis > 0) hinweis--;
        if (!inBoe || p.isSpectator() || p.getAbilities().flying || p.isPassenger() || p.isInWater() || p.isCrouching() || !l.canSeeSky(p.blockPosition())) return;
        // nur oben an der Kante, wo der Wind über die Klippe kommt
        double k = land.kueste(p.getX(), p.getZ());
        Ort o = land.ort(p.getX(), p.getZ());
        boolean kante = k > -3 && k < 26 && p.getY() > land.spiegel + 25 || o == Ort.MOENCHSINSEL || o == Ort.LEUCHTTURMKAP || o == Ort.FELSNADELN && p.getY() > land.spiegel + 15;
        if (!kante) return;
        double stark = b * (p.onGround() ? 0.075 : 0.022);
        p.setDeltaMovement(p.getDeltaMovement().add(Math.cos(s.richtung()) * stark, 0, Math.sin(s.richtung()) * stark));
        for (int i = 0; i < 2; i++) {
            Vec3 v = p.position().add(l.random.nextGaussian() * 3 - Math.cos(s.richtung()) * 4, l.random.nextDouble() * 2.4, l.random.nextGaussian() * 3 - Math.sin(s.richtung()) * 4);
            l.addParticle(ParticleTypes.CLOUD, v.x, v.y, v.z, Math.cos(s.richtung()) * 0.6, 0, Math.sin(s.richtung()) * 0.6);
        }
        if (hinweis == 0) {
            p.displayClientMessage(Component.translatable("meldung.riftverse.klippen.boe"), true);
            hinweis = 1200;
        }
    }
}
