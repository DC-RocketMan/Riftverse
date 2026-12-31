package dev.riftverse.lumora.ding;

import dev.riftverse.registry.ModDataComponents;
import dev.riftverse.registry.ModLumora;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Herbarium (M12b-19): Wer eine Lumora-Pflanze damit anklickt, trägt sie ein. Alle 36 geben einmal eine goldene Lumenlampe.
 * Die Sammlung steckt im Buch selbst, man kann sie also zusammen füllen oder verschenken.
 */
public class Herbarium extends Item {
    /** Merker in der Liste: Belohnung schon ausgegeben. */
    private static final String BELOHNT = "#belohnt";

    /**
     * Ein Eintrag.
     *
     * @param id     Name für Übersetzung und Speicherung
     * @param bild   Block, dessen Item im Buch gezeigt wird
     * @param bloecke alle Blöcke, die zu dieser Pflanze gehören
     */
    public record Eintrag(String id, Supplier<? extends Block> bild, List<Supplier<? extends Block>> bloecke) {
        boolean passt(BlockState s) {
            return bloecke.stream().anyMatch(b -> s.is(b.get()));
        }

        public Component name() {
            return Component.translatable("herbarium.riftverse." + id);
        }

        public Component fundort() {
            return Component.translatable("herbarium.riftverse." + id + ".ort");
        }
    }

    private static List<Eintrag> eintraege;

    /** Die 36 Pflanzen: sieben Bäume, zwei Riesenpilze und 27 kleinere. */
    public static List<Eintrag> eintraege() {
        if (eintraege != null) return eintraege;
        List<Eintrag> l = new ArrayList<>();
        l.add(baum("lumenbaum", ModLumora.LUMENLAUB, ModLumora.LUMENHOLZ, ModLumora.LUMENHOLZ_ADER));
        l.add(baum("schirmriese", ModLumora.SCHIRMLAUB_UNTERSEITE, ModLumora.SCHIRMHOLZ, ModLumora.SCHIRMLAUB));
        l.add(baum("wurzelturm", ModLumora.WURZELHOLZ_ADER, ModLumora.WURZELHOLZ));
        l.add(baum("traenenweide", ModLumora.TRAENENLAUB, ModLumora.WEIDENHOLZ));
        l.add(baum("spiralpalme", ModLumora.PALMWEDEL, ModLumora.PALMHOLZ));
        l.add(baum("hoehenbirke", ModLumora.HOEHENBIRKE_LAUB, ModLumora.HOEHENBIRKE_HOLZ));
        l.add(baum("riesenfarn", ModLumora.FARNWEDEL, ModLumora.RIESENFARN_STAMM));
        l.add(baum("riesenschirmling", ModLumora.SCHIRMLING_HUT, ModLumora.SCHIRMLING_LAMELLEN, ModLumora.SCHIRMLING_STIEL));
        l.add(baum("sporenturm", ModLumora.SPORENTURM_KAPPE, ModLumora.SPORENTURM_STIEL));
        ModLumora.PFLANZEN.forEach((name, block) -> {
            List<Supplier<? extends Block>> b = new ArrayList<>(List.of(block));
            switch (name) {
                case "perlenranke" -> b.add(ModLumora.PERLENRANKE_SPITZE);
                case "traenenranke" -> b.add(ModLumora.TRAENENRANKE_SPITZE);
                case "lichtliane" -> b.add(ModLumora.LICHTLIANE_SPITZE);
                default -> {
                }
            }
            l.add(new Eintrag(name, block, b));
        });
        return eintraege = List.copyOf(l);
    }

    @SafeVarargs
    private static Eintrag baum(String id, Supplier<? extends Block> bild, Supplier<? extends Block>... weitere) {
        List<Supplier<? extends Block>> b = new ArrayList<>(List.of(weitere));
        b.add(bild);
        return new Eintrag(id, bild, b);
    }

    public Herbarium(Properties p) {
        super(p);
    }

    public static List<String> gefunden(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.HERBARIUM.get(), List.of());
    }

    public static int anzahl(ItemStack stack) {
        List<String> g = gefunden(stack);
        return (int) eintraege().stream().filter(e -> g.contains(e.id())).count();
    }

    @Nullable
    public static Eintrag eintrag(BlockState s) {
        return eintraege().stream().filter(e -> e.passt(s)).findFirst().orElse(null);
    }

    /**
     * Trägt die Pflanze ein.
     *
     * @return der Eintrag, wenn er neu ist
     */
    @Nullable
    public static Eintrag eintragen(ItemStack stack, BlockState s) {
        Eintrag e = eintrag(s);
        if (e == null || gefunden(stack).contains(e.id())) return null;
        List<String> neu = new ArrayList<>(gefunden(stack));
        neu.add(e.id());
        stack.set(ModDataComponents.HERBARIUM.get(), List.copyOf(neu));
        return e;
    }

    /** Ist das Herbarium voll und die Lampe noch nicht ausgegeben? Merkt sich die Ausgabe. */
    public static boolean belohnen(ItemStack stack) {
        List<String> g = gefunden(stack);
        if (anzahl(stack) < eintraege().size() || g.contains(BELOHNT)) return false;
        List<String> neu = new ArrayList<>(g);
        neu.add(BELOHNT);
        stack.set(ModDataComponents.HERBARIUM.get(), List.copyOf(neu));
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Level level = c.getLevel();
        Player p = c.getPlayer();
        BlockState s = level.getBlockState(c.getClickedPos());
        Eintrag da = eintrag(s);
        if (da == null || p == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        Eintrag neu = eintragen(c.getItemInHand(), s);
        if (neu == null) {
            p.displayClientMessage(Component.translatable("herbarium.riftverse.schon", da.name()).withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        level.playSound(null, p.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 1, 1.2f);
        p.displayClientMessage(Component.translatable("herbarium.riftverse.neu", neu.name(), anzahl(c.getItemInHand()), eintraege().size())
                .withStyle(ChatFormatting.AQUA), true);
        if (belohnen(c.getItemInHand())) {
            p.getInventory().placeItemBackInInventory(new ItemStack(ModLumora.LUMENLAMPE_GOLD.get()));
            level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1);
            p.sendSystemMessage(Component.translatable("herbarium.riftverse.fertig").withStyle(ChatFormatting.GOLD));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) dev.riftverse.client.lumora.HerbariumScreen.oeffnen(stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("herbarium.riftverse.stand", anzahl(stack), eintraege().size()).withStyle(ChatFormatting.AQUA));
        text.add(Component.translatable("item.riftverse.herbarium.info").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return anzahl(stack) == eintraege().size();
    }
}
