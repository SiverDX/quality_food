package de.cadentem.quality_food.gametest.vanilla;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.core.recipe.RecipeQuality;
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
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;

/** Recipe handling which is not tied to a menu */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class RecipeGameTests {
    /** Campfires (and stoves of other mods) assemble the result with a container of the ingredient */
    @GameTest(template = EMPTY)
    public static void campfireKeepsQuality(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SimpleContainer container = new SimpleContainer(withQuality(Items.BEEF, 1, Quality.DIAMOND));

        CampfireCookingRecipe recipe = level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, container, level).orElseThrow();
        checkQuality(recipe.assemble(container, level.registryAccess()), Quality.DIAMOND, "Campfire result");

        helper.succeed();
    }

    /** Furnaces store the quality instead (the result is assembled with the furnace as container) */
    @GameTest(template = EMPTY)
    public static void furnaceResultHasNoQualityWhenAssembled(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos position = new BlockPos(1, 1, 1);
        helper.setBlock(position, Blocks.FURNACE);

        FurnaceBlockEntity furnace = (FurnaceBlockEntity) helper.getBlockEntity(position);
        furnace.setItem(0, withQuality(Items.BEEF, 1, Quality.DIAMOND));

        SmeltingRecipe recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, furnace, level).orElseThrow();
        checkQuality(recipe.assemble(furnace, level.registryAccess()), Quality.NONE, "Furnace result");

        helper.succeed();
    }

    /** Entry point for custom recipe types (e.g. Create's basin): conversions keep the quality */
    @GameTest(template = EMPTY)
    public static void customRecipeKeepsConversionQuality(final GameTestHelper helper) {
        ItemStack result = new ItemStack(Items.HAY_BLOCK);
        RecipeQuality.apply(result, filled(9, Quality.GOLD), getRecipe(helper, "hay_block"), helper.getLevel(), null);
        checkQuality(result, Quality.GOLD, "Hay block from a custom recipe type");

        helper.succeed();
    }

    /** Entry point for custom recipe types (e.g. Create's basin): other recipes roll the quality */
    @GameTest(template = EMPTY)
    public static void customRecipeRollsQuality(final GameTestHelper helper) {
        ItemStack result = new ItemStack(Items.BREAD);
        RecipeQuality.apply(result, filled(3, Quality.GOLD), getRecipe(helper, "bread"), helper.getLevel(), null);
        checkMinQuality(result, Quality.GOLD, "Bread from a custom recipe type");

        ItemStack processed = new ItemStack(Items.SUGAR);
        RecipeQuality.apply(processed, withQuality(Items.SUGAR_CANE, 1, Quality.DIAMOND), null);
        checkMinQuality(processed, Quality.DIAMOND, "Processed single input");

        helper.succeed();
    }

    /** Ingredients without quality do not grant a bonus (the result can only roll the base chances) */
    @GameTest(template = EMPTY)
    public static void customRecipeWithoutQualityIngredients(final GameTestHelper helper) {
        Recipe<?> recipe = getRecipe(helper, "hay_block");

        for (int attempt = 0; attempt < 20; attempt++) {
            ItemStack result = new ItemStack(Items.HAY_BLOCK);
            RecipeQuality.apply(result, filled(9, Quality.NONE), recipe, helper.getLevel(), null);
            // Storage recipes never roll quality
            checkQuality(result, Quality.NONE, "Hay block from wheat without quality");
        }

        helper.succeed();
    }

    private static Container filled(int count, final Quality quality) {
        SimpleContainer container = new SimpleContainer(count);

        for (int slot = 0; slot < count; slot++) {
            container.setItem(slot, quality == Quality.NONE ? new ItemStack(Items.WHEAT) : withQuality(Items.WHEAT, 1, quality));
        }

        return container;
    }

    private static Recipe<?> getRecipe(final GameTestHelper helper, final String path) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(path)).orElse(null);
        check(recipe != null, "Recipe [" + path + "] does not exist");
        return recipe;
    }
}
