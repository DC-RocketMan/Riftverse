package dev.riftverse.client.weite;

import dev.riftverse.Riftverse;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.Landschaft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

/** Von den Kämmen der Dünen weht Sand. */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class Flugsand {
    private Flugsand() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused() || mc.level.dimension() != UniverseType.DOPPELSONNEN_WUESTE.dimension() || mc.options.particles().get() == ParticleStatus.MINIMAL) return;
        Vec3 k = mc.gameRenderer.getMainCamera().getPosition();
        UniverseId id = Multiverse.at(mc.level, BlockPos.containing(k));
        if (id == null || !(UniverseProfile.get(id).gelaende instanceof GenomGelaende g) || g.plan() == null) return;
        Landschaft l = g.landschaft();
        double wx = Math.cos(g.wind()), wz = Math.sin(g.wind());
        RandomSource r = mc.level.random;
        int versuche = mc.options.particles().get() == ParticleStatus.ALL ? 34 : 14;
        // Böen: mal weht viel, mal wenig
        double boe = 0.55 + 0.45 * Math.sin(mc.level.getGameTime() / 47.0) * Math.sin(mc.level.getGameTime() / 131.0);
        for (int i = 0; i < versuche; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 5 + 44 * Math.sqrt(r.nextDouble()), x = k.x + Math.cos(a) * d, z = k.z + Math.sin(a) * d;
            if (r.nextDouble() > boe || l.duenenAnteil(x, z) < 0.2) continue;
            double y = l.hoehe(x, z), vor = l.hoehe(x - wx * 4, z - wz * 4), nach = l.hoehe(x + wx * 3, z + wz * 3);
            // nur dicht am Kamm: davor geht es hinauf, dahinter hinunter
            if (y < vor + 0.5 || y < nach + 1.1 || y > k.y + 40 || y < k.y - 50) continue;
            int c = BiomeColors.getAverageGrassColor(mc.level, BlockPos.containing(x, y, z));
            Vector3f farbe = new Vector3f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f).lerp(new Vector3f(1, 0.93f, 0.8f), 0.25f);
            for (int j = 0; j < 3; j++) {
                Particle p = mc.particleEngine.createParticle(new DustParticleOptions(farbe, 0.7f + r.nextFloat()), x + r.nextGaussian() * 0.5, y + 0.15 + r.nextDouble() * 0.35, z + r.nextGaussian() * 0.5, 0, 0, 0);
                if (p == null) continue;
                double v = 0.2 + 0.2 * r.nextDouble();
                p.setParticleSpeed(wx * v, 0.02 + 0.05 * r.nextDouble(), wz * v);
                p.setLifetime(14 + r.nextInt(22));
            }
        }
    }
}
