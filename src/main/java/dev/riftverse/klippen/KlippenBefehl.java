package dev.riftverse.klippen;

import com.mojang.brigadier.context.CommandContext;
import dev.riftverse.Riftverse;
import dev.riftverse.universe.weite.KlippenPlan;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Comparator;
import java.util.List;

/**
 * Befehle zum Ausprobieren der Klippenwelt (nur Admins):
 * <ul>
 *     <li>{@code /riftverse klippen sonne|wolken|nebel|regen|sturm} stellt die Uhr auf den nächsten Abschnitt mit diesem Wetter</li>
 *     <li>{@code /riftverse klippen weiler|abtei|leuchtturm|moenchsinsel|bruecke|turm|huette|tafelberg} führt zum nächsten Ort</li>
 *     <li>{@code /riftverse klippen tiere} füllt die Umgebung mit Tieren</li>
 * </ul>
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class KlippenBefehl {
    private KlippenBefehl() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent e) {
        var k = Commands.literal("klippen").requires(q -> q.hasPermission(2));
        for (Klippenwetter.Lage l : Klippenwetter.Lage.values()) k.then(Commands.literal(l.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> wetter(c, l)));
        k.then(Commands.literal("tiere").executes(KlippenBefehl::tiere));
        ort(k, "weiler", (p, x, z) -> p.weilerNahe(x, z, 1500).stream().map(w -> new int[]{w.x(), w.z()}).toList());
        ort(k, "abtei", (p, x, z) -> p.abteienNahe(x, z, 2200).stream().map(w -> new int[]{w.x() + 9, w.z() + 9}).toList());
        ort(k, "huette", (p, x, z) -> p.huettenNahe(x, z, 2000).stream().map(w -> w.davor(4)).toList());
        ort(k, "turm", (p, x, z) -> p.tuermeNahe(x, z, 5000).stream().map(w -> new int[]{w.x() + 7, w.z()}).toList());
        ort(k, "bruecke", (p, x, z) -> p.brueckenNahe(x, z, 1500).stream().map(w -> new int[]{w.x(), w.z()}).toList());
        ort(k, "leuchtturm", (p, x, z) -> p.leuchttuerme().stream().map(w -> new int[]{w.x() - (int) (w.nx() * 16), w.z() - (int) (w.nz() * 16)}).toList());
        ort(k, "moenchsinsel", (p, x, z) -> p.land().inseln.stream().map(w -> new int[]{(int) w.tx() + 5, (int) w.tz()}).toList());
        ort(k, "tafelberg", (p, x, z) -> p.land().tafeln.stream().map(w -> new int[]{(int) (w.x() + p.land().minX()), (int) (w.z() + p.land().minZ())}).toList());
        e.getDispatcher().register(Commands.literal("riftverse").then(k));
    }

    private interface Suche {
        List<int[]> in(KlippenPlan p, int x, int z);
    }

    private static void ort(com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> k, String name, Suche s) {
        k.then(Commands.literal(name).executes(c -> {
            ServerLevel l = c.getSource().getLevel();
            Vec3 v = c.getSource().getPosition();
            KlippenPlan p = Klippenwetter.plan(l, BlockPos.containing(v));
            if (p == null) return fehler(c);
            int[] z = s.in(p, (int) v.x, (int) v.z).stream().filter(q -> Math.hypot(q[0] - v.x, q[1] - v.z) > 30).min(Comparator.comparingDouble(q -> Math.hypot(q[0] - v.x, q[1] - v.z))).orElse(null);
            if (z == null) return fehler(c);
            l.getChunk(z[0] >> 4, z[1] >> 4);
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING, z[0], z[1]);
            c.getSource().getEntityOrException().teleportTo(z[0] + 0.5, y, z[1] + 0.5);
            return 1;
        }));
    }

    private static int wetter(CommandContext<CommandSourceStack> c, Klippenwetter.Lage lage) {
        ServerLevel l = c.getSource().getLevel();
        long a = Math.floorDiv(l.getDayTime(), (long) Klippenwetter.DAUER);
        for (int i = 1; i < 4000; i++) {
            // nur Abschnitte am Tag, damit man etwas sieht
            long uhr = (a + i) * Klippenwetter.DAUER;
            if (Klippenwetter.lage(a + i) != lage || Math.floorMod(uhr, 24000L) > 9000) continue;
            long ziel = uhr + Klippenwetter.WECHSEL + 60;
            for (ServerLevel w : c.getSource().getServer().getAllLevels()) w.setDayTime(ziel);
            return 1;
        }
        return 0;
    }

    private static int tiere(CommandContext<CommandSourceStack> c) {
        ServerLevel l = c.getSource().getLevel();
        KlippenPlan p = Klippenwetter.plan(l, BlockPos.containing(c.getSource().getPosition()));
        if (p == null) return fehler(c);
        KlippenBestand.auffuellen(l, p, c.getSource().getPosition(), true);
        return 1;
    }

    private static int fehler(CommandContext<CommandSourceStack> c) {
        c.getSource().sendFailure(Component.translatable("meldung.riftverse.weite.fehler.klippen").withStyle(ChatFormatting.RED));
        return 0;
    }
}
