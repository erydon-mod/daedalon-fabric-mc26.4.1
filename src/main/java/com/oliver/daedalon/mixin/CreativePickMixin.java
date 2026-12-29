package com.oliver.daedalon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.oliver.daedalon.item.DaedalonBlockPick;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class CreativePickMixin {
    @WrapOperation(method = "handlePickItemFromBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getCloneItemStack(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack daedalon$pickItem(BlockState state, LevelReader world, BlockPos pos, boolean includeData,
                                       Operation<ItemStack> original) {
        return DaedalonBlockPick.owns(state) ? DaedalonBlockPick.pick(world, pos, state, includeData)
                : original.call(state, world, pos, includeData);
    }
}
