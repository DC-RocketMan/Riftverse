package dev.riftverse.wueste;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.steppe.SteppenBestand;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.weite.WeitePlan;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Befehle zum Ausprobieren der weiten Welten (nur Admins):
 * <ul>
 *     <li>{@code /riftverse wueste wurm} lässt den Sandwurm auf die eigene Stelle zukommen</li>
 *     <li>{@code /riftverse wueste sprung} lässt ihn 16 Blöcke vor einem herausspringen</li>
 *     <li>{@code /riftverse wueste sturm} stellt die Uhr kurz vor den nächsten Sandsturm</li>
 *     <li>{@code /riftverse wueste hitze} heizt einen auf, als stünde man schon lange in der Sonne</li>
 *     <li>{@code /riftverse steppe tiere} füllt die Umgebung mit Herden</li>
 *     <li>{@code /riftverse steppe lager|steinkreis} führt zum nächsten Lager oder Steinkreis</li>
 * </ul>
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class WeiteBefehl {
    private WeiteBefehl() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("riftverse")
                .then(Commands.literal("wueste").requires(q -> q.hasPermission(2))
                        .then(Commands.literal("wurm").executes(c -> wurm(c, false)))
                        .then(Commands.literal("sprung").executes(c -> wurm(c, true)))
                        .then(Commands.literal("sturm").executes(WeiteBefehl::sturm))
                        .then(Commands.literal("hitze").executes(WeiteBefehl::hitze)))
                .then(Commands.literal("steppe").requires(q -> q.hasPermission(2))
                        .then(Commands.literal("tiere").executes(WeiteBefehl::tiere))
                        .then(Commands.literal("lager").executes(c -> platz(c, true)))
                        .then(Commands.literal("steinkreis").executes(c -> platz(c, false)))));
    }

    private static int wurm(CommandContext<CommandSourceStack> c, boolean sofort) {
        ServerLevel l = c.getSource().getLevel();
        if (!Sandsturm.wueste(l)) return fehler(c, "wueste");
        Vec3 p = c.getSource().getPosition(), v = Vec3.directionFromRotation(0, c.getSource().getRotation().y);
        Wurmjagd.Stand s = Wurmjagd.bei(p);
        if (s.wurm != null) s.wurm.discard();
        s.wurm = null;
        s.pause = 0;
        s.unruhe = Wurmjagd.HOECHSTENS;
        Vec3 ziel = p;
        for (int i = 0; i < 40 && !Sand.tief(l, ziel.x, ziel.z); i++) ziel = p.add(v.yRot(i * 2.4f).scale(4 + i));
        if (sofort) {
            ziel = p.add(v.scale(16));
            for (int i = 0; i < 30 && !Sand.tief(l, ziel.x, ziel.z); i++) ziel = p.add(v.yRot((i % 2 == 0 ? 1 : -1) * i * 0.06f).scale(16 + i * 0.4));
            Vec3 quer = new Vec3(-v.z, 0, v.x);
            Vec3 von = ziel.subtract(quer.scale(14));
            return Wurmjagd.setzen(l, s, new Vec3(von.x, Sand.oben(l, von.x, von.z) - Sandwurm.TIEFE, von.z), ziel) == null ? fehler(c, "wueste") : 1;
        }
        return Wurmjagd.kommen(l, s, ziel) == null ? fehler(c, "wueste") : 1;
    }

    private static int sturm(CommandContext<CommandSourceStack> c) {
        ServerLevel l = c.getSource().getLevel();
        UniverseId id = Multiverse.at(l, BlockPos.containing(c.getSource().getPosition()));
        if (!Sandsturm.wueste(l) || id == null) return fehler(c, "wueste");
        ServerLevel oben = l.getServer().overworld();
        long b = Sandsturm.naechster(id, oben.getDayTime());
        if (b < 0) return fehler(c, "wueste");
        oben.setDayTime(b);
        return 1;
    }

    private static int hitze(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Hitze.setzen(c.getSource().getPlayerOrException(), Hitze.SCHADEN);
        return 1;
    }

    private static int tiere(CommandContext<CommandSourceStack> c) {
        ServerLevel l = c.getSource().getLevel();
        Vec3 p = c.getSource().getPosition();
        WeitePlan plan = SteppenBestand.plan(l, BlockPos.containing(p));
        if (plan == null) return fehler(c, "steppe");
        SteppenBestand.auffuellen(l, plan, p, true);
        plan.plaetzeNahe((int) p.x, (int) p.z, 96, true).stream().filter(q -> q.bewohnt()).forEach(q -> SteppenBestand.besiedeln(l, q));
        return 1;
    }

    private static int platz(CommandContext<CommandSourceStack> c, boolean lager) throws CommandSyntaxException {
        ServerPlayer s = c.getSource().getPlayerOrException();
        WeitePlan plan = SteppenBestand.plan(s.serverLevel(), s.blockPosition());
        if (plan == null) return fehler(c, "steppe");
        var p = plan.plaetzeNahe(s.getBlockX(), s.getBlockZ(), 1600, lager).stream()
                .min(java.util.Comparator.comparingDouble(q -> s.distanceToSqr(q.x(), s.getY(), q.z()))).orElse(null);
        if (p == null) return fehler(c, "steppe");
        dev.riftverse.portal.RiftTravel.teleport(s, s.serverLevel(), new Vec3(p.x() + 0.5, p.y() + 1, p.z() + p.r() + 7.5), 180);
        return 1;
    }

    private static int fehler(CommandContext<CommandSourceStack> c, String welt) {
        c.getSource().sendFailure(Component.translatable("meldung.riftverse.weite.fehler." + welt).withStyle(ChatFormatting.RED));
        return 0;
    }
}
