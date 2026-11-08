package com.haugen.redux.content.removal;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/** Filters command lookups only; saved data, codecs and world registries keep their compatibility entries. */
public final class CommandContentVisibility {
    public static boolean filters(ResourceKey<?> registry) {
        return !registry.equals(Registries.BIOME) && !registry.equals(Registries.STRUCTURE)
                && !registry.equals(Registries.ITEM) && !registry.equals(Registries.BLOCK)
                && !registry.equals(Registries.ENTITY_TYPE) && !registry.equals(Registries.CONFIGURED_FEATURE)
                && !registry.equals(Registries.PLACED_FEATURE);
    }

    public static boolean hidden(ResourceKey<?> registry, ResourceLocation id, Object value) {
        var worldgen = ReduxWorldgenRemovalPolicy.INSTANCE;
        if (registry.equals(Registries.BIOME)) return worldgen.biomes().containsKey(id);
        if (registry.equals(Registries.STRUCTURE)) return worldgen.structures().contains(id)
                || value instanceof Structure structure && structure.biomes().size() == 0;
        if (registry.equals(Registries.CONFIGURED_FEATURE)) return worldgen.configuredFeatures().contains(id);
        if (registry.equals(Registries.PLACED_FEATURE)) return worldgen.placedFeatures().contains(id);
        var content = ReduxContentRemovalPolicy.INSTANCE;
        if (registry.equals(Registries.ITEM)) return content.effectiveItems().contains(id);
        if (registry.equals(Registries.BLOCK)) return content.blocks().contains(id);
        if (registry.equals(Registries.ENTITY_TYPE)) return content.entities().contains(id);
        return false;
    }

    public static void requireVisible(ResourceKey<?> registry, ResourceLocation id, StringReader reader) throws CommandSyntaxException {
        if (hidden(registry, id, null)) {
            throw ResourceArgument.ERROR_UNKNOWN_RESOURCE.createWithContext(reader, id, registry.location());
        }
    }

    public static CommandBuildContext wrap(CommandBuildContext original) {
        return new CommandBuildContext() {
            private final Map<ResourceKey<?>, HolderLookup.RegistryLookup<?>> lookups = new ConcurrentHashMap<>();

            @Override public Stream<ResourceKey<? extends Registry<?>>> listRegistries() { return original.listRegistries(); }

            @Override @SuppressWarnings("unchecked")
            public <T> Optional<HolderLookup.RegistryLookup<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                if (filters(key)) return original.lookup(key);
                return Optional.ofNullable((HolderLookup.RegistryLookup<T>) lookups.computeIfAbsent(key,
                        ignored -> original.lookup(key).map(VisibleLookup::new).orElse(null)));
            }
        };
    }

    public static <T> void suggest(Registry<T> registry, SharedSuggestionProvider.ElementSuggestionType type, SuggestionsBuilder builder) {
        var lookup = new VisibleLookup<>(registry.asLookup());
        if (type.shouldSuggestTags()) SharedSuggestionProvider.suggestResource(lookup.listTagIds().map(TagKey::location), builder, "#");
        if (type.shouldSuggestElements()) SharedSuggestionProvider.suggestResource(lookup.listElementIds().map(ResourceKey::location), builder);
    }

    public static Suggestions filterEntitySuggestions(Suggestions suggestions) {
        return new Suggestions(suggestions.getRange(), suggestions.getList().stream().filter(suggestion -> {
            var id = ResourceLocation.tryParse(suggestion.getText());
            return id == null || !hidden(Registries.ENTITY_TYPE, id, null);
        }).toList());
    }

    private record VisibleLookup<T>(RegistryLookup<T> original) implements HolderLookup.RegistryLookup.Delegate<T> {
        @Override
        public RegistryLookup<T> parent() {
            return original;
        }

            boolean visible(Holder<T> holder) {
                return holder.unwrapKey().filter(key -> !hidden(original.key(), key.location(), holder.value()))
                        .filter(key -> original.get(key).isPresent()).isPresent();
            }

            @Override
            public Optional<Holder.Reference<T>> get(ResourceKey<T> key) {
                return original.get(key).filter(this::visible);
            }

        @Override
        public Stream<Holder.Reference<T>> listElements() {
            return original.listElements().filter(this::visible);
        }

        @Override
        public Optional<HolderSet.Named<T>> get(TagKey<T> key) {
                // Function commands are parsed before tag binding during a data-pack reload.
                // Keep a live view of placeholders; command execution validates usable targets.
                return original.get(key).map(tag -> new VisibleTag<>(this, tag));
            }

        @Override
        public Stream<HolderSet.Named<T>> listTags() {
                return original.listTags().filter(tag -> tag.stream().anyMatch(this::visible))
                        .map(tag -> new VisibleTag<>(this, tag));
            }
        }

    private static final class VisibleTag<T> extends HolderSet.Named<T> {
        private final VisibleLookup<T> lookup;
        private final HolderSet.Named<T> original;

        VisibleTag(VisibleLookup<T> lookup, HolderSet.Named<T> original) {
            super(lookup.parent(), original.key());
            this.lookup = lookup;
            this.original = original;
        }

        @Override protected List<Holder<T>> contents() { return original.stream().filter(lookup::visible).toList(); }
        @Override public boolean contains(Holder<T> holder) { return original.contains(holder) && lookup.visible(holder); }
        @Override public boolean canSerializeIn(HolderOwner<T> owner) { return original.canSerializeIn(owner); }
    }

    private CommandContentVisibility() {}
}
