package com.haugen.redux.registry;

import com.haugen.redux.compat.platform.PlatformHooks;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.worldgen.processor.AncientPathProcessor;
import com.haugen.redux.worldgen.processor.CitadelBottomProcessor;
import com.haugen.redux.worldgen.processor.IllusionerShackBrewingStandProcessor;
import com.haugen.redux.worldgen.processor.VillageFoundationProcessor;
import com.haugen.redux.worldgen.processor.VillageRoadProcessor;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;

public final class ReduxStructureProcessorTypes {

    public static final ResourcefulRegistry<StructureProcessorType<?>> STRUCTURE_PROCESSOR = ResourcefulRegistries.create(BuiltInRegistries.STRUCTURE_PROCESSOR, MinecraftRedux.MOD_ID);
    public static final RegistryEntry<StructureProcessorType<CitadelBottomProcessor>> CITADEL_BOTTOM_PROCESSOR = STRUCTURE_PROCESSOR.register("citadel_bottom_processor", () -> () -> CitadelBottomProcessor.CODEC);
    public static final RegistryEntry<StructureProcessorType<IllusionerShackBrewingStandProcessor>> ILLUSIONER_SHACK_BREWING_STAND_PROCESSOR = STRUCTURE_PROCESSOR.register("illusioner_shack_brewing_stand_processor", () -> () -> IllusionerShackBrewingStandProcessor.CODEC);
    public static final RegistryEntry<StructureProcessorType<VillageFoundationProcessor>> VILLAGE_FOUNDATION_PROCESSOR = STRUCTURE_PROCESSOR.register("village_foundation", () -> () -> VillageFoundationProcessor.CODEC);
    public static final RegistryEntry<StructureProcessorType<VillageRoadProcessor>> VILLAGE_ROAD_PROCESSOR = STRUCTURE_PROCESSOR.register("village_road", () -> () -> VillageRoadProcessor.CODEC);
    public static final RegistryEntry<StructureProcessorType<AncientPathProcessor>> ANCIENT_PATH_PROCESSOR =
            STRUCTURE_PROCESSOR.register("ancient_path", () -> () -> AncientPathProcessor.CODEC);

    private ReduxStructureProcessorTypes() {
    }

    public static void init() {
        // Loading the platform provider contributes its entries to the shared registry.
        PlatformHooks.PROCESSOR_TYPES.init();
        STRUCTURE_PROCESSOR.init();
    }
}
