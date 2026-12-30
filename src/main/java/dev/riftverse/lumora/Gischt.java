package dev.riftverse.lumora;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Gischt (M12-05): unsichtbarer Block am Ende eines Wasserfalls, in dem das Fallwasser zu Sprühnebel zerstäubt. Er
 * sprüht Nebel und Tropfen, rauscht und zeigt manchmal einen kleinen Regenbogen. Die Welt setzt ihn als Wolke aus
 * mehreren Blöcken, damit die Gischt aus jeder Richtung gut aussieht.
 */
public class Gischt extends Block {
    public static final MapCodec<Gischt> CODEC = simpleCodec(Gischt::new);

    public Gischt(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /** Kein Wasser darf hineinfließen, sonst stürzt echtes Wasser in den Dschungel. */
    @Override
    protected boolean canBeReplaced(BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return false;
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
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        for (int i = 0; i < 3; i++) {
            level.addParticle(ParticleTypes.CLOUD, x + (r.nextDouble() - 0.5) * 3, y + (r.nextDouble() - 0.5) * 2, z + (r.nextDouble() - 0.5) * 3,
                    (r.nextDouble() - 0.5) * 0.12, r.nextDouble() * 0.03, (r.nextDouble() - 0.5) * 0.12);
        }
        if (r.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.FALLING_WATER, x + (r.nextDouble() - 0.5) * 4, y, z + (r.nextDouble() - 0.5) * 4, 0, 0, 0);
            level.addParticle(ParticleTypes.SPLASH, x + (r.nextDouble() - 0.5) * 2, y, z + (r.nextDouble() - 0.5) * 2, 0, 0.1, 0);
        }
        // Regenbogen: ein Bogen aus sieben Farben, schräg durch die Gischt
        if (r.nextInt(40) == 0) {
            double winkel = r.nextDouble() * Math.PI * 2, rad = 2.5 + r.nextDouble() * 1.5;
            for (int b = 0; b < 7; b++) {
                DustParticleOptions farbe = new DustParticleOptions(LumoraVerhalten.regenbogen(b / 7f), 1.2f);
                for (int k = 0; k <= 8; k++) {
                    double t = Math.PI * k / 8, rr = rad + b * 0.18;
                    level.addParticle(farbe, x + Math.cos(winkel) * Math.cos(t) * rr, y + Math.sin(t) * rr * 0.8,
                            z + Math.sin(winkel) * Math.cos(t) * rr, 0, 0, 0);
                }
            }
        }
        if (r.nextInt(10) == 0) {
            level.playLocalSound(x, y, z, SoundEvents.WATER_AMBIENT, SoundSource.AMBIENT, 1.2f, 0.6f + r.nextFloat() * 0.3f, false);
        }
    }
}
