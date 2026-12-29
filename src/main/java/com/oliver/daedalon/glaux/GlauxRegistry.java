package com.oliver.daedalon.glaux;

import net.minecraft.world.level.block.state.BlockBehaviour;
import com.oliver.daedalon.registry.ModItems;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

public final class GlauxRegistry {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("daedalon", "glaux");
    public static final GlauxBlock BLOCK = new GlauxBlock(BlockBehaviour.Properties.of().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, ID))
            .strength(3.0F, 6.0F).sound(BlockSoundSets.METAL).noOcclusion()
            .pushReaction(PushReaction.IMMOVEABLE));
    public static final BlockItem ITEM = new GlauxItem(BLOCK, new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, ID)).useBlockDescriptionPrefix());
    private static BlockEntityType<GlauxBlockEntity> type;
    private GlauxRegistry() { }
    public static synchronized void register() {
        if (type != null) return;
        Registry.register(BuiltInRegistries.BLOCK, ID, BLOCK);
        ModItems.registerBlockItem(ID, ITEM);
        type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ID,
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(GlauxBlockEntity::new, BLOCK).build());
    }
    public static BlockEntityType<GlauxBlockEntity> blockEntityType() {
        if (type == null) throw new IllegalStateException("Glaux has not been registered");
        return type;
    }
    public static boolean isGlaux(BlockState state) { return state != null && state.getBlock() == BLOCK; }
    public static BlockPos basePos(BlockGetter world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return isGlaux(state) && state.getValue(GlauxBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos.immutable();
    }
}
