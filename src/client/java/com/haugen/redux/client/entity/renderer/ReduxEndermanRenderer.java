package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.client.entity.base.BaseEndermanModel;
import com.haugen.redux.client.entity.base.EndermanGlowLayer;
import com.haugen.redux.client.entity.base.EndermanHeldBlockLayer;
import com.haugen.redux.constants.EndermanConstantAnimations;
import com.haugen.redux.entity.base.EndermanMovementAnimation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoReplacedEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.renderer.GeoReplacedEntityRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Uses the supplied geometry and UV layout while retaining vanilla Enderman behavior. */
public class ReduxEndermanRenderer extends GeoReplacedEntityRenderer<EnderMan, ReduxEndermanRenderer.Animations> {
    public ReduxEndermanRenderer(EntityRendererProvider.Context context) {
        super(context, new BaseEndermanModel<>(MinecraftRedux.id("default_enderman"), true,
                MinecraftRedux.id("enderman/enderman"), MinecraftRedux.id("enderman")), new Animations());
        shadowRadius = 0.5F;
        addRenderLayer(new EndermanGlowLayer<>(this,
                MinecraftRedux.id("textures/entity/enderman/enderman_glow.png")));
        addRenderLayer(new EndermanHeldBlockLayer<>(this, this::getCurrentEntity));
    }

    @Override
    public Vec3 getRenderOffset(EnderMan entity, float partialTick) {
        return entity.isCreepy()
                ? new Vec3(entity.getRandom().nextGaussian() * 0.02, 0, entity.getRandom().nextGaussian() * 0.02)
                : super.getRenderOffset(entity, partialTick);
    }

    public static class Animations implements GeoReplacedEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        @Override
        public EntityType<?> getReplacingEntityType() {
            return EntityType.ENDERMAN;
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "movement", 5, state -> {
                EnderMan entity = (EnderMan) state.getData(DataTickets.ENTITY);
                EndermanMovementAnimation.updateSpeed(state, entity, entity.isCreepy());
                boolean carrying = entity.getCarriedBlock() != null;
                return state.setAndContinue(state.isMoving()
                        ? (entity.isCreepy()
                                ? (carrying ? EndermanConstantAnimations.RUN_HOLDING : EndermanConstantAnimations.RUN)
                                : (carrying ? EndermanConstantAnimations.WALK_HOLDING : EndermanConstantAnimations.WALK))
                        : (carrying ? EndermanConstantAnimations.IDLE_HOLDING : EndermanConstantAnimations.IDLE));
            }));
            controllers.add(new AnimationController<>(this, "angry", 5, state -> {
                EnderMan entity = (EnderMan) state.getData(DataTickets.ENTITY);
                return entity.isCreepy() ? state.setAndContinue(EndermanConstantAnimations.ANGRY) : PlayState.STOP;
            }));
            controllers.add(new AnimationController<>(this, "attack", 5, state -> {
                EnderMan entity = (EnderMan) state.getData(DataTickets.ENTITY);
                return entity.getCarriedBlock() == null && entity.getAttackAnim(state.getPartialTick()) > 0
                        ? state.setAndContinue(EndermanConstantAnimations.ATTACK) : PlayState.STOP;
            }));
        }
    }
}
