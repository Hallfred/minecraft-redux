package com.haugen.redux;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.ResourceKeyArgument;
import net.minecraft.commands.arguments.ResourceOrTagArgument;
import net.minecraft.commands.arguments.ResourceOrTagKeyArgument;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Biome;

import java.util.Set;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.Collectors;

public class CommandVisibilityGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void removedEntriesDisappearFromActualCommandCompletions(GameTestHelper helper) {
        var biomes = suggestions(helper, "locate biome minecraft:");
        helper.assertTrue(biomes.contains("minecraft:plains") && !biomes.contains("minecraft:jungle")
                        && !biomes.contains("minecraft:dark_forest"), "Biome completion must hide removed entries and retain enabled ones");
        var structures = suggestions(helper, "locate structure minecraft:");
        helper.assertTrue(structures.contains("minecraft:stronghold") && !structures.contains("minecraft:bastion_remnant")
                        && !structures.contains("minecraft:mansion"), "Structure completion must hide inert compatibility entries");
        var items = suggestions(helper, "give @s minecraft:");
        helper.assertTrue(items.contains("minecraft:diamond") && !items.contains("minecraft:acacia_planks")
                        && !items.contains("minecraft:phantom_spawn_egg"), "Give completion must hide derived block items and spawn eggs");
        var blocks = suggestions(helper, "setblock ~ ~ ~ minecraft:");
        helper.assertTrue(blocks.contains("minecraft:cobblestone") && !blocks.contains("minecraft:acacia_log"),
                "Block completion must hide removed building blocks");
        var entities = suggestions(helper, "summon minecraft:");
        helper.assertTrue(entities.contains("minecraft:pig"), "Surviving entities must remain summonable");
        for (var removed : ReduxContentRemovalPolicy.INSTANCE.entities()) {
            helper.assertTrue(!entities.contains(removed.toString()), "Summon completion exposed removed entity " + removed);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void manuallyTypedRemovedTargetsAreRejectedWithoutDeletingRegistries(GameTestHelper helper) throws Exception {
        var world = helper.getLevel();
        var context = CommandBuildContext.simple(world.registryAccess(), world.enabledFeatures());
        reject(helper, ResourceOrTagArgument.resourceOrTag(context, Registries.BIOME), "minecraft:jungle");
        reject(helper, ResourceOrTagKeyArgument.resourceOrTagKey(Registries.STRUCTURE), "minecraft:bastion_remnant");
        reject(helper, ResourceKeyArgument.key(Registries.STRUCTURE), "minecraft:mansion");
        reject(helper, ResourceKeyArgument.key(Registries.CONFIGURED_FEATURE), "minecraft:ore_andesite");
        reject(helper, ItemArgument.item(context), "minecraft:acacia_boat");
        reject(helper, ItemArgument.item(context), "minecraft:phantom_spawn_egg");
        reject(helper, BlockStateArgument.block(context), "minecraft:acacia_log[axis=x]");
        reject(helper, ResourceArgument.resource(context, Registries.ENTITY_TYPE), "minecraft:phantom");
        ItemArgument.item(context).parse(new StringReader("minecraft:diamond"));
        BlockStateArgument.block(context).parse(new StringReader("minecraft:cobblestone"));
        ResourceOrTagArgument.resourceOrTag(context, Registries.BIOME).parse(new StringReader("minecraft:plains"));
        helper.assertTrue(world.registryAccess().registryOrThrow(Registries.BIOME).containsKey(ResourceLocation.withDefaultNamespace("jungle"))
                        && world.registryAccess().registryOrThrow(Registries.STRUCTURE).containsKey(ResourceLocation.withDefaultNamespace("bastion_remnant"))
                        && BuiltInRegistries.ITEM.containsKey(ResourceLocation.withDefaultNamespace("acacia_boat")),
                "Command filtering must preserve the registries used to deserialize saved worlds");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void removedOnlyTagsAreHiddenAndMixedTagsExcludeRemovedMembers(GameTestHelper helper) throws Exception {
        var world = helper.getLevel();
        var context = CommandBuildContext.simple(world.registryAccess(), world.enabledFeatures());
        var mixed = ResourceLocation.fromNamespaceAndPath("minecraft-redux-gametest", "mixed_command_biomes");
        var removed = ResourceLocation.fromNamespaceAndPath("minecraft-redux-gametest", "removed_command_biomes");
        var argument = ResourceOrTagArgument.resourceOrTag(context, Registries.BIOME);
        var target = argument.parse(new StringReader("#" + mixed));
        var registry = world.registryAccess().registryOrThrow(Registries.BIOME);
        var jungle = registry.getHolderOrThrow(Biomes.JUNGLE);
        helper.assertTrue(registry.getTag(TagKey.create(Registries.BIOME, mixed)).orElseThrow().contains(jungle),
                "The underlying datapack tag must keep its original compatibility membership");
        helper.assertTrue(target.test(registry.getHolderOrThrow(Biomes.PLAINS)) && !target.test(jungle),
                "Mixed command tags must match surviving members only");
        var lookup = context.lookupOrThrow(Registries.BIOME).get(TagKey.create(Registries.BIOME, mixed)).orElseThrow();
        helper.assertTrue(lookup.size() == 1 && !lookup.contains(jungle), "Both tag iteration and membership must be filtered");
        var biomeTags = suggestions(helper, "locate biome #minecraft-redux-gametest:");
        helper.assertTrue(biomeTags.contains("#" + mixed) && !biomeTags.contains("#" + removed), "Hide tags without surviving targets");
        var structureTags = suggestions(helper, "locate structure #minecraft-redux-gametest:");
        helper.assertTrue(structureTags.contains("#minecraft-redux-gametest:mixed_command_structures")
                        && !structureTags.contains("#minecraft-redux-gametest:removed_command_structures"),
                "Structure tag suggestions must use the same visibility rules");
        var source = world.getServer().createCommandSourceStack().withLevel(world).withPermission(4);
        try {
            world.getServer().getCommands().getDispatcher().execute("locate biome #" + removed, source);
            helper.fail("A removed-only biome tag must be rejected before searching");
        } catch (CommandSyntaxException expected) {
            helper.assertTrue(expected.getType() == ResourceArgument.ERROR_UNKNOWN_RESOURCE,
                    "An unavailable biome tag must be rejected as an invalid target, not searched");
        }
        try {
            world.getServer().getCommands().getDispatcher().execute("locate structure #minecraft-redux-gametest:removed_command_structures", source);
            helper.fail("A removed-only structure tag must be rejected before a search starts");
        } catch (CommandSyntaxException expected) { }
        helper.succeed();
    }

    private static Set<String> suggestions(GameTestHelper helper, String input) {
        var server = helper.getLevel().getServer();
        var source = server.createCommandSourceStack().withLevel(helper.getLevel()).withPermission(4);
        var dispatcher = server.getCommands().getDispatcher();
        return dispatcher.getCompletionSuggestions(dispatcher.parse(input, source)).join().getList().stream()
                .map(com.mojang.brigadier.suggestion.Suggestion::getText).collect(Collectors.toSet());
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void commandTagsRemainLiveWhileReloadBindsTheirMembers(GameTestHelper helper) throws Exception {
        var world = helper.getLevel();
        var registry = world.registryAccess().registryOrThrow(Registries.BIOME);
        var key = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("minecraft-redux-gametest", "staged_command_biomes"));
        List<Holder<Biome>> members = new ArrayList<>();
        var stagedTag = new HolderSet.Named<Biome>(registry.asLookup(), key) {
            @Override protected List<Holder<Biome>> contents() { return List.copyOf(members); }
            @Override public boolean contains(Holder<Biome> holder) { return members.contains(holder); }
        };
        HolderLookup.RegistryLookup<Biome> staged = new HolderLookup.RegistryLookup.Delegate<>() {
            @Override public HolderLookup.RegistryLookup<Biome> parent() { return registry.asLookup(); }
            @Override public Optional<HolderSet.Named<Biome>> get(TagKey<Biome> tag) {
                return tag.equals(key) ? Optional.of(stagedTag) : parent().get(tag);
            }
            @Override public Stream<HolderSet.Named<Biome>> listTags() { return Stream.of(stagedTag); }
        };
        var provider = HolderLookup.Provider.create(Stream.of(staged));
        var context = CommandBuildContext.simple(provider, world.enabledFeatures());
        // Datapack functions parse against empty placeholders before tags are bound.
        var target = ResourceOrTagArgument.resourceOrTag(context, Registries.BIOME).parse(new StringReader("#" + key.location()));
        members.add(registry.getHolderOrThrow(Biomes.PLAINS));
        helper.assertTrue(target.test(members.getFirst()), "A parsed command must see members bound later during reload");
        members.clear();
        members.add(registry.getHolderOrThrow(Biomes.JUNGLE));
        helper.assertTrue(!target.test(members.getFirst()) && context.lookupOrThrow(Registries.BIOME).listTags().findAny().isEmpty(),
                "A rebound tag containing only removed members must stop matching and disappear from suggestions");
        helper.succeed();
    }

    private static <T> void reject(GameTestHelper helper, ArgumentType<T> argument, String value) {
        try {
            argument.parse(new StringReader(value));
            helper.fail("Removed command target was accepted: " + value);
        } catch (CommandSyntaxException expected) { }
    }
}
