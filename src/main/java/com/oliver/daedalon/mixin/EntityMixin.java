package com.oliver.daedalon.mixin;

import com.oliver.daedalon.block.FountainBasinBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Gives contained fountain water normal entity-water behaviour without a fluid block. */
@Mixin(net.minecraft.world.entity.EntityFluidInteraction.class)
abstract class EntityMixin {
    @Unique
    private float daedalon$containedFluidHeight;
    @Unique
    private boolean daedalon$containedFluidCell;

    /**
     * Reuses vanilla's existing fluid-cell walk instead of performing a second
     * allocation-heavy world scan for every entity. Only cells already visited
     * by Minecraft are checked for a fountain anchor or one of its proxy parts.
     */
    @Redirect(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/BlockGetter;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;"
            )
    )
    private FluidState daedalon$includeContainedFountainWater(BlockGetter world,
                                                              BlockPos pos,
                                                              Entity entity,
                                                              boolean applyCurrents) {
        daedalon$containedFluidHeight = 0.0F;
        daedalon$containedFluidCell = false;
        BlockState blockState = world.getBlockState(pos);
        FluidState fluidState = blockState.getFluidState();
        if (!fluidState.isEmpty()) {
            return fluidState;
        }

        double containedHeight = FountainBasinBlock.containedWaterSurfaceHeight(
                world,
                pos,
                blockState,
                entity.getBoundingBox()
        );
        if (containedHeight <= 0.0D) {
            return fluidState;
        }

        daedalon$containedFluidHeight = (float) containedHeight;
        daedalon$containedFluidCell = true;
        return Fluids.WATER.getSource();
    }

    @Redirect(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/material/FluidState;getHeight(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)F"
            )
    )
    private float daedalon$useContainedFountainWaterHeight(FluidState state,
                                                           BlockGetter world,
                                                           BlockPos pos) {
        if (daedalon$containedFluidCell) {
            return daedalon$containedFluidHeight;
        }
        return state.getHeight(world, pos);
    }

    @Redirect(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/material/FluidState;getFlow(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/Vec3;"
            )
    )
    private Vec3 daedalon$keepContainedFountainWaterStill(FluidState state,
                                                           BlockGetter world,
                                                           BlockPos pos) {
        return daedalon$containedFluidCell ? Vec3.ZERO : state.getFlow(world, pos);
    }
}
