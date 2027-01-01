package com.oliver.daedalon.options;

import com.oliver.daedalon.block.LanternBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.GameType;

/** Exercise the same server transition checks as a submitted Creative draft. */
public final class LinkedEditGameTest {
    @GameTest
    public void lanternOwner(GameTestHelper test) {
        var world = test.getLevel();
        var base = test.absolutePos(new BlockPos(2, 2, 2));
        var part = base.above();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.CREATIVE);
        player.setPos(base.getX() + 1.5, base.getY(), base.getZ() + 0.5);
        var lamp = BuiltInRegistries.BLOCK.getValue(Identifier.parse("daedalon:glacium_aged_gothic_lantern"));
        var bright = lamp.defaultBlockState();
        var low = LanternBlock.withLight(bright, LanternBlock.Light.LOW);
        world.setBlock(base, bright, Block.UPDATE_ALL);
        test.assertTrue(OptionPolicy.anchor(world, part).equals(base), "Missing lantern owner");
        int original = Block.getId(bright);
        int[] path = {Block.getId(low)};
        test.assertFalse(Options.apply(player, world, part, part, original, path), "Incorrect owner was accepted");
        test.assertTrue(Options.apply(player, world, part, base, original, path), "Upper-cell edit was rejected");
        test.assertTrue(world.getBlockState(base) == low, "Owner did not retain the low setting");
        test.assertFalse(Options.apply(player, world, part, base, original, path), "Stale edit was accepted");
        int[] restore = {original};
        test.assertTrue(Options.apply(player, world, part, base, Block.getId(low), restore), "Restore failed");
        test.assertTrue(world.getBlockState(base) == bright, "Saved lantern fields did not round-trip");
        test.succeed();
    }
}
