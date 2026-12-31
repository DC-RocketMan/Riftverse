package dev.riftverse.lumora;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Glühwürmchenschwarm: unsichtbarer Block, über dem nachts Glühwürmchen tanzen, etwa in der Mitte des Hexenrings
 * (P26) und an den anderen Wunderorten. Tagsüber steigen nur ein paar Schimmer auf.
 */
public class Schwarm extends Block {
    public static final MapCodec<Schwarm> CODEC = simpleCodec(Schwarm::new);

    public Schwarm(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        boolean nacht = LumoraVerhalten.istNacht(level);
        int n = nacht ? 6 : (r.nextInt(4) == 0 ? 1 : 0);
        for (int i = 0; i < n; i++) {
            double w = r.nextDouble() * Math.PI * 2, rad = r.nextDouble() * 5;
            int farbe = r.nextInt(4) == 0 ? 0x80FFE0 : 0xE8FF70;
            level.addParticle(new DustParticleOptions(LumoraVerhalten.farbe(farbe), 0.9f), pos.getX() + 0.5 + Math.cos(w) * rad,
                    pos.getY() + r.nextDouble() * 4, pos.getZ() + 0.5 + Math.sin(w) * rad,
                    -Math.sin(w) * 0.05, (r.nextDouble() - 0.5) * 0.03, Math.cos(w) * 0.05);
        }
        if (nacht && r.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0, 0.03, 0);
        }
    }
}
