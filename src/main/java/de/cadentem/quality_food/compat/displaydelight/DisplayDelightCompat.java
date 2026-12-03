package de.cadentem.quality_food.compat.displaydelight;

import com.jkvin114.displaydelight.block.AbstractItemBlock;
import com.jkvin114.displaydelight.block.AbstractStackablePlatedFoodBlock;
import com.jkvin114.displaydelight.block.SmallPlatedFoodBlock;
import de.cadentem.quality_food.capability.LevelData;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Display Delight - food items are placed as blocks (on the ground or stacked on plates) <br>
 * The placed items are stored for the position (see {@link LevelData#addStoredItems}) so that they keep their quality (and other data) when they are taken or dropped again <br>
 * The last stored item is the top-most item - taking items removes them from the top
 */
public class DisplayDelightCompat {
    /** Block items of display blocks (e.g. dropped through silk touch) keep the stored items in this tag */
    public static final String STORED_ITEMS_TAG = "quality_food_stored_items";

    public static boolean isDisplayBlock(final BlockState state) {
        return state.getBlock() instanceof AbstractItemBlock;
    }

    /** A display block was placed through a block item (the food item itself or the block item of the display block) */
    public static void onPlace(final Level level, final BlockPos position, final BlockState state, final ItemStack placed) {
        if (level.isClientSide() || !(state.getBlock() instanceof AbstractItemBlock block)) {
            return;
        }

        if (placed.is(block.asItem())) {
            LevelData.setStoredItems(level, position, readStoredItems(placed));
            return;
        }

        int count = block instanceof AbstractStackablePlatedFoodBlock plated ? plated.getStacks(state) : 1;
        LevelData.setStoredItems(level, position, List.of());
        LevelData.addStoredItems(level, position, placed, count);
    }

    /**
     * Food was placed on a (filled) plate
     * @param previous The block state before the food was placed
     * @param placed A copy of the item in hand (before it was shrunk)
     */
    public static void onPlacedOnPlate(final Level level, final BlockPos position, final BlockState previous, final ItemStack placed) {
        BlockState state = level.getBlockState(position);
        int added;

        if (state.getBlock() instanceof AbstractStackablePlatedFoodBlock block) {
            int before = previous.getBlock() == block ? block.getStacks(previous) : 0;
            added = block.getStacks(state) - before;
        } else if (state.getBlock() instanceof SmallPlatedFoodBlock) {
            added = 1;
        } else {
            return;
        }

        LevelData.addStoredItems(level, position, placed, added);
    }

    /**
     * The player takes items from the block
     * @param taken The item created by Display Delight (without any data)
     * @param stored The stored items of the block (taken items are removed from it)
     * @param extra Collects the taken items which differ from the returned item (they have to be given separately)
     * @return The item which Display Delight gives to the player
     */
    public static ItemStack takeItems(final ItemStack taken, final List<ItemStack> stored, final List<ItemStack> extra) {
        List<ItemStack> stacks = takeFromTop(stored, taken);
        extra.addAll(stacks.subList(1, stacks.size()));
        return stacks.get(0);
    }

    /**
     * Called after the items were taken (Display Delight puts the taken item into the hand if the inventory has none of it - meaning the extra items cannot be given before that)
     * @param remaining The stored items which were not taken - they are stored again (if the block is still present)
     * @param extra Additional taken items for the player
     */
    public static void finishTake(final Level level, final BlockPos position, final Player player, final List<ItemStack> remaining, final List<ItemStack> extra) {
        for (ItemStack stack : extra) {
            player.getInventory().placeItemBackInInventory(stack);
        }

        if (remaining.isEmpty() || !isDisplayBlock(level.getBlockState(position))) {
            return;
        }

        LevelData.setStoredItems(level, position, remaining);
    }

    /** Replaces the dropped food with the stored items - block items of the display block (silk touch) keep the stored items in their tag */
    public static List<ItemStack> applyStoredItems(final AbstractItemBlock block, final List<ItemStack> drops, final Level level, final BlockPos position) {
        List<ItemStack> stored = LevelData.getStoredItems(level, position, true);

        if (stored.isEmpty()) {
            return drops;
        }

        Item food = block.getStackFor().getItem();
        Item blockItem = block.asItem();
        List<ItemStack> result = new ArrayList<>();

        for (ItemStack drop : drops) {
            if (food != Items.AIR && drop.is(food)) {
                result.addAll(takeFromTop(stored, drop));
            } else if (drop.is(blockItem)) {
                writeStoredItems(drop, stored);
                stored.clear();
                result.add(drop);
            } else {
                result.add(drop);
            }
        }

        return result;
    }

    /**
     * Counts the displayed items per quality (e.g. for the Jade tooltip) <br>
     * Displayed items without a stored item (e.g. placed before this compatibility was added) count as having no quality
     * @return The counts per quality (higher qualities first) - empty if the block is no display block
     */
    public static Map<Quality, Integer> countQualities(final Level level, final BlockPos position, final BlockState state) {
        Map<Quality, Integer> counts = new TreeMap<>(Comparator.comparingInt(Quality::level).reversed());

        if (!(state.getBlock() instanceof AbstractItemBlock block)) {
            return counts;
        }

        int total = block instanceof AbstractStackablePlatedFoodBlock plated ? plated.getStacks(state) : 1;
        List<ItemStack> stored = LevelData.getStoredItems(level, position, false);
        int counted = 0;

        // The top-most items are the most recent ones - older items without stored data are at the bottom
        for (int i = stored.size() - 1; i >= 0 && counted < total; i--) {
            counts.merge(QualityUtils.getQuality(stored.get(i)), 1, Integer::sum);
            counted++;
        }

        if (counted < total) {
            counts.merge(Quality.NONE, total - counted, Integer::sum);
        }

        return counts;
    }

    /**
     * Removes the items from the top of the stored items <br>
     * Missing items (e.g. placed before this compatibility was added) are returned as copies of the original item
     * @return Stacks with the same count as the original item in total (never empty)
     */
    private static List<ItemStack> takeFromTop(final List<ItemStack> stored, final ItemStack original) {
        List<ItemStack> stacks = new ArrayList<>();
        int remaining = original.getCount();

        while (remaining > 0 && !stored.isEmpty() && stored.get(stored.size() - 1).is(original.getItem())) {
            ItemStack item = stored.remove(stored.size() - 1);
            merge(stacks, item.copyWithCount(1));
            remaining--;
        }

        if (remaining > 0) {
            merge(stacks, original.copyWithCount(remaining));
        }

        return stacks;
    }

    private static void merge(final List<ItemStack> stacks, final ItemStack stack) {
        for (ItemStack existing : stacks) {
            if (ItemStack.isSameItemSameTags(existing, stack) && existing.getCount() + stack.getCount() <= existing.getMaxStackSize()) {
                existing.grow(stack.getCount());
                return;
            }
        }

        stacks.add(stack);
    }

    private static void writeStoredItems(final ItemStack stack, final List<ItemStack> items) {
        ListTag list = new ListTag();

        for (ItemStack item : items) {
            list.add(item.save(new CompoundTag()));
        }

        stack.getOrCreateTag().put(STORED_ITEMS_TAG, list);
    }

    private static List<ItemStack> readStoredItems(final ItemStack stack) {
        List<ItemStack> items = new ArrayList<>();
        CompoundTag tag = stack.getTag();

        if (tag == null || !tag.contains(STORED_ITEMS_TAG, Tag.TAG_LIST)) {
            return items;
        }

        ListTag list = tag.getList(STORED_ITEMS_TAG, Tag.TAG_COMPOUND);

        for (int i = 0; i < list.size(); i++) {
            ItemStack item = ItemStack.of(list.getCompound(i));

            if (!item.isEmpty()) {
                items.add(item);
            }
        }

        return items;
    }
}
