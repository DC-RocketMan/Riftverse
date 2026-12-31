package dev.riftverse.devtest;

import dev.riftverse.minen.GraeberStand;
import dev.riftverse.minen.GraeberTakt;
import dev.riftverse.minen.Laerm;
import dev.riftverse.minen.MinenStrom;
import dev.riftverse.minen.ding.Filzsohlen;
import dev.riftverse.minen.ding.Helmlicht;
import dev.riftverse.minen.wesen.Graeber;
import dev.riftverse.minen.wesen.Klopfer;
import dev.riftverse.minen.wesen.Lampenmotte;
import dev.riftverse.minen.wesen.MinenBestand;
import dev.riftverse.minen.wesen.Rostkaefer;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModMinen;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.minen.MinenGelaende;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.List;
import java.util.UUID;

import static dev.riftverse.devtest.RauchTest.check;

/**
 * Rauchtest für Meilenstein 13b (Leben in den Minen). In einem ausgehöhlten Prüfraum am Nest im Schlund: Gehör mit
 * Schleichen, Filzsohlen und Reichweiten, die drei Warnstufen in Reihenfolge, Angriff auf das Geräusch, Rückzug mit
 * gespeichertem Leben, Sieg und Nachfolger, dazu Klopfer, Motten, Rostkäfer und das Licht des Grubenhelms.
 */
final class RauchTestM13b {
    private static final int BREIT = 17, HOCH = 8;
    private static ServerLevel welt;
    private static BlockPos mitte;
    private static int ticks = -1, phase, seit, stufe1, stufe2, stufe3;
    private static Husk laut, still;
    private static Klopfer klopfer;
    private static Lampenmotte motte;
    private static Rostkaefer kaefer;
    private static Graeber graeber;
    private static FakePlayer spieler;
    private static BlockPos lichtfleck;
    private static float leben;
    private static boolean fertig = true;

    private RauchTestM13b() {
    }

    static boolean fertig() {
        return fertig;
    }

