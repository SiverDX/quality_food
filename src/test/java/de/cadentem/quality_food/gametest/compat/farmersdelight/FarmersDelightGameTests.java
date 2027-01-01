package de.cadentem.quality_food.gametest.compat.farmersdelight;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.gametest.TestSteps;
import de.cadentem.quality_food.gametest.TestUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vectorwing.farmersdelight.common.block.TomatoBlock;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.boneMealUntil;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllMinQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.findSlot;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.fullyGrown;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.item;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.placeWithQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.received;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.useOn;
import static de.cadentem.quality_food.gametest.compat.farmersdelight.CookingPotTestUtils.cookTomatoSauce;
import static de.cadentem.quality_food.gametest.compat.farmersdelight.CookingPotTestUtils.tomatoSauce;

/** Farmer's Delight - the blocks are covered by the generic hooks (interaction / cooking output / growth), the machines by mixins */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class FarmersDelightGameTests {
    private static final String MODID = "farmersdelight";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Harvesting a fully grown tomato vine (right-click) drops tomatoes with quality (rolled - the quality of the vine increases the chances, gold guarantees at least iron) */
    @GameTest(template = EMPTY)
    public static void tomatoHarvestGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
            placeWithQuality(helper, BLOCK, fullyGrown(block("farmersdelight:tomatoes").defaultBlockState()), TestQuality.GOLD);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            checkAllMinQuality(received(helper, player, item("farmersdelight:tomato")), TestQuality.IRON, "Harvested tomatoes");
        });
    }

    /**
     * Tomatoes climb ropes above them (random tick) - the new vine block keeps the quality <br>
     * Since Farmer's Delight 1.3.5 the climbing vine is a separate block ('tomatoes_on_rope')
     */
    @GameTest(template = EMPTY)
    public static void tomatoClimbingInheritsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        ServerLevel level = helper.getLevel();
        BlockPos position = helper.absolutePos(BLOCK);

        helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
        placeWithQuality(helper, BLOCK, fullyGrown(block("farmersdelight:tomatoes").defaultBlockState()), TestQuality.DIAMOND);
        helper.setBlock(BLOCK.above(), block("farmersdelight:rope"));
        // The vine only climbs with enough light - the light engine needs a few ticks to update
        helper.setBlock(BLOCK.east(), Blocks.GLOWSTONE);

        new TestSteps().thenAfter(0, () -> { }).thenAfter(20, () -> {
            for (int attempt = 0; attempt < 100 && helper.getBlockState(BLOCK.above()).is(block("farmersdelight:rope")); attempt++) {
                level.getBlockState(position).randomTick(level, position, level.getRandom());
            }

            BlockState climbed = helper.getBlockState(BLOCK.above());
            check(climbed.is(block("farmersdelight:tomatoes_on_rope")), "The tomato did not climb the rope - the block above is [" + climbed + "]");
            checkBlockQuality(helper, BLOCK.above(), TestQuality.DIAMOND, "Climbed tomato vine");
            checkBlockQuality(helper, BLOCK, TestQuality.DIAMOND, "Base tomato vine");
        }).run(helper, () -> { });
    }

    /** Tomatoes planted in a rope turn into the rope variant when they grow (same position, different block) - the quality is kept */
    @GameTest(template = EMPTY)
    public static void ropeloggedTomatoKeepsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        ServerLevel level = helper.getLevel();
        BlockPos position = helper.absolutePos(BLOCK);

        helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
        BlockState ropelogged = block("farmersdelight:tomatoes").defaultBlockState().setValue(TomatoBlock.ROPELOGGED, true);
        placeWithQuality(helper, BLOCK, ropelogged, TestQuality.GOLD);

        level.getBlockState(position).randomTick(level, position, level.getRandom());

        BlockState converted = helper.getBlockState(BLOCK);
        check(converted.is(block("farmersdelight:tomatoes_on_rope")), "The tomato was not converted to the rope variant - it is [" + converted + "]");
        checkBlockQuality(helper, BLOCK, TestQuality.GOLD, "Converted tomato vine");
        helper.succeed();
    }

    /** Bone meal on a tomato vine below a rope makes it climb - the new vine block keeps the quality */
    @GameTest(template = EMPTY)
    public static void tomatoBoneMealClimbingInheritsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
            placeWithQuality(helper, BLOCK, block("farmersdelight:tomatoes").defaultBlockState(), TestQuality.GOLD);
            helper.setBlock(BLOCK.above(), block("farmersdelight:rope"));

            Block rope = block("farmersdelight:rope");
            boolean climbed = boneMealUntil(helper, player, BLOCK, () -> !helper.getBlockState(BLOCK.above()).is(rope));

            check(climbed, "The tomato did not climb the rope - the crop is [" + helper.getBlockState(BLOCK) + "]");
            checkBlockQuality(helper, BLOCK.above(), TestQuality.GOLD, "Climbed tomato vine [" + helper.getBlockState(BLOCK.above()) + "]");
        });
    }

    /** Servings taken from a feast get the quality of the feast */
    @GameTest(template = EMPTY)
    public static void feastServingGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            placeWithQuality(helper, BLOCK, block("farmersdelight:shepherds_pie_block").defaultBlockState(), TestQuality.DIAMOND);

            useOn(helper, player, BLOCK, new ItemStack(Items.BOWL));

            checkAllQuality(received(helper, player, item("farmersdelight:shepherds_pie")), TestQuality.DIAMOND, "Feast serving");
        });
    }

    /** Slices cut from a pie get the quality of the pie */
    @GameTest(template = EMPTY)
    public static void pieSliceGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            placeWithQuality(helper, BLOCK, block("farmersdelight:apple_pie").defaultBlockState(), TestQuality.GOLD);

            useOn(helper, player, BLOCK, new ItemStack(item("farmersdelight:iron_knife")));

            checkAllQuality(received(helper, player, item("farmersdelight:apple_pie_slice")), TestQuality.GOLD, "Pie slice");
        });
    }

    /** Eating a bite of a quality pie grants the nutrition bonus */
    @GameTest(template = EMPTY)
    public static void eatingPieGetsBonus(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            placeWithQuality(helper, BLOCK, block("farmersdelight:apple_pie").defaultBlockState(), TestQuality.GOLD);
            player.getFoodData().setFoodLevel(0);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            ItemStack slice = new ItemStack(item("farmersdelight:apple_pie_slice"));
            int nutrition = slice.getFoodProperties(player).nutrition();
            int expected = (int) (nutrition * TestQuality.GOLD.type().nutritionMultiplier());
            check(player.getFoodData().getFoodLevel() == expected, "Expected food level [" + expected + "] but was [" + player.getFoodData().getFoodLevel() + "]");
        });
    }

    /** Items cut on the cutting board get quality based on the stored item */
    @GameTest(template = EMPTY)
    public static void cuttingBoardKeepsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK, block("farmersdelight:cutting_board"));
            CuttingBoardBlockEntity board = (CuttingBoardBlockEntity) helper.getBlockEntity(BLOCK);

            board.addItem(withQuality(item("farmersdelight:cabbage"), 1, TestQuality.GOLD));
            check(board.processStoredItemUsingTool(new ItemStack(item("farmersdelight:iron_knife")), player), "The cabbage was not cut");

            checkAllMinQuality(received(helper, player, item("farmersdelight:cabbage_leaf")), TestQuality.GOLD, "Cabbage leaves");
        });
    }

    /** The cooking pot stores the quality while cooking - it is applied when the meal is taken out of the output slot */
    @GameTest(template = EMPTY)
    public static void cookingPotAppliesQualityOnTake(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            CookingPotBlockEntity pot = cookTomatoSauce(helper, BLOCK, true);

            AbstractContainerMenu menu = pot.createMenu(1, player.getInventory(), player);
            player.containerMenu = menu;
            menu.clicked(findSlot(menu, CookingPotBlockEntity.OUTPUT_SLOT), 0, ClickType.PICKUP, player);

            checkMinQuality(menu.getCarried(), TestQuality.GOLD, "Tomato sauce taken from the cooking pot");
            check(TestUtils.getQueueSize(pot) == 0, "The stored cooking entry was not used");
        });
    }

    /** Serving the meal by right-clicking the cooking pot with a bowl (bypasses the output slot) applies the stored quality */
    @GameTest(template = EMPTY)
    public static void cookingPotServingAppliesQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            CookingPotBlockEntity pot = cookTomatoSauce(helper, BLOCK, false);

            useOn(helper, player, BLOCK, new ItemStack(Items.BOWL));

            checkAllMinQuality(received(helper, player, tomatoSauce()), TestQuality.GOLD, "Tomato sauce served from the cooking pot");
            check(TestUtils.getQueueSize(pot) == 0, "The stored cooking entry was not used");
        });
    }

    private static void checkBlockQuality(final GameTestHelper helper, final BlockPos relative, final TestQuality expected, final String context) {
        Quality actual = LevelData.get(helper.getLevel(), helper.absolutePos(relative));
        check(expected.matches(actual), context + " - expected quality [" + expected + "] but was [" + TestQuality.of(actual) + "]");
    }
}
