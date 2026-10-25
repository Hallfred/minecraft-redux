// Adapted from ItsBlackGear/VanillaBackport, branch 1.21.1. See THIRD_PARTY_NOTICES.md.
package com.haugen.redux.item;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;

public class NautilusArmorItem extends ArmorItem {
    private final ResourceLocation textureLocation;

    public NautilusArmorItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.BODY, properties);
        this.textureLocation = com.haugen.redux.MinecraftRedux.id("textures/entity/nautilus/armor/"
                + material.unwrapKey().orElseThrow().location().getPath() + ".png");
    }

    public ResourceLocation getTexture() {
        return this.textureLocation;
    }

    @Override
    public net.minecraft.world.item.component.ItemAttributeModifiers getDefaultAttributeModifiers() {
        if (!this.material.is(net.minecraft.world.item.ArmorMaterials.NETHERITE.unwrapKey().orElseThrow())) {
            return super.getDefaultAttributeModifiers();
        }
        var builder = net.minecraft.world.item.component.ItemAttributeModifiers.builder();
        var id = ResourceLocation.withDefaultNamespace("armor.body");
        var slot = net.minecraft.world.entity.EquipmentSlotGroup.BODY;
        builder.add(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, 19,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), slot);
        builder.add(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, this.material.value().toughness(),
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), slot);
        builder.add(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, this.material.value().knockbackResistance(),
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), slot);
        return builder.build();
    }
}
