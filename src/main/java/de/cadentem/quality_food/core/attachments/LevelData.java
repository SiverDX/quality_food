package de.cadentem.quality_food.core.attachments;

import com.mojang.datafixers.util.Pair;
import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.compat.Compat;
import de.cadentem.quality_food.compat.displaydelight.DisplayDelightCompat;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.util.Utils;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@ParametersAreNonnullByDefault
public class LevelData implements INBTSerializable<CompoundTag> {
    private static final String STORED_ITEMS = "stored_items";

    private final Long2ObjectMap<Quality> qualities = new Long2ObjectOpenHashMap<>();
    /** For mods that allow placing items on the ground / stack them (e.g. 'Display Delight') - the last entry is the top-most item */
    private final Long2ObjectMap<List<ItemStack>> storedItems = new Long2ObjectOpenHashMap<>();
    /** Positions (grouped by chunk) of entries loaded from the save - they are checked once their chunk is loaded (to remove outdated entries) */
    private final Long2ObjectMap<LongList> unverified = new Long2ObjectOpenHashMap<>();

    private @Nullable Pair<Long, Quality> lastRemoved;
    private @Nullable Pair<Long, List<ItemStack>> lastRemovedItems;

    /** @return The data of the level (only present on the server) */
    public static @Nullable LevelData getOrNull(@Nullable final LevelAccessor level) {
        if (level instanceof ServerLevel serverLevel) {
            return serverLevel.getData(AttachmentHandler.LEVEL_DATA);
        }

        return null;
    }

    public @NotNull Quality get(final BlockPos position) {
        Quality quality = qualities.get(position.asLong());

        if (quality == null) {
            return Quality.NONE;
        }

        return quality;
    }

    public void set(final BlockPos position, final Quality quality) {
        if (quality == Quality.NONE) {
            remove(position);
            return;
        }

        qualities.put(position.asLong(), quality);
    }

    public void remove(final BlockPos position) {
        long key = position.asLong();
        Quality removed = qualities.remove(key);

        // Only track actual removals - otherwise unrelated block changes (e.g. flowing water) would overwrite the last harvested quality
        // A removal at the same position always resets it (to not return an outdated quality)
        if (removed != null || (lastRemoved != null && lastRemoved.getFirst() == key)) {
            lastRemoved = Pair.of(key, removed == null ? Quality.NONE : removed);
        }
    }

    /** The stored items are kept as the last removed items (for the block drops) */
    public void removeStoredItems(final BlockPos position) {
        long key = position.asLong();
        List<ItemStack> removed = storedItems.remove(key);

        if (removed != null) {
            lastRemovedItems = Pair.of(key, removed);
        } else if (lastRemovedItems != null && lastRemovedItems.getFirst() == key) {
            lastRemovedItems = null;
        }
    }

    public static void set(final LevelAccessor level, final BlockPos position, final Quality quality) {
        LevelData data = getOrNull(level);

        if (data != null && quality != Quality.NONE) {
            data.set(position, quality);
        }
    }

    /** @return The stored quality or the last removed quality (since {@link de.cadentem.quality_food.mixin.LevelMixin} happens before the loot drops) if the flag is set to true */
    public static @NotNull Quality get(final LevelAccessor level, final BlockPos position, boolean queryLastRemoved) {
        LevelData data = getOrNull(level);

        if (data == null) {
            return Quality.NONE;
        }

        Quality result = data.get(position);

        if (queryLastRemoved && data.lastRemoved != null && result == Quality.NONE && data.lastRemoved.getFirst() == position.asLong()) {
            result = data.lastRemoved.getSecond();
        }

        return result;
    }

    public static @NotNull Quality get(final LevelAccessor level, final BlockPos position) {
        return get(level, position, false);
    }

    public static void remove(final LevelAccessor level, final BlockPos position) {
        LevelData data = getOrNull(level);

        if (data != null) {
            data.remove(position);
        }
    }

    /** Adds copies (with a count of 1) of the item on top of the stored items */
    public static void addStoredItems(final LevelAccessor level, final BlockPos position, final ItemStack stack, int count) {
        LevelData data = getOrNull(level);

        if (data == null || stack.isEmpty() || count <= 0) {
            return;
        }

        long key = position.asLong();
        List<ItemStack> items = data.storedItems.computeIfAbsent(key, ignored -> new ArrayList<>());

        for (int i = 0; i < count; i++) {
            items.add(stack.copyWithCount(1));
        }

        if (data.lastRemovedItems != null && data.lastRemovedItems.getFirst() == key) {
            // Items stored at this position are newer than the removed ones
            data.lastRemovedItems = null;
        }
    }

    /** Replaces the stored items (an empty list removes the entry) */
    public static void setStoredItems(final LevelAccessor level, final BlockPos position, final List<ItemStack> items) {
        LevelData data = getOrNull(level);

        if (data == null) {
            return;
        }

        if (items.isEmpty()) {
            data.storedItems.remove(position.asLong());
        } else {
            data.storedItems.put(position.asLong(), new ArrayList<>(items));
        }
    }

    /** @return The stored items (which are removed from the data) */
    public static List<ItemStack> takeStoredItems(final LevelAccessor level, final BlockPos position) {
        LevelData data = getOrNull(level);

        if (data == null) {
            return new ArrayList<>();
        }

        List<ItemStack> items = data.storedItems.remove(position.asLong());
        return items != null ? items : new ArrayList<>();
    }

