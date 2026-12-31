package dev.riftverse.minen;

import dev.riftverse.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Flutlicht (M13-16): Mit Strom und bei Dunkelheit wirft es einen sichtbaren Kegel schräg nach unten. Wo er auftrifft und
 * auf halbem Weg setzt es unsichtbare Lichtblöcke, damit der Boden wirklich hell wird; beim Ausgehen verschwinden sie.
 */
public class Flutlicht extends StromLicht implements EntityBlock {
    /** So weit reicht der Kegel. */
    public static final int WEITE = 26;
    /** Neigung nach unten (Blöcke je Block nach vorne). */
    public static final double NEIGUNG = 0.55;

    public Flutlicht(Properties p) {
        super(Art.FLUTLICHT, p);
    }

    /** Richtung des Strahls, Länge 1. */
    public static Vec3 strahl(BlockState s) {
        Direction f = s.getValue(DirectionalBlock.FACING);
        Vec3 v = Vec3.atLowerCornerOf(f.getNormal());
        return f.getAxis().isVertical() ? v : v.add(0, -NEIGUNG, 0).normalize();
    }

    /** Letzte freie Stelle auf dem Strahl vor dem ersten festen Block. */
    public static double reichweite(Level level, BlockPos pos, BlockState s) {
        Vec3 r = strahl(s), m = Vec3.atCenterOf(pos);
        for (double d = 1.5; d < WEITE; d += 0.5) {
            BlockPos p = BlockPos.containing(m.add(r.scale(d)));
            if (!level.isLoaded(p)) return d;
            BlockState b = level.getBlockState(p);
            if (!b.isAir() && !b.is(Blocks.LIGHT) && b.isSolid()) return d - 0.8;
        }
        return WEITE;
    }

    private static void lichtFlecken(Level level, BlockPos pos, BlockState s, boolean an) {
        double weit = reichweite(level, pos, s);
        Vec3 r = strahl(s), m = Vec3.atCenterOf(pos);
        for (double d : new double[]{weit, weit * 0.55}) {
            if (d < 3) continue;
            BlockPos p = BlockPos.containing(m.add(r.scale(d)));
            if (!level.isLoaded(p)) continue;
            BlockState b = level.getBlockState(p);
            if (an && b.isAir()) level.setBlock(p, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15), Block.UPDATE_CLIENTS);
            else if (!an && b.is(Blocks.LIGHT)) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void onPlace(BlockState s, Level level, BlockPos pos, BlockState alt, boolean schub) {
        super.onPlace(s, level, pos, alt, schub);
        if (level.isClientSide) return;
        boolean war = alt.is(this) && alt.getValue(AN), ist = s.getValue(AN);
        if (war != ist) lichtFlecken(level, pos, s, ist);
    }

    @Override
    protected void onRemove(BlockState s, Level level, BlockPos pos, BlockState neu, boolean schub) {
        if (!level.isClientSide && s.getValue(AN) && !neu.is(this)) lichtFlecken(level, pos, s, false);
        super.onRemove(s, level, pos, neu, schub);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new Kegel(pos, s);
    }

    /** Nur da, damit der Client den Kegel zeichnet; die Länge merkt er sich eine Sekunde lang. */
    public static class Kegel extends BlockEntity {
        private double weit = -1;
        private long wann;

        public Kegel(BlockPos pos, BlockState s) {
            super(ModBlockEntities.FLUTLICHT.get(), pos, s);
        }

        public double weit() {
            long t = level == null ? 0 : level.getGameTime();
            if (weit < 0 || t - wann > 40 || t < wann) {
                weit = level == null ? 0 : reichweite(level, getBlockPos(), getBlockState());
                wann = t;
            }
            return weit;
        }
    }
}
