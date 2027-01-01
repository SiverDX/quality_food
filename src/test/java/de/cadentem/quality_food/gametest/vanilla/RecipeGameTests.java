package de.cadentem.quality_food.gametest.vanilla;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.recipe.RecipeQuality;
import de.cadentem.quality_food.gametest.TestQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.TestUtils.getQueueSize;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;

/** Recipe handling which is not tied to a menu */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class RecipeGameTests {
    /** Campfires (and stoves of other mods) assemble the result from the ingredient */
    @GameTest(template = EMPTY)
    public static void campfireKeepsQuality(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SingleRecipeInput input = new SingleRecipeInput(withQuality(Items.BEEF, 1, TestQuality.DIAMOND));

        RecipeHolder<CampfireCookingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, input, level).orElseThrow();
        checkQuality(recipe.value().assemble(input, level.registryAccess()), TestQuality.DIAMOND, "Campfire result");

        helper.succeed();
    }

    /** Furnaces store the quality instead - the result has no quality (so that it can stack with previous results) */
    @GameTest(template = EMPTY)
    public static void furnaceStoresQuality(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, Blocks.FURNACE);

        BlockPos position = helper.absolutePos(relative);
        FurnaceBlockEntity furnace = (FurnaceBlockEntity) helper.getBlockEntity(relative);
        furnace.setItem(0, withQuality(Items.BEEF, 1, TestQuality.DIAMOND));
        furnace.setItem(1, new ItemStack(Items.COAL));

        for (int tick = 0; tick < 400 && furnace.getItem(2).isEmpty(); tick++) {
            AbstractFurnaceBlockEntity.serverTick(level, position, level.getBlockState(position), furnace);
        }

        ItemStack result = furnace.getItem(2);
        check(result.is(Items.COOKED_BEEF), "The beef was not cooked - result is [" + result + "]");
        checkQuality(result, TestQuality.NONE, "Furnace result");
        check(getQueueSize(furnace) == 1, "Expected one stored cooking entry but found [" + getQueueSize(furnace) + "]");

        helper.succeed();
    }

    /** Entry point for custom recipe types (e.g. Create's basin): conversions keep the quality */
    @GameTest(template = EMPTY)
    public static void customRecipeKeepsConversionQuality(final GameTestHelper helper) {
        ItemStack result = new ItemStack(Items.HAY_BLOCK);
        RecipeQuality.apply(result, filled(9, TestQuality.GOLD), getRecipe(helper, "hay_block"), helper.getLevel().registryAccess(), null);
        checkQuality(result, TestQuality.GOLD, "Hay block from a custom recipe type");

        helper.succeed();
    }

    /** Entry point for custom recipe types (e.g. Create's basin): other recipes roll the quality */
    @GameTest(template = EMPTY)
    public static void customRecipeRollsQuality(final GameTestHelper helper) {
        ItemStack result = new ItemStack(Items.BREAD);
        RecipeQuality.apply(result, filled(3, TestQuality.GOLD), getRecipe(helper, "bread"), helper.getLevel().registryAccess(), null);
        checkMinQuality(result, TestQuality.GOLD, "Bread from a custom recipe type");

        ItemStack processed = new ItemStack(Items.SUGAR);
        RecipeQuality.apply(processed, withQuality(Items.SUGAR_CANE, 1, TestQuality.DIAMOND), null, helper.getLevel().registryAccess());
        checkMinQuality(processed, TestQuality.DIAMOND, "Processed single input");

        helper.succeed();
    }

    /** Ingredients without quality do not grant a bonus (the result can only roll the base chances) */
    @GameTest(template = EMPTY)
    public static void customRecipeWithoutQualityIngredients(final GameTestHelper helper) {
        RecipeHolder<?> recipe = getRecipe(helper, "hay_block");

        for (int attempt = 0; attempt < 20; attempt++) {
            ItemStack result = new ItemStack(Items.HAY_BLOCK);
            RecipeQuality.apply(result, filled(9, TestQuality.NONE), recipe, helper.getLevel().registryAccess(), null);
            // Storage recipes never roll quality
            checkQuality(result, TestQuality.NONE, "Hay block from wheat without quality");
        }

        helper.succeed();
    }

    private static Container filled(int count, final TestQuality quality) {
        SimpleContainer container = new SimpleContainer(count);

        for (int slot = 0; slot < count; slot++) {
            container.setItem(slot, quality.equals(TestQuality.NONE) ? new ItemStack(Items.WHEAT) : withQuality(Items.WHEAT, 1, quality));
        }

        return container;
    }

    private static RecipeHolder<?> getRecipe(final GameTestHelper helper, final String path) {
        RecipeHolder<?> recipe = helper.getLevel().getRecipeManager().byKey(ResourceLocation.withDefaultNamespace(path)).orElse(null);
        check(recipe != null, "Recipe [" + path + "] does not exist");
        return recipe;
    }
}
