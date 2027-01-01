package dev.riftverse.minen.ding;

import com.mojang.serialization.MapCodec;
import dev.riftverse.Riftverse;
import dev.riftverse.minen.GraeberTakt;
import dev.riftverse.registry.ModMinen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Das Licht des Grubenhelms (M13-29): ein unsichtbarer Block dort, wohin man schaut, und einer am Kopf. Er löscht sich selbst,
 * sobald niemand mehr hinschaut, auch nach einem Neustart.
 */
public class Helmlicht extends Block {
    private static final int WEIT = 18, HAELT = 5;
    private static final Map<GlobalPos, Long> gewollt = new HashMap<>();

    public Helmlicht(Properties p) {
        super(p);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(Helmlicht::new);
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState s, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState s, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    protected void onPlace(BlockState s, Level level, BlockPos pos, BlockState alt, boolean schub) {
        level.scheduleTick(pos, this, HAELT);
    }

    @Override
    protected void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
        GlobalPos g = GlobalPos.of(level.dimension(), pos);
        Long t = gewollt.get(g);
        if (t != null && level.getGameTime() - t <= HAELT && level.getGameTime() >= t) {
            level.scheduleTick(pos, this, HAELT);
            return;
        }
        gewollt.remove(g);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Wo das Licht dieses Spielers hinfällt. */
    public static BlockPos ziel(Player p) {
        Vec3 a = p.getEyePosition(), r = p.getLookAngle();
        BlockHitResult h = p.level().clip(new ClipContext(a, a.add(r.scale(WEIT)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return BlockPos.containing(h.getLocation().subtract(r.scale(0.7)));
    }

    public static void leuchten(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        // Auch die Helmlampe flackert, wenn er kommt
        if (GraeberTakt.stufe() >= 1 && GraeberTakt.imSchlund(level, p.position()) && level.random.nextInt(3) == 0) return;
        if (dev.riftverse.minen.steiger.Heimsuchung.dunkelt(p) && level.random.nextInt(5) < 3) return;
        BlockPos z = ziel(p);
        setzen(level, z);
        // Auf halbem Weg noch eines, damit der Weg dorthin nicht dunkel bleibt
        if (z.distToCenterSqr(p.getEyePosition()) > 36) setzen(level, BlockPos.containing(p.getEyePosition().lerp(Vec3.atCenterOf(z), 0.5)));
        setzen(level, BlockPos.containing(p.getEyePosition()));
    }

    private static void setzen(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos), l = ModMinen.HELMLICHT.get().defaultBlockState();
        if (!s.isAir() && !s.is(ModMinen.HELMLICHT.get())) return;
        gewollt.put(GlobalPos.of(level.dimension(), pos.immutable()), level.getGameTime());
        if (s.isAir()) level.setBlock(pos, l, Block.UPDATE_CLIENTS);
    }

    @EventBusSubscriber(modid = Riftverse.MODID)
    public static final class Takt {
        private Takt() {
        }

        @SubscribeEvent
        public static void tick(PlayerTickEvent.Post e) {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 2 == 0 && !p.isSpectator()
                    && p.getItemBySlot(EquipmentSlot.HEAD).is(ModMinen.GRUBENHELM.get())) leuchten(p);
        }
    }
}
