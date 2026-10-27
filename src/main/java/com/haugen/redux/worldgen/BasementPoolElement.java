package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;
import java.util.Optional;

/** Keeps underground floors below the space reserved for buildings inside village road pieces. */
public final class BasementPoolElement extends SinglePoolElement {
    public static final MapCodec<BasementPoolElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BasementPoolElement.<BasementPoolElement>templateCodec(),
            BasementPoolElement.<BasementPoolElement>processorsCodec(),
            BasementPoolElement.<BasementPoolElement>projectionCodec(),
            BasementPoolElement.<BasementPoolElement>overrideLiquidSettingsCodec(),
            Codec.intRange(1, 16).fieldOf("basement_depth").forGetter(element -> element.basementDepth)
    ).apply(instance, BasementPoolElement::new));
    public static final StructurePoolElementType<BasementPoolElement> TYPE = Registry.register(
            BuiltInRegistries.STRUCTURE_POOL_ELEMENT, MinecraftRedux.id("basement_pool_element"), () -> CODEC);

    private final int basementDepth;

    private BasementPoolElement(Either<ResourceLocation, StructureTemplate> template, Holder<StructureProcessorList> processors,
                                StructureTemplatePool.Projection projection, Optional<LiquidSettings> liquids, int basementDepth) {
        super(template, processors, projection, liquids);
        this.basementDepth = basementDepth;
    }

    public static void register() {
        // Initialize the codec before loading worldgen registries.
    }

    @Override
    public Vec3i getSize(StructureTemplateManager templates, Rotation rotation) {
        var size = super.getSize(templates, rotation);
        return new Vec3i(size.getX(), size.getY() - basementDepth, size.getZ());
    }

    @Override
    public BoundingBox getBoundingBox(StructureTemplateManager templates, BlockPos pos, Rotation rotation) {
        var box = super.getBoundingBox(templates, pos, rotation);
        return new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY() - basementDepth, box.maxZ());
    }

    @Override
    public List<StructureTemplate.StructureBlockInfo> getShuffledJigsawBlocks(StructureTemplateManager templates, BlockPos pos,
                                                                           Rotation rotation, RandomSource random) {
        return super.getShuffledJigsawBlocks(templates, pos.below(basementDepth), rotation, random);
    }

    @Override
    public boolean place(StructureTemplateManager templates, WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                         BlockPos pos, BlockPos reference, Rotation rotation, BoundingBox bounds, RandomSource random,
                         LiquidSettings liquids, boolean keepJigsaws) {
        // Restore the original template origin when placing, including all basement blocks and air.
        return super.place(templates, level, structures, generator, pos.below(basementDepth), reference,
                rotation, bounds, random, liquids, keepJigsaws);
    }

    @Override
    public StructurePoolElementType<?> getType() {
        return TYPE;
    }
}
