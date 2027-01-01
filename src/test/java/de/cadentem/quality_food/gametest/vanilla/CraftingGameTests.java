package de.cadentem.quality_food.gametest.vanilla;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.crafting.CraftingQuality;
import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.gametest.TestUtils;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.concurrent.atomic.AtomicReference;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.TestUtils.count;
import static de.cadentem.quality_food.gametest.TestUtils.openCraftingTable;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;

/**
 * Crafting grid behaviour (see {@link CraftingQuality}) <br>
 * Crafting table slots: 0 = result / 1 - 9 = grid / 10+ = player inventory <br><br>
 * The result is checked one step (tick) after changing the grid - some mods update it at the end of the tick (e.g. FastBench)
 */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class CraftingGameTests {
    /** Gold ingredients always result in at least gold (average weight reaches the gold weight) */
    @GameTest(template = EMPTY)
    public static void previewShowsQuality(final GameTestHelper helper) {
        runWithPlayer(helper, (player, steps) -> {
            CraftingMenu menu = openCraftingTable(helper, player);

            steps.then(() -> fillRow(menu, 1, TestQuality.GOLD, 1));

            steps.then(() -> {
                ItemStack preview = getPreview(menu, Items.BREAD);
                checkMinQuality(preview, TestQuality.GOLD, "Preview");
            });
        });
    }

    /** Re-arranging or re-adding the ingredients must not re-roll the quality */
    @GameTest(template = EMPTY)
    public static void previewIsStable(final GameTestHelper helper) {
        runWithPlayer(helper, (player, steps) -> {
            CraftingMenu menu = openCraftingTable(helper, player);
            AtomicReference<ItemStack> preview = new AtomicReference<>();

            steps.then(() -> fillRow(menu, 1, TestQuality.GOLD, 1));
            steps.then(() -> preview.set(getPreview(menu, Items.BREAD).copy()));

            for (int attempt = 0; attempt < 5; attempt++) {
                String context = "Attempt " + attempt;

                // Move the ingredients to the second row and back
                steps.then(() -> {
                    clearRow(menu, 1);
                    fillRow(menu, 4, TestQuality.GOLD, 1);
                });

                steps.then(() -> checkSamePreview(menu, preview.get(), context + " - after moving to the second row"));

                steps.then(() -> {
                    clearRow(menu, 4);
                    fillRow(menu, 1, TestQuality.GOLD, 1);
                });

                steps.then(() -> checkSamePreview(menu, preview.get(), context + " - after moving back to the first row"));
            }
        });
    }

    /** Taking the result gives the previewed item and advances the counter (i.e. the next craft rolls again) */
    @GameTest(template = EMPTY)
    public static void takingResultKeepsPreview(final GameTestHelper helper) {
        runWithPlayer(helper, (player, steps) -> {
            CraftingMenu menu = openCraftingTable(helper, player);

            steps.then(() -> fillRow(menu, 1, TestQuality.GOLD, 1));

            steps.then(() -> {
                ItemStack preview = getPreview(menu, Items.BREAD).copy();
                long craftCount = CraftingQuality.getCraftCount(player);

                menu.clicked(0, 0, ClickType.PICKUP, player);

                ItemStack carried = menu.getCarried();
                check(ItemStack.isSameItemSameComponents(carried, preview), "Taken result [" + carried + " / " + carried.getComponentsPatch() + "] differs from preview [" + preview + " / " + preview.getComponentsPatch() + "]");
                check(CraftingQuality.getCraftCount(player) == craftCount + 1, "Counter did not advance");
                check(menu.getSlot(1).getItem().isEmpty(), "Ingredients were not consumed");
            });
        });
    }

    /** Shift-click crafts multiple times - every craft gets quality and advances the counter */
    @GameTest(template = EMPTY)
    public static void shiftClickCraftsWithQuality(final GameTestHelper helper) {
        runWithPlayer(helper, (player, steps) -> {
            CraftingMenu menu = openCraftingTable(helper, player);

            steps.then(() -> fillRow(menu, 1, TestQuality.GOLD, 3));

            steps.then(() -> {
                getPreview(menu, Items.BREAD);
                long craftCount = CraftingQuality.getCraftCount(player);

                menu.clicked(0, 0, ClickType.QUICK_MOVE, player);

                check(count(player.getInventory(), Items.BREAD) == 3, "Expected 3 bread in the inventory but found " + count(player.getInventory(), Items.BREAD));
                TestUtils.checkMinQuality(player.getInventory(), Items.BREAD, TestQuality.GOLD, "Shift-clicked bread");
                check(CraftingQuality.getCraftCount(player) == craftCount + 3, "Counter should advance once per craft");
            });
        });
    }

    /** If the crafting grid does not belong to the player the quality is rolled when the result is taken */
    @GameTest(template = EMPTY)
    public static void unknownCrafterRollsOnTake(final GameTestHelper helper) {
        runWithPlayer(helper, (player, steps) -> {
            // The menu is not opened by the player - meaning the crafter cannot be determined
            CraftingMenu menu = new CraftingMenu(2, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1))));

            steps.then(() -> fillRow(menu, 1, TestQuality.GOLD, 1));

            steps.then(() -> {
                check(!QualityUtils.hasQuality(getPreview(menu, Items.BREAD)), "Preview should not have quality without a crafter");

                menu.clicked(0, 0, ClickType.PICKUP, player);
                checkMinQuality(menu.getCarried(), TestQuality.GOLD, "Result taken from an unknown crafting grid");
            });
        });
    }

    /** Storage blocks keep the quality of the ingredients (if all have the same quality) */
    @GameTest(template = EMPTY)
    public static void storageBlocksKeepQuality(final GameTestHelper helper) {
        runWithPlayer(helper, (player, steps) -> {
            CraftingMenu menu = openCraftingTable(helper, player);

            steps.then(() -> {
                for (int slot = 1; slot <= 9; slot++) {
                    menu.getSlot(slot).set(withQuality(Items.WHEAT, 1, TestQuality.GOLD));
                }
            });

            steps.then(() -> checkQuality(getPreview(menu, Items.HAY_BLOCK), TestQuality.GOLD, "Packed hay block"));

            // Mixed qualities result in no quality
            steps.then(() -> menu.getSlot(9).set(new ItemStack(Items.WHEAT)));
            steps.then(() -> checkQuality(getPreview(menu, Items.HAY_BLOCK), TestQuality.NONE, "Hay block with mixed qualities"));

            // Unpacking keeps the quality
            steps.then(() -> {
                for (int slot = 1; slot <= 9; slot++) {
                    menu.getSlot(slot).set(ItemStack.EMPTY);
                }

                menu.getSlot(5).set(withQuality(Items.HAY_BLOCK, 1, TestQuality.DIAMOND));
            });

            steps.then(() -> {
                ItemStack unpacked = getPreview(menu, Items.WHEAT);
                check(unpacked.getCount() == 9, "Expected 9 wheat but was [" + unpacked + "]");
                checkQuality(unpacked, TestQuality.DIAMOND, "Unpacked wheat");
            });
        });
    }

    /** The 2x2 crafting grid of the player inventory uses the same logic (inventory menu slots: 0 = result / 1 - 4 = grid) */
    @GameTest(template = EMPTY)
    public static void inventoryGridShowsQuality(final GameTestHelper helper) {
        runWithPlayer(helper, (player, steps) -> {
            InventoryMenu menu = player.inventoryMenu;

            steps.then(() -> menu.getSlot(1).set(withQuality(Items.HAY_BLOCK, 1, TestQuality.IRON)));
            steps.then(() -> checkQuality(getPreview(menu, Items.WHEAT), TestQuality.IRON, "Unpacked wheat in the inventory grid"));

            steps.then(() -> menu.getSlot(1).set(withQuality(Items.PUMPKIN, 1, TestQuality.GOLD)));
            steps.then(() -> checkQuality(getPreview(menu, Items.PUMPKIN_SEEDS), TestQuality.GOLD, "Seeds keep the quality of the crop"));

            steps.then(() -> menu.getSlot(1).set(ItemStack.EMPTY));
        });
    }

    /** @return The item in the result slot (slot 0) - fails if it is not the expected item */
    private static ItemStack getPreview(final AbstractContainerMenu menu, final Item expected) {
        ItemStack preview = menu.getSlot(0).getItem();
        check(preview.is(expected), "Expected [" + expected + "] as preview but was [" + preview + "]");
        return preview;
    }

    private static void fillRow(final CraftingMenu menu, int firstSlot, final TestQuality quality, int count) {
        for (int slot = firstSlot; slot < firstSlot + 3; slot++) {
            menu.getSlot(slot).set(withQuality(Items.WHEAT, count, quality));
        }
    }

    private static void clearRow(final CraftingMenu menu, int firstSlot) {
        for (int slot = firstSlot; slot < firstSlot + 3; slot++) {
            menu.getSlot(slot).set(ItemStack.EMPTY);
        }
    }

    private static void checkSamePreview(final CraftingMenu menu, final ItemStack expected, final String context) {
        ItemStack actual = getPreview(menu, expected.getItem());
        check(ItemStack.isSameItemSameComponents(actual, expected), context + " - preview changed from [" + expected.getComponentsPatch() + "] to [" + actual.getComponentsPatch() + "]");
    }
}
