package de.cadentem.quality_food.gametest.vanilla;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.gametest.TestQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;

/** The quality stored for block positions (see {@link LevelData} and {@link de.cadentem.quality_food.mixin.LevelMixin}) */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class LevelDataGameTests {
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Blocks which are not quality blocks themselves can still store quality (e.g. fruit leaves) - it has to be removed when they are replaced */
    @GameTest(template = EMPTY)
    public static void qualityIsRemovedWhenBlockIsReplaced(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos position = helper.absolutePos(BLOCK);

        helper.setBlock(BLOCK, Blocks.OAK_LEAVES);
        LevelData.set(level, position, TestQuality.DIAMOND.create());

        helper.setBlock(BLOCK, Blocks.AIR);
        checkQuality(level, position, TestQuality.NONE, "Leaves were replaced by air");

        // A quality block placed at the same position must not inherit the old quality
        helper.setBlock(BLOCK, Blocks.CAKE);
        checkQuality(level, position, TestQuality.NONE, "Cake placed where the quality leaves were");

        helper.succeed();
    }

    /** State changes of the same block (e.g. crop growth, leaves decay distance) keep the quality */
    @GameTest(template = EMPTY)
    public static void stateChangeKeepsQuality(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos crop = helper.absolutePos(BLOCK);
        BlockPos leaves = helper.absolutePos(BLOCK.east(2));

        helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
        helper.setBlock(BLOCK, Blocks.WHEAT);
        LevelData.set(level, crop, TestQuality.GOLD.create());
        helper.setBlock(BLOCK, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 5));
        checkQuality(level, crop, TestQuality.GOLD, "Grown wheat");

        helper.setBlock(BLOCK.east(2), Blocks.OAK_LEAVES);
        LevelData.set(level, leaves, TestQuality.IRON.create());
        helper.setBlock(BLOCK.east(2), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 3));
        checkQuality(level, leaves, TestQuality.IRON, "Leaves with a changed state");

        helper.succeed();
    }

    /** The quality of a harvested block is available for the drops - unrelated block changes must not affect it and it must not be re-used for later harvests */
    @GameTest(template = EMPTY)
    public static void harvestedQualityIsAvailableForDrops(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos position = helper.absolutePos(BLOCK);

        helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
        helper.setBlock(BLOCK, Blocks.WHEAT);
        LevelData.set(level, position, TestQuality.DIAMOND.create());

        helper.setBlock(BLOCK, Blocks.AIR);
        // Unrelated block change after the harvest (e.g. flowing water)
        helper.setBlock(BLOCK.east(2), Blocks.STONE);
        helper.setBlock(BLOCK.east(2), Blocks.AIR);

        check(TestQuality.DIAMOND.matches(LevelData.get(level, position, true)), "The quality of the harvested wheat is not available for its drops");

        // Planted without quality and harvested again
        helper.setBlock(BLOCK, Blocks.WHEAT);
        helper.setBlock(BLOCK, Blocks.AIR);
        check(TestQuality.NONE.matches(LevelData.get(level, position, true)), "The quality of the previous harvest was re-used");

        helper.succeed();
    }

    /** Entries loaded from the save are checked once their chunk is loaded - entries for blocks which cannot have quality are removed */
    @GameTest(template = EMPTY)
    public static void outdatedEntriesAreRemoved(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos air = helper.absolutePos(BLOCK);
        BlockPos stone = helper.absolutePos(BLOCK.east());
        BlockPos wheat = helper.absolutePos(BLOCK.east(2));
        BlockPos leaves = helper.absolutePos(BLOCK.east(4));

        helper.setBlock(BLOCK, Blocks.AIR);
        helper.setBlock(BLOCK.east(), Blocks.STONE);
        helper.setBlock(BLOCK.east(4), Blocks.OAK_LEAVES);
        // Placed last and without neighbors (a neighbor update could break the crop due to missing light)
        helper.setBlock(BLOCK.east(2).below(), Blocks.FARMLAND);
        helper.setBlock(BLOCK.east(2), Blocks.WHEAT);

        CompoundTag tag = new CompoundTag();

        for (BlockPos position : List.of(air, stone, wheat, leaves)) {
            tag.put(String.valueOf(position.asLong()), Quality.CODEC.encodeStart(NbtOps.INSTANCE, TestQuality.GOLD.create()).getOrThrow());
        }

        LevelData data = new LevelData();
        data.deserializeNBT(level.registryAccess(), tag);
        check(data.hasUnverified(), "Loaded entries should be unverified");

        for (BlockPos position : List.of(air, stone, wheat, leaves)) {
            data.verify(level, new ChunkPos(position));
        }

        check(TestQuality.NONE.matches(data.get(air)), "Entry for air was not removed");
        check(TestQuality.NONE.matches(data.get(stone)), "Entry for stone was not removed");
        check(TestQuality.GOLD.matches(data.get(wheat)), "Entry for wheat was removed - block is [" + level.getBlockState(wheat) + "]");
        check(TestQuality.GOLD.matches(data.get(leaves)), "Entry for leaves was removed");
        check(!data.hasUnverified(), "All entries should have been verified");

        helper.succeed();
    }

    /** Older versions parse every key as a position - the stored items key is only written if there are stored items */
    @GameTest(template = EMPTY)
    public static void savedDataStaysReadableForOlderVersions(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LevelData data = new LevelData();
        data.set(helper.absolutePos(BLOCK), TestQuality.GOLD.create());

        CompoundTag tag = data.serializeNBT(level.registryAccess());

        for (String key : tag.getAllKeys()) {
            try {
                Long.parseLong(key);
            } catch (NumberFormatException exception) {
                throw new IllegalStateException("Saved data contains the non-position key [" + key + "]");
            }
        }

        helper.succeed();
    }

    private static void checkQuality(final ServerLevel level, final BlockPos position, final TestQuality expected, final String context) {
        Quality actual = LevelData.get(level, position);
        check(expected.matches(actual), context + " - expected quality [" + expected + "] but was [" + TestQuality.of(actual) + "]");
    }
}
