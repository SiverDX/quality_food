package de.cadentem.quality_food.gametest.compat.farmandcharm;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.capability.LevelData;
import de.cadentem.quality_food.config.QualityConfig;
import de.cadentem.quality_food.core.Quality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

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
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
            placeWithQuality(helper, BLOCK, fullyGrown(block("farm_and_charm:strawberry_crop").defaultBlockState()), Quality.GOLD);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            checkAllMinQuality(received(helper, player, item("farm_and_charm:strawberry")), Quality.IRON, "Harvested [farm_and_charm:strawberry]");
        });
    }

    /** Harvesting tomatoes (right-click) drops them with quality (rolled - the quality of the crop increases the chances, gold guarantees at least iron) */
    @GameTest(template = EMPTY)
    public static void tomatoHarvestGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
            placeWithQuality(helper, BLOCK, fullyGrown(block("farm_and_charm:tomato_crop").defaultBlockState()), Quality.GOLD);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            checkAllMinQuality(received(helper, player, item("farm_and_charm:tomato")), Quality.IRON, "Harvested [farm_and_charm:tomato]");
        });
    }

    /** Eating from a quality food block grants the nutrition bonus */
    @GameTest(template = EMPTY)
    public static void eatingFoodBlockGetsBonus(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            BlockState state = block("farm_and_charm:potato_with_roast_meat_block").defaultBlockState();

            int base = eatFromBlock(helper, player, BLOCK, state, Quality.NONE);
            int gained = eatFromBlock(helper, player, BLOCK, state, Quality.GOLD);

            int expected = (int) (base * QualityConfig.getNutritionMultiplier(Quality.GOLD));
            check(gained == expected, "Expected a food level of [" + expected + "] (base: " + base + ") but was [" + gained + "]");
        });
    }

    /** Tomato crops grow upwards - the new block keeps the quality */
    @GameTest(template = EMPTY)
    public static void tomatoGrowthInheritsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
            placeWithQuality(helper, BLOCK, block("farm_and_charm:tomato_crop").defaultBlockState(), Quality.DIAMOND);

            boolean grown = boneMealUntil(helper, player, BLOCK, () -> !helper.getBlockState(BLOCK.above()).isAir());
            check(grown, "[farm_and_charm:tomato_crop] did not grow into the block above - the crop is [" + helper.getBlockState(BLOCK) + "]");

            Quality quality = LevelData.get(helper.getLevel(), helper.absolutePos(BLOCK.above()));
            check(quality == Quality.DIAMOND, "Expected the grown block [" + helper.getBlockState(BLOCK.above()) + "] to have quality [DIAMOND] but was [" + quality + "]");
        });
    }
}
