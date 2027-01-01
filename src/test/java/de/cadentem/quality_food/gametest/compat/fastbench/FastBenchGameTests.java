package de.cadentem.quality_food.gametest.compat.fastbench;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.crafting.CraftingQuality;
import de.cadentem.quality_food.gametest.TestQuality;
import dev.shadowsoffire.fastbench.util.CraftResultSlotExt;
import dev.shadowsoffire.fastbench.util.CraftingInventoryExt;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.TestUtils.openCraftingTable;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;

/**
 * Fast Workbench - replaces the crafting container and result slot of the crafting table and updates the result at the end of the tick <br>
 * The general crafting behaviour is covered by {@link de.cadentem.quality_food.gametest.vanilla.CraftingGameTests} (which runs with Fast Workbench present)
 */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class FastBenchGameTests {
    private static final String MODID = "fastbench";

    /** Makes sure the crafting tests actually use the classes of Fast Workbench */
    @GameTest(template = EMPTY)
    public static void craftingTableUsesFastBench(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            CraftingMenu menu = openCraftingTable(helper, player);
            check(menu.getSlot(0) instanceof CraftResultSlotExt, "The result slot is not replaced by Fast Workbench but is [" + menu.getSlot(0).getClass().getName() + "]");
            check(menu.getSlot(1).container instanceof CraftingInventoryExt, "The crafting container is not replaced by Fast Workbench but is [" + menu.getSlot(1).container.getClass().getName() + "]");
        });
    }

    /** Fast Workbench skips updating the result of unchanged vanilla recipes - changing the ingredient quality has to update it regardless */
    @GameTest(template = EMPTY)
    public static void changedIngredientQualityUpdatesResult(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, (player, steps) -> {
            CraftingMenu menu = openCraftingTable(helper, player);

            steps.then(() -> fillGrid(menu, TestQuality.GOLD));
            steps.then(() -> checkQuality(menu.getSlot(0).getItem(), TestQuality.GOLD, "Hay block from gold wheat"));

            steps.then(() -> fillGrid(menu, TestQuality.IRON));
            steps.then(() -> checkQuality(menu.getSlot(0).getItem(), TestQuality.IRON, "Hay block after replacing the wheat with iron wheat"));
        });
    }

    /** Shift-clicking the result (crafting multiple times) is handled by Fast Workbench itself */
    @GameTest(template = EMPTY)
    public static void shiftClickCraftsWithQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, (player, steps) -> {
            CraftingMenu menu = openCraftingTable(helper, player);

            steps.then(() -> {
                for (int slot = 1; slot <= 3; slot++) {
                    menu.getSlot(slot).set(withQuality(Items.WHEAT, 2, TestQuality.DIAMOND));
                }
            });

            steps.then(() -> {
                long craftCount = CraftingQuality.getCraftCount(player);
                menu.clicked(0, 0, ClickType.QUICK_MOVE, player);

                int crafted = 0;

                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);

                    if (stack.is(Items.BREAD)) {
                        checkMinQuality(stack, TestQuality.DIAMOND, "Shift-clicked bread");
                        crafted += stack.getCount();
                    }
                }

                check(crafted == 2, "Expected 2 crafted bread but found [" + crafted + "]");
                check(CraftingQuality.getCraftCount(player) == craftCount + 2, "Counter should advance once per craft");
            });
        });
    }

    private static void fillGrid(final CraftingMenu menu, final TestQuality quality) {
        for (int slot = 1; slot <= 9; slot++) {
            menu.getSlot(slot).set(withQuality(Items.WHEAT, 1, quality));
        }
    }
}
