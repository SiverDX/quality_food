package de.cadentem.quality_food.gametest.compat.displaydelight;

import com.jkvin114.displaydelight.block.AbstractStackablePlatedFoodBlock;
import com.jkvin114.displaydelight.events.InterationManager;
import com.jkvin114.displaydelight.init.BlockAssociations;
import com.jkvin114.displaydelight.init.DisplayBlocks;
import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.compat.displaydelight.DisplayDelightCompat;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.dropped;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.item;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;

/**
 * Display Delight - food is placed as a block (on the ground or stacked on plates) <br>
 * The placed items are stored for the position (see {@link DisplayDelightCompat})
 */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class DisplayDelightGameTests {
    private static final String MODID = "displaydelight";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Items are taken from the top - meaning the last placed item is taken first */
    @GameTest(template = EMPTY)
    public static void stackedItemsKeepTheirQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            Item food = stackableFood();
            placePlate(helper);

            placeOnPlate(helper, player, food, TestQuality.GOLD);
            placeOnPlate(helper, player, food, TestQuality.IRON);
            checkStacks(helper, 2);

            takeWithBareHand(helper, player);
            checkQuality(takeFromHand(player, food), TestQuality.IRON, "First taken item");
            checkStacks(helper, 1);

            takeWithBareHand(helper, player);
            checkQuality(takeFromHand(player, food), TestQuality.GOLD, "Second taken item");

            check(helper.getBlockState(BLOCK).is(DisplayBlocks.PLATE.get()), "Only the plate should be left - found [" + helper.getBlockState(BLOCK) + "]");
            check(LevelData.getStoredItems(helper.getLevel(), helper.absolutePos(BLOCK), false).isEmpty(), "No items should be stored for the empty plate");
        });
    }

    /** Taking all items at once (sneaking) gives the items with different qualities separately */
    @GameTest(template = EMPTY)
    public static void takingAllItemsKeepsTheirQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            Item food = stackableFood();
            placePlate(helper);

            placeOnPlate(helper, player, food, TestQuality.GOLD);
            placeOnPlate(helper, player, food, TestQuality.IRON);
            placeOnPlate(helper, player, food, TestQuality.IRON);

            player.setShiftKeyDown(true);
            takeWithBareHand(helper, player);
            player.setShiftKeyDown(false);

            int gold = countWithQuality(player, food, TestQuality.GOLD);
            int iron = countWithQuality(player, food, TestQuality.IRON);
            check(gold == 1 && iron == 2, "Expected 1 gold and 2 iron items but found [" + gold + "] gold and [" + iron + "] iron");
        });
    }

    /** The Jade tooltip shows the displayed qualities (the top-most item first) */
    @GameTest(template = EMPTY)
    public static void displayedQualitiesAreListed(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            Item food = stackableFood();
            placePlate(helper);

            placeOnPlate(helper, player, food, TestQuality.IRON);
            placeOnPlate(helper, player, food, TestQuality.GOLD);
            placeOnPlate(helper, player, food, TestQuality.DIAMOND);

            List<Quality> qualities = DisplayDelightCompat.getDisplayedQualities(helper.getLevel(), helper.absolutePos(BLOCK), helper.getBlockState(BLOCK));
            List<TestQuality> actual = qualities.stream().map(TestQuality::of).toList();
            check(actual.equals(List.of(TestQuality.DIAMOND, TestQuality.GOLD, TestQuality.IRON)), "Expected [diamond, gold, iron] (top-most first) but found " + actual);
        });
    }

    /** Broken blocks drop the stored items (the drops are created after the block was removed) */
    @GameTest(template = EMPTY)
    public static void brokenBlockDropsStoredItems(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            Item food = stackableFood();
            placePlate(helper);

            placeOnPlate(helper, player, food, TestQuality.GOLD);
            placeOnPlate(helper, player, food, TestQuality.DIAMOND);

            ServerLevel level = helper.getLevel();
            BlockPos position = helper.absolutePos(BLOCK);
            BlockState state = level.getBlockState(position);

            helper.setBlock(BLOCK, Blocks.AIR);
            List<ItemStack> drops = Block.getDrops(state, level, position, null);

            check(drops.stream().anyMatch(stack -> stack.is(food) && TestQuality.GOLD.matches(QualityUtils.getQuality(stack))), "Missing gold item in the drops " + drops);
            check(drops.stream().anyMatch(stack -> stack.is(food) && TestQuality.DIAMOND.matches(QualityUtils.getQuality(stack))), "Missing diamond item in the drops " + drops);
        });
    }

    /** Destroying the block drops the items before the block is removed (e.g. explosions) */
    @GameTest(template = EMPTY)
    public static void destroyedBlockDropsStoredItems(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            Item food = stackableFood();
            placePlate(helper);
            placeOnPlate(helper, player, food, TestQuality.DIAMOND);

            helper.getLevel().destroyBlock(helper.absolutePos(BLOCK), true);

            List<ItemStack> drops = dropped(helper, food);
            check(!drops.isEmpty(), "The item was not dropped");
            checkQuality(drops.getFirst(), TestQuality.DIAMOND, "Dropped item");
        });
    }

    /** Food placed on the ground (while sneaking) is placed through the block item of the display block - breaking it drops the stored item */
    @GameTest(template = EMPTY)
    public static void foodPlacedOnTheGroundKeepsItsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            Item stew = item("farmersdelight:beef_stew");
            check(BlockAssociations.getBlockFor(stew) != Blocks.AIR, "Beef stew has no display block");

            helper.setBlock(BLOCK, Blocks.STONE);
            player.setItemInHand(InteractionHand.MAIN_HAND, withQuality(stew, TestQuality.DIAMOND));

            player.setShiftKeyDown(true);
            boolean placed = InterationManager.tryPlaceItem(player, helper.getLevel(), hitTop(helper, BLOCK), true);
            player.setShiftKeyDown(false);

            check(placed, "The beef stew was not placed");
            check(player.getMainHandItem().isEmpty(), "The beef stew should have been used");

            // Food on the ground cannot be taken by hand - it is broken instead
            helper.getLevel().destroyBlock(helper.absolutePos(BLOCK.above()), true);

            List<ItemStack> drops = dropped(helper, stew);
            check(!drops.isEmpty(), "The beef stew was not dropped");
            checkQuality(drops.getFirst(), TestQuality.DIAMOND, "Dropped beef stew");
        });
    }

    /** Barbecue sticks can be stacked 3 times on a plate */
    private static Item stackableFood() {
        Item food = item("farmersdelight:barbecue_stick");
        Block plated = BlockAssociations.getPlateBlockFor(food);
        check(plated instanceof AbstractStackablePlatedFoodBlock block && block.getMaxStackable() >= 3, "Barbecue stick has no stackable plated block - found [" + plated + "]");
        return food;
    }

    private static void placePlate(final GameTestHelper helper) {
        helper.setBlock(BLOCK.below(), Blocks.STONE);
        helper.setBlock(BLOCK, DisplayBlocks.PLATE.get());
    }

    private static void placeOnPlate(final GameTestHelper helper, final ServerPlayer player, final Item item, final TestQuality quality) {
        player.setItemInHand(InteractionHand.MAIN_HAND, withQuality(item, quality));
        check(InterationManager.tryPlaceItemOnPlate(player, helper.getLevel(), hitTop(helper, BLOCK), true), "Could not place [" + quality + "] item on the plate");
        check(player.getMainHandItem().isEmpty(), "The placed item should have been used");
    }

    private static void takeWithBareHand(final GameTestHelper helper, final ServerPlayer player) {
        check(player.getMainHandItem().isEmpty(), "The main hand must be empty to take items");
        check(InterationManager.tryTakeItemWithBareHand(player, helper.getLevel(), hitTop(helper, BLOCK)), "Could not take the item");
    }

    /** @return The item in the main hand (which is cleared afterward) */
    private static ItemStack takeFromHand(final ServerPlayer player, final Item item) {
        ItemStack stack = player.getMainHandItem();
        check(stack.is(item) && stack.getCount() == 1, "Expected one [" + item + "] in the main hand but found [" + stack + "]");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return stack;
    }

    private static int countWithQuality(final ServerPlayer player, final Item item, final TestQuality quality) {
        int count = 0;

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);

            if (stack.is(item) && quality.matches(QualityUtils.getQuality(stack))) {
                count += stack.getCount();
            }
        }

        return count;
    }

    private static void checkStacks(final GameTestHelper helper, int expected) {
        BlockState state = helper.getBlockState(BLOCK);
        check(state.getBlock() instanceof AbstractStackablePlatedFoodBlock, "Expected a plated food block but found [" + state + "]");

        int actual = ((AbstractStackablePlatedFoodBlock) state.getBlock()).getStacks(state);
        check(actual == expected, "Expected [" + expected + "] stacked items but found [" + actual + "]");
    }

    /** Quality is set directly (applying it could result in a higher quality for some items) */
    private static ItemStack withQuality(final Item item, final TestQuality quality) {
        ItemStack stack = new ItemStack(item);
        QualityUtils.applyQuality(stack, quality.create(stack));
        checkQuality(stack, quality, "Created item");
        return stack;
    }

    private static BlockHitResult hitTop(final GameTestHelper helper, final BlockPos relative) {
        BlockPos position = helper.absolutePos(relative);
        return new BlockHitResult(Vec3.atCenterOf(position).add(0, 0.5, 0), Direction.UP, position, false);
    }
}
