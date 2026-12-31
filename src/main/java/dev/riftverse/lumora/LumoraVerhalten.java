package dev.riftverse.lumora;

import dev.riftverse.dorf.LeuchtLogik;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Was die Lumora-Pflanzen Besonderes tun (Entscheidungen P01 bis P36 und M12-13): Partikel, Geräusche, Dornen,
 * Tau und Sporen. Die Blockklassen rufen nur noch hier an, damit jede Art an einer Stelle beschrieben ist.
 */
public final class LumoraVerhalten {
    private LumoraVerhalten() {
    }

    /**
     * Wie sehr es Nacht ist: 0 am Tag, 1 in der Nacht, dazwischen weich. Rechnet mit der Uhrzeit der Welt, weil
     * {@code Level.isNight()} und {@code getSkyDarken()} beim Spieler (Client) nicht mitlaufen.
     */
    public static float nachtStaerke(Level level) {
        long t = Math.floorMod(level.getDayTime(), 24000L);
        if (t < 12000 || t >= 23800) return 0;
        if (t < 13500) return (t - 12000) / 1500f;
        return t > 22800 ? (23800 - t) / 1000f : 1;
    }

    /** Ist es Nacht? Gilt auf Server und Client. */
    public static boolean istNacht(Level level) {
        return nachtStaerke(level) > 0.5f;
    }

    /**
     * Ist heute Sporennacht (M12b-20)? Aus je sechs Nächten trifft es eine, welche, steht durch die Tageszahl fest. So wissen
     * Server und Spieler es ohne Absprache. Gilt nur in Lumora und nur, solange es dunkel ist.
     */
    public static boolean sporennacht(Level level) {
        return level.dimension() == dev.riftverse.universe.UniverseType.LUMORA.dimension() && istNacht(level)
                && sporentag(Math.floorDiv(level.getDayTime(), 24000L));
    }

    public static boolean sporentag(long tag) {
        long block = Math.floorDiv(tag, 6L), h = (block * 0x9E3779B97F4A7C15L) ^ 0x53504F52454EL;
        h ^= h >>> 29;
        return Math.floorMod(tag, 6L) == Math.floorMod(h, 6L);
    }

    public static Vector3f farbe(int rgb) {
        return new Vector3f(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f);
    }

    /** Regenbogenfarbe 0 bis 1. */
    public static Vector3f regenbogen(float t) {
        int rgb = Mth.hsvToRgb(t - (float) Math.floor(t), 0.75f, 1.0f);
        return farbe(rgb);
    }

