package com.oliver.daedalon.registry;

import com.oliver.daedalon.Daedalon;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

public final class ModParticles {
    public static final SimpleParticleType FOUNTAIN_DROP = FabricParticleTypes.simple();

    private ModParticles() { }

    public static void register() {
        Registry.register(BuiltInRegistries.PARTICLE_TYPE,
                Identifier.fromNamespaceAndPath(Daedalon.MOD_ID, "fountain_drop"), FOUNTAIN_DROP);
    }
}
