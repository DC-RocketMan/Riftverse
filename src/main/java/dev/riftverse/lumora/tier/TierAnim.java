package dev.riftverse.lumora.tier;

import net.minecraft.world.entity.Mob;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Gemeinsame Animationssteuerung der Lumora-Tiere (Meilenstein 12b). Die Steuerung „bewegung“ wählt laufend zwischen
 * Stehen, Gehen und Rennen, „aktion“ spielt einmalige Bewegungen, die der Server mit {@code triggerAnim("aktion", name)}
 * auslöst. Alle Animationen eines Tiers sind dort eingetragen, damit auch das Fotostudio sie zeigen kann.
 */
public final class TierAnim {
    public static final String AKTION = "aktion";

    private TierAnim() {
    }

    public static RawAnimation dauernd(String name) {
        return RawAnimation.begin().thenLoop(name);
    }

    /**
     * @param stehen     Animation im Stand
     * @param gehen      Animation in Bewegung
     * @param rennen     Animation, solange {@code rennt} gilt (oder null)
     * @param dauernde   weitere Schleifen, die das Fotostudio zeigen darf
     * @param einmalige  Aktionen, die einmal ablaufen
     */
    public static <T extends Mob & GeoEntity> void eintragen(T tier, AnimatableManager.ControllerRegistrar c, String stehen, String gehen,
                                                             String rennen, java.util.function.Predicate<T> rennt, String[] einmalige) {
        RawAnimation st = dauernd(stehen), ge = dauernd(gehen), re = rennen == null ? ge : dauernd(rennen);
        c.add(new AnimationController<>(tier, "bewegung", 5, s ->
                s.setAndContinue(!s.isMoving() ? st : rennt.test(s.getAnimatable()) ? re : ge)));
        AnimationController<T> aktion = new AnimationController<>(tier, AKTION, 3, s -> PlayState.STOP);
        for (String e : einmalige) aktion.triggerableAnim(e, RawAnimation.begin().thenPlay(e));
        for (String d : new String[]{stehen, gehen, rennen}) if (d != null) aktion.triggerableAnim(d, dauernd(d));
        c.add(aktion);
    }

    /**
     * Freie Auswahl: {@code wahl} nennt die Schleife, die gerade laufen soll.
     *
     * @param dauernde  alle Schleifen des Tiers
     * @param einmalige Aktionen, die einmal ablaufen
     */
    public static <T extends Mob & GeoEntity> void eintragen(T tier, AnimatableManager.ControllerRegistrar c, int uebergang,
                                                             java.util.function.Function<T, String> wahl, String[] dauernde, String[] einmalige) {
        java.util.Map<String, RawAnimation> schleifen = new java.util.HashMap<>();
        for (String d : dauernde) schleifen.put(d, dauernd(d));
        c.add(new AnimationController<>(tier, "bewegung", uebergang, s -> s.setAndContinue(schleifen.get(wahl.apply(s.getAnimatable())))));
        AnimationController<T> aktion = new AnimationController<>(tier, AKTION, 2, s -> PlayState.STOP);
        for (String e : einmalige) aktion.triggerableAnim(e, RawAnimation.begin().thenPlay(e));
        schleifen.forEach(aktion::triggerableAnim);
        c.add(aktion);
    }

    /** Läuft das Tier gerade? Gilt auf dem Client, wo die Geschwindigkeit nicht ankommt. */
    public static boolean laeuft(Mob m) {
        return m.walkAnimation.speed() > 0.08f;
    }
}