    static void aufbauen(MinecraftServer server) {
        RauchTestM12b.dateien("graeber", "stehen", "laufen", "horchen", "schlagen", "schreien", "ausbrechen", "eingraben");
        RauchTestM12b.dateien("klopfer", "stehen", "huepfen", "klopfen", "kreischen");
        RauchTestM12b.dateien("rostkaefer", "stehen", "laufen", "fressen", "drohen", "zwicken");
        RauchTestM12b.dateien("lampenmotte", "fliegen", "sitzen");
        welt = server.getLevel(UniverseType.VERLASSENE_MINEN.dimension());
        MinenGelaende g = MinenStrom.gelaende();
        if (welt == null || g == null) {
            check(false, "13b: Minen geladen");
            return;
        }
        // Prüfraum neben dem Gerippe, mitten im Fels des Schlunds
        int[] n = g.nest();
        mitte = new BlockPos(n[0] + 70, -150, n[1]);
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) welt.setChunkForced((mitte.getX() >> 4) + cx, (mitte.getZ() >> 4) + cz, true);
        for (int x = -BREIT - 1; x <= BREIT + 1; x++) for (int z = -BREIT - 1; z <= BREIT + 1; z++) for (int y = -1; y <= HOCH; y++) {
            boolean rand = Math.abs(x) > BREIT || Math.abs(z) > BREIT || y < 0 || y == HOCH;
            welt.setBlock(mitte.offset(x, y, z), (rand ? Blocks.DEEPSLATE : Blocks.AIR).defaultBlockState(), 2);
        }
        check(Laerm.Art.SCHRITT.weit < Laerm.Art.RENNEN.weit && Laerm.Art.RENNEN.weit < Laerm.Art.ABBAU.weit && Laerm.Art.ABBAU.weit < Laerm.Art.WURF.weit
                && Laerm.Art.WURF.weit < Laerm.Art.KNALL.weit, "13b: je lauter, desto weiter zu hören");
        check(GraeberTakt.imSchlund(welt, ort(0, 0)) && !GraeberTakt.imSchlund(welt, new Vec3(mitte.getX(), 60, mitte.getZ())), "13b: der Schlund reicht nicht nach oben");
        phase = 0;
        ticks = 0;
        fertig = false;
    }

    private static Vec3 ort(double x, double z) {
        return new Vec3(mitte.getX() + 0.5 + x, mitte.getY(), mitte.getZ() + 0.5 + z);
    }

    private static <T extends Mob> T setzen(EntityType<T> typ, double x, double z) {
        T m = typ.create(welt);
        Vec3 o = ort(x, z);
        m.moveTo(o.x, o.y, o.z, 0, 0);
        m.setPersistenceRequired();
        welt.addFreshEntity(m);
        return m;
    }

    private static Husk puppe(double x, double z) {
        Husk h = setzen(EntityType.HUSK, x, z);
        h.setNoAi(true);
        return h;
    }

    private static void weiter() {
        phase++;
        seit = ticks;
    }

    private static boolean warten(int hoechstens, boolean da, String was) {
        if (da) {
            check(true, was);
            return true;
        }
        if (ticks - seit > hoechstens) {
            check(false, was + " (nach " + hoechstens + " Ticks nicht)");
            return true;
        }
        return false;
    }

    static void tick() {
        if (fertig || ticks < 0) return;
        ticks++;
        GraeberStand stand = GraeberStand.von(welt);
        switch (phase) {
            case 0 -> {
                if (ticks < 40) return;
                stand.zuruecksetzen();
                GraeberTakt.pruefling(ort(0, 0));
                GraeberTakt.rufen(ort(0, 0), 0);
                gehoer();
                licht();
                kaefer = setzen(ModEntities.ROSTKAEFER.get(), -10, -10);
                welt.addFreshEntity(new ItemEntity(welt, ort(-7, -10).x, mitte.getY() + 0.2, ort(-7, -10).z, new ItemStack(Items.RAW_IRON, 1)));
                welt.setBlock(mitte.offset(12, 0, -12), ModMinen.BLINDSCHIRM.get().defaultBlockState(), 2);
                motte = setzen(ModEntities.LAMPENMOTTE.get(), 11, -11);
                klopfer = setzen(ModEntities.KLOPFER.get(), 13, 13);
                weiter();
            }
            case 1 -> {
                if (ticks - seit == 14) check(welt.getBlockState(lichtfleck).isAir(), "13b: das Helmlicht löscht sich von selbst");
                if (!warten(240, kaefer.gefressen() > 0, "13b: der Rostkäfer frisst Metall vom Boden")) return;
                // Klopfer: erst lauschen, dann kreischen
                Vec3 k = klopfer.position().add(2, 0, 0);
                klopfer.hoeren(k, Laerm.Art.SCHRITT);
                check(klopfer.zustand() == Klopfer.LAUSCHT, "13b: der Klopfer erstarrt beim ersten Geräusch");
                weiter();
            }
            case 2 -> {
                if (ticks - seit < 25) return;
                GraeberTakt.rufen(ort(0, 0), 0);
                klopfer.hoeren(klopfer.position().add(2, 0, 0), Laerm.Art.SCHRITT);
                check(klopfer.zustand() == Klopfer.KREISCHT, "13b: beim zweiten kreischt er");
                check(GraeberTakt.unruhe() >= Laerm.Art.KREISCHEN.wert, "13b: sein Kreischen weckt den Gräber (" + GraeberTakt.unruhe() + ")");
                klopfer.discard();
                kaefer.discard();
                weiter();
            }
            case 3 -> {
                if (!warten(60, motte.zustand() == Lampenmotte.FLIEHT || motte.isRemoved(), "13b: die Lampenmotten fliehen vor ihm")) return;
                laut = puppe(0, 0);
                still = puppe(-14, 14);
                GraeberTakt.beruhigen();
                GraeberTakt.rufen(ort(0, 0), 0);
                Laerm.machen(welt, ort(0, 0), Laerm.Art.KNALL, null);
                stufe1 = stufe2 = stufe3 = 0;
                weiter();
            }
            case 4 -> {
                int s = GraeberTakt.stufe();
                if (s == 1 && stufe1 == 0) stufe1 = ticks;
                if (s == 2 && stufe2 == 0) stufe2 = ticks;
                if (s == 3 && stufe3 == 0) stufe3 = ticks;
                if (!warten(500, stufe3 > 0, "13b: nach einer Explosion bricht der Gräber aus")) return;
                check(stufe1 > 0 && stufe2 - stufe1 >= 60 && stufe3 - stufe2 >= 60, "13b: drei Warnstufen, jede mindestens drei Sekunden ("
                        + (stufe2 - stufe1) + ", " + (stufe3 - stufe2) + " Ticks)");
                graeber = Graeber.imSchlund(welt);
                check(graeber != null && graeber.getMaxHealth() == 250 && graeber.getAttributeValue(Attributes.ATTACK_DAMAGE) == 16, "13b: Gräber mit 250 Leben und 16 Schaden");
                if (graeber == null) {
                    ende(stand);
                    return;
                }
                weiter();
            }
            case 5 -> {
                if (!warten(300, laut.getHealth() < laut.getMaxHealth() || laut.isDeadOrDying(), "13b: er schlägt dort zu, wo das Geräusch war")) return;
                check(still.isAlive() && still.getHealth() == still.getMaxHealth(), "13b: wer still ist, bleibt verschont");
                laut.discard();
                still.discard();
                weiter();
            }
            case 6 -> {
                if (ticks - seit < 30) return;
                Laerm.machen(welt, ort(12, 12), Laerm.Art.WURF, null);
                Vec3 z = graeber.ziel();
                check(z != null && z.distanceTo(ort(12, 12)) < 0.1, "13b: ein Klopfstein lockt ihn weg");
                graeber.hurt(welt.damageSources().generic(), 60);
                leben = graeber.getHealth();
                check(leben <= 200, "13b: er lässt sich verletzen (" + leben + ")");
                GraeberTakt.pruefling(null);
                weiter();
            }
            case 7 -> {
                if (!warten(400, graeber.isRemoved(), "13b: ist niemand mehr unten, gräbt er sich ein")) return;
                check(Math.abs(stand.leben() - leben) < 3, "13b: sein Leben bleibt gespeichert (" + stand.leben() + ")");
                GraeberTakt.pruefling(ort(0, 0));
                graeber = GraeberTakt.ausbrechen(welt, ort(0, 0));
                check(graeber != null && Math.abs(graeber.getHealth() - stand.leben()) < 1, "13b: er kommt verletzt wieder");
                if (graeber == null) {
                    ende(stand);
                    return;
                }
                weiter();
            }
            case 8 -> {
                if (ticks - seit < 50) return;
                graeber.hurt(welt.damageSources().genericKill(), 100000);
                check(!stand.lebt() && stand.siege() == 1 && stand.wartet(welt.getGameTime()) > 7 * 24000L - 10, "13b: der Sieg wird für alle gespeichert");
                int knochen = 0;
                for (BlockPos p : BlockPos.betweenClosed(graeber.blockPosition().offset(-5, -1, -3), graeber.blockPosition().offset(5, 3, 3))) {
                    if (welt.getBlockState(p).is(Blocks.BONE_BLOCK)) knochen++;
                }
                check(knochen > 6, "13b: sein Gerippe bleibt liegen (" + knochen + " Knochen)");
                GraeberTakt.rufen(ort(0, 0), 0);
                Laerm.machen(welt, ort(0, 0), Laerm.Art.KNALL, null);
                check(GraeberTakt.unruhe() == 0, "13b: nach dem Sieg hört niemand mehr zu");
                UUID feind = UUID.randomUUID();
                stand.besiegt(welt.getGameTime() - GraeberStand.WARTEZEIT, List.of(feind));
                check(!stand.feind(feind), "13b: Rache gibt es erst mit dem Nachfolger");
                gemerkt = feind;
                weiter();
            }
            case 9 -> {
                if (!warten(120, stand.lebt(), "13b: nach sieben Tagen kommt der Nachfolger")) return;
                check(stand.raecher() && stand.feind(gemerkt) && stand.leben() == 250, "13b: er ist gleich stark und kennt seinen Feind");
                bestand();
                ende(stand);
            }
            default -> {
            }
        }
    }

    private static UUID gemerkt;

    /** Der Bestand füllt sich, hält die Obergrenzen, und unten leben Klopfer statt Rostkäfer. */
    private static void bestand() {
        MinenBestand.auffuellen(welt, ort(0, 0), 400);
        AABB um = AABB.ofSize(ort(0, 0), 200, 120, 200);
        List<Klopfer> k = welt.getEntitiesOfClass(Klopfer.class, um);
        List<Lampenmotte> m = welt.getEntitiesOfClass(Lampenmotte.class, um);
        List<Rostkaefer> r = welt.getEntitiesOfClass(Rostkaefer.class, um);
        check(!k.isEmpty() && k.size() <= MinenBestand.KLOPFER && m.size() <= MinenBestand.MOTTEN + 4 && k.stream().allMatch(x -> GraeberTakt.imSchlund(welt, x.position()))
                && r.stream().noneMatch(x -> GraeberTakt.imSchlund(welt, x.position())), "13b: Bestand im Schlund (" + k.size() + " Klopfer, " + m.size() + " Motten, " + r.size() + " Rostkäfer)");
        k.forEach(x -> x.discard());
        m.forEach(x -> x.discard());
        r.forEach(x -> x.discard());
    }

    private static void ende(GraeberStand stand) {
        Graeber.alle(welt, g -> g.discard());
        GraeberTakt.pruefling(null);
        GraeberTakt.beruhigen();
        stand.zuruecksetzen();
        fertig = true;
    }

    /** Geräusche aus dem Spiel: Schleichen zählt nicht, Filz dämpft, ferne Schritte hört er nicht. */
    private static void gehoer() {
        Husk h = puppe(3, 3);
        h.setShiftKeyDown(true);
        h.gameEvent(GameEvent.STEP);
        check(GraeberTakt.unruhe() == 0, "13b: Schleichen ist unhörbar");
        h.setShiftKeyDown(false);
        h.gameEvent(GameEvent.STEP);
        double schritt = GraeberTakt.unruhe();
        check(schritt == Laerm.Art.SCHRITT.wert, "13b: Gehen hört er (" + schritt + ")");
        ItemStack schuhe = new ItemStack(Items.IRON_BOOTS);
        Filzsohlen.anbringen(schuhe);
        h.setItemSlot(EquipmentSlot.FEET, schuhe);
        GraeberTakt.rufen(ort(0, 0), 0);
        h.moveTo(ort(2, 0).x, mitte.getY(), ort(2, 0).z);
        h.gameEvent(GameEvent.STEP);
        double filz = GraeberTakt.unruhe();
        check(Laerm.filz(h) && filz > 0 && filz < schritt * 0.5, "13b: Filzsohlen dämpfen Schritte (" + filz + ")");
        GraeberTakt.rufen(ort(0, 0), 0);
        Laerm.machen(welt, ort(40, 0), Laerm.Art.SCHRITT, null);
        check(GraeberTakt.unruhe() == 0, "13b: ferne Schritte hört er nicht");
        welt.gameEvent(null, GameEvent.BLOCK_DESTROY, ort(40, 0));
        check(GraeberTakt.unruhe() == Laerm.Art.ABBAU.wert, "13b: Abbauen hört er weit");
        GraeberTakt.rufen(ort(0, 0), 0);
        welt.gameEvent(null, GameEvent.BLOCK_DESTROY, new Vec3(mitte.getX(), 60, mitte.getZ()));
        check(GraeberTakt.unruhe() == 0, "13b: oben stört ihn nichts");
        h.discard();
    }

    private static void licht() {
        spieler = FakePlayerFactory.getMinecraft(welt);
        Vec3 o = ort(-5, 5);
        spieler.moveTo(o.x, o.y, o.z, 0, 0);
        spieler.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModMinen.GRUBENHELM.get()));
        Helmlicht.leuchten(spieler);
        lichtfleck = Helmlicht.ziel(spieler);
        check(welt.getBlockState(lichtfleck).is(ModMinen.HELMLICHT.get()) && welt.getBlockState(lichtfleck).getLightEmission() == 14
                && lichtfleck.getZ() - spieler.getZ() > 8, "13b: der Grubenhelm leuchtet nach vorne (" + lichtfleck.toShortString() + ")");
        check(!welt.getBlockState(lichtfleck).isFaceSturdy(welt, lichtfleck, Direction.UP) && welt.getBlockState(lichtfleck).canBeReplaced(), "13b: das Helmlicht steht niemandem im Weg");
    }
}
