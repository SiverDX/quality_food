package de.cadentem.quality_food.gametest.compat.vintagedelight;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.gametest.TestUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.ribs.vintagedelight.block.entity.FermentingJarBlockEntity;
import net.ribs.vintagedelight.recipe.FermentingRecipe;

import java.util.List;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.findSlot;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.MachineTestUtils.allIngredientsValid;
import static de.cadentem.quality_food.gametest.compat.MachineTestUtils.createIngredients;
import static de.cadentem.quality_food.gametest.compat.MachineTestUtils.findRecipe;
import static de.cadentem.quality_food.gametest.compat.MachineTestUtils.getField;

/** Vintage Delight - the fermenting jar stores the quality (see the mixin in 'mixin/vintagedelight'), it is applied through the generic output slot handling */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class VintageDelightGameTests {
    private static final String MODID = "vintagedelight";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Fermented results get the stored quality when they are taken out of the jar */
    @GameTest(template = EMPTY)
    public static void fermentingJarAppliesQualityOnTake(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            FermentingJarBlockEntity jar = fermentJar(helper, BLOCK);

            AbstractContainerMenu menu = jar.createMenu(1, player.getInventory(), player);
            player.containerMenu = menu;
            menu.clicked(findSlot(menu, FermentingJarBlockEntity.FIRST_OUTPUT_SLOT), 0, ClickType.PICKUP, player);

            checkMinQuality(menu.getCarried(), TestQuality.GOLD, "Result taken from the fermenting jar");
            check(TestUtils.getQueueSize(jar) == 0, "The stored cooking entry was not used");
        });
    }

    /** Places a fermenting jar which fermented a recipe with gold ingredients (the result is in the output slot) */
    public static FermentingJarBlockEntity fermentJar(final GameTestHelper helper, final BlockPos relative) {
        helper.setBlock(relative, block("vintagedelight:fermenting_jar"));
        FermentingJarBlockEntity jar = (FermentingJarBlockEntity) helper.getBlockEntity(relative);
        BlockPos position = helper.absolutePos(relative);

        RecipeHolder<FermentingRecipe> holder = findRecipe(helper, FermentingRecipe.Type.INSTANCE, (FermentingRecipe candidate) -> allIngredientsValid(candidate));
        FermentingRecipe recipe = holder.value();
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());

        ItemStackHandler inventory = getInventory(jar);
        List<ItemStack> ingredients = createIngredients(recipe, TestQuality.GOLD);

        for (int slot = 0; slot < ingredients.size(); slot++) {
            inventory.setStackInSlot(FermentingJarBlockEntity.FIRST_INGREDIENT_SLOT + slot, ingredients.get(slot));
        }

        inventory.setStackInSlot(FermentingJarBlockEntity.CONTAINER_SLOT, recipe.getContainerItemStack().copy());

        int maxTicks = recipe.getProcessingTime() + 100;

        for (int tick = 0; tick < maxTicks && inventory.getStackInSlot(FermentingJarBlockEntity.FIRST_OUTPUT_SLOT).isEmpty(); tick++) {
            jar.tick(helper.getLevel(), position, helper.getBlockState(relative));
        }

        check(inventory.getStackInSlot(FermentingJarBlockEntity.FIRST_OUTPUT_SLOT).is(result.getItem()), "Recipe [" + holder.id() + "] was not fermented - output is [" + inventory.getStackInSlot(FermentingJarBlockEntity.FIRST_OUTPUT_SLOT) + "]");
        check(TestUtils.getQueueSize(jar) > 0, "No cooking entry was stored");

        return jar;
    }

    public static ItemStackHandler getInventory(final FermentingJarBlockEntity jar) {
        try {
            return getField(jar, "itemHandler");
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not access the inventory of the fermenting jar", exception);
        }
    }
}
