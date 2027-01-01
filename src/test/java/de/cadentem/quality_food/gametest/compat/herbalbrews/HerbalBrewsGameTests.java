package de.cadentem.quality_food.gametest.compat.herbalbrews;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.gametest.TestUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.satisfy.herbalbrews.core.blocks.entity.TeaKettleBlockEntity;

import java.util.List;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllMinQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.findSlot;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.fullyGrown;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.item;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.placeWithQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.received;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.recipe;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.useOn;
import static de.cadentem.quality_food.gametest.compat.MachineTestUtils.createIngredients;
import static de.cadentem.quality_food.gametest.compat.MachineTestUtils.setField;

/** Herbal Brews - the tea kettle stores the quality (see the mixin in 'mixin/herbalbrews'), it is applied through the generic output slot handling */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class HerbalBrewsGameTests {
    private static final String MODID = "herbalbrews";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Brewed tea gets the stored quality when it is taken out of the kettle */
    @GameTest(template = EMPTY)
    public static void teaKettleAppliesQualityOnTake(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK, block("herbalbrews:tea_kettle"));
            TeaKettleBlockEntity kettle = (TeaKettleBlockEntity) helper.getBlockEntity(BLOCK);
            BlockPos position = helper.absolutePos(BLOCK);

            Recipe<?> recipe = recipe(helper, "herbalbrews:kettle_brewing/coffee").value();
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());

            // Slot 0 is the output - the ingredients start at slot 1
            List<ItemStack> ingredients = createIngredients(recipe, TestQuality.GOLD);

            for (int index = 0; index < ingredients.size(); index++) {
                kettle.setItem(1 + index, ingredients.get(index));
            }

            for (int tick = 0; tick < 1000 && kettle.getItem(TeaKettleBlockEntity.OUTPUT_SLOT).isEmpty(); tick++) {
                // Heat and water normally come from fuel / water buckets
                setWaterAndHeat(kettle);
                kettle.tick(helper.getLevel(), position, helper.getBlockState(BLOCK));
            }

            check(kettle.getItem(TeaKettleBlockEntity.OUTPUT_SLOT).is(result.getItem()), "The tea was not brewed - output is [" + kettle.getItem(TeaKettleBlockEntity.OUTPUT_SLOT) + "]");
            check(TestUtils.getQueueSize(kettle) > 0, "No cooking entry was stored");

            String queue = TestUtils.describeQueue(kettle);
            AbstractContainerMenu menu = kettle.createMenu(1, player.getInventory(), player);
            player.containerMenu = menu;
            menu.clicked(findSlot(menu, TeaKettleBlockEntity.OUTPUT_SLOT), 0, ClickType.PICKUP, player);

            checkMinQuality(menu.getCarried(), TestQuality.GOLD, "Tea taken from the kettle (stored entries: " + queue + ")");
            check(TestUtils.getQueueSize(kettle) == 0, "The stored cooking entry was not used");
        });
    }

    /** Harvesting the coffee plant (right-click) drops coffee beans with quality (rolled - the quality of the plant increases the chances, gold guarantees at least iron) */
    @GameTest(template = EMPTY)
    public static void coffeeHarvestGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            placeWithQuality(helper, BLOCK, fullyGrown(block("herbalbrews:coffee_plant").defaultBlockState()), TestQuality.GOLD);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            checkAllMinQuality(received(helper, player, item("herbalbrews:coffee_beans")), TestQuality.IRON, "Harvested coffee beans");
        });
    }

    private static void setWaterAndHeat(final TeaKettleBlockEntity kettle) {
        try {
            setField(kettle, "waterLevel", 100);
            setField(kettle, "heatLevel", 100);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not set the water / heat level of the kettle", exception);
        }
    }
}
