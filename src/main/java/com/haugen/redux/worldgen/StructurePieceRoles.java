package com.haugen.redux.worldgen;

import com.haugen.redux.mixin.SinglePoolElementAccessor;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.FeaturePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

/** One compatibility adapter interprets imported village paths and projection metadata. */
public final class StructurePieceRoles {
    public enum Role { BUILDING, ROAD, APPROACH, PLOT, FEATURE, OTHER }
    private static final Map<ResourceLocation, Role> TEMPLATES = load();

    private static Map<ResourceLocation, Role> load() {
        try (var input = StructurePieceRoles.class.getResourceAsStream("/redux/structure-piece-roles.json")) {
            if (input == null) throw new IllegalStateException("Missing structure piece roles");
            var json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(input,
                    java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var roles = new LinkedHashMap<ResourceLocation, Role>();
            json.entrySet().forEach(entry -> roles.put(ResourceLocation.parse(entry.getKey()),
                    Role.valueOf(entry.getValue().getAsString().toUpperCase(Locale.ROOT))));
            return Map.copyOf(roles);
        } catch (java.io.IOException failure) { throw new java.io.UncheckedIOException(failure); }
    }

    public static boolean village(ResourceLocation id) {
        return (id.getNamespace().equals("minecraft") || id.getNamespace().equals("minecraft-redux"))
                && id.getPath().startsWith("village/");
    }

    public static Role template(ResourceLocation id) {
        var explicit = TEMPLATES.get(id);
        if (explicit != null) return explicit;
        // Vanilla template names are a compatibility boundary for imported and saved pieces.
        if (!id.getNamespace().equals("minecraft") || !village(id)) return Role.OTHER;
        if (id.getPath().contains("/streets/")) return Role.ROAD;
        if (id.getPath().contains("/houses/") || id.getPath().contains("/farms/")) return Role.BUILDING;
        return Role.PLOT;
    }

    public static boolean declares(ResourceLocation id) { return TEMPLATES.containsKey(id); }

    public static Role piece(StructurePiece piece, boolean village) {
        if (!(piece instanceof PoolElementStructurePiece pool)) return Role.OTHER;
        if (pool.getElement() instanceof FeaturePoolElement) return Role.FEATURE;
        if (pool.getElement() instanceof SinglePoolElementAccessor accessor) {
            var role = accessor.redux$template().left().map(StructurePieceRoles::template).orElse(Role.OTHER);
            if (role == Role.APPROACH) return role;
            if (!village) return Role.OTHER;
            if (role == Role.ROAD) return role;
            if (pool.getElement().getProjection() == StructureTemplatePool.Projection.TERRAIN_MATCHING) return Role.ROAD;
            if (role == Role.BUILDING) return role;
        }
        if (!village) return Role.OTHER;
        return pool.getElement().getProjection() == StructureTemplatePool.Projection.TERRAIN_MATCHING ? Role.ROAD : Role.PLOT;
    }

    private StructurePieceRoles() {}
}
