package com.oliver.daedalon.registry;

import com.oliver.daedalon.Daedalon;
import com.oliver.daedalon.block.FountainBasinBlock;
import com.oliver.daedalon.block.entity.FountainBasinBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

public final class ModBlockEntities {
    private static BlockEntityType<FountainBasinBlockEntity> fountainBasin;

    private ModBlockEntities() {
    }

    public static void register() {
        if (fountainBasin != null) {
            return;
        }
        Block[] basinBlocks = ModBlocks.blocks().stream()
                .filter(block -> block instanceof FountainBasinBlock)
                .toArray(Block[]::new);
        fountainBasin = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(Daedalon.MOD_ID, "fountain_basin"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(
                        FountainBasinBlockEntity::new,
                        basinBlocks
                ).build()
        );
    }

    public static BlockEntityType<FountainBasinBlockEntity> fountainBasin() {
        if (fountainBasin == null) {
            throw new IllegalStateException("ModBlockEntities.register() must run before basin creation");
        }
        return fountainBasin;
    }
}
