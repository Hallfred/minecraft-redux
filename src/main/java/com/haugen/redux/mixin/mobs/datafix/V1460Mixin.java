package com.haugen.redux.mixin.mobs.datafix;

import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.templates.TypeTemplate;
import net.minecraft.util.datafix.schemas.V1460;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.function.Supplier;

@Mixin(V1460.class)
public abstract class V1460Mixin {
    @Shadow
    protected static void registerMob(Schema schema, Map<String, Supplier<TypeTemplate>> map, String string) {
    }

    @Inject(method = "registerEntities", at = @At("RETURN"))
    public void registerModdedEntities(Schema schema, CallbackInfoReturnable<Map<String, Supplier<TypeTemplate>>> cir) {
        var registeredEntities = cir.getReturnValue();
        registerMob(schema, registeredEntities, "minecraft-redux:barnacle");
        registerMob(schema, registeredEntities, "minecraft-redux:penguin");

        registerMob(schema, registeredEntities, "minecraft-redux:copper_golem");
        registerMob(schema, registeredEntities, "minecraft-redux:crab");
        registerMob(schema, registeredEntities, "minecraft-redux:glare");
        registerMob(schema, registeredEntities, "minecraft-redux:iceologer");
        registerMob(schema, registeredEntities, "minecraft-redux:illusioner");
        registerMob(schema, registeredEntities, "minecraft-redux:ice_chunk");
        registerMob(schema, registeredEntities, "minecraft-redux:mauler");
        registerMob(schema, registeredEntities, "minecraft-redux:moobloom");
        registerMob(schema, registeredEntities, "minecraft-redux:rascal");
        registerMob(schema, registeredEntities, "minecraft-redux:tuff_golem");
        registerMob(schema, registeredEntities, "minecraft-redux:wildfire");

        registerMob(schema, registeredEntities, "minecraft-redux:player_illusion");

    }
}