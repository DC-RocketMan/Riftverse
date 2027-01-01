package dev.riftverse.minen.ding;

import dev.riftverse.minen.Laerm;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModMinen;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Der geworfene Klopfstein. Jeder dritte zerspringt, die anderen kann man wieder aufheben. */
public class KlopfsteinWurf extends ThrowableItemProjectile {
    public KlopfsteinWurf(EntityType<? extends KlopfsteinWurf> type, Level level) {
        super(type, level);
    }

    public KlopfsteinWurf(Level level, LivingEntity werfer) {
        super(ModEntities.KLOPFSTEIN.get(), werfer, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModMinen.KLOPFSTEIN.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult r) {
        super.onHitEntity(r);
        r.getEntity().hurt(damageSources().thrown(this, getOwner()), 1);
    }

    @Override
    protected void onHit(HitResult r) {
        super.onHit(r);
        if (!(level() instanceof ServerLevel l)) return;
        l.playSound(null, getX(), getY(), getZ(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 2.4f, 0.6f);
        l.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5f, 1.7f);
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLED_DEEPSLATE.defaultBlockState()), getX(), getY() + 0.1, getZ(), 16, 0.15, 0.1, 0.15, 0.1);
        Laerm.machen(l, r.getLocation(), Laerm.Art.WURF, this);
        if (random.nextInt(3) != 0) spawnAtLocation(new ItemStack(ModMinen.KLOPFSTEIN.get()));
        discard();
    }
}
