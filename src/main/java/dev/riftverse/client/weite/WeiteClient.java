package dev.riftverse.client.weite;

import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModLand;
import dev.riftverse.registry.ModWeite;
import net.minecraft.client.renderer.BiomeColors;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Anmeldung der Client-Seite von Steppe und Doppelsonnen-Wüste (Meilenstein 14b). */
@EventBusSubscriber(modid = Riftverse.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WeiteClient {
    private WeiteClient() {
    }

    @SubscribeEvent
    public static void renderer(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.WILDPFERD.get(), c -> new SteppenRenderer<>(c, "wildpferd", "hals", 0.75f, 0.55f));
        e.registerEntityRenderer(ModEntities.BISON.get(), c -> new SteppenRenderer<>(c, "bison", "kopf", 0.95f, 0.55f));
        e.registerEntityRenderer(ModEntities.STEPPENWOLF.get(), c -> new SteppenRenderer<>(c, "steppenwolf", "kopf", 0.5f, 1));
        e.registerEntityRenderer(ModEntities.STEPPENADLER.get(), c -> new SteppenRenderer<>(c, "steppenadler", null, 0.4f, 1));
        e.registerEntityRenderer(ModEntities.MURMELTIER.get(), c -> new SteppenRenderer<>(c, "murmeltier", null, 0.3f, 1));
        e.registerEntityRenderer(ModEntities.STEPPENBEWOHNER.get(), c -> new SteppenRenderer<>(c, "steppenbewohner", "kopf", 0.45f, 1).gross(0.94f));
        e.registerEntityRenderer(ModEntities.SANDWURM.get(), SandwurmRenderer::new);
    }

    private static final int GRAS = 0xC9B455, SAND = 0xF0A45C;

    /** Gras, Halme und Sand nehmen die Farbe des Bioms an; in der Wüste ist die Grasfarbe die Farbe des Sandes. */
    @SubscribeEvent
    public static void farben(RegisterColorHandlersEvent.Block e) {
        e.register((s, l, p, i) -> l == null || p == null ? GRAS : mitLicht(BiomeColors.getAverageGrassColor(l, p), p),
                ModWeite.WINDGRAS.get(), ModLand.GRASNARBE.get(), ModLand.KURZGRAS.get(), ModLand.HORSTGRAS.get());
        // Anderswo verbauter Dünensand behält sein Gold, sonst würde er in der Oberwelt grün
        e.register((s, l, p, i) -> l == null || p == null || !inWueste() ? SAND : mitLicht(BiomeColors.getAverageGrassColor(l, p), p), ModLand.DUENENSAND.get(), ModLand.SANDWEHE.get());
    }

    /** Auch der gewöhnliche Grasblock und das Schilf bekommen in der Steppe dieses Licht; überall sonst bleibt alles wie in Minecraft. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void grasblock(RegisterColorHandlersEvent.Block e) {
        var gras = net.minecraft.world.level.block.Blocks.GRASS_BLOCK;
        var alt = e.getBlockColors();
        net.minecraft.client.color.block.BlockColor vorher = (s, l, p, i) -> l == null || p == null ? net.minecraft.world.level.GrassColor.getDefaultColor() : BiomeColors.getAverageGrassColor(l, p);
        alt.register((s, l, p, i) -> {
            int c = vorher.getColor(s, l, p, i);
            var level = net.minecraft.client.Minecraft.getInstance().level;
            return p != null && level != null && level.dimension() == dev.riftverse.universe.UniverseType.STEPPE.dimension() ? mitLicht(c, p) : c;
        }, gras);
    }

    /** Licht- und Schattenseite von Hügeln und Dünen, siehe {@link dev.riftverse.universe.weite.Landschaft#relief}. */
    private static int mitLicht(int farbe, net.minecraft.core.BlockPos p) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        var id = level == null ? null : dev.riftverse.universe.Multiverse.at(level, p);
        if (id == null || !(dev.riftverse.universe.UniverseProfile.get(id).gelaende instanceof dev.riftverse.universe.dichte.GenomGelaende g) || g.plan() == null) return farbe;
        float k = g.landschaft().relief(p.getX() + 0.5, p.getZ() + 0.5);
        return (int) Math.min(255, (farbe >> 16 & 255) * k) << 16 | (int) Math.min(255, (farbe >> 8 & 255) * k) << 8 | (int) Math.min(255, (farbe & 255) * k);
    }

    private static boolean inWueste() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        return level != null && level.dimension() == dev.riftverse.universe.UniverseType.DOPPELSONNEN_WUESTE.dimension();
    }

    @SubscribeEvent
    public static void farbenItem(RegisterColorHandlersEvent.Item e) {
        e.register((s, i) -> 0xFF000000 | GRAS, ModLand.GRASNARBE.get(), ModLand.KURZGRAS.get(), ModLand.HORSTGRAS.get());
        e.register((s, i) -> 0xFF000000 | SAND, ModLand.DUENENSAND.get(), ModLand.SANDWEHE.get());
    }
}
