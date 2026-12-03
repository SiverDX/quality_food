package de.cadentem.quality_food.gametest.compat.farmersdelight;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.config.QualityConfig;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.gametest.TestUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllMinQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.findSlot;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.fullyGrown;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.item;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.placeWithQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.received;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.useOn;

/** Farmer's Delight - the blocks are covered by the generic hooks (interaction / cooking output), the machines by mixins */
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
            placeWithQuality(helper, BLOCK, fullyGrown(block("farmersdelight:tomatoes").defaultBlockState()), Quality.GOLD);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            checkAllMinQuality(received(helper, player, item("farmersdelight:tomato")), Quality.IRON, "Harvested tomatoes");
        });
    }

    /** Servings taken from a feast get the quality of the feast */
    @GameTest(template = EMPTY)
    public static void feastServingGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            placeWithQuality(helper, BLOCK, block("farmersdelight:shepherds_pie_block").defaultBlockState(), Quality.DIAMOND);

            useOn(helper, player, BLOCK, new ItemStack(Items.BOWL));

            checkAllQuality(received(helper, player, item("farmersdelight:shepherds_pie")), Quality.DIAMOND, "Feast serving");
        });
    }

    /** Slices cut from a pie get the quality of the pie */
    @GameTest(template = EMPTY)
    public static void pieSliceGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            placeWithQuality(helper, BLOCK, block("farmersdelight:apple_pie").defaultBlockState(), Quality.GOLD);

            useOn(helper, player, BLOCK, new ItemStack(item("farmersdelight:iron_knife")));

            checkAllQuality(received(helper, player, item("farmersdelight:apple_pie_slice")), Quality.GOLD, "Pie slice");
        });
    }

    /** Eating a bite of a quality pie grants the nutrition bonus */
    @GameTest(template = EMPTY)
    public static void eatingPieGetsBonus(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            placeWithQuality(helper, BLOCK, block("farmersdelight:apple_pie").defaultBlockState(), Quality.GOLD);
            player.getFoodData().setFoodLevel(0);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            int nutrition = item("farmersdelight:apple_pie_slice").getFoodProperties().getNutrition();
            int expected = (int) (nutrition * QualityConfig.getNutritionMultiplier(Quality.GOLD));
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

            board.addItem(withQuality(item("farmersdelight:cabbage"), 1, Quality.GOLD));
            check(board.processStoredItemUsingTool(new ItemStack(item("farmersdelight:iron_knife")), player), "The cabbage was not cut");

            checkAllMinQuality(received(helper, player, item("farmersdelight:cabbage_leaf")), Quality.GOLD, "Cabbage leaves");
        });
    }

    /** The cooking pot stores the quality while cooking - it is applied when the meal is taken out of the output slot */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void cookingPotAppliesQualityOnTake(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK.below(), Blocks.CAMPFIRE);
            helper.setBlock(BLOCK, block("farmersdelight:cooking_pot"));
            CookingPotBlockEntity pot = (CookingPotBlockEntity) helper.getBlockEntity(BLOCK);
            BlockPos position = helper.absolutePos(BLOCK);

            Item tomato = item("farmersdelight:tomato");
            Item sauce = item("farmersdelight:tomato_sauce");

            pot.getInventory().setStackInSlot(0, withQuality(tomato, 1, Quality.GOLD));
            pot.getInventory().setStackInSlot(1, withQuality(tomato, 1, Quality.GOLD));
            pot.getInventory().setStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT, new ItemStack(Items.BOWL));

            for (int tick = 0; tick < 300 && pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT).isEmpty(); tick++) {
                CookingPotBlockEntity.cookingTick(helper.getLevel(), position, helper.getBlockState(BLOCK), pot);
            }

            check(pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT).is(sauce), "The tomato sauce was not cooked");
            check(TestUtils.getQueueSize(pot) == 1, "Expected one stored cooking entry but there were [" + TestUtils.getQueueSize(pot) + "]");

            AbstractContainerMenu menu = pot.createMenu(1, player.getInventory(), player);
            player.containerMenu = menu;
            menu.clicked(findSlot(menu, CookingPotBlockEntity.OUTPUT_SLOT), 0, ClickType.PICKUP, player);

            checkMinQuality(menu.getCarried(), Quality.GOLD, "Tomato sauce taken from the cooking pot");
            check(TestUtils.getQueueSize(pot) == 0, "The stored cooking entry was not used");
        });
    }
}
