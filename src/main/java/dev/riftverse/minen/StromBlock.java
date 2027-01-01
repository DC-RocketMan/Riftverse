package dev.riftverse.minen;

import net.minecraft.world.level.block.state.BlockState;

/** Ein Block, der auf den Strom seiner Grube hört (M13-16). */
public interface StromBlock {
    /**
     * Zustand dieses Blocks mit oder ohne Strom.
     *
     * @param nacht ob es draußen dunkel ist (Flutlichter brennen nur dann)
     */
    BlockState mitStrom(BlockState state, boolean strom, boolean nacht);

    /** Reihenfolge der Welle ist der Abstand; manche Blöcke schalten auch bei Einbruch der Nacht um. */
    default boolean folgtDerNacht() {
        return false;
    }
}