    /**
     * @param queryLastRemoved Whether the items of the last removed block should be considered (block drops happen after the block was removed)
     * @return A copy of the stored items
     */
    public static List<ItemStack> getStoredItems(final LevelAccessor level, final BlockPos position, boolean queryLastRemoved) {
        LevelData data = getOrNull(level);

        if (data == null) {
            return new ArrayList<>();
        }

        long key = position.asLong();
        List<ItemStack> items = data.storedItems.get(key);

        if (items == null && queryLastRemoved && data.lastRemovedItems != null && data.lastRemovedItems.getFirst() == key) {
            items = data.lastRemovedItems.getSecond();
        }

        List<ItemStack> copy = new ArrayList<>();

        if (items != null) {
            items.forEach(stack -> copy.add(stack.copy()));
        }

        return copy;
    }

    public boolean hasUnverified() {
        return !unverified.isEmpty();
    }

    /**
     * Removes outdated entries of the (loaded) chunk - e.g. entries left behind by older versions which did not remove them when the block was replaced <br>
     * Entries are only checked once (entries added afterward are kept up to date through {@link de.cadentem.quality_food.mixin.LevelMixin})
     */
    public void verify(final Level level, final ChunkPos chunk) {
        LongList positions = unverified.remove(chunk.toLong());

        if (positions == null) {
            return;
        }

        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();

        for (long key : positions) {
            position.set(key);

            if (level.isOutsideBuildHeight(position)) {
                qualities.remove(key);
                storedItems.remove(key);
                continue;
            }

            BlockState state = level.getBlockState(position);

            if (qualities.containsKey(key) && !canStoreQuality(state)) {
                qualities.remove(key);
            }

            if (storedItems.containsKey(key) && !canStoreItems(state)) {
                storedItems.remove(key);
            }
        }
    }

    /**
     * Plants are not necessarily quality blocks themselves (e.g. wheat, since its item is the seed) <br>
     * Leaves can store quality as well (e.g. fruit leaves)
     */
    private static boolean canStoreQuality(final BlockState state) {
        if (state.isAir()) {
            return false;
        }

        if (Utils.isValidBlock(state.getBlock()) || Utils.isBlockException(state)) {
            return true;
        }

        Block block = state.getBlock();
        return block instanceof BushBlock || block instanceof BonemealableBlock || block instanceof LeavesBlock || block instanceof SugarCaneBlock || block instanceof CactusBlock;
    }

    private static boolean canStoreItems(final BlockState state) {
        return Compat.Mod.DISPLAY_DELIGHT.isLoaded() && DisplayDelightCompat.isDisplayBlock(state);
    }

    private void markUnverified(long key) {
        long chunk = ChunkPos.asLong(BlockPos.getX(key) >> 4, BlockPos.getZ(key) >> 4);
        unverified.computeIfAbsent(chunk, ignored -> new LongArrayList()).add(key);
    }

    @Override
    public @NotNull CompoundTag serializeNBT(final HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();

        for (Long2ObjectMap.Entry<Quality> entry : qualities.long2ObjectEntrySet()) {
            Optional<Tag> qualityTag = Quality.CODEC.encodeStart(NbtOps.INSTANCE, entry.getValue()).resultOrPartial(QualityFood.LOG::error);
            qualityTag.ifPresent(value -> tag.put(String.valueOf(entry.getLongKey()), value));
        }

        CompoundTag items = new CompoundTag();

        for (Long2ObjectMap.Entry<List<ItemStack>> entry : storedItems.long2ObjectEntrySet()) {
            ListTag list = new ListTag();

            for (ItemStack stack : entry.getValue()) {
                if (!stack.isEmpty()) {
                    list.add(stack.save(provider));
                }
            }

            items.put(String.valueOf(entry.getLongKey()), list);
        }

        // Only written when needed - older versions parse every key as a position
        if (!items.isEmpty()) {
            tag.put(STORED_ITEMS, items);
        }

        return tag;
    }

    @Override
    public void deserializeNBT(final HolderLookup.Provider provider, final CompoundTag tag) {
        qualities.clear();
        storedItems.clear();
        unverified.clear();

        for (String key : tag.getAllKeys()) {
            if (key.equals(STORED_ITEMS)) {
                CompoundTag items = tag.getCompound(STORED_ITEMS);

                for (String position : items.getAllKeys()) {
                    ListTag list = items.getList(position, Tag.TAG_COMPOUND);
                    List<ItemStack> stacks = new ArrayList<>();

                    for (int i = 0; i < list.size(); i++) {
                        ItemStack.parse(provider, list.getCompound(i)).filter(stack -> !stack.isEmpty()).ifPresent(stacks::add);
                    }

                    if (!stacks.isEmpty()) {
                        long positionKey = Long.parseLong(position);
                        storedItems.put(positionKey, stacks);
                        markUnverified(positionKey);
                    }
                }

                continue;
            }

            Quality quality = Quality.CODEC.parse(NbtOps.INSTANCE, tag.getCompound(key)).resultOrPartial(QualityFood.LOG::error).orElse(Quality.NONE);
            long positionKey = Long.parseLong(key);
            qualities.put(positionKey, quality);
            markUnverified(positionKey);
        }
    }
}
