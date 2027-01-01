package de.cadentem.quality_food.gametest.compat.farmandcharm;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.gametest.TestQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.boneMealUntil;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllMinQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.eatFromBlock;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.fullyGrown;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.item;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.placeWithQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.received;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.useOn;

/** Farm & Charm - crops, food blocks and growth are covered by the generic hooks (no mod specific mixins) */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class FarmAndCharmGameTests {
    private static final String MODID = "farm_and_charm";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Harvesting strawberries (right-click) drops them with quality (rolled - the quality of the crop increases the chances, gold guarantees at least iron) */
    @GameTest(template = EMPTY)
    public static void strawberryHarvestGetsQuality(final GameTestHelper helper) {
        checkHarvest(helper, "farm_and_charm:strawberry_crop", "farm_and_charm:strawberry");
    }

    /** Harvesting tomatoes (right-click) drops them with quality (rolled - the quality of the crop increases the chances, gold guarantees at least iron) */
    @GameTest(template = EMPTY)
    public static void tomatoHarvestGetsQuality(final GameTestHelper helper) {
        checkHarvest(helper, "farm_and_charm:tomato_crop", "farm_and_charm:tomato");
    }

    /** Eating from a quality food block grants the nutrition bonus */
    @GameTest(template = EMPTY)
    public static void eatingFoodBlockGetsBonus(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            BlockState state = block("farm_and_charm:potato_with_roast_meat_block").defaultBlockState();
            int base = eatFromBlock(helper, player, BLOCK, state, TestQuality.NONE);
            int gained = eatFromBlock(helper, player, BLOCK, state, TestQuality.GOLD);

            int expected = (int) (base * TestQuality.GOLD.type().nutritionMultiplier());
            check(gained == expected, "Expected a food level of [" + expected + "] (base: " + base + ") but was [" + gained + "]");
        });
    }

    /** Tomato crops climb ropes above them - the crop turns into the body (same position) and the new head (above) keeps the quality */
    @GameTest(template = EMPTY)
    public static void tomatoGrowthInheritsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
            placeWithQuality(helper, BLOCK, block("farm_and_charm:tomato_crop").defaultBlockState(), TestQuality.DIAMOND);
            helper.setBlock(BLOCK.above(), block("farm_and_charm:rope"));

            boolean grown = boneMealUntil(helper, player, BLOCK, () -> helper.getBlockState(BLOCK.above()).is(block("farm_and_charm:tomato_crop")));
            check(grown, "[farm_and_charm:tomato_crop] did not grow into the block above - the crop is [" + helper.getBlockState(BLOCK) + "]");

            Quality quality = LevelData.get(helper.getLevel(), helper.absolutePos(BLOCK.above()));
            check(TestQuality.DIAMOND.matches(quality), "Expected the grown block [" + helper.getBlockState(BLOCK.above()) + "] to have quality [diamond] but was [" + TestQuality.of(quality) + "]");

            Quality base = LevelData.get(helper.getLevel(), helper.absolutePos(BLOCK));
            check(TestQuality.DIAMOND.matches(base), "Expected the base block [" + helper.getBlockState(BLOCK) + "] to keep quality [diamond] but was [" + TestQuality.of(base) + "]");
        });
    }

    private static void checkHarvest(final GameTestHelper helper, final String crop, final String drop) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
            placeWithQuality(helper, BLOCK, fullyGrown(block(crop).defaultBlockState()), TestQuality.GOLD);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            checkAllMinQuality(received(helper, player, item(drop)), TestQuality.IRON, "Harvested [" + drop + "]");
        });
    }
}
