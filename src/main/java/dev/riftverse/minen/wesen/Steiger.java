package dev.riftverse.minen.wesen;

import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.TierAnim;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;

/** Der Steiger (Meilenstein 13c): noch ohne Verhalten, steht für die Auswahl des Gesichts nur da. */
public class Steiger extends LumoraWesen {
    public Steiger(EntityType<? extends Steiger> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    /** Waffen gehen durch ihn durch (S-12), und im Fels erstickt er nicht. */
    @Override
    public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource s) {
        return !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, 5, t -> "stehen", new String[]{"stehen"}, new String[]{});
    }
}
