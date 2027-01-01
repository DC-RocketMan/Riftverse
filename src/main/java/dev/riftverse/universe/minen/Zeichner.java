package dev.riftverse.universe.minen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Zeichnet ein Bauwerk in einen Chunk (Meilenstein 13a). Ein Bauwerk hat eigene Koordinaten: x nach vorne, z nach
 * rechts, y nach oben, dazu eine Drehung in Vierteln. Jeder Chunk zeichnet das ganze Bauwerk und behält nur seinen Teil;
 * so passen die Teile an Chunkgrenzen immer zusammen.
 */
final class Zeichner {
    final ChunkAccess chunk;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final int minX, minZ, unten, oben;
    /** Ursprung in der Welt und Drehung (0: x zeigt nach Osten, 1: Süden, 2: Westen, 3: Norden). */
    private int ox, oy, oz, dreh;

    Zeichner(ChunkAccess chunk) {
        this.chunk = chunk;
        ChunkPos cp = chunk.getPos();
        this.minX = cp.getMinBlockX();
        this.minZ = cp.getMinBlockZ();
        this.unten = chunk.getMinBuildHeight();
        this.oben = unten + chunk.getHeight();
    }

    Zeichner bei(int x, int y, int z, int dreh) {
        ox = x;
        oy = y;
        oz = z;
        this.dreh = dreh & 3;
        return this;
    }

    /** Berührt der Kreis um (x, z) diesen Chunk? */
    boolean trifft(int x, int z, int r) {
        return x + r >= minX && x - r <= minX + 15 && z + r >= minZ && z - r <= minZ + 15;
    }

    int weltX(int x, int z) {
        return ox + switch (dreh) {
            case 0 -> x;
            case 1 -> -z;
            case 2 -> -x;
            default -> z;
        };
    }

    int weltZ(int x, int z) {
        return oz + switch (dreh) {
            case 0 -> z;
            case 1 -> x;
            case 2 -> -z;
            default -> -x;
        };
    }

    int weltY(int y) {
        return oy + y;
    }

    boolean drin(int x, int z) {
        int wx = weltX(x, z), wz = weltZ(x, z);
        return wx >= minX && wx <= minX + 15 && wz >= minZ && wz <= minZ + 15;
    }

    // ------------------------------------------------------------------ Blöcke

    void set(int x, int y, int z, BlockState s) {
        int wx = weltX(x, z), wz = weltZ(x, z), wy = oy + y;
        if (wx < minX || wx > minX + 15 || wz < minZ || wz > minZ + 15 || wy <= unten || wy >= oben) return;
        BlockState alt = chunk.setBlockState(pos.set(wx, wy, wz), s, false);
        if (s.hasBlockEntity() && s.getBlock() instanceof EntityBlock eb) {
            // Kisten bekommen ihre Beute, Lesepulte ihr Buch gleich hier; später darf der Generator keine Blöcke mehr setzen
            BlockEntity be = eb.newBlockEntity(pos.immutable(), s);
            if (be != null) {
                dev.riftverse.minen.MinenNotizen.einrichten(be, MinenGelaende.hash(wx * 31L + wy, wz, 0x4B49L));
                chunk.setBlockEntity(be);
            }
        } else if (alt != null && alt.hasBlockEntity()) {
            chunk.removeBlockEntity(pos);
        }
        if (nachbarn(s)) chunk.markPosForPostprocessing(pos.set(wx, wy, wz));
    }

