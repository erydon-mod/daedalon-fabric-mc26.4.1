package com.oliver.daedalon.block;

import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

/** Invisible Large-only interaction cells: no item, mesh, block entity or custom ticking. */
public final class ObeliskPartBlock extends Block implements SimpleWaterloggedBlock {
    public static final IntegerProperty OFFSET_X = IntegerProperty.create("offset_x", 0, 2);
    public static final IntegerProperty OFFSET_Y = IntegerProperty.create("offset_y", 0, 4);
    public static final IntegerProperty OFFSET_Z = IntegerProperty.create("offset_z", 0, 2);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public ObeliskPartBlock(Properties properties) {
        super(properties.dynamicShape().noTerrainParticles());
        registerDefaultState(getStateDefinition().any().setValue(OFFSET_X, 1).setValue(OFFSET_Y, 0)
                .setValue(OFFSET_Z, 1).setValue(WATERLOGGED, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OFFSET_X, OFFSET_Y, OFFSET_Z, WATERLOGGED);
    }
    public BlockState stateForOffset(BlockPos move) {
        return defaultBlockState().setValue(OFFSET_X, move.getX() + 1).setValue(OFFSET_Y, move.getY()).setValue(OFFSET_Z, move.getZ() + 1);
    }
    public static BlockPos anchorPos(BlockPos pos, BlockState state) {
        return pos.offset(1 - state.getValue(OFFSET_X), -state.getValue(OFFSET_Y), 1 - state.getValue(OFFSET_Z));
    }
    public static BlockPos resolveAnchorPos(BlockGetter world, BlockPos pos, BlockState state) {
        BlockPos anchor = anchorPos(pos, state);
        BlockState owner = world.getBlockState(anchor);
        return owner.getBlock() instanceof SizedDecorBlock && owner.getValue(SizedDecorBlock.SIZE) == SizedDecorBlock.Size.LARGE
                && ObeliskPartsGeometry.contains(owner, pos.subtract(anchor)) ? anchor : null;
    }
    public static boolean isOwnedBy(BlockState state, BlockPos pos, BlockPos anchor) {
        return state.getBlock() instanceof ObeliskPartBlock && anchorPos(pos, state).equals(anchor);
    }
    public static boolean isOrphaned(BlockGetter world, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof ObeliskPartBlock && resolveAnchorPos(world, pos, state) == null;
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return partShape(state, world, pos);
    }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return partShape(state, world, pos);
    }
    private static VoxelShape partShape(BlockState state, BlockGetter world, BlockPos pos) {
        BlockPos anchor = resolveAnchorPos(world, pos, state);
        return anchor == null ? Shapes.empty() : ObeliskPartsGeometry.collision(world.getBlockState(anchor),
                state.getValue(OFFSET_X) - 1, state.getValue(OFFSET_Y), state.getValue(OFFSET_Z) - 1);
    }
    @Override public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return TallDecorPlacement.placingIntoHelper(context) || isOrphaned(context.getLevel(), context.getClickedPos(), state);
    }
    @Override public VoxelShape getOcclusionShape(BlockState state) { return Shapes.empty(); }
    // Lighting may run off-thread: these must never resolve an owner or ask for a dynamic outline.
    @Override public int getLightDampening(BlockState state) { return 0; }
    @Override public boolean propagatesSkylightDown(BlockState state) { return true; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override public ItemStack getCloneItemStack(LevelReader world, BlockPos pos, BlockState state, boolean includeData) {
        BlockPos anchor = resolveAnchorPos(world, pos, state);
        return anchor == null ? ItemStack.EMPTY : world.getBlockState(anchor).getBlock().asItem().getDefaultInstance();
    }
    @Override public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        if (!world.isClientSide()) {
            BlockPos anchor = resolveAnchorPos(world, pos, state);
            if (anchor != null) world.destroyBlock(anchor, !player.isCreative(), player);
        }
        return super.playerWillDestroy(world, pos, state, player);
    }
    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        BlockState next = world.getBlockState(pos);
        // World.breakBlock leaves the previous fluid in the cell. Installing another block leaves the owner intact.
        if (!world.isClientSide() && next == state.getFluidState().createLegacyBlock()) {
            BlockPos anchor = resolveAnchorPos(world, pos, state);
            if (anchor != null) world.destroyBlock(anchor, true);
        }
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }
    @Override public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }
    @Override public boolean canPlaceLiquid(net.minecraft.world.entity.LivingEntity player, BlockGetter world, BlockPos pos, BlockState state, FluidState fluid) {
        BlockPos anchor = resolveAnchorPos(world, pos, state);
        return anchor != null && !state.getValue(WATERLOGGED) && fluid.getType() == Fluids.WATER
                && ObeliskPartsGeometry.allowsWater(world.getBlockState(anchor),
                state.getValue(OFFSET_X) - 1, state.getValue(OFFSET_Y), state.getValue(OFFSET_Z) - 1);
    }
    @Override public boolean placeLiquid(LevelAccessor world, BlockPos pos, BlockState state, FluidState fluid) {
        if (!canPlaceLiquid(null, world, pos, state, fluid)) return false;
        if (!world.isClientSide()) {
            world.setBlock(pos, state.setValue(WATERLOGGED, true), Block.UPDATE_ALL);
            world.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        }
        return true;
    }
    @Override public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world,
                net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                BlockPos neighborPos, BlockState neighbor, net.minecraft.util.RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        return super.updateShape(state, world, ticks, pos, direction, neighborPos, neighbor, random);
    }
    @Override public BlockState rotate(BlockState state, Rotation rotation) {
        int x = state.getValue(OFFSET_X) - 1, z = state.getValue(OFFSET_Z) - 1;
        return state.setValue(OFFSET_X, FountainPartOffsetTransform.rotatedX(x, z, rotation) + 1)
                .setValue(OFFSET_Z, FountainPartOffsetTransform.rotatedZ(x, z, rotation) + 1);
    }
    @Override public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(OFFSET_X, FountainPartOffsetTransform.mirroredX(state.getValue(OFFSET_X) - 1, mirror) + 1)
                .setValue(OFFSET_Z, FountainPartOffsetTransform.mirroredZ(state.getValue(OFFSET_Z) - 1, mirror) + 1);
    }
}
