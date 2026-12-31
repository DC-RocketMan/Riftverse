package dev.riftverse.minen;

import com.mojang.serialization.MapCodec;
import dev.riftverse.registry.ModBlockEntities;
import dev.riftverse.registry.ModMinen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Seilrolle (M13-08, M13-10): Von ihr laufen Stahlseile zu anderen Stellen. Das Seil zeichnet der Client, es hängt etwas
 * durch. So sehen die Abspannungen von Bagger, Kränen und Fördertürmen und die Stromleitungen wie Seile aus.
 */
public class Seilrolle extends BaseEntityBlock {
    private static final VoxelShape FORM = box(4, 4, 4, 12, 12, 12);

    public Seilrolle(Properties p) {
        super(p);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(Seilrolle::new);
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return FORM;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new Rolle(pos, s);
    }

    /** Beim Erzeugen der Welt: Seil von {@code von} zum Punkt mit diesem Versatz; {@code hang} ist der Durchhang in Blöcken. */
    public static void spannen(ChunkAccess chunk, BlockPos von, int dx, int dy, int dz, float hang) {
        Rolle r = chunk.getBlockEntity(von) instanceof Rolle da ? da : null;
        if (r == null) {
            BlockState s = ModMinen.SEILROLLE.get().defaultBlockState();
            chunk.setBlockState(von, s, false);
            r = new Rolle(von.immutable(), s);
            chunk.setBlockEntity(r);
        }
        r.seile.add(new Seil(dx, dy, dz, hang));
    }

    /** Ein Seil mit Versatz zum Ziel. */
    public record Seil(int dx, int dy, int dz, float hang) {
    }

    public static class Rolle extends BlockEntity {
        private final List<Seil> seile = new ArrayList<>();

        public Rolle(BlockPos pos, BlockState s) {
            super(ModBlockEntities.SEILROLLE.get(), pos, s);
        }

        public List<Seil> seile() {
            return seile;
        }

        @Override
        protected void saveAdditional(CompoundTag t, HolderLookup.Provider reg) {
            super.saveAdditional(t, reg);
            int[] a = new int[seile.size() * 4];
            for (int i = 0; i < seile.size(); i++) {
                Seil s = seile.get(i);
                a[i * 4] = s.dx;
                a[i * 4 + 1] = s.dy;
                a[i * 4 + 2] = s.dz;
                a[i * 4 + 3] = Math.round(s.hang * 100);
            }
            t.putIntArray("Seile", a);
        }

        @Override
        protected void loadAdditional(CompoundTag t, HolderLookup.Provider reg) {
            super.loadAdditional(t, reg);
            seile.clear();
            int[] a = t.getIntArray("Seile");
            for (int i = 0; i + 3 < a.length; i += 4) seile.add(new Seil(a[i], a[i + 1], a[i + 2], a[i + 3] / 100f));
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
            return saveWithoutMetadata(reg);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