    /** Lesepult mit einer bestimmten Notiz. */
    void pult(int x, int y, int z, int r, int notiz) {
        BlockState s = Blocks.LECTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LecternBlock.HAS_BOOK, true)
                .setValue(HorizontalDirectionalBlock.FACING, richtung(r));
        set(x, y, z, s);
        int wx = weltX(x, z), wz = weltZ(x, z), wy = oy + y;
        if (!drin(x, z) || !(s.getBlock() instanceof EntityBlock eb)) return;
        BlockEntity be = eb.newBlockEntity(new BlockPos(wx, wy, wz), s);
        if (be == null) return;
        dev.riftverse.minen.MinenNotizen.legen(be, notiz);
        chunk.setBlockEntity(be);
    }

    void set(int x, int y, int z, Block b) {
        set(x, y, z, b.defaultBlockState());
    }

    /** Nur wo noch Luft ist. */
    void dazu(int x, int y, int z, BlockState s) {
        if (luft(x, y, z)) set(x, y, z, s);
    }

    void dazu(int x, int y, int z, Block b) {
        dazu(x, y, z, b.defaultBlockState());
    }

    BlockState hole(int x, int y, int z) {
        int wy = oy + y;
        if (!drin(x, z) || wy < unten || wy >= oben) return Blocks.AIR.defaultBlockState();
        return chunk.getBlockState(pos.set(weltX(x, z), wy, weltZ(x, z)));
    }

    boolean luft(int x, int y, int z) {
        return hole(x, y, z).isAir();
    }

    /** Blöcke, deren Form von den Nachbarn abhängt (Gitter, Zäune, Treppen): Minecraft rechnet sie beim Fertigstellen nach. */
    private static boolean nachbarn(BlockState s) {
        Block b = s.getBlock();
        return b == dev.riftverse.registry.ModMinen.ROSTGITTER.get() || b == Blocks.IRON_BARS || b == Blocks.SPRUCE_FENCE || b == Blocks.DARK_OAK_FENCE
                || b == Blocks.BRICK_WALL || b == Blocks.GLASS_PANE;
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                if (!drin(x, z)) continue;
                for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) set(x, y, z, s);
            }
        }
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        box(x0, y0, z0, x1, y1, z1, b.defaultBlockState());
    }

    void leer(int x0, int y0, int z0, int x1, int y1, int z1) {
        box(x0, y0, z0, x1, y1, z1, Blocks.AIR);
    }

    /** Kasten nur als Hülle. */
    void huelle(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        box(x0, y0, z0, x1, y0, z1, s);
        box(x0, y1, z0, x1, y1, z1, s);
        box(x0, y0, z0, x0, y1, z1, s);
        box(x1, y0, z0, x1, y1, z1, s);
        box(x0, y0, z0, x1, y1, z0, s);
        box(x0, y0, z1, x1, y1, z1, s);
    }

    /** Vier Wände ohne Boden und Decke. */
    void waende(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        box(x0, y0, z0, x0, y1, z1, s);
        box(x1, y0, z0, x1, y1, z1, s);
        box(x0, y0, z0, x1, y1, z0, s);
        box(x0, y0, z1, x1, y1, z1, s);
    }

    /** Linie im Raum, einen Block dick; Säulenblöcke legen sich in die Hauptrichtung. */
    void linie(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        int n = Math.max(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)), Math.abs(z1 - z0));
        int ax = Math.abs(x1 - x0), ay = Math.abs(y1 - y0), az = Math.abs(z1 - z0);
        BlockState s = b instanceof RotatedPillarBlock ? saeule(b, ay >= ax && ay >= az ? 1 : ax >= az ? 0 : 2) : b.defaultBlockState();
        for (int i = 0; i <= n; i++) {
            double t = n == 0 ? 0 : (double) i / n;
            set((int) Math.round(x0 + (x1 - x0) * t), (int) Math.round(y0 + (y1 - y0) * t), (int) Math.round(z0 + (z1 - z0) * t), s);
        }
    }

    /** Stahlseil zwischen zwei Punkten, hängt je nach Länge etwas durch. */
    void seil(int x0, int y0, int z0, int x1, int y1, int z1) {
        double l = Math.hypot(Math.hypot(x1 - x0, y1 - y0), z1 - z0);
        seil(x0, y0, z0, x1, y1, z1, (float) (l * 0.025));
    }

    void seil(int x0, int y0, int z0, int x1, int y1, int z1, float hang) {
        if (!drin(x0, z0) || oy + y0 <= unten || oy + y0 >= oben) return;
        dev.riftverse.minen.Seilrolle.spannen(chunk, new BlockPos(weltX(x0, z0), oy + y0, weltZ(x0, z0)), weltX(x1, z1) - weltX(x0, z0), y1 - y0,
                weltZ(x1, z1) - weltZ(x0, z0), hang);
    }

    /** Senkrechte Scheibe (Rad) in der Ebene quer zu z: Ring mit Speichen. */
    void rad(int x, int y, int z, double r, BlockState ring, BlockState speiche, int speichen) {
        int n = (int) Math.ceil(r);
        for (int dx = -n; dx <= n; dx++) {
            for (int dy = -n; dy <= n; dy++) {
                double d = Math.hypot(dx, dy);
                if (d <= r + 0.3 && d > r - 0.9) set(x + dx, y + dy, z, ring);
            }
        }
        for (int k = 0; k < speichen; k++) {
            double w = Math.PI * 2 * k / speichen;
            for (double s = 0; s < r - 0.8; s += 0.5) set(x + (int) Math.round(Math.cos(w) * s), y + (int) Math.round(Math.sin(w) * s), z, speiche);
        }
    }

    // ------------------------------------------------------------------ Zustände in Bauwerks-Richtung

    /** Richtung im Bauwerk: 0 vorne (+x), 1 rechts (+z), 2 hinten, 3 links. */
    Direction richtung(int r) {
        return switch ((r + dreh) & 3) {
            case 0 -> Direction.EAST;
            case 1 -> Direction.SOUTH;
            case 2 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    /** Achse im Bauwerk: 0 längs (x), 1 senkrecht, 2 quer (z). */
    private Direction.Axis achse(int a) {
        if (a == 1) return Direction.Axis.Y;
        return (a == 0) == (dreh % 2 == 0) ? Direction.Axis.X : Direction.Axis.Z;
    }

    BlockState saeule(Block b, int a) {
        return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, achse(a));
    }

    BlockState kette(int a) {
        return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, achse(a));
    }

    BlockState treppe(Block b, int r) {
        return b.defaultBlockState().setValue(StairBlock.FACING, richtung(r));
    }

    BlockState treppeKopf(Block b, int r) {
        return treppe(b, r).setValue(StairBlock.HALF, Half.TOP);
    }

    BlockState stufe(Block b, boolean obenauf) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, obenauf ? SlabType.TOP : SlabType.BOTTOM);
    }

    BlockState waag(Block b, int r) {
        if (b == dev.riftverse.registry.ModMinen.FLUTLICHT.get()) return an(b, r);   // kennt alle sechs Richtungen
        return b.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, richtung(r));
    }

    /** Leiter an der Wand hinter ihr; r zeigt von der Wand weg. */
    BlockState leiter(int r) {
        return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, richtung(r));
    }

    /** Türhälfte quer zur Laufrichtung. */
    BlockState tuer(BlockState b, boolean oben) {
        return b.setValue(DoorBlock.FACING, richtung(0)).setValue(DoorBlock.HALF, oben ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
    }

    /** Lampe, Uhr, Zettel: r zeigt von der Wand weg, 4 steht auf dem Boden, 5 hängt an der Decke. */
    BlockState an(Block b, int r) {
        return b.defaultBlockState().setValue(DirectionalBlock.FACING, r == 4 ? Direction.UP : r == 5 ? Direction.DOWN : richtung(r));
    }
}
