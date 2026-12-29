package com.oliver.daedalon.block;

import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

/** Pure horizontal transforms for persisted fountain proxy offsets. */
final class FountainPartOffsetTransform {
    private FountainPartOffsetTransform() {
    }

    static int rotatedX(int getX, int getZ, Rotation rotation) {
        return switch (rotation) {
            case NONE -> getX;
            case CLOCKWISE_90 -> -getZ;
            case CLOCKWISE_180 -> -getX;
            case COUNTERCLOCKWISE_90 -> getZ;
        };
    }

    static int rotatedZ(int getX, int getZ, Rotation rotation) {
        return switch (rotation) {
            case NONE -> getZ;
            case CLOCKWISE_90 -> getX;
            case CLOCKWISE_180 -> -getZ;
            case COUNTERCLOCKWISE_90 -> -getX;
        };
    }

    static int mirroredX(int getX, Mirror mirror) {
        return mirror == Mirror.FRONT_BACK ? -getX : getX;
    }

    static int mirroredZ(int getZ, Mirror mirror) {
        return mirror == Mirror.LEFT_RIGHT ? -getZ : getZ;
    }
}
