package de.cadentem.quality_food.gametest.compat.collectorsreap;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.config.QualityConfig;
import de.cadentem.quality_food.core.Quality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllMinQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.eatFromBlock;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.fullyGrown;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.item;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.placeWithQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.received;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.useOn;

/** Collector's Reap - fruit bushes and cakes are covered by the generic hooks (no mod specific mixins) */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class CollectorsReapGameTests {
    private static final String MODID = "collectorsreap";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Harvesting pomegranates (right-click) drops them with quality (rolled - the quality of the bush increases the chances, gold guarantees at least iron) */
    @GameTest(template = EMPTY)
    public static void pomegranateHarvestGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            placeWithQuality(helper, BLOCK, fullyGrown(block("collectorsreap:pomegranate_bush").defaultBlockState()), Quality.GOLD);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            checkAllMinQuality(received(helper, player, item("collectorsreap:pomegranate")), Quality.IRON, "Harvested [collectorsreap:pomegranate]");
        });
    }

    /** Eating from a quality cake grants the nutrition bonus */
    @GameTest(template = EMPTY)
    public static void eatingCakeGetsBonus(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            BlockState state = block("collectorsreap:lime_cake").defaultBlockState();

            int base = eatFromBlock(helper, player, BLOCK, state, Quality.NONE);
            int gained = eatFromBlock(helper, player, BLOCK, state, Quality.GOLD);

            int expected = (int) (base * QualityConfig.getNutritionMultiplier(Quality.GOLD));
            check(gained == expected, "Expected a food level of [" + expected + "] (base: " + base + ") but was [" + gained + "]");
        });
    }
}
