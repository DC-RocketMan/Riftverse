package dev.riftverse.tech;

import dev.riftverse.energy.ItemEnergy;
import dev.riftverse.energy.VoltageTier;
import dev.riftverse.registry.ModBlockEntities;
import dev.riftverse.registry.ModWeite;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.wueste.Sandsturm;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Solarpanel (M14-30, siehe {@link Solarart}): liefert am Tag unter freiem Himmel Strom, ohne Brennstoff. Regen lässt nur ein
 * Viertel übrig, nachts und im Sandsturm kommt nichts.
 */
public class SolarpanelBlockEntity extends GeneratorBlockEntity {
    public static final int STATUS_OK = 0, STATUS_KEIN_HIMMEL = 1, STATUS_DUNKEL = 2;

    private final Solarart art;
    private int jetzt, status;

    public SolarpanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLARPANEL.get(), pos, state, art(state).puffer(), 1);
        this.art = art(state);
    }

    private static Solarart art(BlockState state) {
        for (Solarart a : Solarart.values()) if (state.is(ModWeite.SOLAR.get(a).get())) return a;
        return Solarart.PANEL;
    }

    /** Was dieses Panel an dieser Stelle gerade liefert. */
    public static int leistung(Level level, BlockPos oben, Solarart art) {
        if (!level.canSeeSky(oben) || level.getSkyDarken() >= 4) return 0;
        boolean wueste = level.dimension() == UniverseType.DOPPELSONNEN_WUESTE.dimension();
        if (wueste && Sandsturm.staerke(level, oben.getX(), oben.getZ()) > 0.5f) return 0;
        int out = art == Solarart.SONNENGLAS && wueste ? art.leistung * 2 : art.leistung;
        return level.isRaining() ? out / 4 : out;
    }

    @Override
    protected boolean generate() {
        if (level == null) return false;
        BlockPos oben = worldPosition.above();
        int out = leistung(level, oben, art);
        status = out > 0 ? STATUS_OK : level.canSeeSky(oben) ? STATUS_DUNKEL : STATUS_KEIN_HIMMEL;
        jetzt = out;
        if (out <= 0 || energy.isFull()) return false;
        energy.add(out);
        setChanged();
        return true;
    }

    @Override
    public int outputPerTick() {
        return art == Solarart.SONNENGLAS ? art.leistung * 2 : art.leistung;
    }

    @Override
    protected int currentOutput() {
        return jetzt;
    }

    @Override
    protected int status() {
        return status;
    }

    @Override
    public VoltageTier tier() {
        return VoltageTier.forPacket(outputPerTick());
    }

    @Override
    public int batterySlot() {
        return 0;
    }

    @Override
    protected boolean isItemValid(int slot, ItemStack stack) {
        return ItemEnergy.of(stack) != null;
    }

    /** Balken = wie viel Sonne gerade ankommt. */
    @Override
    protected int work() {
        return jetzt;
    }

    @Override
    protected int workMax() {
        return Math.max(1, level != null && level.dimension() == UniverseType.DOPPELSONNEN_WUESTE.dimension() ? outputPerTick() : art.leistung);
    }

    @Override
    public String barLabelKey() {
        return "gui.riftverse.sonnenlicht";
    }

    @Override
    public List<Component> barTooltip(int work, int workMax, int output, int status) {
        if (status == STATUS_KEIN_HIMMEL) return List.of(Component.translatable("tooltip.riftverse.solar_kein_himmel"));
        if (status == STATUS_DUNKEL) return List.of(Component.translatable("tooltip.riftverse.solar_dunkel"));
        return List.of(Component.translatable("tooltip.riftverse.output", output), Component.translatable("tooltip.riftverse.solar_wetter"));
    }
}
