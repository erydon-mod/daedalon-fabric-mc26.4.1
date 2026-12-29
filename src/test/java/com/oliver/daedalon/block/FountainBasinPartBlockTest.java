package com.oliver.daedalon.block;

import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class FountainBasinPartBlockTest {
    private static final int OFFSET_Y = 3;

    @Test
    void rotationsTransformEveryHorizontalOffset() {
        for (int getX = -2; getX <= 2; getX++) {
            for (int getZ = -2; getZ <= 2; getZ++) {
                assertRotatedOffset(
                        getX,
                        getZ,
                        Rotation.NONE,
                        getX,
                        getZ
                );
                assertRotatedOffset(
                        getX,
                        getZ,
                        Rotation.CLOCKWISE_90,
                        -getZ,
                        getX
                );
                assertRotatedOffset(
                        getX,
                        getZ,
                        Rotation.CLOCKWISE_180,
                        -getX,
                        -getZ
                );
                assertRotatedOffset(
                        getX,
                        getZ,
                        Rotation.COUNTERCLOCKWISE_90,
                        getZ,
                        -getX
                );
            }
        }
    }

    @Test
    void mirrorsTransformEveryHorizontalOffset() {
        for (int getX = -2; getX <= 2; getX++) {
            for (int getZ = -2; getZ <= 2; getZ++) {
                assertMirroredOffset(
                        getX,
                        getZ,
                        Mirror.NONE,
                        getX,
                        getZ
                );
                assertMirroredOffset(
                        getX,
                        getZ,
                        Mirror.LEFT_RIGHT,
                        getX,
                        -getZ
                );
                assertMirroredOffset(
                        getX,
                        getZ,
                        Mirror.FRONT_BACK,
                        -getX,
                        getZ
                );
            }
        }
    }

    @Test
    void structureTransformsKeepEveryPartOwnedByItsTransformedAnchor() {
        BlockPos anchor = new BlockPos(10, 64, 20);
        BlockPos pivot = new BlockPos(3, 0, -5);
        for (Mirror mirror : Mirror.values()) {
            for (Rotation rotation : Rotation.values()) {
                BlockPos transformedAnchor = StructureTemplate.transform(
                        anchor,
                        mirror,
                        rotation,
                        pivot
                );
                for (int getX = -2; getX <= 2; getX++) {
                    for (int getZ = -2; getZ <= 2; getZ++) {
                        BlockPos transformedPart = StructureTemplate.transform(
                                anchor.offset(getX, OFFSET_Y, getZ),
                                mirror,
                                rotation,
                                pivot
                        );
                        int mirroredX = FountainPartOffsetTransform.mirroredX(getX, mirror);
                        int mirroredZ = FountainPartOffsetTransform.mirroredZ(getZ, mirror);
                        int transformedX = FountainPartOffsetTransform.rotatedX(
                                mirroredX,
                                mirroredZ,
                                rotation
                        );
                        int transformedZ = FountainPartOffsetTransform.rotatedZ(
                                mirroredX,
                                mirroredZ,
                                rotation
                        );
                        BlockPos resolvedAnchor = transformedPart.offset(
                                -transformedX,
                                -OFFSET_Y,
                                -transformedZ
                        );
                        assertEquals(transformedAnchor, resolvedAnchor);
                    }
                }
            }
        }
    }

    private static void assertRotatedOffset(int sourceX,
                                            int sourceZ,
                                            Rotation rotation,
                                            int expectedX,
                                            int expectedZ) {
        assertEquals(
                expectedX,
                FountainPartOffsetTransform.rotatedX(sourceX, sourceZ, rotation)
        );
        assertEquals(
                expectedZ,
                FountainPartOffsetTransform.rotatedZ(sourceX, sourceZ, rotation)
        );
    }

    private static void assertMirroredOffset(int sourceX,
                                             int sourceZ,
                                             Mirror mirror,
                                             int expectedX,
                                             int expectedZ) {
        assertEquals(
                expectedX,
                FountainPartOffsetTransform.mirroredX(sourceX, mirror)
        );
        assertEquals(
                expectedZ,
                FountainPartOffsetTransform.mirroredZ(sourceZ, mirror)
        );
    }
}
