package dev.riftverse.lumora.tier;

import dev.riftverse.Riftverse;
import dev.riftverse.lumora.LumoraVerhalten;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.universe.UniverseType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.List;
import java.util.function.Supplier;

/**
 * Der Tierbestand von Lumora (M12b-14): höchstens etwa 25 Tiere rund um einen Spieler, jede Art mit eigener Obergrenze.
 * Ein eigener Regler statt der Minecraft-Listen im Biom, weil die Tiere auf drei Ebenen leben: am Waldboden unter den
 * Bergen, im Wasser und in der Luft. Minecraft würde den Boden unter den Bergen fast nie treffen.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class LumoraBestand {
    public static final int HOECHSTENS = 25;
    /** Gezählt wird etwas weiter, als Tiere bleiben dürfen, damit keins außerhalb der Zählung lebt. */
    private static final int UMKREIS = (int) LumoraWesen.FERN + 6, NAH = 26, WEIT = 74, TAKT = 40;

    enum Ort {BODEN, SUMPF, NIEDRIG, HOCH, BERG}

    /**
     * Eine Art: wo, wie oft, in welcher Gruppe und wie viele höchstens rund um einen Spieler.
     *
     * @param biome leer = überall
     */
    record Art(Supplier<? extends EntityType<? extends Mob>> typ, Ort ort, int gewicht, int von, int bis, int hoechstens, boolean nurNachts, List<String> biome) {
        boolean lebtIn(ResourceKey<Biome> b) {
            return biome.isEmpty() || b.location().getNamespace().equals(Riftverse.MODID) && biome.contains(b.location().getPath().replace("lumora_", ""));
        }
    }

    // Die Obergrenzen sind so gewählt, dass in jeder Region noch Platz für die seltenen Raubtiere bleibt
    static final List<Art> ARTEN = List.of(
            new Art(ModEntities.LUMBOK, Ort.BODEN, 10, 4, 8, 8, false, List.of("bluetenlichtungen", "kronenwald")),
            new Art(ModEntities.GLEITROCHEN, Ort.HOCH, 7, 3, 6, 5, false, List.of()),
            new Art(ModEntities.NACHTPIRSCHER, Ort.BODEN, 10, 1, 1, 2, true, List.of("kronenwald", "wurzelkathedrale")),
            new Art(ModEntities.SCHLEIERQUALLE, Ort.NIEDRIG, 10, 2, 4, 4, false, List.of("sporental", "gischtgaerten")),
            new Art(ModEntities.SUMPFLAUERER, Ort.SUMPF, 9, 1, 1, 2, false, List.of("leuchtsumpf")),
            new Art(ModEntities.KLIPPENSCHWINGE, Ort.BERG, 8, 1, 2, 2, false, List.of()),
            new Art(ModEntities.STACHELROLLER, Ort.BODEN, 9, 1, 2, 3, false, List.of("farnschluchten")),
            new Art(ModEntities.GLIMMHUEPFER, Ort.BODEN, 8, 2, 4, 4, false, List.of()));

    private LumoraBestand() {
    }

    /** Lebt die Art in diesem Biom? Für Handbuch und Rauchtest. */
    public static boolean lebtIn(EntityType<?> typ, ResourceKey<Biome> biom) {
        return ARTEN.stream().anyMatch(a -> a.typ().get() == typ && a.lebtIn(biom));
    }

    public static boolean istLumoraTier(net.minecraft.world.entity.Entity e) {
        return e instanceof LumoraWesen || e instanceof Lumbok;
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != UniverseType.LUMORA.dimension()) return;
        if (level.getGameTime() % TAKT == 0 && LumoraVerhalten.sporennacht(level)) {
            // einmal zu Beginn der Nacht ankündigen
            long t = Math.floorMod(level.getDayTime(), 24000L);
            if (t >= 12600 && t < 12600 + TAKT) {
                for (ServerPlayer p : level.players()) {
                    p.displayClientMessage(net.minecraft.network.chat.Component.translatable("meldung.riftverse.sporennacht")
                            .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.AMBIENT, 1.2f, 0.5f);
                }
            }
        }
        if (level.getGameTime() % TAKT != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) auffuellen(level, p.position(), 3);
    }

    /**
     * Setzt fehlende Tiere rund um eine Stelle.
     *
     * @param gruppen höchstens so viele Gruppen auf einmal
     * @return Zahl der neuen Tiere
     */
    public static int auffuellen(ServerLevel level, Vec3 um, int gruppen) {
        RandomSource r = level.random;
        int neu = 0;
        for (int g = 0; g < gruppen; g++) {
            List<Mob> da = level.getEntitiesOfClass(Mob.class, AABB.ofSize(um, UMKREIS * 2, 800, UMKREIS * 2), LumoraBestand::istLumoraTier);
            int frei = HOECHSTENS - da.size();
            if (frei <= 0) break;
            // eine Stelle würfeln, dann eine Art, die dort lebt
            double w = r.nextDouble() * Math.PI * 2, l = NAH + r.nextDouble() * (WEIT - NAH);
            int x = (int) Math.floor(um.x + Math.cos(w) * l), z = (int) Math.floor(um.z + Math.sin(w) * l);
            // nur dort, wo Tiere auch laufen: In halb geladenen Chunks sieht man die schon gesetzten nicht
            if (!level.isPositionEntityTicking(new BlockPos(x, 64, z))) continue;
            int boden = LumoraSpawn.bodenUnter(level, x, z, 150);
            ResourceKey<Biome> biom = level.getBiome(new BlockPos(x, boden, z)).unwrapKey().orElse(null);
            if (biom == null) continue;
            boolean nacht = LumoraVerhalten.istNacht(level);
            List<Art> moeglich = ARTEN.stream().filter(a -> a.lebtIn(biom) && (nacht || !a.nurNachts)
                    && da.stream().filter(m -> m.getType() == a.typ().get()).count() < grenze(level, a)).toList();
            int summe = moeglich.stream().mapToInt(Art::gewicht).sum();
            if (summe == 0) continue;
            int wurf = r.nextInt(summe);
            for (Art a : moeglich) {
                if ((wurf -= a.gewicht) >= 0) continue;
                int schon = (int) da.stream().filter(m -> m.getType() == a.typ().get()).count();
                neu += gruppe(level, a, x, boden, z, Math.min(Math.min(frei, grenze(level, a) - schon), a.von + r.nextInt(a.bis - a.von + 1)), um);
                break;
            }
        }
        return neu;
    }

    private static int grenze(ServerLevel level, Art a) {
        // in einer Sporennacht sind doppelt so viele Nachtpirscher unterwegs (M12b-20)
        return a.nurNachts && LumoraVerhalten.sporennacht(level) ? a.hoechstens * 2 : a.hoechstens;
    }

    private static int gruppe(ServerLevel level, Art a, int x, int boden, int z, int anzahl, Vec3 spieler) {
        RandomSource r = level.random;
        int hoehe = switch (a.ort) {
            case BODEN, SUMPF -> boden;
            case NIEDRIG -> boden + 2 + r.nextInt(3);
            case HOCH -> 115 + r.nextInt(90);
            case BERG -> {
                // bei einem schwebenden Berg: im Umkreis einen suchen
                int hoch = -1;
                for (int i = 0; i < 24 && hoch < 0; i++) {
                    double w = r.nextDouble() * Math.PI * 2, l = r.nextDouble() * WEIT;
                    int bx = (int) (spieler.x + Math.cos(w) * l), bz = (int) (spieler.z + Math.sin(w) * l);
                    if (!level.isPositionEntityTicking(new BlockPos(bx, 64, bz))) continue;
                    int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
                    if (h > 170) {
                        // oben, wenn der Spieler oben ist, sonst unter dem Berg, wo man sie vom Boden aus sieht
                        hoch = spieler.y > 160 ? h + 10 + r.nextInt(10) : 118 + r.nextInt(22);
                        x = bx;
                        z = bz;
                    }
                }
                yield hoch;
            }
        };
        if (hoehe < 0) return 0;
        int neu = 0;
        for (int i = 0; i < anzahl * 3 && neu < anzahl; i++) {
            int streu = a.ort == Ort.HOCH ? 7 : 4;
            int px = x + r.nextInt(streu * 2 + 1) - streu, pz = z + r.nextInt(streu * 2 + 1) - streu;
            if (!level.isPositionEntityTicking(new BlockPos(px, 64, pz))) continue;
            int py = switch (a.ort) {
                case BODEN, SUMPF -> LumoraSpawn.bodenUnter(level, px, pz, boden + 6);
                default -> hoehe + r.nextInt(5) - 2;
            };
            BlockPos p = new BlockPos(px, py, pz);
            boolean nass = level.getFluidState(p).is(FluidTags.WATER);
            boolean passt = switch (a.ort) {
                case BODEN -> !nass && level.getBlockState(p.below()).is(BlockTags.DIRT);
                case SUMPF -> nass;
                default -> level.getBlockState(p).isAir();
            };
            if (!passt || Math.abs(py - (a.ort == Ort.BODEN ? boden : py)) > 6) continue;
            Vec3 ort = new Vec3(px + 0.5, py, pz + 0.5);
            if (ort.distanceToSqr(spieler) < 20 * 20 || !level.noCollision(a.typ().get().getSpawnAABB(ort.x, ort.y, ort.z))) continue;
            Mob m = a.typ().get().create(level);
            if (m == null) return neu;
            m.moveTo(ort.x, ort.y, ort.z, r.nextFloat() * 360, 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.NATURAL, null);
            if (m instanceof Lumbok && r.nextInt(6) == 0) m.setBaby(true);
            level.addFreshEntity(m);
            neu++;
        }
        return neu;
    }
}
