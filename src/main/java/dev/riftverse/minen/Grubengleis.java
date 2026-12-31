package dev.riftverse.minen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Grubengleis (M13-11): ein Antriebsgleis, das am Strom der Grube hängt statt an Redstone. Ohne Strom bremst es, mit
 * Strom schiebt es Loren an. Außerhalb der Minen verhält es sich wie ein Antriebsgleis.
 */
public class Grubengleis extends PoweredRailBlock implements StromBlock {
    public Grubengleis(Properties p) {
        super(p, true);
    }

    @Override
    public BlockState mitStrom(BlockState s, boolean strom, boolean nacht) {
        return s.setValue(POWERED, strom);
    }

    @Override
    protected void updateState(BlockState s, Level level, BlockPos pos, Block nachbar) {
        if (!MinenStrom.istMine(level)) {
            super.updateState(s, level, pos, nachbar);
            return;
        }
        boolean an = MinenStrom.an(level, pos);
        if (s.getValue(POWERED) != an) level.setBlock(pos, s.setValue(POWERED, an), Block.UPDATE_CLIENTS);
    }
}
