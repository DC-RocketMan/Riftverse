package dev.riftverse.client;

import dev.riftverse.Riftverse;
import dev.riftverse.lumora.LumoraVerhalten;
import dev.riftverse.universe.UniverseType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Luft von Lumora (Meilenstein 12a): nachts Glühwürmchen in Bodennähe (M12-09), in Sporennächten leuchtende Sporen. Gasriese und
 * Sterne zeichnet seit Meilenstein 14a der {@code client/himmel/HimmelMaler}.
 */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class LumoraHimmel {
    private LumoraHimmel() {
    }

    private static boolean lumora(ClientLevel level) {
        return level != null && level.dimension() == UniverseType.LUMORA.dimension();
    }

    @SubscribeEvent
    public static void gluehwuermchen(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player p = mc.player;
        if (!lumora(level) || p == null || mc.isPaused()) return;
        // nur nachts (Himmelshelligkeit 1 am Tag, 0,2 in der Nacht) und nicht im Regen
        if (level.getSkyDarken(1f) > 0.45f || level.isRaining()) return;
        RandomSource r = level.random;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4; i++) {
            double x = p.getX() + (r.nextDouble() - 0.5) * 36, z = p.getZ() + (r.nextDouble() - 0.5) * 36;
            double y = p.getY() - 2 + r.nextDouble() * 8;
            pos.set(x, y, z);
            if (!level.getBlockState(pos).isAir()) continue;
            int farbe = r.nextInt(5) == 0 ? 0x80FFE0 : 0xE8FF70;
            level.addParticle(new DustParticleOptions(LumoraVerhalten.farbe(farbe), 0.5f + r.nextFloat() * 0.4f), x, y, z,
                    (r.nextDouble() - 0.5) * 0.04, (r.nextDouble() - 0.5) * 0.02, (r.nextDouble() - 0.5) * 0.04);
        }
    }

    /** Sporennacht (M12b-20): leuchtende Sporen in der ganzen Luft, die langsam aufsteigen. */
    @SubscribeEvent
    public static void sporen(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player p = mc.player;
        if (!lumora(level) || p == null || mc.isPaused() || !LumoraVerhalten.sporennacht(level)) return;
        RandomSource r = level.random;
        int[] farben = {0xFF6AE0, 0xB080FF, 0x50F0E0, 0xFF9AD8};
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 7; i++) {
            double x = p.getX() + (r.nextDouble() - 0.5) * 48, y = p.getY() - 4 + r.nextDouble() * 16, z = p.getZ() + (r.nextDouble() - 0.5) * 48;
            if (!level.getBlockState(pos.set(x, y, z)).isAir()) continue;
            // END_ROD leuchtet unabhängig vom Licht (Staub wäre nachts dunkel), die Farbe kommt danach
            net.minecraft.client.particle.Particle q = mc.particleEngine.createParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, x, y, z,
                    (r.nextDouble() - 0.5) * 0.03, 0.03 + r.nextDouble() * 0.03, (r.nextDouble() - 0.5) * 0.03);
            if (q == null) continue;
            int f = farben[r.nextInt(farben.length)];
            q.setColor((f >> 16 & 255) / 255f, (f >> 8 & 255) / 255f, (f & 255) / 255f);
        }
    }

    /** In einer Sporennacht schimmern Nebel und Horizont violett. */
    @SubscribeEvent
    public static void nebelfarbe(ViewportEvent.ComputeFogColor event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (!lumora(level) || !LumoraVerhalten.sporennacht(level)) return;
        float k = LumoraVerhalten.nachtStaerke(level);
        event.setRed(event.getRed() + 0.13f * k);
        event.setGreen(event.getGreen() + 0.03f * k);
        event.setBlue(event.getBlue() + 0.17f * k);
    }
}
