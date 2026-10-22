package com.haugen.redux.mixin;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(StrongholdStructure.class)
public abstract class StrongholdStructureMixin {
	@Redirect(method = "generatePieces", at = @At(value = "INVOKE", target =
			"Lnet/minecraft/world/level/levelgen/structure/pieces/StructurePiecesBuilder;moveBelowSeaLevel(IILnet/minecraft/util/RandomSource;I)I"))
	@SuppressWarnings("deprecation")
	private static int redux$placeDeeper(StructurePiecesBuilder pieces, int seaLevel, int minY, RandomSource random, int padding) {
		int previousMinY = pieces.getBoundingBox().minY();
		// Keep the entire layout intact and clear of bedrock and the bottom lava layer.
		// Oversized layouts anchor at the lower limit and extend upward as needed.
		pieces.moveInsideHeights(random, minY + 10, Math.min(seaLevel - padding, minY + 44));
		return pieces.getBoundingBox().minY() - previousMinY;
	}
}
