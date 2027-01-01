package com.oliver.daedalon.gametest;

import com.oliver.daedalon.block.EntasisColumnBlock;
import com.oliver.daedalon.block.EntasisProfile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Direct section edits must be resolved by the server tick, including surviving neighbours. */
public final class EntasisGameTests {
    private static final String COLUMN_ID = "daedalon:aganite_entasis_column";

    @GameTest
    public void editorUndo(GameTestHelper context) {
        BlockPos bottom = context.absolutePos(new BlockPos(2, 2, 2));
        BlockState one = column(COLUMN_ID).defaultBlockState();
        // Axiom may write in any order. Every incoming state here has a foot.
        for (int y = 18; y >= 0; y--) setSection(context, bottom.above(y), one);
        context.assertTrue(context.getLevel().getBlockState(bottom.above(10)).getValue(EntasisColumnBlock.BASE),
                "Fixture must bypass the normal placement callback");
        context.runAtTickTime(3, () -> {
            assertStack(context, bottom, 19, COLUMN_ID);
            setSection(context, bottom.above(9), Blocks.AIR.defaultBlockState());
            setSection(context, bottom.above(5), one);
        });
        context.runAtTickTime(6, () -> {
            assertStack(context, bottom, 9, COLUMN_ID);
            assertStack(context, bottom.above(10), 9, COLUMN_ID);
            // Pasting the cut piece back joins both stacks.
            setSection(context, bottom.above(9), one);
        });
        context.runAtTickTime(9, () -> {
            assertStack(context, bottom, 19, COLUMN_ID);
            context.succeed();
        });
    }

    @GameTest
    public void editorReplacement(GameTestHelper context) {
        String agedId = "daedalon:aganite_aged_entasis_column";
        BlockPos bottom = context.absolutePos(new BlockPos(2, 2, 2));
        BlockState one = column(COLUMN_ID).defaultBlockState();
        BlockState aged = column(agedId).defaultBlockState();
        for (int y = 0; y < 8; y++) setSection(context, bottom.above(y), one);
        context.runAtTickTime(3, () -> {
            assertStack(context, bottom, 8, COLUMN_ID);
            setSection(context, bottom.above(2), aged);
            setSection(context, bottom.above(3), one);
            setSection(context, bottom.above(3), aged);
            setSection(context, bottom.above(7), Blocks.STONE.defaultBlockState());
        });
        context.runAtTickTime(6, () -> {
            assertStack(context, bottom, 2, COLUMN_ID);
            assertStack(context, bottom.above(2), 2, agedId);
            assertStack(context, bottom.above(4), 3, COLUMN_ID);
            context.assertTrue(context.getLevel().getBlockState(bottom.above(7)).is(Blocks.STONE),
                    "Refresh must never replace a non-column block");
            setSection(context, bottom.above(4), one.setValue(EntasisColumnBlock.BASE, false));
        });
        context.runAtTickTime(9, () -> {
            assertStack(context, bottom.above(4), 3, COLUMN_ID);
            context.succeed();
        });
    }

    // Bypass placement and neighbour callbacks, as a direct editor write would.
    private static void setSection(GameTestHelper context, BlockPos pos, BlockState state) {
        var world = context.getLevel();
        var section = world.getChunk(pos.getX() >> 4, pos.getZ() >> 4).getSection(world.getSectionIndex(pos.getY()));
        section.setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state, true);
    }

    private static EntasisColumnBlock column(String blockId) {
        return (EntasisColumnBlock) BuiltInRegistries.BLOCK.getValue(Identifier.parse(blockId));
    }

    private static void assertStack(GameTestHelper context, BlockPos bottom, int height, String blockId) {
        EntasisColumnBlock block = column(blockId);
        int taperHeight = Math.min(8, height);
        int taperStart = height - taperHeight;
        for (int y = 0; y < height; y++) {
            BlockState state = context.getLevel().getBlockState(bottom.above(y));
            int slice = y < taperStart ? EntasisProfile.STRAIGHT : EntasisProfile.slice(taperHeight, y - taperStart);
            context.assertTrue(state.is(block)
                    && state.getValue(EntasisColumnBlock.SLICE) == slice
                    && state.getValue(EntasisColumnBlock.BASE) == (y == 0),
                    "Incorrect slice or foot at cell " + y + " of a " + height + "-block shaft");
        }
    }
}
