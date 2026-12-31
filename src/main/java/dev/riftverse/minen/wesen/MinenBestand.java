package dev.riftverse.minen.wesen;

import dev.riftverse.Riftverse;
import dev.riftverse.minen.GraeberTakt;
import dev.riftverse.minen.MinenStrom;
import dev.riftverse.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Der Tierbestand der Minen (M13-25 bis M13-27): Klopfer nur im Schlund, Rostkäfer überall darüber, Lampenmotten an
 * Lichtern. Rund um einen Spieler höchstens {@link #HOECHSTENS} Tiere, jede Art mit eigener Obergrenze.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class MinenBestand {
    public static final int HOECHSTENS = 20, KLOPFER = 5, KAEFER = 6, MOTTEN = 9;
    private static final int UMKREIS = 100, NAH = 18, WEIT = 60, TAKT = 40;

    private MinenBestand() {
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !MinenStrom.istMine(level) || level.getGameTime() % TAKT != 0) return;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) auffuellen(level, p.position(), 6);
    }

    /** @return Zahl der neuen Tiere */
    public static int auffuellen(ServerLevel level, Vec3 um, int versuche) {
        RandomSource r = level.random;
        int neu = 0;
        for (int i = 0; i < versuche; i++) {
            AABB kreis = AABB.ofSize(um, UMKREIS * 2, 120, UMKREIS * 2);
            int klopfer = level.getEntitiesOfClass(Klopfer.class, kreis).size(), kaefer = level.getEntitiesOfClass(Rostkaefer.class, kreis).size(),
                    motten = level.getEntitiesOfClass(Lampenmotte.class, kreis).size();
            if (klopfer + kaefer + motten >= HOECHSTENS) break;
            double w = r.nextDouble() * Math.PI * 2, l = NAH + r.nextDouble() * (WEIT - NAH);
            BlockPos p = platz(level, BlockPos.containing(um.x + Math.cos(w) * l, um.y + r.nextInt(25) - 12, um.z + Math.sin(w) * l));
            if (p == null) continue;
            boolean unten = GraeberTakt.imSchlund(level, Vec3.atCenterOf(p));
            if (motten < MOTTEN && r.nextInt(3) == 0 && !GraeberTakt.unheimlich(level, Vec3.atCenterOf(p))) {
                BlockPos licht = BlockPos.findClosestMatch(p, 9, 7, q -> Lampenmotte.istLicht(level.getBlockState(q))).orElse(null);
                if (licht != null) {
                    int n = Math.min(MOTTEN - motten, 2 + r.nextInt(3));
                    for (int k = 0; k < n; k++) {
                        BlockPos q = licht.offset(r.nextInt(3) - 1, r.nextInt(3) - 1, r.nextInt(3) - 1);
                        if (level.getBlockState(q).isAir()) neu += setzen(level, ModEntities.LAMPENMOTTE.get(), q);
                    }
                    continue;
                }
            }
            if (unten && klopfer < KLOPFER) neu += setzen(level, ModEntities.KLOPFER.get(), p);
            else if (!unten && kaefer < KAEFER) {
                int n = Math.min(KAEFER - kaefer, 1 + r.nextInt(3));
                for (int k = 0; k < n; k++) {
                    BlockPos q = platz(level, p.offset(r.nextInt(5) - 2, 1, r.nextInt(5) - 2));
                    if (q != null) neu += setzen(level, ModEntities.ROSTKAEFER.get(), q);
                }
            }
        }
        return neu;
    }

    /** Freie Stelle auf festem Boden an oder unter diesem Punkt; ein Punkt im Fels sucht nach oben. */
    @Nullable
    private static BlockPos platz(ServerLevel level, BlockPos von) {
        if (!level.isPositionEntityTicking(von)) return null;
        BlockPos.MutableBlockPos b = von.mutable();
        for (int i = 0; i < 16 && !level.getBlockState(b).isAir(); i++) b.move(Direction.UP);
        if (!level.getBlockState(b).isAir()) return null;
        for (int i = 0; i < 40 && level.getBlockState(b.below()).isAir(); i++) b.move(Direction.DOWN);
        return level.getBlockState(b.below()).isFaceSturdy(level, b.below(), Direction.UP) && level.getBlockState(b.above()).isAir() ? b.immutable() : null;
    }

    private static int setzen(ServerLevel level, EntityType<? extends Mob> typ, BlockPos p) {
        Vec3 o = Vec3.atBottomCenterOf(p);
        if (!level.noCollision(typ.getSpawnAABB(o.x, o.y, o.z))) return 0;
        Mob m = typ.create(level);
        if (m == null) return 0;
        m.moveTo(o.x, o.y, o.z, level.random.nextFloat() * 360, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.NATURAL, null);
        level.addFreshEntity(m);
        return 1;
    }
}
