package dev.riftverse.client.minen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.riftverse.minen.Schaufelrad;
import dev.riftverse.registry.ModMinen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Das Schaufelrad des großen Baggers (M13-08): zwei Ringe, Speichen und zehn Eimer aus Blockmodellen, die sich als Ganzes
 * um die Nabe drehen. Halbmesser 10 Blöcke, deshalb sieht man es auch von weit weg.
 */
public class SchaufelradRenderer implements BlockEntityRenderer<Schaufelrad.Nabe> {
    private static final int R = 9, EIMER = 10;

    private record Teil(float x, float y, float z, BlockState s) {
    }

    private final BlockRenderDispatcher bloecke;
    private List<Teil> rad, eimer;

    public SchaufelradRenderer(BlockEntityRendererProvider.Context c) {
        this.bloecke = c.getBlockRenderDispatcher();
    }

    private void bauen() {
        rad = new ArrayList<>();
        eimer = new ArrayList<>();
        BlockState stahl = ModMinen.STAHLBLECH.get().defaultBlockState(), gelb = ModMinen.MASCHINENBLECH.get().defaultBlockState(), rost = ModMinen.ROSTBLECH.get().defaultBlockState();
        BlockState liegend = ModMinen.STAHLTRAEGER.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = -R; x <= R; x++) for (int y = -R; y <= R; y++) {
            double d = Math.hypot(x, y);
            if (d <= R + 0.3 && d > R - 0.75) for (int z = -1; z <= 1; z += 2) rad.add(new Teil(x, y, z, stahl));
            else if (d <= R - 0.75 && d > R - 1.7) rad.add(new Teil(x, y, 0, rost));
            else if (d < 2.3) rad.add(new Teil(x, y, 0, gelb));
        }
        for (int k = 2; k < R - 1; k++) {
            rad.add(new Teil(k, 0, 0, liegend));
            rad.add(new Teil(-k, 0, 0, liegend));
            rad.add(new Teil(0, k, 0, ModMinen.STAHLTRAEGER.get().defaultBlockState()));
            rad.add(new Teil(0, -k, 0, ModMinen.STAHLTRAEGER.get().defaultBlockState()));
            if (k * 1.4 < R - 1) for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) rad.add(new Teil(s * k, t * k, 0, rost));
        }
        // Ein Eimer sitzt oben auf dem Ring: Boden, Seiten und eine Reihe Zähne
        for (int z = -1; z <= 1; z++) {
            eimer.add(new Teil(1, R + 1, z, gelb));
            eimer.add(new Teil(0, R + 1, z, z == 0 ? rost : gelb));
            eimer.add(new Teil(1, R + 2, z, gelb));
            eimer.add(new Teil(-1, R + 2, z, ModMinen.ROSTGITTER.get().defaultBlockState()));
        }
        for (int z = -1; z <= 1; z += 2) eimer.add(new Teil(0, R + 2, z, gelb));
    }

    @Override
    public void render(Schaufelrad.Nabe be, float teil, PoseStack pose, MultiBufferSource puffer, int licht, int overlay) {
        if (be.getLevel() == null) return;
        if (rad == null) bauen();
        // Licht über dem Rad nehmen, die Nabe selbst liegt im Schatten des Auslegers
        int hell = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(be.getBlockState().getValue(HorizontalDirectionalBlock.FACING), 3).above(2));
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(switch (be.getBlockState().getValue(HorizontalDirectionalBlock.FACING)) {
            case SOUTH -> -90f;
            case WEST -> 180f;
            case NORTH -> 90f;
            default -> 0f;
        }));
        pose.mulPose(Axis.ZP.rotationDegrees(-be.winkel(teil) - 7));
        for (Teil t : rad) block(t, pose, puffer, hell);
        for (int i = 0; i < EIMER; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 360f / EIMER));
            for (Teil t : eimer) block(t, pose, puffer, hell);
            pose.popPose();
        }
        pose.popPose();
    }

    private void block(Teil t, PoseStack pose, MultiBufferSource puffer, int licht) {
        pose.pushPose();
        pose.translate(t.x - 0.5, t.y - 0.5, t.z - 0.5);
        bloecke.renderSingleBlock(t.s, pose, puffer, licht, OverlayTexture.NO_OVERLAY, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(Schaufelrad.Nabe be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return Math.max(256, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16);
    }

    @Override
    public AABB getRenderBoundingBox(Schaufelrad.Nabe be) {
        BlockPos p = be.getBlockPos();
        return new AABB(p).inflate(13);
    }
}
