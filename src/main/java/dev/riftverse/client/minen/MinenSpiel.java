package dev.riftverse.client.minen;

import dev.riftverse.Riftverse;
import dev.riftverse.minen.BebenPayload;
import dev.riftverse.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Client im Spiel (Meilenstein 13b): Beben der Kamera und der Hinweis auf Filzsohlen. */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class MinenSpiel {
    private MinenSpiel() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        if (!Minecraft.getInstance().isPaused()) BebenPayload.clientTick();
    }

    @SubscribeEvent
    public static void kamera(ViewportEvent.ComputeCameraAngles e) {
        float p = (float) e.getPartialTick(), s = BebenPayload.jetzt(p);
        Level level = Minecraft.getInstance().level;
        if (s <= 0 || level == null) return;
        // Folgt der Einstellung für Verzerrungseffekte, damit niemandem schlecht wird
        s *= Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        float t = level.getGameTime() % 24000 + p;
        e.setYaw(e.getYaw() + s * 0.5f * (float) Math.sin(t * 2.3));
        e.setPitch(e.getPitch() + s * 0.6f * (float) Math.sin(t * 3.1 + 1));
        e.setRoll(e.getRoll() + s * 0.8f * (float) Math.sin(t * 1.9 + 2));
    }

    @SubscribeEvent
    public static void filz(ItemTooltipEvent e) {
        if (e.getItemStack().has(ModDataComponents.FILZ.get())) e.getToolTip().add(1, Component.translatable("item.riftverse.filzsohlen.unter").withStyle(ChatFormatting.DARK_GREEN));
    }
}
