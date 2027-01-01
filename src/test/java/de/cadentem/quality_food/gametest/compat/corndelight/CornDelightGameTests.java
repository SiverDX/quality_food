package de.cadentem.quality_food.gametest.compat.corndelight;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.gametest.TestSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.fullyGrown;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.placeWithQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;

/** Corn Delight - tall crops (from Mysterious Mountain Lib) are covered by the generic growth hook */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class CornDelightGameTests {
    private static final String MODID = "corn_delight";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Corn grows into an upper block (only through random ticks) - the new block keeps the quality */
    @GameTest(template = EMPTY)
    public static void cornGrowthInheritsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        ServerLevel level = helper.getLevel();
        BlockPos position = helper.absolutePos(BLOCK);

        helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
        placeWithQuality(helper, BLOCK, fullyGrown(block("corn_delight:corn_crop").defaultBlockState()), TestQuality.DIAMOND);
        // The upper block needs light to grow - the light engine needs a few ticks to update
        helper.setBlock(BLOCK.above().east(), Blocks.GLOWSTONE);

        new TestSteps().thenAfter(0, () -> { }).thenAfter(20, () -> {
            for (int attempt = 0; attempt < 500 && helper.getBlockState(BLOCK.above()).isAir(); attempt++) {
                level.getBlockState(position).randomTick(level, position, level.getRandom());
            }

            check(!helper.getBlockState(BLOCK.above()).isAir(), "The corn did not grow into the block above - the crop is [" + helper.getBlockState(BLOCK) + "]");

            Quality quality = LevelData.get(level, position.above());
            check(TestQuality.DIAMOND.matches(quality), "Expected the grown block [" + helper.getBlockState(BLOCK.above()) + "] to have quality [diamond] but was [" + TestQuality.of(quality) + "]");
        }).run(helper, () -> { });
    }
}
