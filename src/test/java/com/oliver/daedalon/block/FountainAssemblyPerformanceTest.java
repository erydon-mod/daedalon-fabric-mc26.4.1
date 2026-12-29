package com.oliver.daedalon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Exercises real assembled shapes, not only enum and source-text assertions. */
final class FountainAssemblyPerformanceTest {
    @Test
    void cachedCellRetainsVanillaBoxOrderAndRayIntersections() {
        VoxelShape source = Shapes.joinUnoptimized(
                Shapes.create(0, .125, 0, .75, .625, 1),
                Shapes.create(.25, .5, .25, 1, .875, .75),
                net.minecraft.world.phys.shapes.BooleanOp.OR);
        VoxelShape cell = FountainPartShape.cache(source);
        assertEquals(source.toAabbs(), cell.toAabbs());
        assertSame(cell.toAabbs(), cell.toAabbs());
        for (Direction direction : Direction.values()) {
            Vec3 center = new Vec3(.5, .5, .5);
            Vec3 start = center.relative(direction, 2);
            var expected = source.clip(start, center, BlockPos.ZERO);
            var hit = cell.clip(start, center, BlockPos.ZERO);
            assertEquals(expected.getLocation(), hit.getLocation());
            assertEquals(expected.getDirection(), hit.getDirection());
        }
    }

    @Test
    void measuresFullDryAndWetAssemblies() {
        for (FountainBasinBlock.Style style : FountainBasinBlock.Style.values()) {
            for (boolean filled : new boolean[]{false, true}) {
                long start = System.nanoTime();
                VoxelShape[] collision = FountainBasinGeometry.copyCollisionPartShapes(
                        style, FountainBasinBlock.Size.LARGE);
                VoxelShape[] outline = FountainBasinGeometry.copyOutlinePartShapes(
                        style, FountainBasinBlock.Size.LARGE, filled);
                double base = style.basinFloorY(FountainBasinBlock.Size.LARGE);
                VoxelShape plinth = Shapes.create(0.0, base, 0.0, 1.0, base + 2.0, 1.0);
                FountainAssemblyLayout.mergeIntoParts(collision, plinth);
                FountainAssemblyLayout.mergeIntoParts(outline, plinth);
                base += 2.0;
                for (FountainBowlModel.Size size : FountainBowlModel.sequence(FountainBowlModel.TierCount.THREE)) {
                    FountainAssemblyLayout.mergeIntoParts(collision,
                            FountainBowlModel.collisionShape(style.bowlStyle(), size).move(0, base, 0));
                    FountainAssemblyLayout.mergeIntoParts(outline,
                            FountainBowlModel.outlineShape(style.bowlStyle(), size, filled).move(0, base, 0));
                    base += style.bowlStyle().connectionRise(size);
                }
                System.out.printf("FOUNTAIN_LAYOUT %s filled=%s elapsed_ms=%.3f%n",
                        style, filled, (System.nanoTime() - start) / 1_000_000.0D);
                assertEquals(FountainBasinGeometry.PART_SHAPE_COUNT, collision.length);
                // Check that cheaper construction did not defer a large cost to
                // the repeated picking/movement operations used during play.
                Vec3 rayStart = new Vec3(-1, 0.5, 0.5);
                Vec3 rayEnd = new Vec3(2, 0.5, 0.5);
                AABB movingBox = new AABB(-0.6, 0.05, 0.1, -0.1, 0.9, 0.9);
                start = System.nanoTime();
                int queries = 0;
                for (int repeat = 0; repeat < 100; repeat++) {
                    for (int part = 0; part < outline.length; part++) {
                        if (!outline[part].isEmpty()) {
                            outline[part].clip(rayStart, rayEnd, BlockPos.ZERO);
                            collision[part].collide(Direction.Axis.X, movingBox, 1.0);
                            queries++;
                        }
                    }
                }
                System.out.printf("FOUNTAIN_QUERIES %s filled=%s pairs=%d elapsed_ms=%.3f%n",
                        style, filled, queries, (System.nanoTime() - start) / 1_000_000.0D);
            }
        }
    }
}
