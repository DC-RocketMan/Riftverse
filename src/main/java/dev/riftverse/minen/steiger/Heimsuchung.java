package dev.riftverse.minen.steiger;

import dev.riftverse.Riftverse;
import dev.riftverse.minen.GraeberTakt;
import dev.riftverse.minen.MinenStrom;
import dev.riftverse.minen.StromLicht;
import dev.riftverse.minen.ding.Marke;
import dev.riftverse.minen.ding.Steigerhacke;
import dev.riftverse.minen.wesen.Graeber;
import dev.riftverse.minen.wesen.Steiger;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModMinen;
import dev.riftverse.registry.ModSounds;
import dev.riftverse.universe.minen.MinenGelaende;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Die Jagd des Steigers (Meilenstein 13c, K-01 bis K-12), nur in den Verlassenen Minen und nur unter Tage. Es gibt ihn
 * einmal: Solange er jemanden heimsucht, haben die anderen Ruhe.
 * <ol>
 *     <li><b>Zeichen:</b> leise Musik, Streiche.</li>
 *     <li><b>Er steht da:</b> am Ende des Gangs, im Dunkeln. Schaut man weg, ist er fort.</li>
 *     <li><b>Hinter dir:</b> Die Musik bricht ab. Angesehen steht er still, doch bei jedem Flackern kommt er näher.</li>
 *     <li><b>Er packt zu</b> und gräbt einen ein. Oder man wehrt sich, dann wird es laut.</li>
 * </ol>
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class Heimsuchung {
    public enum Phase {ZEICHEN, STEHT, PAUSE, HINTER, KAMPF}

    /** So oft schaut er nur, bevor es ernst wird (S-13). */
    public static final int HARMLOS = 2;
    /** Im Licht einer brennenden Lampe bleibt er stehen, bis er sie gelöscht hat. */
    private static final int LAMPE_WEIT = 7, LAMPE_ZEIT = 90, LAMPE_DUNKEL = 1200;
    private static final int DUELL_ENDE = 900, KAMPF_ENDE = 500;

    @Nullable
    private static Heimsuchung jetzt;

    private final ServerPlayer opfer;
    private Phase phase = Phase.ZEICHEN;
    private int zeit, dauer, gesehen, ungesehen, flackern, naechstesFlackern, lampe, streiche;
    private boolean bemerkt, imLicht;
    private final boolean loch;
    @Nullable
    private Steiger er;
    @Nullable
    private static Streich letzter;

    private Heimsuchung(ServerPlayer opfer, boolean loch) {
        this.opfer = opfer;
        this.loch = loch;
        this.dauer = loch ? 160 : 400 + opfer.getRandom().nextInt(500);
    }

    // ------------------------------------------------------------------ Auskunft

    @Nullable
    public static Phase phase() {
        return jetzt == null ? null : jetzt.phase;
    }

    @Nullable
    public static Steiger er() {
        return jetzt == null ? null : jetzt.er;
    }

    /** Wird die Helmlampe dieses Spielers gerade schwächer? */
    public static boolean dunkelt(ServerPlayer p) {
        return jetzt != null && jetzt.opfer == p && jetzt.er != null && (jetzt.phase == Phase.HINTER || jetzt.phase == Phase.STEHT) && jetzt.gesehen > 12;
    }

    /** Unter Tage heißt: mehr als fünf Blöcke Fels über dem Kopf, egal ob Stollen, Höhle oder eigener Tunnel. */
    public static boolean unterTage(Level level, Vec3 p) {
        MinenGelaende g = MinenStrom.istMine(level) ? MinenStrom.gelaende() : null;
        return g != null && g.hoehe(Mth.floor(p.x), Mth.floor(p.z)) > p.y + 5;
    }

    private static boolean jagdbar(ServerPlayer p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator() && p.level().getDifficulty() != Difficulty.PEACEFUL;
    }

    // ------------------------------------------------------------------ Takt

    @SubscribeEvent
    public static void weltZu(LevelEvent.Unload e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !MinenStrom.istMine(l)) return;
        Streich.aufraeumen(l);
        if (jetzt != null && jetzt.er != null) jetzt.er.discard();
        jetzt = null;
    }

    @SubscribeEvent
    public static void weltSpeichern(LevelEvent.Save e) {
        if (e.getLevel() instanceof ServerLevel l && MinenStrom.istMine(l) && jetzt != null && jetzt.er != null) SteigerStand.von(l).leben(jetzt.er.getHealth());
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !MinenStrom.istMine(level)) return;
        Streich.tick(level);
        if (jetzt != null) {
            jetzt.weiter(level);
            return;
        }
        long t = level.getGameTime();
        if (t % 20 != 0) return;
        SteigerStand stand = SteigerStand.von(level);
        if (stand.leben() < SteigerStand.LEBEN) stand.leben(stand.leben() + 0.2f);
        MinenGelaende g = MinenStrom.gelaende();
        if (g == null || !stand.lebt(t)) return;
        // Der Gräber hat Vorrang: Zwei auf einmal wären zu viel
        boolean graeber = GraeberTakt.stufe() > 0 || Graeber.imSchlund(level) != null;
        for (ServerPlayer p : level.players()) {
            if (!jagdbar(p) || !unterTage(level, p.position())) continue;
            SteigerStand.Akte a = stand.akte(p.getUUID());
            boolean amLoch = g.imBohrloch(p.getX(), p.getY(), p.getZ());
            if (amLoch && !a.gezeichnet) {
                a.gezeichnet = true;
                a.begegnungen = 0;
                jetzt = new Heimsuchung(p, true);
                return;
            }
            if (!a.gezeichnet) continue;
            a.druck += amLoch ? 80 : 20;
            a.wartet += 20;
            if (a.druck >= a.frist && a.wartet >= SteigerStand.PAUSE && !graeber) {
                jetzt = new Heimsuchung(p, false);
                return;
            }
        }
    }

    /** Wer Erz abbaut, lockt ihn an, und die Steigerhacke hört er bei jedem Schlag (K-01, P-02). */
    @SubscribeEvent
    public static void abbau(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || !MinenStrom.istMine(p.level()) || !jagdbar(p)) return;
        SteigerStand.Akte a = SteigerStand.von(p.serverLevel()).akte(p.getUUID());
        if (!a.gezeichnet) return;
        boolean hacke = Steigerhacke.traegt(p), erz = e.getState().is(Tags.Blocks.ORES);
        a.druck += erz ? hacke ? 240 : 120 : hacke ? 40 : 0;
    }

    /** Eine frisch gesetzte Grubenlampe blitzt auf, auch ohne Strom, und blendet ihn (K-08). */
    @SubscribeEvent
    public static void gesetzt(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !e.getPlacedBlock().is(ModMinen.GRUBENLAMPE.get())) return;
        BlockPos pos = e.getPos().immutable();
        boolean geblendet = false;
        for (Steiger s : level.getEntitiesOfClass(Steiger.class, GraeberTakt.umkreis(Vec3.atCenterOf(pos), 6))) geblendet |= s.blenden();
        if (!geblendet) return;
        // Im nächsten Tick, sonst überschreibt das Setzen den Zustand gleich wieder
        if (MinenStrom.istMine(level)) level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount() + 1, () -> GraeberTakt.aufblitzen(level, pos, 60, LAMPE_DUNKEL)));
        level.sendParticles(ParticleTypes.FLASH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
        level.playSound(null, pos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 2f, 1.4f);
    }

    private void weiter(ServerLevel level) {
        zeit++;
        boolean da = opfer.level() == level && !opfer.hasDisconnected() && jagdbar(opfer);
        if (!da || phase != Phase.KAMPF && !unterTage(level, opfer.position())) {
            // Oben holt er einen nicht. Aber er merkt sich, dass er noch nicht fertig war
            enden(level, da ? 0.6 : opfer.isAlive() ? 0.5 : 0);
            return;
        }
        if (er != null && er.isRemoved()) {
            enden(level, 0);
            return;
        }
        musik(level);
        switch (phase) {
            case ZEICHEN -> zeichen(level);
            case STEHT -> steht(level);
            case PAUSE -> {
                if (zeit >= dauer) hinter(level);
            }
            case HINTER -> duell(level);
            case KAMPF -> kampf(level);
        }
    }

    private void wechseln(Phase neu, int neueDauer) {
        phase = neu;
        zeit = 0;
        dauer = neueDauer;
        gesehen = ungesehen = flackern = lampe = 0;
        bemerkt = imLicht = false;
    }

    private void musik(ServerLevel level) {
        if (zeit % 10 != 1) return;
        MusikPayload m;
        switch (phase) {
            case ZEICHEN -> m = new MusikPayload(MusikPayload.LEISE, Mth.clamp(0.12f + 0.45f * zeit / dauer, 0, 0.6f));
            case STEHT -> m = new MusikPayload(MusikPayload.LEISE, er == null ? 0.55f : (float) Mth.clamp(1.15 - er.distanceTo(opfer) / 30, 0.35, 0.9));
            case PAUSE -> m = new MusikPayload(MusikPayload.LEISE, 0.5f);
            // Steht er hinter einem, ist es still
            case HINTER -> m = new MusikPayload(MusikPayload.STILLE, 0);
            default -> m = new MusikPayload(er != null && er.zustand() == Steiger.PACKT ? MusikPayload.STILLE : MusikPayload.KAMPF, 0.9f);
        }
        PacketDistributor.sendToPlayer(opfer, m);
    }

    // ------------------------------------------------------------------ 1: Zeichen

    private void zeichen(ServerLevel level) {
        if (!loch && zeit % 200 == 120 && streiche < 3) {
            streiche++;
            streich(level, opfer, null);
        }
        if (zeit < dauer) return;
        Vec3 o = loch ? imDunkelnVorn(level, opfer, 7, 16) : imDunkelnVorn(level, opfer, 9, 24);
        if (o == null) {
            // Zu eng oder zu hell: bald noch einmal versuchen, sonst kommt er gleich von hinten
            if (zeit < dauer + 200) return;
            if (ernst(level)) hinter(level);
            else enden(level, 0.7);
            return;
        }
        er = erscheinen(level, o);
        wechseln(Phase.STEHT, 500);
    }

    /** Ein zufälliger Streich, nie zweimal derselbe hintereinander. */
    @Nullable
    public static Streich streich(ServerLevel level, ServerPlayer p, @Nullable Streich welcher) {
        if (welcher != null) return welcher.spielen(level, p) ? welcher : null;
        List<Streich> alle = new ArrayList<>(List.of(Streich.values()));
        alle.remove(letzter);
        net.minecraft.Util.shuffle(alle, level.random);
        for (Streich s : alle) if (s.spielen(level, p)) return letzter = s;
        return null;
    }

    // ------------------------------------------------------------------ 2: Er steht da

    private void steht(ServerLevel level) {
        boolean ja = er.gesehenVon(opfer);
        gesehen = ja ? gesehen + 1 : gesehen;
        ungesehen = ja ? 0 : ungesehen + 1;
        if (gesehen == 4 && !bemerkt) {
            bemerkt = true;
            SteigerStand stand = SteigerStand.von(level);
            SteigerStand.Akte a = stand.akte(opfer.getUUID());
            if (a.begegnungen++ == 0) {
                AdvancementHolder erfolg = level.getServer().getAdvancements().get(Riftverse.id("steiger_gesehen"));
                if (erfolg != null) opfer.getAdvancements().award(erfolg, "gesehen");
            }
            opfer.playNotifySound(SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 0.8f, 0.5f);
        }
        boolean weg = bemerkt && ungesehen > 7 || gesehen > 200 || zeit > dauer || er.distanceTo(opfer) < 5.5;
        if (!weg) return;
        boolean sah = bemerkt;
        er.discard();
        er = null;
        if (sah && ernst(level)) wechseln(Phase.PAUSE, 120 + opfer.getRandom().nextInt(260));
        else enden(level, sah ? 0 : 0.75);
    }

    private boolean ernst(ServerLevel level) {
        return SteigerStand.von(level).akte(opfer.getUUID()).begegnungen > HARMLOS;
    }

    // ------------------------------------------------------------------ 3: Hinter dir

    private void hinter(ServerLevel level) {
        Vec3 o = hinter(level, opfer, 3.2);
        if (o == null) {
            if (zeit > dauer + 400) enden(level, 0.7);
            return;
        }
        er = erscheinen(level, o);
        naechstesFlackern = 80;
        wechseln(Phase.HINTER, DUELL_ENDE);
    }

    private void duell(ServerLevel level) {
        boolean ja = er.gesehenVon(opfer);
        double weit = er.distanceTo(opfer);
        if (lampeNah(level)) {
            // Das Licht hält ihn auf, aber nicht lange: Er löscht eine Lampe nach der anderen
            if (++lampe % LAMPE_ZEIT == 0) lampeLoeschen(level);
        } else if (ja) {
            bemerkt = true;
            gesehen++;
            ungesehen = 0;
            if (gesehen == 1) opfer.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1f, 0.6f);
            if (++flackern >= naechstesFlackern) {
                flackern = 0;
                naechstesFlackern = Math.max(30, naechstesFlackern - 6);
                // Ein Lidschlag Dunkelheit, und er steht näher
                opfer.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 24, 0, false, false));
                opfer.playNotifySound(SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.HOSTILE, 1f, 0.6f);
                er.schritt(opfer.position(), 0.7);
            }
        } else {
            ungesehen++;
            // Noch nicht bemerkt: Er wartet, atmet und greift dann zu. Danach kommt er, sobald man wegschaut
            if (!bemerkt && zeit == 60) Streich.ATEM.spielen(level, opfer);
            if (bemerkt && ungesehen > 5 || zeit > 130) er.schritt(opfer.position(), weit > 7 ? 0.34 : 0.2);
            else if (weit > 3.6) er.schritt(opfer.position(), 0.25);
        }
        er.ansehen(opfer.getEyePosition(), 360);
        if (er.position().subtract(opfer.position()).horizontalDistance() < (ja ? 1.25 : 1.7) && Math.abs(er.getY() - opfer.getY()) < 2.5) {
            er.packen(opfer);
            wechseln(Phase.KAMPF, KAMPF_ENDE);
            PacketDistributor.sendToPlayer(opfer, new MusikPayload(MusikPayload.STILLE, 0));
            return;
        }
        if (weit > 30 || zeit > dauer) {
            // Man ist ihm entkommen
            er.graben();
            wechseln(Phase.KAMPF, 20);
        }
    }

    private boolean lampeNah(ServerLevel level) {
        if (zeit % 4 == 0) imLicht = lampeBei(level, er.position()) != null || lampeBei(level, opfer.position()) != null;
        return imLicht;
    }

    @Nullable
    private static BlockPos lampeBei(ServerLevel level, Vec3 o) {
        BlockPos m = BlockPos.containing(o);
        BlockPos best = null;
        for (BlockPos b : BlockPos.betweenClosed(m.offset(-LAMPE_WEIT, -3, -LAMPE_WEIT), m.offset(LAMPE_WEIT, 5, LAMPE_WEIT))) {
            BlockState s = level.getBlockState(b);
            if (s.is(ModMinen.GRUBENLAMPE.get()) && s.getValue(StromLicht.AN) && (best == null || b.distSqr(m) < best.distSqr(m))) best = b.immutable();
        }
        return best;
    }

    private void lampeLoeschen(ServerLevel level) {
        BlockPos b = lampeBei(level, er.position());
        if (b == null) b = lampeBei(level, opfer.position());
        if (b == null) return;
        GraeberTakt.ausmachen(level, b, LAMPE_DUNKEL);
        level.playSound(null, b, SoundEvents.CANDLE_EXTINGUISH, SoundSource.HOSTILE, 2f, 0.5f);
        level.playSound(null, b, ModSounds.STEIGER_ATEM.get(), SoundSource.HOSTILE, 1f, 0.8f);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.01);
    }

    // ------------------------------------------------------------------ 4: Kampf und Griff

    private void kampf(ServerLevel level) {
        int z = er.zustand();
        if (z == Steiger.WEG && !kaempft) {
            enden(level, 0);
            return;
        }
        if (z == Steiger.PACKT || z == Steiger.GRAEBT) return;
        if (zeit % 20 == 0) SteigerStand.von(level).leben(er.getHealth());
        // Wer weit genug flieht oder ihn lange in Ruhe lässt, ist ihn los. Nach oben folgt er nicht
        boolean oben = !unterTage(level, opfer.position());
        if (er.distanceTo(opfer) > 34 || er.ruhe() > KAMPF_ENDE || oben) {
            kaempft = false;
            er.graben();
        }
    }

    private boolean kaempft;

    /** Jemand hat ihn geschlagen oder auf ihn geschossen: Ab jetzt ist es ein Kampf, und die Musik wird laut. */
    public static void angegriffen(ServerLevel level, Steiger s, LivingEntity wer) {
        if (jetzt == null || jetzt.er != s) return;
        jetzt.kaempft = true;
        if (jetzt.phase != Phase.KAMPF) {
            jetzt.wechseln(Phase.KAMPF, KAMPF_ENDE);
            level.playSound(null, s.getX(), s.getY() + 2, s.getZ(), ModSounds.STEIGER_SCHREI.get(), SoundSource.HOSTILE, 1.2f, 0.7f);
        }
    }

    /** Nach dem Griff: Er gräbt einen in einer Kammer ein, so eng, dass man sich gerade drehen kann (S-10). */
    public static void eingraben(ServerLevel level, Steiger s, LivingEntity wen) {
        if (jetzt != null && jetzt.er == s) jetzt.kaempft = false;
        if (!wen.isAlive()) return;
        RandomSource r = level.random;
        for (int i = 0; i < 60; i++) {
            double w = r.nextDouble() * Math.PI * 2, l = 6 + r.nextDouble() * 8;
            BlockPos b = BlockPos.containing(wen.getX() + Math.cos(w) * l, wen.getY() + r.nextInt(5) - 2, wen.getZ() + Math.sin(w) * l);
            boolean fels = true;
            for (BlockPos q : BlockPos.betweenClosed(b.offset(-1, -1, -1), b.offset(1, 2, 1))) fels &= level.isLoaded(q) && Streich.natur(level.getBlockState(q));
            if (!fels) continue;
            level.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(b.above(), Blocks.AIR.defaultBlockState(), 3);
            wen.teleportTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
            wen.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 0, false, false));
            level.playSound(null, b, SoundEvents.GRAVEL_PLACE, SoundSource.HOSTILE, 1.5f, 0.5f);
            if (wen instanceof ServerPlayer p) p.displayClientMessage(Component.translatable("meldung.riftverse.steiger.begraben").withStyle(ChatFormatting.DARK_GRAY), true);
            return;
        }
    }

    /** Besiegt (K-10): Er zerfällt, lässt beim ersten Mal Marke 12 fallen und bleibt fünf Tage fort. */
    public static void besiegt(ServerLevel level, Steiger s) {
        SteigerStand stand = SteigerStand.von(level);
        stand.besiegt(level.getGameTime());
        // Liegt Marke 12 noch nicht im Tresor, trägt er sie wieder
        if (!stand.drin(SteigerStand.MARKEN)) s.spawnAtLocation(Marke.stapel(SteigerStand.MARKEN));
        AdvancementHolder erfolg = level.getServer().getAdvancements().get(Riftverse.id("steiger_besiegt"));
        for (ServerPlayer p : level.players()) {
            if (erfolg != null && p.distanceToSqr(s) < 48 * 48) p.getAdvancements().award(erfolg, "besiegt");
            p.sendSystemMessage(Component.translatable("meldung.riftverse.steiger.besiegt").withStyle(ChatFormatting.GOLD));
        }
        if (jetzt != null && jetzt.er == s) {
            jetzt.er = null;
            jetzt.enden(level, 0);
        }
    }

    /** @param rest so viel vom Druck bleibt: 0 heißt volle Pause, 0,6 heißt, er kommt bald wieder */
    private void enden(ServerLevel level, double rest) {
        SteigerStand stand = SteigerStand.von(level);
        if (er != null) {
            if (!er.isRemoved() && er.getHealth() > 0) stand.leben(er.getHealth());
            er.discard();
        }
        stand.neueFrist(opfer.getUUID(), level.random);
        SteigerStand.Akte a = stand.akte(opfer.getUUID());
        a.druck = a.frist * rest;
        a.wartet = rest > 0 ? SteigerStand.PAUSE / 2 : 0;
        if (!opfer.hasDisconnected()) PacketDistributor.sendToPlayer(opfer, new MusikPayload(MusikPayload.STILLE, 0));
        jetzt = null;
    }

    // ------------------------------------------------------------------ Plätze

    private Steiger erscheinen(ServerLevel level, Vec3 o) {
        Steiger s = ModEntities.STEIGER.get().create(level);
        s.fuehren(opfer);
        s.setHealth(SteigerStand.von(level).leben());
        s.hinstellen(o, opfer.getEyePosition());
        level.addFreshEntity(s);
        return s;
    }

    /** Boden an dieser Stelle, höchstens drei Blöcke höher oder tiefer, mit zwei Blöcken Platz darüber. */
    @Nullable
    static Vec3 boden(ServerLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
        for (int k = 0; k < 7; k++) {
            int dy = (k & 1) == 0 ? -k / 2 : (k + 1) / 2;
            b.set(x, y + 0.2 + dy, z);
            if (!level.isLoaded(b)) return null;
            if (!frei(level, b) || !frei(level, b.above())) continue;
            BlockPos u = b.below();
            if (level.getBlockState(u).isFaceSturdy(level, u, Direction.UP)) return new Vec3(x, b.getY(), z);
        }
        return null;
    }

    private static boolean frei(ServerLevel level, BlockPos b) {
        BlockState s = level.getBlockState(b);
        return s.getCollisionShape(level, b).isEmpty() && s.getFluidState().isEmpty();
    }

    /** Direkt hinter jemandem, auch wenn der Gang dort eine Ecke macht; zur Not etwas näher. */
    @Nullable
    public static Vec3 hinter(ServerLevel level, LivingEntity p, double weit) {
        Vec3 v = Vec3.directionFromRotation(0, p.getYRot());
        for (double l : new double[]{weit, weit - 0.5, weit + 0.7}) for (double w : new double[]{0, 0.35, -0.35, 0.8, -0.8, 1.2, -1.2}) {
            Vec3 r = v.scale(-l).yRot((float) w), o = boden(level, p.getX() + r.x, p.getY(), p.getZ() + r.z);
            if (o == null || Math.abs(o.y - p.getY()) > 1.6) continue;
            if (sicht(level, o.add(0, 1.4, 0), p.getEyePosition(), p)) return o;
        }
        return null;
    }

    /** Am Ende des Gangs, in Blickrichtung, möglichst dort, wo das Licht aufhört (S-07). */
    @Nullable
    private static Vec3 imDunkelnVorn(ServerLevel level, ServerPlayer p, double von, double bis) {
        Vec3 best = null;
        double wert = -1e9;
        RandomSource r = level.random;
        for (int i = 0; i < 70; i++) {
            double w = Math.toRadians(p.getYRot() + 90) + (r.nextDouble() - 0.5) * (i < 45 ? 1.5 : 5.5), l = von + r.nextDouble() * (bis - von);
            Vec3 o = boden(level, p.getX() + Math.cos(w) * l, p.getY(), p.getZ() + Math.sin(w) * l);
            if (o == null || !sicht(level, p.getEyePosition(), o.add(0, 1.6, 0), p)) continue;
            BlockPos b = BlockPos.containing(o).above();
            if (lampeBei(level, o) != null) continue;
            double v = l * 0.6 - level.getMaxLocalRawBrightness(b) + r.nextDouble() * 2;
            if (v > wert) {
                wert = v;
                best = o;
            }
        }
        return best;
    }

    private static boolean sicht(ServerLevel level, Vec3 a, Vec3 b, Entity wer) {
        return level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wer)).getType() == HitResult.Type.MISS;
    }

    // ------------------------------------------------------------------ Befehl und Rauchtest

    /** Beginnt sofort mit dieser Phase; der Spieler gilt danach als gezeichnet. */
    public static boolean beginnen(ServerLevel level, ServerPlayer p, Phase ab) {
        abbrechen(level);
        SteigerStand.Akte a = SteigerStand.von(level).akte(p.getUUID());
        a.gezeichnet = true;
        if (ab != Phase.ZEICHEN && ab != Phase.STEHT) a.begegnungen = Math.max(a.begegnungen, HARMLOS + 1);
        jetzt = new Heimsuchung(p, false);
        switch (ab) {
            case ZEICHEN -> {
            }
            case STEHT -> jetzt.zeit = jetzt.dauer;
            case PAUSE -> jetzt.wechseln(Phase.PAUSE, 40);
            case HINTER, KAMPF -> {
                jetzt.wechseln(Phase.PAUSE, 0);
                jetzt.hinter(level);
                if (jetzt.er == null) {
                    abbrechen(level);
                    return false;
                }
                if (ab == Phase.KAMPF) {
                    jetzt.er.kaempfen(p);
                    angegriffen(level, jetzt.er, p);
                }
            }
        }
        return true;
    }

    public static void abbrechen(ServerLevel level) {
        if (jetzt != null) jetzt.enden(level, 0);
    }

    /** Streiche und Fackeln sofort zurücksetzen (Rauchtest). */
    public static void aufraeumen(ServerLevel level) {
        Streich.aufraeumen(level);
    }
}
