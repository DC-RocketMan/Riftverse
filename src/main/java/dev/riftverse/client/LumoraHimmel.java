package dev.riftverse.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.riftverse.Riftverse;
import dev.riftverse.lumora.LumoraVerhalten;
import dev.riftverse.universe.UniverseType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/**
 * Himmel und Luft von Lumora (Meilenstein 12a):
 * <ul>
 *     <li>ein blasser Gasriese mit Ring, tagsüber und nachts sichtbar (M12-08; Meilenstein 14 ersetzt ihn durch den
 *     richtigen Himmelsrenderer)</li>
 *     <li>nachts Glühwürmchen in Bodennähe (M12-09)</li>
 * </ul>
 */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class LumoraHimmel {
    private static final ResourceLocation GASRIESE = Riftverse.id("textures/environment/lumora_gasriese.png");
    /** Lage am Himmel: Richtung (Grad, von Norden im Uhrzeigersinn) und Höhe über dem Horizont. */
    private static final float RICHTUNG = 105, HOEHE = 34, GROESSE = 46;

    private LumoraHimmel() {
    }

    private static boolean lumora(ClientLevel level) {
        return level != null && level.dimension() == UniverseType.LUMORA.dimension();
    }

    @SubscribeEvent
    public static void himmel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (!lumora(level)) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float regen = 1.0f - level.getRainLevel(partial);
        // tagsüber blass, nachts etwas kräftiger (Himmelshelligkeit 1 am Tag, 0,2 in der Nacht)
        float tag = level.getSkyDarken(partial);
        float alpha = (0.45f + 0.35f * (1 - tag)) * regen;
        if (alpha <= 0.01f) return;

        PoseStack ps = new PoseStack();
        ps.mulPose(event.getModelViewMatrix());
        ps.mulPose(Axis.YP.rotationDegrees(180 - RICHTUNG));
        ps.mulPose(Axis.XP.rotationDegrees(90 - HOEHE));
        Matrix4f m = ps.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, GASRIESE);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float s = GROESSE, d = 100;
        b.addVertex(m, -s, d, -s).setUv(0, 0).setColor(1f, 1f, 1f, alpha);
        b.addVertex(m, s, d, -s).setUv(1, 0).setColor(1f, 1f, 1f, alpha);
        b.addVertex(m, s, d, s).setUv(1, 1).setColor(1f, 1f, 1f, alpha);
        b.addVertex(m, -s, d, s).setUv(0, 1).setColor(1f, 1f, 1f, alpha);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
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
