package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.VillagePlacement;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/** Each placer belongs to one layout, so the cap never leaks between villages or worldgen threads. */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
public abstract class VillageTempleLimitMixin {
    @Shadow @Final private List<? super PoolElementStructurePiece> pieces;

    @Redirect(method = "tryPlacingChildren", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool;getShuffledTemplates(Lnet/minecraft/util/RandomSource;)Ljava/util/List;"))
    private List<StructurePoolElement> redux$oneBigTemple(StructureTemplatePool pool, RandomSource random) {
        var candidates = pool.getShuffledTemplates(random);
        if (candidates.stream().anyMatch(VillagePlacement::isBigTemple)
                && pieces.stream().anyMatch(piece -> piece instanceof PoolElementStructurePiece placed
                && VillagePlacement.isBigTemple(placed.getElement()))) {
            candidates.removeIf(VillagePlacement::isBigTemple);
        }
        return candidates;
    }
}
