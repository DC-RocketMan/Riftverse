package dev.riftverse.minen.ding;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Klopfstein (M13-31): Wo er aufschlägt, ist es laut. Damit lockt man den Gräber weg. */
public class Klopfstein extends Item implements ProjectileItem {
    public Klopfstein(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.3f, 0.5f);
        if (!level.isClientSide) {
            KlopfsteinWurf w = new KlopfsteinWurf(level, player);
            w.setItem(stack);
            w.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.35f, 0.6f);
            level.addFreshEntity(w);
        }
        player.getCooldowns().addCooldown(this, 12);
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction richtung) {
        KlopfsteinWurf w = new KlopfsteinWurf(dev.riftverse.registry.ModEntities.KLOPFSTEIN.get(), level);
        w.setPos(pos.x(), pos.y(), pos.z());
        w.setItem(stack);
        return w;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext c, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("item.riftverse.klopfstein.info").withStyle(ChatFormatting.GRAY));
    }
}
