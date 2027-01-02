package dev.riftverse.registry;

import dev.riftverse.Riftverse;
import dev.riftverse.boss.RiftBossEntity;
import dev.riftverse.entity.SchrottGolem;
import dev.riftverse.portal.RiftPortalEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Riftverse.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<RiftPortalEntity>> RIFT_PORTAL =
            ENTITIES.register("rift_portal", () -> EntityType.Builder.<RiftPortalEntity>of(RiftPortalEntity::new, MobCategory.MISC)
                    .sized(1.4f, 2.4f)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .fireImmune()
                    .build("rift_portal"));

    public static final DeferredHolder<EntityType<?>, EntityType<RiftBossEntity>> RIFT_BOSS =
            ENTITIES.register("rift_boss", () -> EntityType.Builder.<RiftBossEntity>of(RiftBossEntity::new, MobCategory.MONSTER)
                    .sized(0.7f, 2.0f)
                    .clientTrackingRange(12)
                    .build("rift_boss"));

    /** Gefahr der Schrottwelt: Schrott-Golems in den Halden. */
    public static final DeferredHolder<EntityType<?>, EntityType<SchrottGolem>> SCHROTT_GOLEM =
            ENTITIES.register("schrott_golem", () -> EntityType.Builder.<SchrottGolem>of(SchrottGolem::new, MobCategory.MONSTER)
                    .sized(1.4f, 2.7f)
                    .clientTrackingRange(10)
                    .build("schrott_golem"));

    // --- Meilenstein 6: Gadgets ---
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.gadget.HoloKoederEntity>> HOLO_KOEDER =
            ENTITIES.register("holo_koeder", () -> EntityType.Builder.<dev.riftverse.gadget.HoloKoederEntity>of(
                    dev.riftverse.gadget.HoloKoederEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).noSave().fireImmune()
                    .clientTrackingRange(8).build("holo_koeder"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.gadget.AntiGravGranateEntity>> ANTI_GRAV_GRANATE =
            ENTITIES.register("anti_grav_granate", () -> EntityType.Builder.<dev.riftverse.gadget.AntiGravGranateEntity>of(
                    dev.riftverse.gadget.AntiGravGranateEntity::new, MobCategory.MISC).sized(0.25f, 0.25f)
                    .clientTrackingRange(4).updateInterval(10).build("anti_grav_granate"));

    // --- Neue Universen, Meilenstein 9: Story-Gerüst ---
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.storyline.StoryFigur>> STORY_FIGUR =
            ENTITIES.register("story_figur", () -> EntityType.Builder.<dev.riftverse.storyline.StoryFigur>of(
                    dev.riftverse.storyline.StoryFigur::new, MobCategory.MISC).sized(0.6f, 1.8f)
                    .clientTrackingRange(10).build("story_figur"));

    // --- Neue Universen, Meilenstein 10: Bridge's Inn ---
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.dorf.Gleeb>> GLEEB =
            ENTITIES.register("gleeb", () -> EntityType.Builder.<dev.riftverse.dorf.Gleeb>of(
                    dev.riftverse.dorf.Gleeb::new, MobCategory.MISC).sized(0.5f, 1.05f).eyeHeight(0.8f)
                    .clientTrackingRange(10).build("gleeb"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.dorf.Glimmhase>> GLIMMHASE =
            ENTITIES.register("glimmhase", () -> EntityType.Builder.<dev.riftverse.dorf.Glimmhase>of(
                    dev.riftverse.dorf.Glimmhase::new, MobCategory.CREATURE).sized(0.5f, 0.55f)
                    .clientTrackingRange(8).build("glimmhase"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.dorf.Pusteling>> PUSTELING =
            ENTITIES.register("pusteling", () -> EntityType.Builder.<dev.riftverse.dorf.Pusteling>of(
                    dev.riftverse.dorf.Pusteling::new, MobCategory.CREATURE).sized(0.6f, 0.6f)
                    .clientTrackingRange(8).build("pusteling"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.dorf.Schimmerfalter>> SCHIMMERFALTER =
            ENTITIES.register("schimmerfalter", () -> EntityType.Builder.<dev.riftverse.dorf.Schimmerfalter>of(
                    dev.riftverse.dorf.Schimmerfalter::new, MobCategory.CREATURE).sized(0.5f, 0.4f)
                    .clientTrackingRange(8).build("schimmerfalter"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.dorf.Irrlicht>> IRRLICHT =
            ENTITIES.register("irrlicht", () -> EntityType.Builder.<dev.riftverse.dorf.Irrlicht>of(
                    dev.riftverse.dorf.Irrlicht::new, MobCategory.MISC).sized(0.4f, 0.4f).noSave().fireImmune()
                    .clientTrackingRange(8).updateInterval(2).build("irrlicht"));

    // --- Neue Universen, Meilenstein 12b: Tiere von Lumora ---
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.lumora.tier.Lumbok>> LUMBOK =
            ENTITIES.register("lumbok", () -> EntityType.Builder.<dev.riftverse.lumora.tier.Lumbok>of(
                    dev.riftverse.lumora.tier.Lumbok::new, MobCategory.CREATURE).sized(1.8f, 2.3f).eyeHeight(2.0f)
                    .clientTrackingRange(10).build("lumbok"));

    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.lumora.tier.Gleitrochen>> GLEITROCHEN =
            ENTITIES.register("gleitrochen", () -> EntityType.Builder.<dev.riftverse.lumora.tier.Gleitrochen>of(
                    dev.riftverse.lumora.tier.Gleitrochen::new, MobCategory.CREATURE).sized(2.4f, 0.7f).eyeHeight(0.4f)
                    .clientTrackingRange(12).build("gleitrochen"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.lumora.tier.Nachtpirscher>> NACHTPIRSCHER =
            ENTITIES.register("nachtpirscher", () -> EntityType.Builder.<dev.riftverse.lumora.tier.Nachtpirscher>of(
                    dev.riftverse.lumora.tier.Nachtpirscher::new, MobCategory.CREATURE).sized(1.5f, 1.9f).eyeHeight(1.65f)
                    .clientTrackingRange(10).build("nachtpirscher"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.lumora.tier.Schleierqualle>> SCHLEIERQUALLE =
            ENTITIES.register("schleierqualle", () -> EntityType.Builder.<dev.riftverse.lumora.tier.Schleierqualle>of(
                    dev.riftverse.lumora.tier.Schleierqualle::new, MobCategory.CREATURE).sized(0.95f, 1.6f).eyeHeight(1.1f)
                    .clientTrackingRange(10).build("schleierqualle"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.lumora.tier.Sumpflauerer>> SUMPFLAUERER =
            ENTITIES.register("sumpflauerer", () -> EntityType.Builder.<dev.riftverse.lumora.tier.Sumpflauerer>of(
                    dev.riftverse.lumora.tier.Sumpflauerer::new, MobCategory.CREATURE).sized(1.8f, 1.5f).eyeHeight(1.2f)
                    .clientTrackingRange(10).build("sumpflauerer"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.lumora.tier.Klippenschwinge>> KLIPPENSCHWINGE =
            ENTITIES.register("klippenschwinge", () -> EntityType.Builder.<dev.riftverse.lumora.tier.Klippenschwinge>of(
                    dev.riftverse.lumora.tier.Klippenschwinge::new, MobCategory.CREATURE).sized(1.5f, 0.95f).eyeHeight(0.7f)
                    .clientTrackingRange(12).build("klippenschwinge"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.lumora.tier.Stachelroller>> STACHELROLLER =
            ENTITIES.register("stachelroller", () -> EntityType.Builder.<dev.riftverse.lumora.tier.Stachelroller>of(
                    dev.riftverse.lumora.tier.Stachelroller::new, MobCategory.CREATURE).sized(0.85f, 0.8f).eyeHeight(0.5f)
                    .clientTrackingRange(8).build("stachelroller"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.lumora.tier.Glimmhuepfer>> GLIMMHUEPFER =
            ENTITIES.register("glimmhuepfer", () -> EntityType.Builder.<dev.riftverse.lumora.tier.Glimmhuepfer>of(
                    dev.riftverse.lumora.tier.Glimmhuepfer::new, MobCategory.CREATURE).sized(0.5f, 0.65f).eyeHeight(0.5f)
                    .clientTrackingRange(8).build("glimmhuepfer"));

    // --- Neue Universen, Meilenstein 13: Verlassene Minen ---
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.minen.Foerderkorb>> FOERDERKORB =
            ENTITIES.register("foerderkorb", () -> EntityType.Builder.<dev.riftverse.minen.Foerderkorb>of(
                    dev.riftverse.minen.Foerderkorb::new, MobCategory.MISC).sized(2.8f, 3.2f).fireImmune()
                    .clientTrackingRange(12).updateInterval(1).build("foerderkorb"));

    /** Der Gräber (M13-19). Wird nicht gespeichert: Im Fels führt {@code GraeberTakt} ihn weiter, sein Leben steht im Spielstand. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.minen.wesen.Graeber>> GRAEBER =
            ENTITIES.register("graeber", () -> EntityType.Builder.<dev.riftverse.minen.wesen.Graeber>of(
                    dev.riftverse.minen.wesen.Graeber::new, MobCategory.MISC).sized(2.6f, 4.1f).eyeHeight(3.2f).noSave()
                    .clientTrackingRange(12).build("graeber"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.minen.wesen.Klopfer>> KLOPFER =
            ENTITIES.register("klopfer", () -> EntityType.Builder.<dev.riftverse.minen.wesen.Klopfer>of(
                    dev.riftverse.minen.wesen.Klopfer::new, MobCategory.CREATURE).sized(0.75f, 0.85f).eyeHeight(0.6f)
                    .clientTrackingRange(8).build("klopfer"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.minen.wesen.Rostkaefer>> ROSTKAEFER =
            ENTITIES.register("rostkaefer", () -> EntityType.Builder.<dev.riftverse.minen.wesen.Rostkaefer>of(
                    dev.riftverse.minen.wesen.Rostkaefer::new, MobCategory.CREATURE).sized(1.0f, 0.75f).eyeHeight(0.4f)
                    .clientTrackingRange(8).build("rostkaefer"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.minen.wesen.Lampenmotte>> LAMPENMOTTE =
            ENTITIES.register("lampenmotte", () -> EntityType.Builder.<dev.riftverse.minen.wesen.Lampenmotte>of(
                    dev.riftverse.minen.wesen.Lampenmotte::new, MobCategory.AMBIENT).sized(0.5f, 0.4f).eyeHeight(0.25f)
                    .clientTrackingRange(6).build("lampenmotte"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.minen.ding.KlopfsteinWurf>> KLOPFSTEIN =
            ENTITIES.register("klopfstein", () -> EntityType.Builder.<dev.riftverse.minen.ding.KlopfsteinWurf>of(
                    dev.riftverse.minen.ding.KlopfsteinWurf::new, MobCategory.MISC).sized(0.25f, 0.25f)
                    .clientTrackingRange(4).updateInterval(10).build("klopfstein"));

    /** Der Steiger (13c): trägt Gesicht A, beim Zupacken Gesicht B. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.minen.wesen.Steiger>> STEIGER =
            ENTITIES.register("steiger", () -> EntityType.Builder.<dev.riftverse.minen.wesen.Steiger>of(
                    dev.riftverse.minen.wesen.Steiger::new, MobCategory.MISC).sized(0.7f, 3.5f).eyeHeight(3.2f)
                    .clientTrackingRange(10).build("steiger"));

    // --- Neue Universen, Meilenstein 14b: Steppe und Doppelsonnen-Wüste ---
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.steppe.Wildpferd>> WILDPFERD =
            ENTITIES.register("wildpferd", () -> EntityType.Builder.<dev.riftverse.steppe.Wildpferd>of(dev.riftverse.steppe.Wildpferd::new, MobCategory.CREATURE)
                    .sized(1.3f, 1.55f).eyeHeight(1.5f).passengerAttachments(1.42f).clientTrackingRange(10).build("wildpferd"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.steppe.Bison>> BISON =
            ENTITIES.register("bison", () -> EntityType.Builder.<dev.riftverse.steppe.Bison>of(dev.riftverse.steppe.Bison::new, MobCategory.CREATURE)
                    .sized(1.6f, 1.95f).eyeHeight(1.3f).clientTrackingRange(10).build("bison"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.steppe.Steppenwolf>> STEPPENWOLF =
            ENTITIES.register("steppenwolf", () -> EntityType.Builder.<dev.riftverse.steppe.Steppenwolf>of(dev.riftverse.steppe.Steppenwolf::new, MobCategory.CREATURE)
                    .sized(0.75f, 1.0f).eyeHeight(0.85f).clientTrackingRange(10).build("steppenwolf"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.steppe.Steppenadler>> STEPPENADLER =
            ENTITIES.register("steppenadler", () -> EntityType.Builder.<dev.riftverse.steppe.Steppenadler>of(dev.riftverse.steppe.Steppenadler::new, MobCategory.CREATURE)
                    .sized(1.0f, 0.7f).eyeHeight(0.5f).clientTrackingRange(12).build("steppenadler"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.steppe.Murmeltier>> MURMELTIER =
            ENTITIES.register("murmeltier", () -> EntityType.Builder.<dev.riftverse.steppe.Murmeltier>of(dev.riftverse.steppe.Murmeltier::new, MobCategory.CREATURE)
                    .sized(0.55f, 0.6f).eyeHeight(0.45f).clientTrackingRange(8).build("murmeltier"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.steppe.Steppenbewohner>> STEPPENBEWOHNER =
            ENTITIES.register("steppenbewohner", () -> EntityType.Builder.<dev.riftverse.steppe.Steppenbewohner>of(dev.riftverse.steppe.Steppenbewohner::new, MobCategory.MISC)
                    .sized(0.6f, 1.9f).eyeHeight(1.65f).clientTrackingRange(10).build("steppenbewohner"));
    /** Der Sandwurm (M14-27). Wird nicht gespeichert: Unter dem Sand führt {@code Wurmjagd} ihn weiter. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.wueste.Sandwurm>> SANDWURM =
            ENTITIES.register("sandwurm", () -> EntityType.Builder.<dev.riftverse.wueste.Sandwurm>of(dev.riftverse.wueste.Sandwurm::new, MobCategory.MISC)
                    .sized(5.4f, 5.4f).eyeHeight(2.7f).noSave().fireImmune().clientTrackingRange(16).updateInterval(1).build("sandwurm"));

    // --- Meilenstein 14d-1: Irische Klippenwelt ---
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.klippen.Papageitaucher>> PAPAGEITAUCHER =
            ENTITIES.register("papageitaucher", () -> EntityType.Builder.<dev.riftverse.klippen.Papageitaucher>of(dev.riftverse.klippen.Papageitaucher::new, MobCategory.CREATURE)
                    .sized(0.45f, 0.8f).eyeHeight(0.7f).clientTrackingRange(10).build("papageitaucher"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.klippen.Klippenrind>> KLIPPENRIND =
            ENTITIES.register("klippenrind", () -> EntityType.Builder.<dev.riftverse.klippen.Klippenrind>of(dev.riftverse.klippen.Klippenrind::new, MobCategory.CREATURE)
                    .sized(1.1f, 1.45f).eyeHeight(1.3f).clientTrackingRange(10).build("klippenrind"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.klippen.Hirtenhund>> HIRTENHUND =
            ENTITIES.register("hirtenhund", () -> EntityType.Builder.<dev.riftverse.klippen.Hirtenhund>of(dev.riftverse.klippen.Hirtenhund::new, MobCategory.CREATURE)
                    .sized(0.7f, 0.95f).eyeHeight(0.8f).clientTrackingRange(10).build("hirtenhund"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.klippen.Klippenbewohner>> KLIPPENBEWOHNER =
            ENTITIES.register("klippenbewohner", () -> EntityType.Builder.<dev.riftverse.klippen.Klippenbewohner>of(dev.riftverse.klippen.Klippenbewohner::new, MobCategory.MISC)
                    .sized(0.6f, 1.9f).eyeHeight(1.65f).clientTrackingRange(10).build("klippenbewohner"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.klippen.Banshee>> BANSHEE =
            ENTITIES.register("banshee", () -> EntityType.Builder.<dev.riftverse.klippen.Banshee>of(dev.riftverse.klippen.Banshee::new, MobCategory.MONSTER)
                    .sized(0.7f, 2.0f).eyeHeight(1.7f).clientTrackingRange(10).build("banshee"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.riftverse.klippen.Ruderboot>> RUDERBOOT =
            ENTITIES.register("ruderboot", () -> EntityType.Builder.<dev.riftverse.klippen.Ruderboot>of(dev.riftverse.klippen.Ruderboot::new, MobCategory.MISC)
                    .sized(1.375f, 0.5625f).eyeHeight(0.5625f).clientTrackingRange(10).build("ruderboot"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(PAPAGEITAUCHER.get(), dev.riftverse.klippen.Papageitaucher.createAttributes().build());
        event.put(KLIPPENRIND.get(), dev.riftverse.klippen.Klippenrind.createAttributes().build());
        event.put(HIRTENHUND.get(), dev.riftverse.klippen.Hirtenhund.createAttributes().build());
        event.put(KLIPPENBEWOHNER.get(), dev.riftverse.klippen.Klippenbewohner.createAttributes().build());
        event.put(BANSHEE.get(), dev.riftverse.klippen.Banshee.createAttributes().build());
        event.put(WILDPFERD.get(), dev.riftverse.steppe.Wildpferd.createAttributes().build());
        event.put(BISON.get(), dev.riftverse.steppe.Bison.createAttributes().build());
        event.put(STEPPENWOLF.get(), dev.riftverse.steppe.Steppenwolf.createAttributes().build());
        event.put(STEPPENADLER.get(), dev.riftverse.steppe.Steppenadler.createAttributes().build());
        event.put(MURMELTIER.get(), dev.riftverse.steppe.Murmeltier.createAttributes().build());
        event.put(STEPPENBEWOHNER.get(), dev.riftverse.steppe.Steppenbewohner.createAttributes().build());
        event.put(SANDWURM.get(), dev.riftverse.wueste.Sandwurm.createAttributes().build());
        event.put(STEIGER.get(), dev.riftverse.minen.wesen.Steiger.createAttributes().build());
        event.put(GRAEBER.get(), dev.riftverse.minen.wesen.Graeber.createAttributes().build());
        event.put(KLOPFER.get(), dev.riftverse.minen.wesen.Klopfer.createAttributes().build());
        event.put(ROSTKAEFER.get(), dev.riftverse.minen.wesen.Rostkaefer.createAttributes().build());
        event.put(LAMPENMOTTE.get(), dev.riftverse.minen.wesen.Lampenmotte.createAttributes().build());
        event.put(LUMBOK.get(), dev.riftverse.lumora.tier.Lumbok.createAttributes().build());
        event.put(GLEITROCHEN.get(), dev.riftverse.lumora.tier.Gleitrochen.createAttributes().build());
        event.put(NACHTPIRSCHER.get(), dev.riftverse.lumora.tier.Nachtpirscher.createAttributes().build());
        event.put(SCHLEIERQUALLE.get(), dev.riftverse.lumora.tier.Schleierqualle.createAttributes().build());
        event.put(SUMPFLAUERER.get(), dev.riftverse.lumora.tier.Sumpflauerer.createAttributes().build());
        event.put(KLIPPENSCHWINGE.get(), dev.riftverse.lumora.tier.Klippenschwinge.createAttributes().build());
        event.put(STACHELROLLER.get(), dev.riftverse.lumora.tier.Stachelroller.createAttributes().build());
        event.put(GLIMMHUEPFER.get(), dev.riftverse.lumora.tier.Glimmhuepfer.createAttributes().build());
        event.put(GLEEB.get(), dev.riftverse.dorf.Gleeb.createAttributes().build());
        event.put(GLIMMHASE.get(), dev.riftverse.dorf.Glimmhase.createAttributes().build());
        event.put(PUSTELING.get(), dev.riftverse.dorf.Pusteling.createAttributes().build());
        event.put(SCHIMMERFALTER.get(), dev.riftverse.dorf.Schimmerfalter.createAttributes().build());
        event.put(STORY_FIGUR.get(), dev.riftverse.storyline.StoryFigur.createAttributes().build());
        event.put(HOLO_KOEDER.get(), dev.riftverse.gadget.HoloKoederEntity.createAttributes().build());
        event.put(RIFT_BOSS.get(), RiftBossEntity.createAttributes().build());
        event.put(SCHROTT_GOLEM.get(), SchrottGolem.createAttributes().build());
    }

    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(LUMBOK.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                dev.riftverse.lumora.tier.LumoraSpawn::boden, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(SCHROTT_GOLEM.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SchrottGolem::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(GLIMMHASE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.animal.Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(PUSTELING.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.animal.Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(SCHIMMERFALTER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ModEntities() {}
}
