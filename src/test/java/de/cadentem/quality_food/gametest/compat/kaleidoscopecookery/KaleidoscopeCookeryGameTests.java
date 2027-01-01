package de.cadentem.quality_food.gametest.compat.kaleidoscopecookery;

import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.SteamerBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.ChoppingBoardBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.ShawarmaSpitBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.SteamerBlockEntity;
import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.gametest.compat.MachineTestUtils;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.dropped;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.item;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.received;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.recipe;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.MachineTestUtils.createIngredients;
import static de.cadentem.quality_food.gametest.compat.MachineTestUtils.findRecipe;

/** Kaleidoscope Cookery - the kitchen blocks keep the quality of their input (see the mixins in 'mixin/kaleidoscope_cookery') */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class KaleidoscopeCookeryGameTests {
    private static final String MODID = "kaleidoscope_cookery";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Cutting on the chopping board keeps the quality of the item which was put on it */
    @GameTest(template = EMPTY)
    public static void choppingBoardKeepsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            ServerLevel level = helper.getLevel();
            helper.setBlock(BLOCK, block("kaleidoscope_cookery:chopping_board"));
            ChoppingBoardBlockEntity board = (ChoppingBoardBlockEntity) helper.getBlockEntity(BLOCK);

            check(board.onPutItem(level, player, withQuality(Items.COOKED_BEEF, 1, TestQuality.GOLD)), "The beef could not be put on the chopping board");

            ItemStack knife = new ItemStack(item("kaleidoscope_cookery:iron_kitchen_knife"));

            for (int cut = 0; cut < 10 && !board.getCurrentCutStack().isEmpty(); cut++) {
                board.onCutItem(level, player, knife);
            }

            checkAllQuality(received(helper, player, item("kaleidoscope_cookery:cooked_cow_offal")), TestQuality.GOLD, "Cut offal");
        });
    }

    /** The results of the chopping board recipe must not be modified - meaning items without quality result in offal without quality */
    @GameTest(template = EMPTY)
    public static void choppingBoardDoesNotModifyRecipe(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            ServerLevel level = helper.getLevel();
            Item offal = item("kaleidoscope_cookery:cooked_cow_offal");
            ItemStack knife = new ItemStack(item("kaleidoscope_cookery:iron_kitchen_knife"));

            for (ItemStack beef : List.of(withQuality(Items.COOKED_BEEF, 1, TestQuality.DIAMOND), new ItemStack(Items.COOKED_BEEF))) {
                dropped(helper, offal).forEach(stack -> stack.setCount(0));
                helper.setBlock(BLOCK, block("kaleidoscope_cookery:chopping_board"));
                ChoppingBoardBlockEntity board = (ChoppingBoardBlockEntity) helper.getBlockEntity(BLOCK);
                check(board.onPutItem(level, player, beef), "The beef could not be put on the chopping board");

                for (int cut = 0; cut < 10 && !board.getCurrentCutStack().isEmpty(); cut++) {
                    board.onCutItem(level, player, knife);
                }
            }

            // Only the offal of the second cut (without quality) is left in the inventory / lying around
            List<ItemStack> received = received(helper, player, offal);
            check(received.stream().anyMatch(stack -> !QualityUtils.hasQuality(stack)), "The offal of beef without quality got quality - the recipe was modified " + received);
        });
    }

    /** The shawarma spit keeps the quality of the meat */
    @GameTest(template = EMPTY)
    public static void shawarmaSpitKeepsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        helper.setBlock(BLOCK, block("kaleidoscope_cookery:shawarma_spit"));
        ShawarmaSpitBlockEntity spit = (ShawarmaSpitBlockEntity) helper.getBlockEntity(BLOCK);

        check(spit.onPutCookingItem(helper.getLevel(), withQuality(Items.CHICKEN, 1, TestQuality.DIAMOND)), "The chicken could not be put on the shawarma spit");
        check(!spit.cookedItem.isEmpty(), "The shawarma spit has no cooked item");
        checkQuality(spit.cookedItem, TestQuality.DIAMOND, "Cooked item of the shawarma spit");

        helper.succeed();
    }

    /** The steamer keeps the quality of the steamed food */
    @GameTest(template = EMPTY)
    public static void steamerKeepsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            ServerLevel level = helper.getLevel();
            helper.setBlock(BLOCK.below(), Blocks.CAMPFIRE);
            // Only steamers with a lid (or another steamer above) cook
            helper.setBlock(BLOCK, block("kaleidoscope_cookery:steamer").defaultBlockState().setValue(SteamerBlock.HAS_LID, true));
            SteamerBlockEntity steamer = (SteamerBlockEntity) helper.getBlockEntity(BLOCK);
            check(steamer.hasHeatSource(level), "The steamer has no heat source");

            // The recipe type is taken from a known recipe (its registry name differs)
            RecipeType<?> type = recipe(helper, "kaleidoscope_cookery:steamer/mantou").value().getType();
            RecipeHolder<Recipe<?>> recipe = findRecipe(helper, type, MachineTestUtils::allIngredientsValid);
            ItemStack raw = createIngredients(recipe.value(), TestQuality.GOLD).getFirst();
            ItemStack expected = recipe.value().getResultItem(level.registryAccess());

            check(steamer.placeFood(level, player, raw.copy()), "[" + raw + "] could not be placed into the steamer");

            // The heat is only updated every few ticks of the game time (which does not advance while ticking the steamer directly)
            steamer.updateLitLevel(level);

            for (int tick = 0; tick < 3000 && steamer.getItems().stream().anyMatch(stack -> stack.is(raw.getItem())); tick++) {
                steamer.tick(level);
            }

            ItemStack steamed = steamer.getItems().stream().filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
            check(steamed.is(expected.getItem()), "[" + raw + "] was not steamed (recipe [" + recipe.id() + "]) - steamer contains [" + steamer.getItems() + "]");
            checkQuality(steamed, TestQuality.GOLD, "Steamed [" + raw + "]");
        });
    }
}
