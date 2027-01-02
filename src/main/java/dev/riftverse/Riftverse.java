package dev.riftverse;

import com.mojang.logging.LogUtils;
import dev.riftverse.devtest.RauchTest;
import dev.riftverse.energy.EnergyNet;
import dev.riftverse.network.RueckkehrPayload;
import dev.riftverse.network.ZielPayload;
import dev.riftverse.registry.ModArmorMaterials;
import dev.riftverse.registry.ModAttachments;
import dev.riftverse.registry.ModBiomeModifiers;
import dev.riftverse.registry.ModBlockEntities;
import dev.riftverse.registry.ModBlocks;
import dev.riftverse.registry.ModCreativeTab;
import dev.riftverse.registry.ModDataComponents;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModFluids;
import dev.riftverse.registry.ModItems;
import dev.riftverse.registry.ModMenus;
import dev.riftverse.registry.ModRecipes;
import dev.riftverse.registry.ModWorldgen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Riftverse – Multiversum-Mod im FTB-Stil: Portal-Kanone, Universen mit eigener Physik,
 * Maschinen-Hierarchie mit IndustrialCraft-artigem Stromnetz.
 */
@Mod(Riftverse.MODID)
public class Riftverse {
    public static final String MODID = "riftverse";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Riftverse(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        dev.riftverse.registry.ModDorf.init();   // Bridge's Inn: Blöcke und Items hängen an ModBlocks/ModItems
        dev.riftverse.registry.ModLumora.init();   // Lumora (Meilenstein 12a)
        dev.riftverse.registry.ModMinen.init();    // Verlassene Minen (Meilenstein 13a)
        dev.riftverse.registry.ModHimmel.init();   // Himmel und Weiße Ebene (Meilenstein 14a)
        dev.riftverse.registry.ModLand.init();
        dev.riftverse.registry.ModKlippen.init();   // Irische Klippenwelt (Meilenstein 14d)
        dev.riftverse.registry.ModWeite.init();   // Steppe und Doppelsonnen-Wüste (Meilenstein 14b)
        if (net.neoforged.fml.ModList.get().isLoaded("distanthorizons")) dev.riftverse.fern.DhGelaende.anmelden();
        ModFluids.FLUID_TYPES.register(modBus);
        ModFluids.FLUIDS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModArmorMaterials.MATERIALS.register(modBus);
        dev.riftverse.registry.ModSounds.SOUNDS.register(modBus);
        dev.riftverse.minen.steiger.MarkeFunktion.FUNKTIONEN.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModWorldgen.CHUNK_GENERATORS.register(modBus);
        ModWorldgen.BIOME_SOURCES.register(modBus);
        ModWorldgen.STRUCTURE_TYPES.register(modBus);
        ModWorldgen.STRUCTURE_PIECES.register(modBus);
        ModWorldgen.PLACEMENT_MODIFIERS.register(modBus);
        ModWorldgen.FEATURES.register(modBus);
        ModCreativeTab.TABS.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModDataComponents.COMPONENTS.register(modBus);
        ModBiomeModifiers.SERIALIZERS.register(modBus);
        ModAttachments.ATTACHMENT_TYPES.register(modBus);
        dev.riftverse.registry.ModConditions.CONDITIONS.register(modBus);
        dev.riftverse.registry.ModDorf.EFFECTS.register(modBus);

        modBus.addListener(ModEntities::registerAttributes);
        modBus.addListener(ModEntities::registerSpawnPlacements);
        modBus.addListener(RueckkehrPayload::register);
        modBus.addListener(ZielPayload::register);
        modBus.addListener(dev.riftverse.storyline.StoryNetz::register);
        modBus.addListener(dev.riftverse.dorf.Huhn::register);
        modBus.addListener(dev.riftverse.network.RuestungPayload::register);
        modBus.addListener(dev.riftverse.minen.BebenPayload::register);
        modBus.addListener(dev.riftverse.wueste.HitzePayload::register);
        modBus.addListener(dev.riftverse.minen.steiger.MusikPayload::register);
        modBus.addListener(ModBlockEntities::registerCapabilities);

        // Riftverse-Stromnetz: verteilt am Ende jedes Server-Ticks
        NeoForge.EVENT_BUS.addListener(EnergyNet::onLevelTick);
        NeoForge.EVENT_BUS.addListener(EnergyNet::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(EnergyNet::onChunkUnload);
        NeoForge.EVENT_BUS.addListener(EnergyNet::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(EnergyNet::onServerStopped);

        // Handbuch: neue Spieler bekommen es beim ersten Betreten
        NeoForge.EVENT_BUS.addListener(dev.riftverse.handbuch.Handbuch::onLogin);

        // Nur mit -Driftverse.rauchtest=true (GitHub Actions: ./gradlew runRauchtest)
        RauchTest.registerIfEnabled();

        LOGGER.info("Riftverse geladen – das Multiversum ist offen.");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
