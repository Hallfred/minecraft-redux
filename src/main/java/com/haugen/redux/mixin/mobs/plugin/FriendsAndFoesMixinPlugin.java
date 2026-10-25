package com.haugen.redux.mixin.mobs.plugin;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;

public class FriendsAndFoesMixinPlugin implements IMixinConfigPlugin {

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.equals("com.haugen.redux.client.mixin.mobs.IntegratedServerLoaderMixin")) {
            return this.isClassAvailable();
        }

        return true;
    }

    private boolean isClassAvailable() {
        String classPath = "me.earth.mc_runtime_test.McRuntimeTest".replace('.', '/') + ".class";
        return getClass().getClassLoader().getResource(classPath) != null;
    }
}
