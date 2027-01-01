package de.cadentem.quality_food.gametest.compat.farmersdelight;

import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.gametest.TestUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;

import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.item;

/** Shared setup for tests which use the cooking pot of Farmer's Delight (also used by mods which change how it is used) */
public class CookingPotTestUtils {
    /** The meal is cooked into this slot - it is moved to the output slot once a container is available */
    public static final int MEAL_SLOT = CookingPotBlockEntity.MEAL_DISPLAY_SLOT;

    public static Item tomatoSauce() {
        return item("farmersdelight:tomato_sauce");
    }

    /**
     * Cooks tomato sauce from gold tomatoes in a cooking pot (heated by a campfire below)
     * @param withBowl If 'true' the meal is moved to the output slot - otherwise it stays in the meal slot (to be served with a bowl)
     */
    public static CookingPotBlockEntity cookTomatoSauce(final GameTestHelper helper, final BlockPos relative, boolean withBowl) {
        helper.setBlock(relative.below(), Blocks.CAMPFIRE);
        helper.setBlock(relative, block("farmersdelight:cooking_pot"));
        CookingPotBlockEntity pot = (CookingPotBlockEntity) helper.getBlockEntity(relative);
        BlockPos position = helper.absolutePos(relative);

        Item tomato = item("farmersdelight:tomato");
        pot.getInventory().setStackInSlot(0, withQuality(tomato, 1, TestQuality.GOLD));
        pot.getInventory().setStackInSlot(1, withQuality(tomato, 1, TestQuality.GOLD));

        if (withBowl) {
            pot.getInventory().setStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT, new ItemStack(Items.BOWL));
        }

        int targetSlot = withBowl ? CookingPotBlockEntity.OUTPUT_SLOT : MEAL_SLOT;

        // Other mods may change the cooking time
        for (int tick = 0; tick < 2000 && pot.getInventory().getStackInSlot(targetSlot).isEmpty(); tick++) {
            CookingPotBlockEntity.cookingTick(helper.getLevel(), position, helper.getBlockState(relative), pot);
        }

        check(pot.getInventory().getStackInSlot(targetSlot).is(tomatoSauce()), "The tomato sauce was not cooked - slot [" + targetSlot + "] contains [" + pot.getInventory().getStackInSlot(targetSlot) + "]");
        check(TestUtils.getQueueSize(pot) == 1, "Expected one stored cooking entry but there were [" + TestUtils.getQueueSize(pot) + "]");

        return pot;
    }
}
