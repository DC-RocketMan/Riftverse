package dev.riftverse.devtest;

import dev.riftverse.minen.GraeberTakt;
import dev.riftverse.minen.MinenStrom;
import dev.riftverse.minen.StromLicht;
import dev.riftverse.minen.Tresor;
import dev.riftverse.minen.ding.Marke;
import dev.riftverse.minen.steiger.Heimsuchung;
import dev.riftverse.minen.steiger.SteigerStand;
import dev.riftverse.minen.steiger.Streich;
import dev.riftverse.minen.wesen.Steiger;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModMinen;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.minen.MinenGelaende;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static dev.riftverse.devtest.RauchTest.check;

/**
 * Rauchtest für Meilenstein 13c (der Steiger): Bohrloch mit Kernstein, Tresor und Lesepulten, Marken, Steigerhacke, und in einem
 * langen Prüfgang die Regeln des Kampfes, der Griff, das Eingraben, Streiche und der Ablauf einer Heimsuchung.
 */
final class RauchTestM13c {
    private static ServerLevel welt;
    private static MinenGelaende g;
    /** Westende des Prüfgangs: 40 lang (nach Osten), 5 breit, 5 hoch, daneben ein Stück mit nur zwei Blöcken Höhe. */
    private static BlockPos gang;
    private static int ticks = -1, phase, seit;
    private static Steiger er;
    private static Husk puppe;
    private static FakePlayer spieler;
    private static float vorher;
    private static boolean fertig = true;

    private RauchTestM13c() {
    }

    static boolean fertig() {
        return fertig;
    }

