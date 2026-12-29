package com.oliver.daedalon.block;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * A fountain cell is immutable once assembled. Keep the same grid and plane
 * coordinates, and let vanilla pick rays reuse the ordered boxes on later hits.
 * No box list is allocated for cells used only by movement and collision.
 */
final class FountainPartShape extends VoxelShape {
    private final DoubleList x;
    private final DoubleList y;
    private final DoubleList z;
    private volatile List<AABB> boxes;

    private FountainPartShape(VoxelShape source) {
        super(source.shape);
        x = source.getCoords(Direction.Axis.X);
        y = source.getCoords(Direction.Axis.Y);
        z = source.getCoords(Direction.Axis.Z);
    }

    static VoxelShape cache(VoxelShape source) {
        if (source.isEmpty() || source == Shapes.block() || source instanceof FountainPartShape) return source;
        return new FountainPartShape(source);
    }

    @Override
    public DoubleList getCoords(Direction.Axis axis) {
        return switch (axis) {
            case X -> x;
            case Y -> y;
            case Z -> z;
        };
    }

    @Override
    public List<AABB> toAabbs() {
        List<AABB> result = boxes;
        if (result == null) {
            result = List.copyOf(super.toAabbs());
            boxes = result;
        }
        return result;
    }
}
