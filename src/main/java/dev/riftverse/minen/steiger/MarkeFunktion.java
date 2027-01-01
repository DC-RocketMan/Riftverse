package dev.riftverse.minen.steiger;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.riftverse.Riftverse;
import dev.riftverse.minen.ding.Marke;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** Beutefunktion {@code riftverse:marke}: gibt der Marke die nächste Nummer, die noch niemand gefunden hat. */
public class MarkeFunktion extends LootItemConditionalFunction {
    public static final MapCodec<MarkeFunktion> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, MarkeFunktion::new));
    public static final DeferredRegister<LootItemFunctionType<?>> FUNKTIONEN = DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, Riftverse.MODID);
    private static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<MarkeFunktion>> TYP = FUNKTIONEN.register("marke", () -> new LootItemFunctionType<>(CODEC));

    private MarkeFunktion(List<LootItemCondition> bedingungen) {
        super(bedingungen);
    }

    @Override
    public LootItemFunctionType<MarkeFunktion> getType() {
        return TYP.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext c) {
        SteigerStand s = SteigerStand.von(c.getLevel().getServer());
        int n = s == null ? 0 : s.marke(c.getRandom());
        return n == 0 ? ItemStack.EMPTY : Marke.stapel(n);
    }
}
