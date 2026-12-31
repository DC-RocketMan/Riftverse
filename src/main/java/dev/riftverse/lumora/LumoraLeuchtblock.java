package dev.riftverse.lumora;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Leuchtender Baustein von Pilzen und Bäumen mit Partikeln: Sporentürme stoßen nachts violette Sporenwolken aus
 * (P24), die Lamellen der Riesenschirmlinge glimmen (P23).
 */
public class LumoraLeuchtblock extends Block {
    public static final MapCodec<LumoraLeuchtblock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("farbe").forGetter(b -> b.farbe),
            Codec.BOOL.fieldOf("sporen").forGetter(b -> b.sporen),
            propertiesCodec()
    ).apply(i, LumoraLeuchtblock::new));

    private final int farbe;
    private final boolean sporen;

    public LumoraLeuchtblock(int farbe, boolean sporen, Properties properties) {
        super(properties);
        this.farbe = farbe;
        this.sporen = sporen;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        boolean nacht = LumoraVerhalten.istNacht(level);
        if (sporen && nacht && r.nextInt(2) == 0) {
            for (int i = 0; i < 3; i++) {
                level.addParticle(new DustParticleOptions(LumoraVerhalten.farbe(farbe), 1.5f), pos.getX() + r.nextDouble(),
                        pos.getY() + 1.05 + r.nextDouble() * 0.5, pos.getZ() + r.nextDouble(),
                        (r.nextDouble() - 0.5) * 0.05, 0.03, (r.nextDouble() - 0.5) * 0.05);
            }
            if (r.nextInt(4) == 0) level.addParticle(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 0, 0.1, 0);
        } else if (!sporen && r.nextInt(12) == 0) {
            level.addParticle(new DustParticleOptions(LumoraVerhalten.farbe(farbe), 0.6f), pos.getX() + r.nextDouble(),
                    pos.getY() - 0.05, pos.getZ() + r.nextDouble(), 0, -0.02, 0);
        }
    }
}
