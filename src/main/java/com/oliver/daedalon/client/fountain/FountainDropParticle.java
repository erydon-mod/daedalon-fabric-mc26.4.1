package com.oliver.daedalon.client.fountain;

import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.Camera;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;

/** Ordinary lit sprite prototype; deliberately not advertised as refractive shader water. */
final class FountainDropParticle extends SingleQuadParticle {
    private final SpriteSet sprites;
    private final double landingY;
    private final float dropletScale;
    private int splashAge = -1;

    FountainDropParticle(ClientLevel world, SpriteSet sprites,
                         double x, double y, double z, double velocityX, double velocityY, double velocityZ, double landingY,
                         int color, float dropletScale) {
        super(world, x, y, z, sprites.first());
        this.sprites = sprites;
        this.landingY = landingY;
        this.yd = velocityY;
        this.xd = velocityX;
        this.zd = velocityZ;
        this.dropletScale = dropletScale;
        lifetime = FountainSprayPlan.MAX_AGE;
        hasPhysics = false;
        quadSize = dropletScale;
        setColor(channel(color, 16), channel(color, 8), channel(color, 0));
        setAlpha(0.9F);
        setSprite(sprites.get(0, 1));
    }

    private static float channel(int color, int shift) {
        return 0.3F + 0.7F * ((color >> shift) & 255) / 255.0F;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (++age >= lifetime) {
            remove();
        } else if (splashAge >= 0) {
            if (++splashAge >= 4) {
                remove();
            } else {
                quadSize = FountainSprayPlan.splashScale(dropletScale, splashAge);
                setAlpha(0.85F - splashAge * 0.18F);
            }
        } else {
            yd = FountainSprayPlan.velocityAfterTick(yd);
            double nextY = y + yd;
            if (yd < 0 && nextY <= landingY) {
                setPos(x + xd, landingY + 0.006, z + zd);
                yd = 0;
                splashAge = 0;
                quadSize = FountainSprayPlan.splashScale(dropletScale, 0);
                setAlpha(0.85F);
                // Both dedicated sprites are neutral, so landing retains the droplet's tint.
                setSprite(sprites.get(1, 1));
            } else {
                setPos(x + xd, nextY, z + zd);
            }
        }
    }

    @Override
    public float getQuadSize(float tickDelta) {
        // The smooth drop fills half its texture instead of the old vanilla sprite's quarter.
        return splashAge < 0 ? quadSize * 0.5F : quadSize;
    }

    @Override
    public void extract(net.minecraft.client.renderer.state.level.QuadParticleRenderState output, Camera camera, float delta) {
        if (splashAge < 0) {
            super.extract(output, camera, delta);
            return;
        }
        // Landed droplets are horizontal, without interpolating their altitude.
        var origin = camera.position();
        output.add(getLayer(), (float) (x - origin.x), (float) (y - origin.y), (float) (z - origin.z),
                -.70710677f, 0, 0, .70710677f, quadSize, getU0(), getU1(), getV0(), getV1(),
                net.minecraft.util.ARGB.colorFromFloat(alpha, rCol, gCol, bCol), getLightCoords(delta));
    }

    @Override public Layer getLayer() { return Layer.TRANSLUCENT; }
}
