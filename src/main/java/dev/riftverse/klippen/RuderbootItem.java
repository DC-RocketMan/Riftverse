package dev.riftverse.klippen;

import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Setzt das Ruderboot ins Wasser, wie das gewöhnliche Boot. */
public class RuderbootItem extends Item {
    public RuderbootItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        BlockHitResult treffer = getPlayerPOVHitResult(level, p, ClipContext.Fluid.ANY);
        if (treffer.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(s);
        Vec3 o = treffer.getLocation();
        Ruderboot b = new Ruderboot(level, o.x, o.y, o.z);
        b.setYRot(p.getYRot());
        if (!level.noCollision(b, b.getBoundingBox())) return InteractionResultHolder.fail(s);
        if (!level.isClientSide) {
            level.addFreshEntity(b);
            level.gameEvent(p, GameEvent.ENTITY_PLACE, o);
            s.consume(1, p);
        }
        p.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide());
    }
}
