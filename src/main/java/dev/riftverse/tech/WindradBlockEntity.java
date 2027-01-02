package dev.riftverse.tech;

import dev.riftverse.energy.ItemEnergy;
import dev.riftverse.energy.VoltageTier;
import dev.riftverse.klippen.Klippenwetter;
import dev.riftverse.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Windrad nach dem Vorbild von IndustrialCraft 2 (Meilenstein 14d-1): läuft Tag und Nacht in jeder Welt, je höher, desto
 * besser, und bei Sturm am meisten. Der Rotor braucht vor sich fünf mal fünf freie Blöcke; zwei Windräder dicht
 * hintereinander nehmen sich also den Wind.
 */
public class WindradBlockEntity extends GeneratorBlockEntity {
    public static final int STATUS_OK = 0, STATUS_KEIN_PLATZ = 1, STATUS_ZU_TIEF = 2;
    /** FE/t bei vollem Sturm in {@link #HOCH} Blöcken Höhe. */
    public static final int SPITZE = 36, TIEF = 40, HOCH = 220;

    private int jetzt, status, pruefen;
    private boolean frei;

    public WindradBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WINDRAD.get(), pos, state, 8_000, 1);
    }

    /** Anteil der Höhe an der Leistung, 0 bis 1. */
    public static double hoehe(int y) {
        return Mth.clamp((y - TIEF) / (double) (HOCH - TIEF), 0, 1);
    }

    /** Was ein Windrad hier gerade liefert, wenn der Rotor frei ist. */
    public static int leistung(Level level, int y) {
        return (int) Math.round(SPITZE * hoehe(y) * Klippenwetter.wind(level));
    }

    /** Ist vor dem Block Platz für den Rotor? Gras und Laub zählen nicht als Platz. */
    public static boolean frei(Level level, BlockPos pos, Direction vorn) {
        Direction quer = vorn.getClockWise();
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
            BlockPos p = pos.relative(vorn).relative(quer, a).above(b);
            if (!level.getBlockState(p).isAir()) return false;
        }
        return true;
    }

    @Override
    protected boolean generate() {
        if (level == null) return false;
        if (--pruefen <= 0) {
            pruefen = 40;
            frei = frei(level, worldPosition, getBlockState().getValue(TechBlock.FACING));
        }
        int out = frei ? leistung(level, worldPosition.getY()) : 0;
        status = !frei ? STATUS_KEIN_PLATZ : out <= 0 ? STATUS_ZU_TIEF : STATUS_OK;
        jetzt = out;
        if (out <= 0 || energy.isFull()) return false;
        energy.add(out);
        setChanged();
        return true;
    }

    @Override
    public int outputPerTick() {
        return SPITZE;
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

    @Override
    protected int work() {
        return jetzt;
    }

    @Override
    protected int workMax() {
        return SPITZE;
    }

    @Override
    public String barLabelKey() {
        return "gui.riftverse.wind";
    }

    @Override
    public List<Component> barTooltip(int work, int workMax, int output, int status) {
        if (status == STATUS_KEIN_PLATZ) return List.of(Component.translatable("tooltip.riftverse.windrad_kein_platz"));
        if (status == STATUS_ZU_TIEF) return List.of(Component.translatable("tooltip.riftverse.windrad_zu_tief"));
        return List.of(Component.translatable("tooltip.riftverse.output", output), Component.translatable("tooltip.riftverse.windrad_hoehe"));
    }
}
