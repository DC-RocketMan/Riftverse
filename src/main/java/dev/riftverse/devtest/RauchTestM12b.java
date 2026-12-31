package dev.riftverse.devtest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.riftverse.Riftverse;
import dev.riftverse.lumora.tier.Lumbok;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModLumora;
import dev.riftverse.universe.UniverseType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static dev.riftverse.devtest.RauchTest.check;

/**
 * Rauchtest für Meilenstein 12b (Tiere von Lumora): Modell- und Animationsdateien passen zum Code, die Tiere stehen in den
 * richtigen Biomen, und das Verhalten stimmt. Lumbok: Schlägt man einen, stürmt die ganze Herde los und trifft auch.
 */
final class RauchTestM12b {
    private static final List<Lumbok> herde = new ArrayList<>();
    private static Lumbok kalb;
    private static Husk gegner;
    private static int phase, serverTicks, schlagBei;

    private RauchTestM12b() {
    }

    static void aufbauen(MinecraftServer server, ServerLevel level, BlockPos base) {
        dateien("lumbok", "stehen", "gehen", "rennen", "fressen", "drohen", "stoss");

        var biome = server.registryAccess().registryOrThrow(Registries.BIOME);
        var wiese = biome.get(ResourceLocation.fromNamespaceAndPath("riftverse", "lumora_bluetenlichtungen"));
        check(wiese != null && wiese.getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream().anyMatch(s -> s.type == ModEntities.LUMBOK.get()),
                "12b: Lumboks leben auf den Blütenlichtungen");
        ServerLevel lumora = server.getLevel(UniverseType.LUMORA.dimension());
        check(lumora != null && lumora.dimensionType().ambientLight() > 0.05f, "12b: unter den schwebenden Bergen ist es nicht stockdunkel");

        // Gehege: 22 × 22 mit Glaswand
        for (int cx = base.getX() >> 4; cx <= (base.getX() + 22) >> 4; cx++) {
            for (int cz = base.getZ() >> 4; cz <= (base.getZ() + 22) >> 4; cz++) level.setChunkForced(cx, cz, true);
        }
        for (int x = 0; x < 22; x++) {
            for (int z = 0; z < 22; z++) {
                level.setBlock(base.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                if (x == 0 || z == 0 || x == 21 || z == 21) {
                    for (int y = 0; y < 3; y++) level.setBlock(base.offset(x, y, z), Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            Lumbok l = ModEntities.LUMBOK.get().create(level);
            l.moveTo(base.getX() + 4.5, base.getY(), base.getZ() + 4.5 + i * 5, 0, 0);
            l.setPersistenceRequired();
            level.addFreshEntity(l);
            herde.add(l);
        }
        kalb = ModEntities.LUMBOK.get().create(level);
        kalb.setBaby(true);
        kalb.moveTo(base.getX() + 3.5, base.getY(), base.getZ() + 17.5, 0, 0);
        level.addFreshEntity(kalb);
        check(kalb.getBbHeight() < herde.getFirst().getBbHeight(), "12b: Lumbok-Kälber sind kleiner");
        check(herde.getFirst().isFood(new ItemStack(ModLumora.LATERNENGRAS.get())), "12b: Lumboks fressen Laternengras");

        gegner = EntityType.HUSK.create(level);
        gegner.moveTo(base.getX() + 16.5, base.getY(), base.getZ() + 9.5, 0, 0);
        gegner.setNoAi(true);
        gegner.setPersistenceRequired();
        level.addFreshEntity(gegner);
    }

    static boolean fertig() {
        return phase == 3;
    }

    /**
     * Läuft jeden Server-Tick. Der Ablauf richtet sich nach dem Alter der Tiere, nicht nach der Tickzahl des Servers: In frisch
     * erzwungenen Chunks ticken Tiere je nach Rechner erst später los, und ein Schlag im Alter 0 löst keine Gegenwehr aus
     * (HurtByTargetGoal vergleicht den Zeitpunkt mit 0).
     */
    static void tick(ServerLevel level) {
        if (phase == 3 || herde.isEmpty()) return;
        serverTicks++;
        int alter = herde.stream().mapToInt(l -> l.tickCount).min().orElse(0);
        if (phase == 0 && alter >= 20) {
            Riftverse.LOGGER.info("RIFTVERSE-RAUCHTEST: 12b: Tiere sind nach {} Server-Ticks 20 Ticks alt", serverTicks);
            schlagen(level);
            schlagBei = alter;
            phase = 1;
        } else if (phase == 1 && alter >= schlagBei + 15) {
            herdePruefen();
            phase = 2;
        } else if (phase == 2 && (gegner.getHealth() < gegner.getMaxHealth() || alter >= schlagBei + 320)) {
            ergebnis();
            phase = 3;
        } else if (serverTicks > 2400) {
            check(false, "12b: die Tiere ticken nicht (Alter " + alter + " nach " + serverTicks + " Server-Ticks)");
            phase = 3;
        }
    }

    /** Die Tiere laufen schon: einen Lumbok schlagen. */
    private static void schlagen(ServerLevel level) {
        check(herde.stream().allMatch(l -> l.getTarget() == null), "12b: Lumboks sind friedlich, solange keiner schlägt");
        herde.getFirst().hurt(level.damageSources().mobAttack(gegner), 1);
    }

    /** Kurz danach: Die ganze Herde hat das Ziel, das Kalb nicht. */
    private static void herdePruefen() {
        long n = herde.stream().filter(l -> l.getTarget() == gegner).count();
        check(n == herde.size(), "12b: die ganze Herde stürmt los (" + n + " von " + herde.size() + ")");
    }

    private static void ergebnis() {
        check(gegner.isDeadOrDying() || gegner.getHealth() < gegner.getMaxHealth(),
                "12b: der Sturm trifft (Gegner hat noch " + gegner.getHealth() + " von " + gegner.getMaxHealth() + ")");
        check(kalb.isAlive() && herde.stream().allMatch(Lumbok::isAlive), "12b: die Herde lebt noch");
    }

    /** Modell, Texturen und Animationen liegen im Mod, und jede benutzte Animation gibt es. */
    private static void dateien(String tier, String... anims) {
        StringBuilder fehlt = new StringBuilder();
        for (String d : new String[]{"geo/entity/" + tier + ".geo.json", "textures/entity/" + tier + ".png", "textures/entity/" + tier + "_leuchten.png"}) {
            if (RauchTestM12b.class.getResource("/assets/riftverse/" + d) == null) fehlt.append(' ').append(d);
        }
        try (InputStream in = RauchTestM12b.class.getResourceAsStream("/assets/riftverse/animations/entity/" + tier + ".animation.json")) {
            JsonObject a = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations");
            for (String n : anims) if (!a.has(n)) fehlt.append(" Animation ").append(n);
        } catch (Exception e) {
            fehlt.append(" Animationen (").append(e).append(')');
        }
        check(fehlt.isEmpty(), "12b: " + tier + " hat Modell, Texturen und Animationen" + fehlt);
    }
}
