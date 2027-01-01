package dev.riftverse.minen;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.riftverse.Riftverse;
import dev.riftverse.minen.steiger.Heimsuchung;
import dev.riftverse.minen.steiger.Streich;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Befehle zum Ausprobieren der Verlassenen Minen (nur Admins): {@code /riftverse minen strom an|aus} schaltet das Netz der
 * nächsten großen Grube, {@code /riftverse minen notiz <1..12>} gibt eine Notiz, {@code /riftverse minen graeber
 * warnung|rufen|ruhe|nachfolger} steuert den Gräber, {@code /riftverse minen steiger zeichen|steht|hinter|kampf|ruhe|vergessen}
 * und {@code … streich <name>} den Steiger, {@code /riftverse minen marke <1..12>} gibt eine Marke.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class MinenBefehl {
    private MinenBefehl() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("riftverse").then(Commands.literal("minen").requires(q -> q.hasPermission(2))
                .then(Commands.literal("strom")
                        .then(Commands.literal("an").executes(c -> strom(c, true)))
                        .then(Commands.literal("aus").executes(c -> strom(c, false))))
                .then(Commands.literal("graeber")
                        .then(Commands.literal("warnung").executes(c -> graeber(c, "warnung")))
                        .then(Commands.literal("rufen").executes(c -> graeber(c, "rufen")))
                        .then(Commands.literal("ruhe").executes(c -> graeber(c, "ruhe")))
                        .then(Commands.literal("nachfolger").executes(c -> graeber(c, "nachfolger"))))
                .then(steiger())
                .then(Commands.literal("marke").then(Commands.argument("nummer", IntegerArgumentType.integer(1, 12)).executes(c -> {
                    c.getSource().getPlayerOrException().getInventory().placeItemBackInInventory(dev.riftverse.minen.ding.Marke.stapel(IntegerArgumentType.getInteger(c, "nummer")));
                    return 1;
                })))
                .then(Commands.literal("notiz").then(Commands.argument("nummer", IntegerArgumentType.integer(1, MinenNotizen.ANZAHL))
                        .executes(MinenBefehl::notiz)))));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> steiger() {
        var s = Commands.literal("steiger");
        for (Heimsuchung.Phase p : new Heimsuchung.Phase[]{Heimsuchung.Phase.ZEICHEN, Heimsuchung.Phase.STEHT, Heimsuchung.Phase.HINTER, Heimsuchung.Phase.KAMPF}) {
            String n = p.name().toLowerCase(java.util.Locale.ROOT);
            s.then(Commands.literal(n).executes(c -> jagen(c, n, (l, w) -> Heimsuchung.beginnen(l, w, p))));
        }
        s.then(Commands.literal("ruhe").executes(c -> jagen(c, "ruhe", (l, w) -> {
            Heimsuchung.abbrechen(l);
            return true;
        })));
        s.then(Commands.literal("vergessen").executes(c -> jagen(c, "vergessen", (l, w) -> {
            Heimsuchung.abbrechen(l);
            dev.riftverse.minen.steiger.SteigerStand.von(l).zuruecksetzen();
            return true;
        })));
        var t = Commands.literal("streich");
        for (Streich x : Streich.values()) t.then(Commands.literal(x.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> jagen(c, "streich", (l, w) -> Heimsuchung.streich(l, w, x) != null)));
        return s.then(t);
    }

    private static int jagen(CommandContext<CommandSourceStack> c, String was, java.util.function.BiPredicate<ServerLevel, net.minecraft.server.level.ServerPlayer> tun) throws CommandSyntaxException {
        ServerLevel level = c.getSource().getLevel();
        net.minecraft.server.level.ServerPlayer p = c.getSource().getPlayerOrException();
        if (!MinenStrom.istMine(level) || !Heimsuchung.unterTage(level, p.position())) {
            c.getSource().sendFailure(Component.translatable("meldung.riftverse.minen.nur_unter_tage"));
            return 0;
        }
        if (!tun.test(level, p)) {
            c.getSource().sendFailure(Component.translatable("meldung.riftverse.minen.kein_platz"));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.translatable("meldung.riftverse.minen.steiger_" + was), false);
        return 1;
    }

    private static int strom(CommandContext<CommandSourceStack> c, boolean an) {
        ServerLevel level = c.getSource().getLevel();
        if (!MinenStrom.istMine(level)) {
            c.getSource().sendFailure(Component.translatable("meldung.riftverse.minen.nur_dort"));
            return 0;
        }
        BlockPos pos = BlockPos.containing(c.getSource().getPosition());
        MinenTakt.schalten(level, pos, an);
        int netz = MinenStrom.netz(pos);
        c.getSource().sendSuccess(() -> Component.translatable("grube.riftverse." + netz).append(": ")
                .append(Component.translatable("meldung.riftverse.minen." + (an ? "strom_an" : "strom_aus"))), true);
        return 1;
    }

    /** warnung: durchläuft die Warnstufen; rufen: bricht sofort aus; ruhe: gräbt sich ein; nachfolger: kommt nach einem Sieg sofort. */
    private static int graeber(CommandContext<CommandSourceStack> c, String was) {
        ServerLevel level = c.getSource().getLevel();
        net.minecraft.world.phys.Vec3 p = c.getSource().getPosition();
        if (!was.equals("rufen") && !GraeberTakt.imSchlund(level, p)) {
            c.getSource().sendFailure(Component.translatable("meldung.riftverse.minen.nur_im_schlund"));
            return 0;
        }
        boolean ok = true;
        switch (was) {
            case "warnung" -> GraeberTakt.rufen(p, GraeberTakt.HOECHSTENS);
            case "rufen" -> ok = GraeberTakt.ausbrechen(level, p) != null;
            case "ruhe" -> {
                GraeberTakt.beruhigen();
                dev.riftverse.minen.wesen.Graeber.alle(level, g -> g.eingraben(null));
            }
            default -> {
                if (!GraeberStand.von(level).lebt()) GraeberStand.von(level).nachfolger();
            }
        }
        if (!ok) c.getSource().sendFailure(Component.translatable("meldung.riftverse.minen.kein_platz"));
        else c.getSource().sendSuccess(() -> Component.translatable("meldung.riftverse.minen.graeber_" + was), false);
        return ok ? 1 : 0;
    }

    private static int notiz(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        c.getSource().getPlayerOrException().getInventory().placeItemBackInInventory(MinenNotizen.buch(IntegerArgumentType.getInteger(c, "nummer")));
        return 1;
    }
}
