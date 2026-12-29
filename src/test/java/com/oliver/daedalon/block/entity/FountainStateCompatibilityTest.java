package com.oliver.daedalon.block.entity;

import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class FountainStateCompatibilityTest {
    private static BlockState state;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // The JUnit bootstrap freezes the vanilla registry. Exercise the shared codec with a
        // registered directional, waterloggable block without mutating that global registry.
        state = Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.WATERLOGGED, true);
    }

    @Test
    void retainsPlinthOnlyPropertiesInLegacyComponents() {
        CompoundTag old = new CompoundTag();
        old.putString("Name", "daedalon:aganite_astragalos_plinth");
        CompoundTag properties = new CompoundTag();
        properties.putString("size", "large");
        properties.putString("offset", "false");
        properties.putString("facing", "east");
        properties.putString("waterlogged", "true");
        old.put("Properties", properties);
        var converted = FountainBasinBlockEntity.currentStateTag(old);
        assertEquals("daedalon:aganite_astragalos_plinth", converted.getStringOr("id", ""));
        assertEquals(properties, converted.getCompound("properties").orElseThrow());
        assertFalse(old.contains("id"));
    }

    @Test
    void reads1211StateWithoutChangingSource() {
        CompoundTag old = new CompoundTag();
        old.putString("Name", "minecraft:oak_stairs");
        CompoundTag properties = new CompoundTag();
        properties.putString("half", "bottom");
        properties.putString("shape", "straight");
        properties.putString("facing", "east");
        properties.putString("waterlogged", "true");
        old.put("Properties", properties);
        CompoundTag original = old.copy();

        assertSame(state, FountainBasinBlockEntity.PLINTH_CODEC.parse(NbtOps.INSTANCE, old).getOrThrow());
        assertSame(state, NbtUtils.readBlockState(BuiltInRegistries.BLOCK,
                FountainBasinBlockEntity.currentStateTag(old)));
        assertEquals(original, old);
    }

    @Test
    void nativeStateTakesPrecedenceAndResavesInCurrentFormat() {
        var tag = (CompoundTag) FountainBasinBlockEntity.PLINTH_CODEC.encodeStart(NbtOps.INSTANCE, state).getOrThrow();
        assertTrue(tag.contains("id"));
        assertTrue(tag.contains("properties"));
        assertFalse(tag.contains("Name"));
        tag.putString("Name", "minecraft:air");
        assertSame(tag, FountainBasinBlockEntity.currentStateTag(tag));
        assertSame(state, FountainBasinBlockEntity.PLINTH_CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
    }

    @Test
    void identifiesLegacyBowlsEvenWhenTheirBlocksNoLongerExist() {
        CompoundTag bowl = new CompoundTag();
        bowl.putString("Name", "daedalon:aganite_gothic_fountain_bowl");
        assertEquals("daedalon:aganite_gothic_fountain_bowl",
                FountainBasinBlockEntity.currentStateTag(bowl).getStringOr("id", ""));
    }
}
