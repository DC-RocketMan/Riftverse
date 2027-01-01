package dev.riftverse.himmel;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.riftverse.Riftverse;
import dev.riftverse.portal.RiftTravel;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.SpiegelZeit;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.weiss.WeisseEbene;
import dev.riftverse.weiss.WeissesHerz;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;

/**
 * Befehle zum Ausprobieren (nur Admins):
 * <ul>
 *     <li>{@code /riftverse reise <typ>} springt in ein zufälliges Universum dieses Typs</li>
 *     <li>{@code /riftverse himmel finsternis|sternschnuppen} stellt die Zeit kurz vor das nächste Ereignis im eigenen Universum</li>
 *     <li>{@code /riftverse himmel info} beschreibt den Himmel, unter dem man steht</li>
 *     <li>{@code /riftverse weiss wuerfel} führt in der Weißen Ebene in die Nähe des nächsten schwarzen Würfels</li>
 * </ul>
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class HimmelBefehl {
    private HimmelBefehl() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("riftverse")
                .then(Commands.literal("reise").requires(q -> q.hasPermission(2))
                        .then(Commands.argument("typ", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(UniverseType.values())
                                        .filter(UniverseType::randomTarget).map(UniverseType::id), b))
                                .executes(HimmelBefehl::reise)))
                .then(Commands.literal("himmel").requires(q -> q.hasPermission(2))
                        .then(Commands.literal("finsternis").executes(c -> ereignis(c, Himmelsereignis.FINSTERNIS)))
                        .then(Commands.literal("sternschnuppen").executes(c -> ereignis(c, Himmelsereignis.STERNSCHNUPPEN)))
                        .then(Commands.literal("info").executes(HimmelBefehl::info)))
                .then(Commands.literal("weiss").requires(q -> q.hasPermission(2))
                        .then(Commands.literal("wuerfel").executes(HimmelBefehl::wuerfel))));
    }

    private static int reise(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        UniverseType typ = UniverseType.byId(StringArgumentType.getString(c, "typ"));
        ServerLevel ziel = typ == null || !typ.randomTarget() ? null : p.server.getLevel(typ.dimension());
        if (ziel == null) return fehler(c, "typ");
        UniverseId id = Multiverse.random(p.getRandom(), java.util.List.of(typ));
        BlockPos platz = typ.einzigartig() ? RiftTravel.landeplatzEinzigartig(ziel, id, p)
                : RiftTravel.findSafe(ziel, new BlockPos(Multiverse.cellCenter(id.cellX()), 100, Multiverse.cellCenter(id.cellZ())), 32, false);
        RiftTravel.teleport(p, ziel, Vec3.atBottomCenterOf(platz), p.getYRot());
        c.getSource().sendSuccess(() -> Component.translatable("meldung.riftverse.reise", id.label(), typ.displayName()).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static UniverseId hier(CommandContext<CommandSourceStack> c) {
        return Multiverse.at(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()));
    }

    private static int ereignis(CommandContext<CommandSourceStack> c, Himmelsereignis e) {
        UniverseId id = hier(c);
        if (id == null || !e.gibtEs(id)) return fehler(c, "kein_himmel");
        ServerLevel l = c.getSource().getLevel();
        long zeit = Himmelsereignis.zeit(l), ziel = e.naechstes(id, zeit);
        if (ziel < 0) return fehler(c, "kein_himmel");
        ServerLevel oben = l.getServer().overworld();
        long verschoben = SpiegelZeit.verschieben(l.dimensionType().effectsLocation(), 0);
        oben.setDayTime(ziel - verschoben - 60);
        c.getSource().sendSuccess(() -> Component.translatable("meldung.riftverse.himmel." + e.name().toLowerCase(java.util.Locale.ROOT) + ".bald")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> c) {
        UniverseId id = hier(c);
        Himmelsbild b = id == null ? null : Himmelsbild.von(id);
        if (b == null) return fehler(c, "kein_himmel");
        long z = Himmelsereignis.zeit(c.getSource().getLevel());
        long f = Himmelsereignis.FINSTERNIS.naechstes(id, z), s = Himmelsereignis.STERNSCHNUPPEN.naechstes(id, z);
        c.getSource().sendSuccess(() -> Component.translatable("meldung.riftverse.himmel.info", id.label(), b.monde().size(), b.planeten().size(), b.sterne().bilder(),
                f < 0 ? "–" : String.valueOf((f - z) / 24000), s < 0 ? "–" : String.valueOf((s - z) / 24000)), false);
        return 1;
    }

    private static int wuerfel(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        UniverseId id = hier(c);
        BlockPos w = id == null || id.type() != UniverseType.WEISSE_EBENE ? null : WeissesHerz.naechster(p.serverLevel(), id, p.position());
        if (w == null) return fehler(c, "kein_wuerfel");
        RiftTravel.teleport(p, p.serverLevel(), new Vec3(w.getX() + 0.5, WeisseEbene.BODEN + 1, w.getZ() + 60.5), 180);
        c.getSource().sendSuccess(() -> Component.translatable("meldung.riftverse.weiss.wuerfel").withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int fehler(CommandContext<CommandSourceStack> c, String was) {
        c.getSource().sendFailure(Component.translatable("meldung.riftverse.himmel.fehler." + was));
        return 0;
    }
}