    static void aufbauen(MinecraftServer server) {
        RauchTestM12b.dateien("steiger", "stehen", "gebueckt", "gehen", "kriechen", "schlagen", "schief", "packen", "packen_tief", "graben", "tauchen", "haende",
                "augen_an", "augen_aus");
        welt = server.getLevel(UniverseType.VERLASSENE_MINEN.dimension());
        g = MinenStrom.gelaende();
        if (welt == null || g == null) {
            check(false, "13c: Minen geladen");
            return;
        }
        int[] b = g.bohrloch();
        gang = new BlockPos(b[0] + 60, 20, b[1] + 60);
        for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) welt.setChunkForced((b[0] >> 4) + cx, (b[1] >> 4) + cz, true);
        for (int cx = -2; cx <= 4; cx++) for (int cz = -2; cz <= 2; cz++) welt.setChunkForced((gang.getX() >> 4) + cx, (gang.getZ() >> 4) + cz, true);
        phase = 0;
        ticks = 0;
        fertig = false;
    }

    private static Vec3 ort(double x, double z) {
        return new Vec3(gang.getX() + 0.5 + x, gang.getY(), gang.getZ() + 0.5 + z);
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

    private static Husk puppe(double x, double z) {
        Husk h = EntityType.HUSK.create(welt);
        Vec3 o = ort(x, z);
        h.moveTo(o.x, o.y, o.z, 90, 0);
        h.setNoAi(true);
        h.setPersistenceRequired();
        welt.addFreshEntity(h);
        return h;
    }

    private static Steiger steiger(double x, double z, Husk gegen) {
        Steiger s = ModEntities.STEIGER.get().create(welt);
        s.hinstellen(ort(x, z), gegen.getEyePosition());
        welt.addFreshEntity(s);
        return s;
    }

    private static boolean schlagen(Husk wer, float menge) {
        er.invulnerableTime = 0;
        return er.hurt(welt.damageSources().mobAttack(wer), menge);
    }

    static void tick() {
        if (fertig || ticks < 0) return;
        ticks++;
        SteigerStand stand = SteigerStand.von(welt);
        switch (phase) {
            case 0 -> {
                if (ticks < 60) return;
                stand.zuruecksetzen();
                bohrloch();
                marken(stand);
                hacke();
                gangBauen();
                puppe = puppe(10, 0);
                er = steiger(7, 0, puppe);
                weiter();
            }
            case 1 -> {
                if (ticks - seit < 10) return;
                check(!er.niedrig() && er.getBbHeight() > 3.4, "13c: im hohen Gang steht er aufrecht (" + er.getBbHeight() + ")");
                check(er.getMaxHealth() == 300 && !er.verwundbar(), "13c: 300 Leben, und seine Augen sind schwarz");
                vorher = puppe.getHealth();
                boolean traf = schlagen(puppe, 20);
                check(!traf && er.getHealth() == 300, "13c: mit schwarzen Augen geht der Hieb durch ihn hindurch");
                check(puppe.getHealth() < vorher, "13c: er trifft zuerst (" + vorher + " zu " + puppe.getHealth() + ")");
                check(er.zustand() == Steiger.KAMPF, "13c: wer ihn schlägt, hat einen Kampf");
                puppe.setHealth(puppe.getMaxHealth());
                puppe.invulnerableTime = 0;
                vorher = puppe.getHealth();
                weiter();
            }
            case 2 -> {
                if (!warten(160, puppe.getHealth() < vorher, "13c: er kommt heran und schlägt zu")) return;
                weiter();
            }
            case 3 -> {
                if (!warten(30, er.verwundbar(), "13c: nach seinem Hieb glimmen die Augen")) return;
                float h = er.getHealth();
                schlagen(puppe, 20);
                check(er.getHealth() < h, "13c: dann ist er verwundbar (" + h + " zu " + er.getHealth() + ")");
                h = er.getHealth();
                schlagen(puppe, 500);
                check(er.getHealth() >= h - Steiger.HOECHSTENS - 0.1f, "13c: kein Treffer macht mehr als 40 Schaden");
                weiter();
            }
            case 4 -> {
                if (er.verwundbar() && ticks - seit < 120) return;
                // Frisch gesetzte Lampe daneben
                check(er.blenden() && er.verwundbar() && er.zustand() == Steiger.GEBLENDET, "13c: eine Lampe blendet ihn");
                check(!er.blenden(), "13c: aber nicht zweimal hintereinander");
                BlockPos l = gang.offset(2, 0, 2);
                welt.setBlock(l, ModMinen.GRUBENLAMPE.get().defaultBlockState(), 3);
                GraeberTakt.aufblitzen(welt, l, 20, 60);
                check(welt.getBlockState(l).getValue(StromLicht.AN), "13c: sie blitzt auch ohne Strom auf");
                weiter();
            }
            case 5 -> {
                if (!warten(60, !welt.getBlockState(gang.offset(2, 0, 2)).getValue(StromLicht.AN), "13c: danach ist sie durchgebrannt")) return;
                weiter();
            }
            case 6 -> {
                if (er.zustand() != Steiger.KAMPF && ticks - seit < 100) return;
                Arrow pfeil = new Arrow(welt, puppe, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
                er.invulnerableTime = 0;
                er.hurt(welt.damageSources().arrow(pfeil, puppe), 10);
                check(er.zustand() == Steiger.GRAEBT, "13c: nach einem Pfeil gräbt er sich weg");
                weiter();
            }
            case 7 -> {
                if (!warten(160, er.zustand() == Steiger.TAUCHT, "13c: er taucht wieder auf")) return;
                check(er.distanceTo(puppe) < 4.5 && !er.isInvisible(), "13c: und zwar direkt beim Schützen (" + er.distanceTo(puppe) + ")");
                er.discard();
                puppe.discard();
                // Im niedrigen Stück bückt er sich
                puppe = puppe(36.5, 0);
                puppe.setHealth(puppe.getMaxHealth());
                er = steiger(34.5, 0, puppe);
                weiter();
            }
            case 8 -> {
                if (ticks - seit < 12) return;
                check(er.niedrig() && er.getBbHeight() < 2, "13c: in einem zwei Blöcke hohen Gang geht er gebückt (" + er.getBbHeight() + ")");
                vorher = puppe.getHealth();
                er.packen(puppe);
                weiter();
            }
            case 9 -> {
                if (!warten(Steiger.GRIFFZEIT + 10, er.zustand() == Steiger.GRAEBT, "13c: er packt zu und lässt wieder los")) return;
                check(vorher - puppe.getHealth() >= 8, "13c: der Griff tut weh (" + vorher + " zu " + puppe.getHealth() + ")");
                BlockPos b = puppe.blockPosition();
                int fels = 0;
                for (Direction d : Direction.Plane.HORIZONTAL) for (int y = 0; y < 2; y++) if (welt.getBlockState(b.above(y).relative(d)).isSolid()) fels++;
                check(fels == 8 && welt.getBlockState(b).isAir() && puppe.position().distanceTo(ort(36.5, 0)) > 4, "13c: danach ist man eingegraben (" + fels + " Seiten Fels)");
                er.discard();
                puppe.discard();
                jagd(stand);
                weiter();
            }
            case 10 -> {
                if (!warten(260, Heimsuchung.er() != null, "13c: er steht am Ende des Gangs")) {
                    spieler.tickCount++;
                    return;
                }
                if (Heimsuchung.er() == null) {
                    ende(stand);
                    return;
                }
                double d = Heimsuchung.er().distanceTo(spieler);
                check(Heimsuchung.phase() == Heimsuchung.Phase.STEHT && d > 8 && d < 26, "13c: nicht zu nah und nicht zu weit (" + d + ")");
                hinsehen(Heimsuchung.er().position().add(0, 2.5, 0));
                check(Heimsuchung.er().gesehenVon(spieler), "13c: er merkt, dass man ihn ansieht");
                weiter();
            }
            case 11 -> {
                if (ticks - seit < 12) return;
                check(stand.akte(spieler.getUUID()).begegnungen == 1, "13c: die Begegnung zählt");
                hinsehen(ort(-20, 0));
                weiter();
            }
            case 12 -> {
                if (!warten(40, Heimsuchung.phase() == null, "13c: schaut man weg, ist er fort, und beim ersten Mal bleibt es dabei")) return;
                check(stand.akte(spieler.getUUID()).druck == 0, "13c: danach hat man Ruhe");
                streiche();
                hinsehen(ort(40, 0));
                check(Heimsuchung.beginnen(welt, spieler, Heimsuchung.Phase.HINTER), "13c: später kommt er von hinten");
                er = Heimsuchung.er();
                check(er != null && er.distanceTo(spieler) < 4.5 && !er.gesehenVon(spieler), "13c: er steht hinter einem");
                if (er == null) {
                    ende(stand);
                    return;
                }
                hinsehen(er.position().add(0, 2, 0));
                vorher = (float) er.distanceTo(spieler);
                weiter();
            }
            case 13 -> {
                if (ticks - seit == 50) check(Math.abs(er.distanceTo(spieler) - vorher) < 0.05, "13c: angesehen steht er still");
                if (ticks - seit == 50) check(Heimsuchung.dunkelt(spieler), "13c: dabei wird die Helmlampe schwächer");
                if (!warten(120, er.distanceTo(spieler) < vorher - 0.5, "13c: beim Flackern kommt er näher")) return;
                hinsehen(ort(40, 0));
                weiter();
            }
            case 14 -> {
                if (!warten(120, er.zustand() == Steiger.PACKT, "13c: wendet man sich ab, packt er zu")) return;
                Heimsuchung.abbrechen(welt);
                check(er.isRemoved() && Heimsuchung.phase() == null, "13c: abgebrochen ist er fort");
                check(Heimsuchung.beginnen(welt, spieler, Heimsuchung.Phase.KAMPF) && Heimsuchung.er() != null, "13c: Kampf beginnt");
                Steiger s = Heimsuchung.er();
                if (s == null) {
                    ende(stand);
                    return;
                }
                check(s.blenden(), "13c: geblendet im Kampf");
                s.setHealth(1);
                s.invulnerableTime = 0;
                s.hurt(welt.damageSources().playerAttack(spieler), 30);
                check(s.isDeadOrDying() && !stand.lebt(welt.getGameTime()) && stand.siege() == 1, "13c: er lässt sich besiegen");
                check(stand.lebt(welt.getGameTime() + SteigerStand.WARTEZEIT), "13c: nach fünf Tagen ist er wieder da");
                List<net.minecraft.world.entity.item.ItemEntity> f = welt.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, AABB.ofSize(s.position(), 8, 8, 8));
                check(f.stream().anyMatch(i -> Marke.nummer(i.getItem()) == 12), "13c: er verliert Marke 12");
                f.forEach(i -> i.discard());
                check(Heimsuchung.phase() == null, "13c: damit endet die Heimsuchung");
                ende(stand);
            }
            default -> {
            }
        }
    }

    private static void ende(SteigerStand stand) {
        Heimsuchung.abbrechen(welt);
        for (Steiger s : welt.getEntitiesOfClass(Steiger.class, AABB.ofSize(Vec3.atCenterOf(gang), 200, 200, 200))) s.discard();
        stand.zuruecksetzen();
        fertig = true;
    }

    private static void hinsehen(Vec3 z) {
        Vec3 d = z.subtract(spieler.getEyePosition());
        spieler.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        spieler.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        spieler.setYHeadRot(spieler.getYRot());
    }

    private static void gangBauen() {
        for (int x = -3; x <= 45; x++) for (int z = -12; z <= 12; z++) for (int y = -6; y <= 9; y++) {
            boolean hohl = x >= 0 && x <= 40 && Math.abs(z) <= 2 && y >= 0 && y < (x > 31 ? 2 : 5);
            welt.setBlock(gang.offset(x, y, z), (hohl ? Blocks.AIR : Blocks.DEEPSLATE).defaultBlockState(), 2);
        }
    }

    private static void jagd(SteigerStand stand) {
        spieler = FakePlayerFactory.getMinecraft(welt);
        spieler.setHealth(20);
        Vec3 o = ort(4, 0);
        spieler.moveTo(o.x, o.y, o.z, -90, 0);
        spieler.setYHeadRot(-90);
        spieler.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        check(Heimsuchung.unterTage(welt, o) && !Heimsuchung.unterTage(welt, new Vec3(o.x, 200, o.z)), "13c: unter Tage ist, wo Fels darüber liegt");
        check(Heimsuchung.beginnen(welt, spieler, Heimsuchung.Phase.STEHT) && stand.akte(spieler.getUUID()).gezeichnet, "13c: wer ihn sieht, ist gezeichnet");
    }

    /** Fackeln gehen aus und kommen wieder, Mauer und Loch entstehen nur, wo niemand gebaut hat. */
    private static void streiche() {
        hinsehen(ort(40, 0));
        Vec3 o = ort(20, 0);
        spieler.moveTo(o.x, o.y, o.z, -90, 0);
        check(Heimsuchung.streich(welt, spieler, Streich.ECHO) != null && Heimsuchung.streich(welt, spieler, Streich.ATEM) != null, "13c: Echo und Atem");
        check(Heimsuchung.streich(welt, spieler, Streich.LOCH) != null, "13c: ein gegrabenes Loch in der Wand");
        int n = zaehlen(Blocks.COBBLED_DEEPSLATE) + zaehlen(Blocks.TUFF);
        check(Heimsuchung.streich(welt, spieler, Streich.MAUER) == null && n == zaehlen(Blocks.COBBLED_DEEPSLATE) + zaehlen(Blocks.TUFF), "13c: ein großer Gang wird nicht zugemauert");
        check(Heimsuchung.streich(welt, spieler, Streich.HAENDE) != null && !welt.getEntitiesOfClass(Steiger.class, AABB.ofSize(o, 16, 10, 16)).isEmpty(), "13c: Hände aus der Wand");
        for (Steiger s : welt.getEntitiesOfClass(Steiger.class, AABB.ofSize(o, 20, 12, 20))) s.discard();
        for (int k = 0; k < 4; k++) welt.setBlock(gang.offset(14 + k, 0, 1), Blocks.TORCH.defaultBlockState(), 3);
        check(Heimsuchung.streich(welt, spieler, Streich.FACKELN) != null, "13c: die Fackeln gehen aus");
        Heimsuchung.aufraeumen(welt);
        check(zaehlen(Blocks.TORCH) == 4, "13c: keine Fackel geht verloren");
        for (int k = 0; k < 4; k++) welt.setBlock(gang.offset(14 + k, 0, 1), Blocks.AIR.defaultBlockState(), 3);
        o = ort(20, 0);
        spieler.moveTo(o.x, o.y, o.z, -90, 0);
    }

    private static int zaehlen(net.minecraft.world.level.block.Block b) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(gang.offset(0, 0, -2), gang.offset(40, 4, 2))) if (welt.getBlockState(p).is(b)) n++;
        return n;
    }

    /** Schacht, Kugelhöhle, Kernstein, Tresor und die drei Lesepulte. */
    private static void bohrloch() {
        int[] b = g.bohrloch();
        int adern = 0, herz = 0, hohl = 0, r = b[4];
        for (BlockPos p : BlockPos.betweenClosed(b[0] - r - 2, b[3] - r - 2, b[1] - r - 2, b[0] + r + 2, b[3] + r + 2, b[1] + r + 2)) {
            var s = welt.getBlockState(p);
            if (s.is(ModMinen.KERNSTEIN_ADER.get())) adern++;
            else if (s.is(ModMinen.KERNHERZ.get())) herz++;
            else if (s.is(ModMinen.HOHLSTEIN.get())) hohl++;
        }
        check(adern >= 40 && adern <= 220 && herz > 15 && hohl > 2000, "13c: Kugelhöhle mit Kernstein (" + adern + " Adern, " + herz + " Herz, " + hohl + " Hohlstein)");
        int leiter = 0, loecher = 0;
        for (int y = b[3] - r + 7; y <= b[2]; y++) {
            boolean da = welt.getBlockState(new BlockPos(b[0], y, b[1] - 2)).is(Blocks.LADDER) || welt.getBlockState(new BlockPos(b[0], y, b[1] - 1)).is(Blocks.LADDER);
            if (da) leiter++;
            else loecher++;
        }
        check(loecher == 0, "13c: die Leiter reicht von der Bohrkammer bis zum Kern (" + leiter + " Sprossen, " + loecher + " Lücken)");
        BlockPos tresor = null;
        int pulte = 0;
        for (BlockPos p : BlockPos.betweenClosed(b[0] - 10, b[2], b[1] - 16, b[0] + 10, b[2] + 8, b[1] + 8)) {
            if (welt.getBlockState(p).is(ModMinen.TRESOR.get())) tresor = p.immutable();
            if (welt.getBlockState(p).is(Blocks.LECTERN) && welt.getBlockState(p).getValue(LecternBlock.HAS_BOOK)) pulte++;
        }
        check(tresor != null && welt.getBlockState(tresor.relative(welt.getBlockState(tresor).getValue(Tresor.FACING))).isAir() && pulte == 2, "13c: Büro mit Tresor und Notizen (" + pulte + ")");
        check(g.imBohrloch(b[0], b[3], b[1]) && !g.imBohrloch(b[0], b[2], b[1]) && Heimsuchung.unterTage(welt, new Vec3(b[0], b[3], b[1])), "13c: dort unten sieht man ihn zum ersten Mal");
        if (tresor == null) return;
        SteigerStand stand = SteigerStand.von(welt);
        for (int n = 1; n <= 11; n++) check(Tresor.einlegen(welt, tresor, n), "13c: Marke " + n + " passt");
        check(!Tresor.einlegen(welt, tresor, 5) && !stand.offen() && welt.getBlockState(tresor).getValue(Tresor.STUFE) == 11, "13c: elf Marken reichen nicht");
        check(Tresor.einlegen(welt, tresor, 12) && stand.offen() && welt.getBlockState(tresor).getValue(Tresor.STUFE) == Tresor.OFFEN, "13c: die zwölfte öffnet den Tresor");
        List<net.minecraft.world.entity.item.ItemEntity> f = welt.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, AABB.ofSize(Vec3.atCenterOf(tresor), 8, 6, 8));
        check(f.stream().anyMatch(i -> i.getItem().is(ModMinen.KERNSTEIN.get())) && f.stream().anyMatch(i -> i.getItem().is(Items.TOTEM_OF_UNDYING)), "13c: der Schatz liegt davor (" + f.size() + " Dinge)");
        f.forEach(i -> i.discard());
        stand.zuruecksetzen();
        welt.setBlock(tresor, welt.getBlockState(tresor).setValue(Tresor.STUFE, 0), 3);
    }

    /** Elf Marken, jede zuerst genau einmal; verlorene tauchen wieder auf, eingelegte nicht. */
    private static void marken(SteigerStand stand) {
        Set<Integer> da = new HashSet<>();
        for (int i = 0; i < 11; i++) da.add(stand.marke(welt.random));
        check(da.size() == 11 && !da.contains(0) && !da.contains(12), "13c: elf verschiedene Marken " + da);
        for (int n = 1; n <= 10; n++) stand.einlegen(n);
        Set<Integer> wieder = new HashSet<>();
        for (int i = 0; i < 200; i++) wieder.add(stand.marke(welt.random));
        check(wieder.equals(Set.of(0, 11)), "13c: eine verlorene Marke taucht wieder auf " + wieder);
        stand.zuruecksetzen();
        int marken = 0;
        var tafel = welt.getServer().reloadableRegistries().getLootTable(dev.riftverse.minen.MinenNotizen.KISTE);
        int oben = 0, unten = 0;
        for (int i = 0; i < 120; i++) for (boolean tief : new boolean[]{false, true}) {
            var p = new net.minecraft.world.level.storage.loot.LootParams.Builder(welt).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                    new Vec3(gang.getX(), tief ? -50 : 100, gang.getZ())).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (ItemStack s : tafel.getRandomItems(p)) {
                if (Marke.nummer(s) > 0) marken++;
                if (s.is(Items.DIAMOND)) {
                    if (tief) unten++;
                    else oben++;
                }
            }
        }
        check(marken >= 11 && oben == 0 && unten > 10, "13c: Marken in Kisten (" + marken + "), Diamanten nur unten (" + unten + ")");
        stand.zuruecksetzen();
    }

    /** Die Steigerhacke ist für den Gräber lautlos. */
    private static void hacke() {
        int[] n = g.nest();
        Vec3 o = new Vec3(n[0], -150, n[1]);
        Husk h = EntityType.HUSK.create(welt);
        h.moveTo(o.x, o.y, o.z, 0, 0);
        double a = GraeberTakt.unruhe();
        h.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMinen.STEIGERHACKE.get()));
        welt.gameEvent(h, GameEvent.BLOCK_DESTROY, o);
        double b = GraeberTakt.unruhe();
        check(b <= a, "13c: die Steigerhacke hört der Gräber nicht (" + a + ", " + b + ")");
        ItemStack s = new ItemStack(ModMinen.STEIGERHACKE.get());
        check(s.isCorrectToolForDrops(ModMinen.KERNSTEIN_ADER.get().defaultBlockState()) && !new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(ModMinen.KERNSTEIN_ADER.get().defaultBlockState()),
                "13c: Kernstein braucht mindestens Diamant");
    }
}
