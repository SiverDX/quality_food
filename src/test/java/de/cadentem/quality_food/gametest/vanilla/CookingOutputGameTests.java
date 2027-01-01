package de.cadentem.quality_food.gametest.vanilla;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.gametest.TestUtils;
import de.cadentem.quality_food.util.QualityUtils;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.TestUtils.getQueueSize;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;

/**
 * Stored cooking quality is only applied to items taken out of output slots (see {@link de.cadentem.quality_food.core.cooking.CookingOutput}) <br>
 * Furnace slots: 0 = input / 1 = fuel / 2 = result / 3 - 29 = player inventory / 30 - 38 = hotbar
 */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class CookingOutputGameTests {
    private static final int INPUT = 0;
    private static final int RESULT = 2;
    private static final int FIRST_INVENTORY_SLOT = 3;
    private static final int COOKED = 4;

    @GameTest(template = EMPTY)
    public static void pickupAppliesQuality(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);

            furnace.menu().clicked(RESULT, 0, ClickType.PICKUP, player);

            ItemStack carried = furnace.menu().getCarried();
            check(carried.getCount() == COOKED, "Expected all cooked items to be picked up");
            checkMinQuality(carried, TestQuality.GOLD, "Picked up result");
            checkQueueSize(furnace, 0);
        });
    }

    /** Right-click only takes half - the remaining items keep their stored quality */
    @GameTest(template = EMPTY)
    public static void pickupHalfAppliesQualityToTakenItems(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);

            furnace.menu().clicked(RESULT, 1, ClickType.PICKUP, player);

            checkMinQuality(furnace.menu().getCarried(), TestQuality.GOLD, "Picked up half");
            checkQuality(furnace.entity().getItem(RESULT), TestQuality.NONE, "Remaining result");
            checkQueueSize(furnace, COOKED / 2);
        });
    }

    @GameTest(template = EMPTY)
    public static void shiftClickAppliesQuality(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);

            furnace.menu().clicked(RESULT, 0, ClickType.QUICK_MOVE, player);

            check(furnace.entity().getItem(RESULT).isEmpty(), "Result was not moved");
            check(TestUtils.count(player.getInventory(), Items.COOKED_BEEF) == COOKED, "Result is not in the inventory");
            TestUtils.checkMinQuality(player.getInventory(), Items.COOKED_BEEF, TestQuality.GOLD, "Shift-clicked result");
            checkQueueSize(furnace, 0);
        });
    }

    /**
     * Items which could not be moved (full inventory) stay in the result slot - they must not keep the applied quality <br>
     * (otherwise items which are cooked later would be added to that stack and get the same quality)
     */
    @GameTest(template = EMPTY)
    public static void shiftClickIntoFullInventoryKeepsStoredQuality(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);

            for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
                player.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
            }

            furnace.menu().clicked(RESULT, 0, ClickType.QUICK_MOVE, player);

            ItemStack remainder = furnace.entity().getItem(RESULT);
            check(remainder.getCount() == COOKED, "The result should not have been moved - found [" + remainder + "]");
            checkQuality(remainder, TestQuality.NONE, "Result which could not be moved");
            check(remainder.getComponentsPatch().isEmpty(), "The result should have no modified components - found [" + remainder.getComponentsPatch() + "]");
            checkQueueSize(furnace, COOKED);

            // The stored quality is still applied once there is space
            player.getInventory().items.set(0, ItemStack.EMPTY);
            furnace.menu().clicked(RESULT, 0, ClickType.QUICK_MOVE, player);

            check(furnace.entity().getItem(RESULT).isEmpty(), "Result was not moved");
            checkMinQuality(player.getInventory().items.get(0), TestQuality.GOLD, "Shift-clicked result");
            checkQueueSize(furnace, 0);
        });
    }

    @GameTest(template = EMPTY)
    public static void hotbarSwapAppliesQuality(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);

            furnace.menu().clicked(RESULT, 0, ClickType.SWAP, player);

            checkMinQuality(player.getInventory().getItem(0), TestQuality.GOLD, "Swapped result");
            checkQueueSize(furnace, 0);
        });
    }

    /** The result slot cannot receive the hotbar item - nothing is moved, meaning the stored quality must not be used */
    @GameTest(template = EMPTY)
    public static void hotbarSwapWithOccupiedSlotDoesNothing(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);
            player.getInventory().setItem(0, new ItemStack(Items.STONE));

            furnace.menu().clicked(RESULT, 0, ClickType.SWAP, player);

            checkQuality(furnace.entity().getItem(RESULT), TestQuality.NONE, "Result which was not swapped");
            checkQueueSize(furnace, COOKED);
        });
    }

    /** Double-click merges the items into the carried stack - the stored quality must be kept for later */
    @GameTest(template = EMPTY)
    public static void collectAllKeepsStoredQuality(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);
            furnace.menu().setCarried(new ItemStack(Items.COOKED_BEEF));

            // Double-click on an empty inventory slot
            furnace.menu().clicked(FIRST_INVENTORY_SLOT, 0, ClickType.PICKUP_ALL, player);

            checkQueueSize(furnace, COOKED);
        });
    }

    /** Items in input slots are not results (even if they match the cooked item) */
    @GameTest(template = EMPTY)
    public static void inputSlotIsIgnored(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);
            furnace.entity().setItem(INPUT, new ItemStack(Items.COOKED_BEEF, 3));

            furnace.menu().clicked(INPUT, 0, ClickType.PICKUP, player);
            checkQuality(furnace.menu().getCarried(), TestQuality.NONE, "Item from the input slot");

            furnace.menu().setCarried(ItemStack.EMPTY);
            furnace.entity().setItem(INPUT, new ItemStack(Items.COOKED_BEEF, 3));
            furnace.menu().clicked(INPUT, 0, ClickType.QUICK_MOVE, player);
            check(!findInInventory(player).isEmpty(), "Input was not shift-clicked into the inventory");
            check(!QualityUtils.hasQuality(findInInventory(player)), "Shift-clicked input should not have quality");

            checkQueueSize(furnace, COOKED);
        });
    }

    /** Items of the player inventory are never affected */
    @GameTest(template = EMPTY)
    public static void playerInventoryIsIgnored(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);
            // Inventory slot 9 is the first slot of the furnace menu inventory section
            player.getInventory().setItem(9, new ItemStack(Items.COOKED_BEEF, 3));

            furnace.menu().clicked(FIRST_INVENTORY_SLOT, 0, ClickType.PICKUP, player);
            checkQuality(furnace.menu().getCarried(), TestQuality.NONE, "Item from the player inventory");

            furnace.menu().clicked(FIRST_INVENTORY_SLOT, 0, ClickType.PICKUP, player);
            furnace.menu().clicked(FIRST_INVENTORY_SLOT, 0, ClickType.QUICK_MOVE, player);
            check(!QualityUtils.hasQuality(findInInventory(player)), "Shift-clicked inventory item should not have quality");

            checkQueueSize(furnace, COOKED);
        });
    }

    /** Stored quality belongs to the cooked item - other items in the result slot are not affected */
    @GameTest(template = EMPTY)
    public static void otherResultItemIsIgnored(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);
            furnace.entity().setItem(RESULT, new ItemStack(Items.COOKED_PORKCHOP, 2));

            furnace.menu().clicked(RESULT, 0, ClickType.PICKUP, player);

            checkQuality(furnace.menu().getCarried(), TestQuality.NONE, "Different result item");
            checkQueueSize(furnace, COOKED);
        });
    }

    /** Block entities without stored cooking quality are not affected */
    @GameTest(template = EMPTY)
    public static void chestIsIgnored(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            BlockPos position = new BlockPos(3, 1, 3);
            helper.setBlock(position, Blocks.CHEST);
            ChestBlockEntity chest = (ChestBlockEntity) helper.getBlockEntity(position);
            chest.setItem(0, new ItemStack(Items.COOKED_BEEF, 3));

            ChestMenu menu = ChestMenu.threeRows(1, player.getInventory(), chest);
            player.containerMenu = menu;

            menu.clicked(0, 0, ClickType.PICKUP, player);
            checkQuality(menu.getCarried(), TestQuality.NONE, "Item from a chest");
        });
    }

    /** Crafting grid slots and the result slot (which does not accept items) are not cooking outputs */
    @GameTest(template = EMPTY)
    public static void craftingTableIsIgnored(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Furnace furnace = createFurnace(helper, player);
            CraftingMenu menu = TestUtils.openCraftingTable(helper, player);

            menu.getSlot(1).set(new ItemStack(Items.COOKED_BEEF, 2));
            menu.clicked(1, 0, ClickType.PICKUP, player);
            checkQuality(menu.getCarried(), TestQuality.NONE, "Item from the crafting grid");

            checkQueueSize(furnace, COOKED);
        });
    }

    private record Furnace(FurnaceBlockEntity entity, FurnaceMenu menu) { }

    /** Furnace which cooked gold beef (the stored quality is applied when the result is taken out) */
    private static Furnace createFurnace(final GameTestHelper helper, final ServerPlayer player) {
        BlockPos position = new BlockPos(1, 1, 3);
        helper.setBlock(position, Blocks.FURNACE);
        FurnaceBlockEntity furnace = (FurnaceBlockEntity) helper.getBlockEntity(position);

        for (int i = 0; i < COOKED; i++) {
            Utils.incrementQuality(furnace, List.of(withQuality(Items.BEEF, 1, TestQuality.GOLD)), new ItemStack(Items.COOKED_BEEF));
        }

        furnace.setItem(RESULT, new ItemStack(Items.COOKED_BEEF, COOKED));

        FurnaceMenu menu = new FurnaceMenu(1, player.getInventory(), furnace, new SimpleContainerData(4));
        player.containerMenu = menu;

        check(getQueueSize(furnace) == COOKED, "Furnace should have stored quality");
        return new Furnace(furnace, menu);
    }

    private static void checkQueueSize(final Furnace furnace, double expected) {
        double actual = getQueueSize(furnace.entity());
        check(actual == expected, "Expected [" + expected + "] stored quality entries but found [" + actual + "]");
    }

    private static ItemStack findInInventory(final ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);

            if (stack.is(Items.COOKED_BEEF)) {
                return stack;
            }
        }

        return ItemStack.EMPTY;
    }
}
