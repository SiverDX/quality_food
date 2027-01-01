package de.cadentem.quality_food.gametest.compat.create;

import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessing;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.gametest.TestQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllMinQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.item;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.recipe;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.withQualityIfValid;

/** Create - processing machines apply quality based on their input (see the mixins in 'mixin/create') */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class CreateGameTests {
    private static final String MODID = "create";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** The basin (mixing) applies quality to the result based on the ingredients */
    @GameTest(template = EMPTY)
    public static void basinMixingAppliesQuality(final GameTestHelper helper) {
        requireMod(MODID);

        helper.setBlock(BLOCK, block("create:basin"));
        BasinBlockEntity basin = (BasinBlockEntity) helper.getBlockEntity(BLOCK);

        // Shapeless crafting recipes can be mixed in the basin
        Recipe<?> recipe = recipe(helper, "minecraft:pumpkin_pie").value();
        List<Ingredient> ingredients = recipe.getIngredients();

        for (int slot = 0; slot < ingredients.size(); slot++) {
            ItemStack ingredient = ingredients.get(slot).getItems()[0].copy();
            basin.getInputInventory().setStackInSlot(slot, withQualityIfValid(ingredient, TestQuality.GOLD));
        }

        check(BasinRecipe.apply(basin, recipe), "The basin did not apply the recipe");

        List<ItemStack> results = contents(basin.getOutputInventory());
        results.removeIf(stack -> !stack.is(Items.PUMPKIN_PIE));
        checkAllMinQuality(results, TestQuality.GOLD, "Mixed pumpkin pie");

        // The recipe itself must not be modified
        check(recipe.getResultItem(helper.getLevel().registryAccess()).getComponentsPatch().isEmpty(), "The result of the recipe was modified");
        helper.succeed();
    }

    /** The millstone applies the quality of the input to the milled results */
    @GameTest(template = EMPTY)
    public static void millstoneKeepsQuality(final GameTestHelper helper) throws ReflectiveOperationException {
        requireMod(MODID);

        helper.setBlock(BLOCK, block("create:millstone"));
        MillstoneBlockEntity millstone = (MillstoneBlockEntity) helper.getBlockEntity(BLOCK);
        millstone.inputInv.setStackInSlot(0, withQuality(Items.WHEAT, 1, TestQuality.DIAMOND));

        // Processing requires rotation - the processing step itself is called directly
        Method process = MillstoneBlockEntity.class.getDeclaredMethod("process");
        process.setAccessible(true);
        process.invoke(millstone);

        List<ItemStack> results = contents(millstone.outputInv);
        results.removeIf(stack -> !stack.is(item("create:wheat_flour")));
        checkAllMinQuality(results, TestQuality.DIAMOND, "Milled wheat flour");
        helper.succeed();
    }

    /** Fans (smoking) apply the quality of the item entity to the processed result */
    @GameTest(template = EMPTY)
    public static void fanSmokingKeepsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        ServerLevel level = helper.getLevel();
        BlockPos position = helper.absolutePos(BLOCK);
        ItemEntity entity = new ItemEntity(level, position.getX() + 0.5, position.getY(), position.getZ() + 0.5, withQuality(Items.BEEF, 1, TestQuality.GOLD));
        entity.setNoGravity(true);
        level.addFreshEntity(entity);

        // The item has to be processed for a while before it changes
        for (int attempt = 0; attempt < 1000 && entity.getItem().is(Items.BEEF); attempt++) {
            FanProcessing.applyProcessing(entity, AllFanProcessingTypes.SMOKING);
        }

        check(entity.getItem().is(Items.COOKED_BEEF), "The beef was not smoked but is [" + entity.getItem() + "]");
        checkMinQuality(entity.getItem(), TestQuality.GOLD, "Smoked beef");

        entity.discard();
        helper.succeed();
    }

    private static List<ItemStack> contents(final IItemHandler handler) {
        List<ItemStack> stacks = new ArrayList<>();

        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (!handler.getStackInSlot(slot).isEmpty()) {
                stacks.add(handler.getStackInSlot(slot));
            }
        }

        return stacks;
    }
}
