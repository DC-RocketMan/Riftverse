package dev.riftverse.weiss;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Ein Stück der schwarzen Würfel (M14-09). Fällt die Mitte eines echten Würfels, verstummt sein Herzschlag. */
public class SchwarzerWuerfel extends Block {
    public SchwarzerWuerfel(Properties p) {
        super(p);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState neu, boolean geschoben) {
        super.onRemove(state, level, pos, neu, geschoben);
        if (level instanceof ServerLevel s && !neu.is(this)) WeissesHerz.abgebaut(s, pos);
    }
}
