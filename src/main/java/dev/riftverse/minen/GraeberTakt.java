package dev.riftverse.minen;

import dev.riftverse.Riftverse;
import dev.riftverse.minen.wesen.Graeber;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModMinen;
import dev.riftverse.universe.minen.MinenGelaende;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Der Gräber, solange man ihn nicht sieht (M13-20 bis M13-24). Er wandert im Fels des Schlunds auf Geräusche zu. Lärm macht
 * ihn unruhig, und die Unruhe steigt über drei Warnstufen: Lampen flackern, der Boden bebt, er bricht aus der Wand. Jede
 * Stufe dauert mindestens drei Sekunden, damit man wegschleichen kann. Wer still ist, wird vergessen.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class GraeberTakt {
    /** Unruhe, ab der die Motten fliehen, die Lampen flackern, der Boden bebt und er ausbricht. */
    public static final double MOTTEN = 15, FLACKERN = 28, BEBEN = 58, AUSBRUCH = 92, HOECHSTENS = 120;
    private static final int STUFE_MIN = 70;

    private static Vec3 ort, ziel;
    private static double unruhe;
    private static int stufe, stufeZeit, stille;
    private static final Map<BlockPos, Long> dunkel = new HashMap<>();
    /** Der Rauchtest braucht keinen Spieler im Schlund. */
    @Nullable
    private static Vec3 pruefling;

    private GraeberTakt() {
    }

    // ------------------------------------------------------------------ Auskunft

    public static boolean imSchlund(Level level, Vec3 p) {
        if (!MinenStrom.istMine(level) || p.y >= MinenGelaende.SCHLUND_Y) return false;
        MinenGelaende g = MinenStrom.gelaende();
        if (g == null) return false;
        double dx = p.x - g.gruben().get(0).x(), dz = p.z - g.gruben().get(0).z();
        return dx * dx + dz * dz < 430 * 430;
    }

    public static double unruhe() {
        return unruhe;
    }

    /** 0 ruhig, 1 Lampen flackern, 2 der Boden bebt, 3 er ist da. */
    public static int stufe() {
        return stufe;
    }

    /** Fliehen die Lampenmotten hier schon? Sie merken es vor allen anderen. */
    public static boolean unheimlich(Level level, Vec3 p) {
        return (unruhe >= MOTTEN || stufe > 0) && imSchlund(level, p);
    }

    // ------------------------------------------------------------------ Hören

    static void hoeren(ServerLevel level, Vec3 p, Laerm.Art art, double faktor, @Nullable Entity wer) {
        if (!imSchlund(level, p) || stufe >= 3) return;
        GraeberStand stand = GraeberStand.von(level);
        if (!stand.lebt()) return;
        if (ort == null) erwachen();
        double weit = art.weit * faktor * (wer != null && stand.feind(wer.getUUID()) ? 1.5 : 1);
        if (ort.distanceTo(p) > weit) return;
        unruhe = Math.min(HOECHSTENS, unruhe + art.wert * faktor);
        ziel = p;
        stille = 0;
    }

    private static void erwachen() {
        MinenGelaende g = MinenStrom.gelaende();
        int[] n = g == null ? new int[]{0, 0, -180} : g.nest();
        ort = new Vec3(n[0], n[2], n[1]);
    }

    // ------------------------------------------------------------------ Takt

    @SubscribeEvent
    public static void weltZu(LevelEvent.Unload e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !MinenStrom.istMine(l)) return;
        vergessen();
        dunkel.clear();
        blitze.clear();
    }

    private static void vergessen() {
        ort = null;
        ziel = null;
        unruhe = 0;
        stufe = 0;
        stufeZeit = 0;
        stille = 0;
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !MinenStrom.istMine(level)) return;
        lampenZurueck(level, false);
        GraeberStand stand = GraeberStand.von(level);
        long t = level.getGameTime();
        if (!stand.lebt()) {
            if (t % 100 == 0 && stand.wartet(t) == 0) {
                stand.nachfolger();
                erwachen();
                for (ServerPlayer p : level.players()) {
                    p.displayClientMessage(Component.translatable("meldung.riftverse.graeber.nachfolger").withStyle(ChatFormatting.DARK_RED), false);
                    p.playNotifySound(SoundEvents.WARDEN_NEARBY_CLOSEST, SoundSource.HOSTILE, 1f, 0.5f);
                }
            }
            return;
        }
        List<ServerPlayer> unten = level.players().stream().filter(p -> !p.isSpectator() && imSchlund(level, p.position())).toList();
        if (stufe >= 3) {
            // Er ist draußen; sobald er weg ist, geht es von vorne los
            if (Graeber.imSchlund(level) == null) {
                stufe = 0;
                stufeZeit = 0;
            }
            return;
        }
        if (unten.isEmpty() && pruefling == null) {
            if (t % 40 == 0) stand.leben(stand.leben() + 1);
            unruhe = Math.max(0, unruhe - 0.2);
            if (unruhe == 0) stufe = 0;
            return;
        }
        if (ort == null) erwachen();
        if (t % 60 == 0) stand.leben(stand.leben() + 1);

        stille++;
        stufeZeit++;
        // Solange er noch unterwegs zum Geräusch ist, vergisst er es nicht
        if (stille > 80 && (unruhe < BEBEN || ziel == null || ort.distanceTo(ziel) < 14)) unruhe = Math.max(0, unruhe - 0.09);
        // Der Nachfolger findet seinen Feind auch dann, wenn der still ist: Er bricht nicht aus, aber er bleibt in der Nähe
        for (ServerPlayer p : unten) {
            if (stand.feind(p.getUUID())) {
                if (unruhe < BEBEN - 10) unruhe += 0.12;
                if (stille > 200) ziel = p.position();
            }
        }
        if (stille > 600 && t % 400 == 0 && !unten.isEmpty()) {
            Vec3 q = unten.get(level.random.nextInt(unten.size())).position();
            ziel = q.add(level.random.nextInt(60) - 30, 0, level.random.nextInt(60) - 30);
        }
        if (ziel != null) {
            Vec3 d = ziel.subtract(ort);
            double l = d.length(), tempo = unruhe >= BEBEN ? 0.75 : unruhe >= FLACKERN ? 0.45 : 0.18;
            ort = l <= tempo ? ziel : ort.add(d.scale(tempo / l));
        }

        int soll = unruhe >= BEBEN ? 2 : unruhe >= FLACKERN ? 1 : 0;
        if (soll > stufe && (stufe == 0 || stufeZeit >= STUFE_MIN)) {
            stufe++;
            stufeZeit = 0;
        } else if (unruhe < (stufe == 2 ? BEBEN - 14 : FLACKERN - 10) && stufe > 0) {
            stufe--;
            stufeZeit = 0;
        }
        for (ServerPlayer p : unten) warnen(level, p, t);
        if (stufe == 2 && unruhe >= AUSBRUCH && stufeZeit >= STUFE_MIN && ziel != null && ort.distanceTo(ziel) < 14 && t % 5 == 0) ausbrechen(level, ziel);
    }

    // ------------------------------------------------------------------ Warnstufen (M13-21)

    private static void warnen(ServerLevel level, ServerPlayer p, long t) {
        RandomSource r = level.random;
        // Schritte im Fels, lange bevor etwas zu sehen ist
        if (unruhe >= MOTTEN && t % (stufe == 0 ? 70 : stufe == 1 ? 45 : 24) == 0) {
            Vec3 d = ort.subtract(p.position());
            Vec3 q = p.position().add(d.lengthSqr() < 1 ? Vec3.ZERO : d.normalize().scale(Math.min(12, d.length())));
            float nah = (float) Mth.clamp(1.6 - d.length() / 90, 0.25, 1.6);
            level.playSound(null, q.x, q.y, q.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, nah, 0.5f);
        }
        if (stufe >= 1) {
            if (t % 4 == 0) flackern(level, p.blockPosition(), stufe == 1 ? 5 : 10);
            if (t % 90 == 0) level.playSound(null, p.blockPosition(), SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.BLOCKS, 0.8f, 0.5f + r.nextFloat() * 0.2f);
        }
        if (stufe >= 2) {
            if (stufeZeit == 1) {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
                level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 1.4f, 0.5f);
            }
            if (t % 20 == 0) {
                float s = (float) Mth.clamp(1.4 - ort.distanceTo(p.position()) / 60, 0.35, 1.3);
                PacketDistributor.sendToPlayer(p, new BebenPayload(s, 26));
                level.playSound(null, p.blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, s, 0.4f);
            }
            if (t % 3 == 0) broeseln(level, p.position(), 14);
        }
    }

    /** Staub und Steinchen fallen von der Decke. */
    private static void broeseln(ServerLevel level, Vec3 um, int weit) {
        RandomSource r = level.random;
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4; i++) {
            b.set(um.x + r.nextInt(weit * 2) - weit, um.y + 1, um.z + r.nextInt(weit * 2) - weit);
            for (int k = 0; k < 40 && level.getBlockState(b).isAir(); k++) b.move(Direction.UP);
            BlockState s = level.getBlockState(b);
            if (!s.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, s), b.getX() + 0.5, b.getY() - 0.1, b.getZ() + 0.5, 5, 0.5, 0, 0.5, 0);
        }
    }

    /** Brennende Lampen in der Nähe gehen für einen Moment aus. */
    private static void flackern(ServerLevel level, BlockPos um, int versuche) {
        RandomSource r = level.random;
        for (int i = 0; i < versuche * 14; i++) {
            BlockPos p = um.offset(r.nextInt(49) - 24, r.nextInt(25) - 8, r.nextInt(49) - 24);
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof StromLicht) || !s.getValue(StromLicht.AN) || dunkel.containsKey(p)) continue;
            level.setBlock(p, s.setValue(StromLicht.AN, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            dunkel.put(p.immutable(), level.getGameTime() + 2 + r.nextInt(9));
        }
    }

    /** Löscht eine brennende Lampe; nach {@code dauer} Ticks richtet sie sich wieder nach dem Strom. */
    public static void ausmachen(ServerLevel level, BlockPos p, int dauer) {
        BlockState s = level.getBlockState(p);
        if (!(s.getBlock() instanceof StromLicht)) return;
        if (s.getValue(StromLicht.AN)) level.setBlock(p, s.setValue(StromLicht.AN, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        dunkel.put(p.immutable(), level.getGameTime() + dauer);
    }

    /** Eine Lampe brennt kurz auf, auch ohne Strom, und ist danach {@code danach} Ticks durchgebrannt. */
    public static void aufblitzen(ServerLevel level, BlockPos p, int dauer, int danach) {
        BlockState s = level.getBlockState(p);
        if (!(s.getBlock() instanceof StromLicht)) return;
        level.setBlock(p, s.setValue(StromLicht.AN, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        blitze.put(p.immutable(), new long[]{level.getGameTime() + dauer, danach});
    }

    private static final Map<BlockPos, long[]> blitze = new HashMap<>();

    private static void lampenZurueck(ServerLevel level, boolean alle) {
        long t = level.getGameTime();
        if (!blitze.isEmpty()) blitze.entrySet().removeIf(e -> {
            if (!alle && e.getValue()[0] > t) return false;
            if (level.isLoaded(e.getKey())) ausmachen(level, e.getKey(), (int) e.getValue()[1]);
            return true;
        });
        if (dunkel.isEmpty()) return;
        dunkel.entrySet().removeIf(e -> {
            if (!alle && e.getValue() > t) return false;
            BlockPos p = e.getKey();
            if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof StromLicht) {
                BlockState s = level.getBlockState(p);
                level.setBlock(p, ((StromBlock) s.getBlock()).mitStrom(s, MinenStrom.an(level, p), dev.riftverse.lumora.LumoraVerhalten.istNacht(level)),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            return true;
        });
    }

    // ------------------------------------------------------------------ Ausbruch

    /** Lässt ihn in der Nähe dieser Stelle aus dem Fels brechen, möglichst aus einer Wand. */
    @Nullable
    public static Graeber ausbrechen(ServerLevel level, Vec3 bei) {
        Graeber g = ModEntities.GRAEBER.get().create(level);
        if (g == null) return null;
        RandomSource r = level.random;
        Vec3 best = null;
        double wert = -1e9;
        for (int i = 0; i < 90; i++) {
            double w = r.nextDouble() * Math.PI * 2, l = 6 + r.nextDouble() * (i < 50 ? 7 : 14);
            Vec3 q = boden(level, bei.add(Math.cos(w) * l, 0, Math.sin(w) * l), g);
            if (q == null) continue;
            double nah = level.players().stream().filter(p -> !p.isSpectator()).mapToDouble(p -> p.distanceToSqr(q)).min().orElse(1e9);
            if (nah < 20) continue;
            // Je mehr Fels im Rücken, desto besser
            int wand = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) for (int k = 2; k <= 3; k++) {
                if (level.getBlockState(BlockPos.containing(q).relative(d, k).above()).isSolid()) wand++;
            }
            double v = wand * 3 - Math.abs(q.distanceTo(bei) - 8);
            if (v > wert) {
                wert = v;
                best = q;
            }
        }
        if (best == null) return null;
        Vec3 d = bei.subtract(best);
        float gier = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90;
        g.moveTo(best.x, best.y, best.z, gier, 0);
        g.setYBodyRot(gier);
        g.setYHeadRot(gier);
        GraeberStand stand = GraeberStand.von(level);
        g.kommt(bei, stand.leben(), MinenStrom.istMine(level));
        level.addFreshEntity(g);
        stufe = MinenStrom.istMine(level) ? 3 : stufe;
        stufeZeit = 0;
        unruhe = 0;
        BlockState stein = level.getBlockState(BlockPos.containing(best).below());
        if (stein.isAir()) stein = Blocks.DEEPSLATE.defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stein), best.x, best.y + 1.2, best.z, 220, 1.4, 1.2, 1.4, 0.2);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, best.x, best.y + 0.5, best.z, 24, 1.4, 0.6, 1.4, 0.02);
        level.playSound(null, best.x, best.y, best.z, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 3f, 0.7f);
        level.playSound(null, best.x, best.y, best.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6f, 0.5f);
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(best) < 48 * 48) {
            PacketDistributor.sendToPlayer(p, new BebenPayload(2.2f, 36));
            if (stand.feind(p.getUUID())) p.displayClientMessage(Component.translatable("meldung.riftverse.graeber.rache").withStyle(ChatFormatting.DARK_RED), true);
        }
        return g;
    }

    /** Ein Platz am Boden, an dem er hinpasst, höchstens sechs Blöcke höher oder tiefer. */
    @Nullable
    private static Vec3 boden(ServerLevel level, Vec3 q, Graeber g) {
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy <= 12; dy++) {
            int y = Mth.floor(q.y) + ((dy & 1) == 0 ? dy / 2 : -(dy + 1) / 2);
            b.set(q.x, y - 1, q.z);
            if (!level.isLoaded(b) || !level.getBlockState(b).isFaceSturdy(level, b, Direction.UP) || !level.getFluidState(b.above()).isEmpty()) continue;
            Vec3 p = new Vec3(b.getX() + 0.5, y, b.getZ() + 0.5);
            if (level.noCollision(g.getDimensions(g.getPose()).makeBoundingBox(p).inflate(-0.1, 0, -0.1).move(0, 0.05, 0))) return p;
        }
        return null;
    }

    // ------------------------------------------------------------------ Rückmeldungen des Gräbers

    /** Er gräbt sich wieder ein. Kam er nicht heran, taucht er bald näher am Geräusch auf. */
    public static void eingegraben(ServerLevel level, Graeber g, @Nullable Vec3 weiterNach) {
        GraeberStand.von(level).leben(g.getHealth());
        ort = g.position();
        ziel = weiterNach;
        stufe = weiterNach == null ? 0 : 2;
        unruhe = weiterNach == null ? 12 : 100;
        stufeZeit = weiterNach == null ? 0 : 30;
        stille = 0;
    }

    /** Der Sieg gilt für alle (M13-24): Nachricht, Erfolg und ein Gerippe, das für immer liegen bleibt. */
    public static void besiegt(ServerLevel level, Graeber g, Collection<UUID> wer) {
        GraeberStand stand = GraeberStand.von(level);
        boolean erster = stand.siege() == 0;
        stand.besiegt(level.getGameTime(), wer);
        vergessen();
        lampenZurueck(level, true);
        AdvancementHolder erfolg = level.getServer().getAdvancements().get(Riftverse.id("graeber_besiegt"));
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            if (erfolg != null) p.getAdvancements().award(erfolg, "besiegt");
            p.sendSystemMessage(Component.translatable("meldung.riftverse.graeber.besiegt." + (erster ? "1" : "2")).withStyle(ChatFormatting.GOLD));
        }
        if (erster) ueberreste(level, g.blockPosition());
    }

    /** Knochen des ersten Gräbers, dazwischen wachsen Blindschirme. */
    static void ueberreste(ServerLevel level, BlockPos pos) {
        BlockState laengs = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), hoch = Blocks.BONE_BLOCK.defaultBlockState();
        for (int x = -4; x <= 4; x++) setzen(level, pos.offset(x, x > 2 ? 0 : 1, 0), laengs);
        for (int x = -3; x <= 1; x += 2) for (int s = -1; s <= 1; s += 2) {
            setzen(level, pos.offset(x, 1, s), Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            setzen(level, pos.offset(x, 0, s * 2), hoch);
        }
        for (int i = 0; i < 26; i++) {
            BlockPos p = pos.offset(level.random.nextInt(11) - 5, level.random.nextInt(3) - 1, level.random.nextInt(9) - 4);
            if (level.getBlockState(p).isAir() && ModMinen.BLINDSCHIRM.get().defaultBlockState().canSurvive(level, p)) level.setBlock(p, ModMinen.BLINDSCHIRM.get().defaultBlockState(), 2);
        }
    }

    private static void setzen(ServerLevel level, BlockPos p, BlockState s) {
        if (level.getBlockState(p).canBeReplaced()) level.setBlock(p, s, 3);
    }

    // ------------------------------------------------------------------ Befehl und Rauchtest

    /** Setzt die Unruhe von Hand und lockt ihn an diese Stelle. */
    public static void rufen(Vec3 bei, double wert) {
        ort = bei.add(6, 0, 0);
        ziel = bei;
        unruhe = wert;
        stille = 0;
    }

    public static void beruhigen() {
        vergessen();
    }

    public static void pruefling(@Nullable Vec3 p) {
        pruefling = p;
    }

    public static AABB umkreis(Vec3 p, double r) {
        return AABB.ofSize(p, r * 2, r * 2, r * 2);
    }
}
