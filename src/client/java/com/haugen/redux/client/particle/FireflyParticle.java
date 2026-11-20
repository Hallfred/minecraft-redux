package com.haugen.redux.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

public final class FireflyParticle extends TextureSheetParticle {
    private static final int MIN_LIFETIME = 200;
    private static final int MAX_LIFETIME = 300;
    private FireflyParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.friction = 0.96F;
        this.quadSize *= 1.125F;
        this.lifetime = MIN_LIFETIME + this.random.nextInt(MAX_LIFETIME - MIN_LIFETIME + 1);
        this.pickSprite(sprites);
        this.setAlpha(0.0F);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level.getBlockState(BlockPos.containing(this.x, this.y, this.z)).isAir()) {
            this.remove();
            return;
        }

        float progress = Mth.clamp((float) this.age / this.lifetime, 0.0F, 1.0F);
        float alpha = progress < 0.3F ? progress / 0.3F
                : progress > 0.5F ? (1.0F - progress) / 0.5F : 1.0F;
        this.setAlpha(alpha);
        if (this.random.nextInt(20) == 0) {
            this.setParticleSpeed(this.random.nextDouble() * 0.1 - 0.05,
                    this.random.nextDouble() * 0.1 - 0.05, this.random.nextDouble() * 0.1 - 0.05);
        }
    }

    public static final class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Factory(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            FireflyParticle particle = new FireflyParticle(level, x, y, z, this.sprites);
            particle.setParticleSpeed(level.random.nextDouble() * 0.1 - 0.05,
                    level.random.nextDouble() * 0.1 - 0.05, level.random.nextDouble() * 0.1 - 0.05);
            return particle;
        }
    }
}
