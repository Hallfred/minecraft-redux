// Adapted from VanillaBackport, branch 1.21.1. See THIRD_PARTY_NOTICES.md.
package com.haugen.redux.client.entity.nautilus;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.nautilus.AbstractNautilus;
import com.haugen.redux.entity.nautilus.ZombieNautilus;
import com.haugen.redux.item.NautilusArmorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

@Environment(EnvType.CLIENT)
public class ZombieNautilusRenderer extends MobRenderer<ZombieNautilus, NautilusModel<ZombieNautilus>> {
    private static final ResourceLocation NAUTILUS_LOCATION = MinecraftRedux.id("textures/entity/nautilus/zombie_nautilus.png");
    private static final ResourceLocation CORAL_LOCATION = MinecraftRedux.id("textures/entity/nautilus/zombie_nautilus_coral.png");
    private final NautilusModel<ZombieNautilus> coral;
    private final NautilusModel<ZombieNautilus> fallback;

    public ZombieNautilusRenderer(EntityRendererProvider.Context context) {
        super(context, new NautilusModel<>(context.bakeLayer(NautilusLayers.ZOMBIE_NAUTILUS)), 0.7F);
        this.coral = new ZombieNautilusCoralModel<>(context.bakeLayer(NautilusLayers.ZOMBIE_NAUTILUS_CORAL));
        this.fallback = this.model;
        this.addLayer(new SimpleEquipmentLayer<>(
                this,
                entity -> entity.getBodyArmorItem().getItem() instanceof NautilusArmorItem armor
                        ? Optional.ofNullable(armor.getTexture())
                        : Optional.empty(),
                entity -> true,
                new NautilusModel<>(context.bakeLayer(NautilusLayers.NAUTILUS_ARMOR)),
                null
        ));
        this.addLayer(SimpleEquipmentLayer.of(
                this,
                NautilusRenderer.NAUTILUS_SADDLE_LOCATION,
                AbstractNautilus::isSaddled,
                new NautilusModel<>(context.bakeLayer(NautilusLayers.NAUTILUS_SADDLE)),
                null
        ));
    }

    @Override
    public ResourceLocation getTextureLocation(ZombieNautilus entity) {
        return entity.isCoralVariant() ? CORAL_LOCATION : NAUTILUS_LOCATION;
    }

    @Override
    public void render(ZombieNautilus entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        this.model = entity.isCoralVariant() ? this.coral : this.fallback;
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }
}
