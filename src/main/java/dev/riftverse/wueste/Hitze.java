package dev.riftverse.wueste;

import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModDamageTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mittagshitze (M14-25): Stehen beide Sonnen hoch, heizt man sich im Freien auf. Erst flimmert die Luft, nach einer Minute tut
 * es langsam weh. Schatten, Wasser, ein Helm oder ein Schluck aus der Flasche helfen.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class Hitze {
    /** Ticks in der Sonne bis zum Flimmern, bis zum Schaden und höchstens. */
    public static final int FLIMMERN = 500, SCHADEN = 1200, HOECHSTENS = 1500;
    private static final Map<UUID, Integer> WERT = new HashMap<>(), GESENDET = new HashMap<>();

    private Hitze() {
    }

    /** Wie heiß es zu dieser Tageszeit ist, 0 bis 1; 1 heißt Mittag. */
    public static float mittag(Level level) {
        float hoch = (float) Math.cos(level.getTimeOfDay(1) * Math.PI * 2);
        return Math.max(0, Math.min(1, (hoch - 0.62f) / 0.2f));
    }

    /** Trifft die Sonne diesen Spieler ungeschützt? */
    public static boolean inDerSonne(Player p) {
        Level l = p.level();
        return Sandsturm.wueste(l) && mittag(l) > 0.5f && !p.isCreative() && !p.isSpectator() && p.isAlive()
                && p.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && !p.isInWaterRainOrBubble() && !p.hasEffect(MobEffects.FIRE_RESISTANCE)
                && p.getVehicle() == null && l.canSeeSky(p.blockPosition().above()) && Sandsturm.staerke(l, p.getX(), p.getZ()) < 0.3f;
    }

    public static int wert(Player p) {
        return WERT.getOrDefault(p.getUUID(), 0);
    }

    public static void setzen(Player p, int wert) {
        WERT.put(p.getUUID(), wert);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        int alt = wert(p);
        if (alt == 0 && !Sandsturm.wueste(p.level())) return;
        boolean sonne = inDerSonne(p);
        int neu = Math.max(0, Math.min(HOECHSTENS, alt + (sonne ? 1 : p.isInWater() ? -12 : -4)));
        WERT.put(p.getUUID(), neu);
        if (sonne && neu == FLIMMERN) p.displayClientMessage(Component.translatable("meldung.riftverse.wueste.hitze").withStyle(ChatFormatting.GOLD), true);
        if (sonne && neu >= SCHADEN && p.tickCount % 60 == 0) p.hurt(ModDamageTypes.source(p.level(), ModDamageTypes.HITZE), 1);
        if (p.tickCount % 10 != 0) return;
        int zeigen = neu <= FLIMMERN ? 0 : (neu - FLIMMERN) * 100 / (HOECHSTENS - FLIMMERN);
        if (Math.abs(zeigen - GESENDET.getOrDefault(p.getUUID(), 0)) >= 4 || zeigen == 0 && GESENDET.getOrDefault(p.getUUID(), 0) != 0) {
            GESENDET.put(p.getUUID(), zeigen);
            PacketDistributor.sendToPlayer(p, new HitzePayload(zeigen));
        }
    }

    /** Trinken kühlt ab. */
    @SubscribeEvent
    public static void trinken(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof ServerPlayer p && (e.getItem().is(Items.POTION) || e.getItem().is(Items.HONEY_BOTTLE) || e.getItem().is(Items.MILK_BUCKET))) setzen(p, 0);
    }

    @SubscribeEvent
    public static void neu(PlayerEvent.PlayerRespawnEvent e) {
        setzen(e.getEntity(), 0);
    }

    @SubscribeEvent
    public static void weg(PlayerEvent.PlayerLoggedOutEvent e) {
        WERT.remove(e.getEntity().getUUID());
        GESENDET.remove(e.getEntity().getUUID());
    }
}
