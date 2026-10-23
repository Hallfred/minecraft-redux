// Adapted from ItsBlackGear/VanillaBackport, branch 1.21.1. See THIRD_PARTY_NOTICES.md.
package com.haugen.redux.client.entity.nautilus;
import com.haugen.redux.content.ocean.NautilusContent;

import com.haugen.redux.entity.nautilus.AbstractNautilus;
import com.haugen.redux.item.NautilusArmorItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

@Environment(EnvType.CLIENT)
public class NautilusRenderer<T extends AbstractNautilus> extends AgeableMobRenderer<T, NautilusModel<T>> {
    private static final ResourceLocation NAUTILUS_LOCATION = com.haugen.redux.MinecraftRedux.id("textures/entity/nautilus/nautilus.png");
    private static final ResourceLocation NAUTILUS_BABY_LOCATION = com.haugen.redux.MinecraftRedux.id("textures/entity/nautilus/nautilus_baby.png");
    static final ResourceLocation NAUTILUS_SADDLE_LOCATION = com.haugen.redux.MinecraftRedux.id("textures/entity/nautilus/saddle/saddle.png");
    
    public NautilusRenderer(EntityRendererProvider.Context context) {
        super(context, new NautilusModel<>(context.bakeLayer(NautilusLayers.NAUTILUS)), new NautilusModel<>(context.bakeLayer(NautilusLayers.NAUTILUS_BABY)), 0.7F);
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
            NAUTILUS_SADDLE_LOCATION,
            AbstractNautilus::isSaddled,
            new NautilusModel<>(context.bakeLayer(NautilusLayers.NAUTILUS_SADDLE)),
            null
        ));
    }
    
    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return entity.isBaby() ? NAUTILUS_BABY_LOCATION : NAUTILUS_LOCATION;
    }
}