    /** Partikel der Art (Client). Leuchtpartikel kommen wie in Bridge's Inn aus {@link LeuchtLogik#partikel}. */
    public static void partikel(LumoraArt art, BlockState state, Level level, BlockPos pos, RandomSource r) {
        LeuchtLogik.partikel(state, level, pos, r, art.farbe, art.hoehe);
        if (state.getValue(LeuchtLogik.LEUCHTET) && sporennacht(level)) {
            // Sporennacht: Die Pflanzen sprühen, die Funken steigen hoch auf
            for (int i = 0; i < 2; i++) level.addParticle(new DustParticleOptions(farbe(art.farbe), 1.0f), pos.getX() + r.nextDouble(),
                    pos.getY() + art.hoehe * r.nextDouble() + 0.2, pos.getZ() + r.nextDouble(), 0, 0.12, 0);
            if (r.nextInt(6) == 0) level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + art.hoehe, pos.getZ() + 0.5, 0, 0.05, 0);
        }
        boolean nacht = state.getValue(LeuchtLogik.LEUCHTET) || state.getValue(LeuchtLogik.ANGEREGT);
        double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
        switch (art) {
            // P33: weiße Samen schweben auf wie Pusteblumen, auch am Tag
            case SCHWEBSAMEN -> {
                if (r.nextInt(3) == 0) level.addParticle(ParticleTypes.END_ROD, x + (r.nextDouble() - 0.5) * 0.4,
                        y + 0.6, z + (r.nextDouble() - 0.5) * 0.4, (r.nextDouble() - 0.5) * 0.02, 0.035, (r.nextDouble() - 0.5) * 0.02);
            }
            // P21: Regenbogenfunkeln
            case KRISTALLROSE -> {
                if (r.nextInt(2) == 0) level.addParticle(new DustParticleOptions(regenbogen(r.nextFloat()), 0.7f),
                        x + (r.nextDouble() - 0.5) * 0.6, y + 0.3 + r.nextDouble() * 0.6, z + (r.nextDouble() - 0.5) * 0.6, 0, 0.01, 0);
            }
            // P20: Funken
            case FUNKENORCHIDEE -> {
                if (nacht && r.nextInt(3) == 0) level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y + 0.5, z,
                        (r.nextDouble() - 0.5) * 0.25, 0.08, (r.nextDouble() - 0.5) * 0.25);
            }
            // P35: Glühwürmchen fliegen in den Kelch
            case FANGKELCH -> {
                if (nacht && r.nextInt(4) == 0) {
                    double dx = (r.nextDouble() - 0.5) * 2.4, dy = 0.6 + r.nextDouble(), dz = (r.nextDouble() - 0.5) * 2.4;
                    level.addParticle(new DustParticleOptions(farbe(0xE8FF60), 0.6f), x + dx, y + dy, z + dz,
                            -dx * 0.05, -dy * 0.05, -dz * 0.05);
                }
            }
            // P34 und Tränenweide: Tropfen
            case LUFTKNOLLE -> {
                if (r.nextInt(3) == 0) level.addParticle(ParticleTypes.DRIPPING_WATER, x + (r.nextDouble() - 0.5) * 0.4,
                        y + 0.05, z + (r.nextDouble() - 0.5) * 0.4, 0, 0, 0);
            }
            case TRAENENRANKE -> {
                if (nacht && r.nextInt(5) == 0) level.addParticle(ParticleTypes.DRIPPING_WATER, x, y + 0.05, z, 0, 0, 0);
                if (nacht && r.nextInt(7) == 0) level.addParticle(new DustParticleOptions(farbe(art.farbe), 0.5f),
                        x, y, z, 0, -0.04, 0);
            }
            // P09: die Glocken pulsieren (Textur), dazu ab und zu ein magenta Schimmer
            case GLOCKENBUSCH -> {
                if (nacht && r.nextInt(6) == 0) level.addParticle(ParticleTypes.WITCH, x, y + 0.6, z, 0, 0.02, 0);
            }
            // P15/P31: Lichtpunkte an den Spitzen
            case LATERNENGRAS, LEUCHTSCHILF -> {
                if (nacht && r.nextInt(8) == 0) level.addParticle(ParticleTypes.END_ROD, x + (r.nextDouble() - 0.5) * 0.5,
                        y + art.hoehe, z + (r.nextDouble() - 0.5) * 0.5, 0, 0.01, 0);
            }
            default -> {
            }
        }
    }

    /** Berührung und Durchlaufen. */
    public static void beruehrt(LumoraArt art, BlockState state, Level level, BlockPos pos, Entity entity, Block block) {
        if (art == LumoraArt.DORNENLICHT && entity instanceof LivingEntity le && !level.isClientSide) {
            // P10: leichter Schaden, man bleibt etwas hängen (wie im Beerenstrauch)
            entity.makeStuckInBlock(state, new Vec3(0.8, 0.75, 0.8));
            if (entity.xOld != entity.getX() || entity.zOld != entity.getZ()) {
                le.hurt(level.damageSources().sweetBerryBush(), 1.0f);
            }
        }
        if (art == LumoraArt.SEUFZERBLUETE && !level.isClientSide && entity instanceof LivingEntity && !state.getValue(LeuchtLogik.ANGEREGT)) {
            // P19: seufzt leise, wenn man vorbeigeht
            level.playSound(null, pos, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.BLOCKS, 0.5f, 0.55f + level.random.nextFloat() * 0.1f);
        }
        LeuchtLogik.durchlaufen(state, level, pos, entity, block);
    }

    /** P22: Tauglocke mit Glasflasche anklicken gibt eine Wasserflasche. */
    public static ItemInteractionResult benutzt(LumoraArt art, ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (art == LumoraArt.TAUGLOCKE && stack.is(Items.GLASS_BOTTLE)) {
            level.playSound(player, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0f, 1.2f);
            if (!level.isClientSide) {
                ItemStack wasser = PotionContents.createItemStack(Items.POTION, Potions.WATER);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, wasser));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** P11: Federbusch bläst beim Abbauen eine Sporenwolke aus. */
    public static void abgebaut(LumoraArt art, Level level, BlockPos pos) {
        if (art == LumoraArt.FEDERBUSCH && level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 40, 0.6, 0.5, 0.6, 0.02);
            sl.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 30, 0.5, 0.5, 0.5, 0.05);
        }
    }
}
