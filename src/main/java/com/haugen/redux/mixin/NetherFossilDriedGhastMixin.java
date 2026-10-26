package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.DriedGhastGeneration;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.structures.NetherFossilPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetherFossilPieces.NetherFossilPiece.class)
public abstract class NetherFossilDriedGhastMixin extends TemplateStructurePiece {
    protected NetherFossilDriedGhastMixin(StructurePieceType type, int depth, StructureTemplateManager manager,
                                          ResourceLocation location, String name, StructurePlaceSettings settings, BlockPos pos) {
        super(type, depth, manager, location, name, settings, pos);
    }

    @Inject(method = "postProcess", at = @At("TAIL"))
    private void redux$placeDriedGhast(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                       RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos origin, CallbackInfo ci) {
        if (level.dimensionType().ultraWarm() && level.dimensionType().piglinSafe()) {
            DriedGhastGeneration.place(level, this.template().getBoundingBox(this.placeSettings(), this.templatePosition()), chunkBox);
        }
    }
}
