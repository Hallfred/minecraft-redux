package com.haugen.redux.client.particle;

import com.haugen.redux.particle.GeyserBaseParticleOptions;
import com.haugen.redux.particle.GeyserParticleOptions;
import com.haugen.redux.registry.ReduxParticleTypes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BaseAshSmokeParticle;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public final class GeyserParticles {
    private GeyserParticles() {
    }

    public static final class EruptionProvider implements ParticleProvider<GeyserParticleOptions> {
        @Override
        public Particle createParticle(GeyserParticleOptions options, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new EruptionParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, options);
        }
    }

    public static final class BaseProvider implements ParticleProvider<GeyserBaseParticleOptions> {
        private final SpriteSet sprites;

        public BaseProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(GeyserBaseParticleOptions options, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            RandomSource random = level.getRandom();
            return new BaseParticle(level,
                    x + (random.nextFloat() - 0.5F) * 0.5F,
                    y + (random.nextFloat() - 0.5F) * 0.5F + 0.2F,
                    z + (random.nextFloat() - 0.5F) * 0.5F,
                    xSpeed, ySpeed, zSpeed,
                    options.burstImpulseBase() + 0.25F + options.waterBlocks(),
                    3.0F + 0.125F * options.waterBlocks(), this.sprites);
        }
    }

    public static final class PlumeProvider implements ParticleProvider<GeyserParticleOptions> {
        private final SpriteSet sprites;

        public PlumeProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(GeyserParticleOptions options, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            RandomSource random = level.getRandom();
            return new PlumeParticle(level,
                    x + (random.nextFloat() - 0.5F) * 0.2F,
                    y + random.nextFloat(),
                    z + (random.nextFloat() - 0.5F) * 0.2F,
                    xSpeed, ySpeed, zSpeed, options, this.sprites);
        }
    }

    private static final class EruptionParticle extends NoRenderParticle {
        private final int waterBlocks;
        private final double xSpeed;
        private final double ySpeed;
        private final double zSpeed;
        private final GeyserParticleOptions plumeOptions;
        private final GeyserBaseParticleOptions baseOptions;
        private final GeyserBaseParticleOptions poofOptions;

        private EruptionParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
                                 double zSpeed, GeyserParticleOptions options) {
            super(level, x, y, z);
            this.xSpeed = xSpeed;
            this.ySpeed = ySpeed;
            this.zSpeed = zSpeed;
            this.waterBlocks = options.waterBlocks();
            this.lifetime = 20;
            this.plumeOptions = new GeyserParticleOptions(ReduxParticleTypes.GEYSER_PLUME.get(), this.waterBlocks);
            this.baseOptions = new GeyserBaseParticleOptions(ReduxParticleTypes.GEYSER_BASE.get(), this.waterBlocks, 1.5F);
            this.poofOptions = new GeyserBaseParticleOptions(ReduxParticleTypes.GEYSER_POOF.get(), this.waterBlocks, 2.0F);
        }

        @Override
        public void tick() {
            super.tick();
            if (this.age % 2 == 0) {
                for (int i = 0; i < 2; i++) {
                    this.level.addParticle(this.baseOptions, this.x, this.y, this.z,
                            this.xSpeed, this.ySpeed, this.zSpeed);
                }
            }
            for (int i = 0; i < this.waterBlocks + 2; i++) {
                this.level.addParticle(this.plumeOptions, this.x, this.y, this.z,
                        this.xSpeed, this.ySpeed, this.zSpeed);
            }
            if (this.age % 10 == 0) {
                for (int i = 0; i < 20; i++) {
                    this.level.addParticle(this.poofOptions, this.x, this.y, this.z,
                            this.xSpeed, this.ySpeed, this.zSpeed);
                }
            }
        }
    }

    private static final class BaseParticle extends BaseAshSmokeParticle {
        private BaseParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
                             double zSpeed, float burstImpulse, float size, SpriteSet sprites) {
            super(level, x, y, z, burstImpulse, burstImpulse, burstImpulse,
                    xSpeed, ySpeed, zSpeed, size, sprites, 0.0F, 0, 0, true);
            this.friction = 0.725F;
            this.rCol = 1.0F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
            this.yd = Math.abs(this.yd);
            this.lifetime = (int) (25.0F * (0.8F + 0.2F * level.getRandom().nextFloat()));
        }
    }

    private static final class PlumeParticle extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final double startY;
        private final double maxY;
        private final float initialPropulsion;
        private final float horizontalSprayX;
        private final float horizontalSprayZ;
        private final float minSize;
        private final float maxSize;
        private boolean done;

        private PlumeParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
                              double zSpeed, GeyserParticleOptions options, SpriteSet sprites) {
            super(level, x, y, z, xSpeed, ySpeed, zSpeed);
            int plumeHeight = 5 * Math.max(1, options.waterBlocks());
            this.hasPhysics = true;
            this.speedUpWhenYMotionIsBlocked = true;
            this.lifetime = plumeHeight * 5;
            this.yd = 0.0;
            this.startY = y;
            this.maxY = y + plumeHeight - 1.0;
            this.horizontalSprayX = (level.getRandom().nextFloat() - 0.5F) * 0.2F;
            this.horizontalSprayZ = (level.getRandom().nextFloat() - 0.5F) * 0.2F;
            this.friction = 1.0F;
            this.initialPropulsion = (options.waterBlocks() == 1 ? 1.5F : 1.0F) * plumeHeight * 1.45F;
            this.gravity = -this.initialPropulsion;
            float size = this.quadSize * 0.75F;
            this.minSize = size * (2.0F + plumeHeight / 8.0F);
            this.maxSize = size * (3.0F + plumeHeight / 8.0F);
            this.quadSize = this.minSize;
            this.sprites = sprites;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            if (!this.done && (this.yd < 0.0 || this.y > this.maxY || this.y == this.yo)) {
                this.lifetime = Math.min(this.lifetime, this.age + 5);
                this.friction = 0.0F;
                this.done = true;
            }
            double yProgress = Mth.clamp((this.y - this.startY) / (this.maxY - this.startY), 0.0, 1.0);
            this.gravity = this.initialPropulsion * (float) Math.pow(yProgress, 3.0) * 0.12F;
            this.xd = yProgress * this.horizontalSprayX;
            this.zd = yProgress * this.horizontalSprayZ;
            this.setSpriteFromAge(this.sprites);
            this.quadSize = this.minSize + (float) (yProgress * (this.maxSize - this.minSize));
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }
    }
}
