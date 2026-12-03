package de.cadentem.quality_food.capability;

import de.cadentem.quality_food.config.QualityConfig;
import de.cadentem.quality_food.core.Modification;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.Iterator;
import java.util.Set;
import java.util.TreeSet;

public class BlockData {
    private static final RandomSource RANDOM = RandomSource.create();
    private final Deque<CookingEntry> cookingQueue = new ArrayDeque<>();

    /** @return 'true' if entries of the queue were used */
    public boolean useQuality(final ItemStack stack, @Nullable final Player player) {
        if (cookingQueue.isEmpty()) {
            return false;
        }

        Set<Quality> qualities = new TreeSet<>(Comparator.comparingInt(Quality::level));
        double qualityBonus = 0;
        int usedEntries = 0;

        Iterator<CookingEntry> iterator = cookingQueue.iterator();

        while (iterator.hasNext() && usedEntries < stack.getCount()) {
            CookingEntry entry = iterator.next();

            if (!entry.matches(stack)) {
                continue;
            }

            iterator.remove();
            qualityBonus += entry.bonus();
            qualities.add(entry.quality());
            usedEntries++;
        }

        if (usedEntries == 0) {
            return false;
        }

        double finalBonus = qualityBonus / stack.getCount();
        Quality selected = qualities.stream().findFirst().orElse(Quality.NONE);

        // Apply the lowest ingredient quality as base
        // The cooking bonus can cause it to upgrade to a higher tier
        if (selected != Quality.NONE) {
            QualityUtils.applyQuality(stack, selected);
        }

        for (Quality quality : Quality.values()) {
            if (quality.level() == 0) {
                continue;
            }

            double chance = RANDOM.nextDouble();
            chance = Modification.luck(player).apply(chance);
            chance = Modification.additive((float) finalBonus / (quality.level() * quality.level())).apply(chance);

            if (chance > 1 - QualityConfig.getChance(quality)) {
                selected = quality;
            }
        }

        if (selected != Quality.NONE) {
            QualityUtils.applyQuality(stack, selected, true);
        }

        return true;
    }

    /** Removes the (first) entries matching the item without applying their quality */
    public void removeEntries(final ItemStack stack, int amount) {
        Iterator<CookingEntry> iterator = cookingQueue.iterator();
        int removed = 0;

        while (iterator.hasNext() && removed < amount) {
            if (iterator.next().matches(stack)) {
                iterator.remove();
                removed++;
            }
        }
    }

    public double getQueueSize() {
        return cookingQueue.size();
    }

    public void addQualityEntry(final Quality quality, double bonus, @Nullable final Item result) {
        cookingQueue.add(new CookingEntry(quality, bonus, result));
    }

    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        ListTag queue = new ListTag();

        for (CookingEntry entry : cookingQueue) {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putInt("quality", entry.quality().ordinal());
            entryTag.putDouble("bonus", entry.bonus());

            if (entry.result() != null) {
                ResourceLocation key = ForgeRegistries.ITEMS.getKey(entry.result());

                if (key != null) {
                    entryTag.putString("result", key.toString());
                }
            }

            queue.add(entryTag);
        }

        tag.put("cooking_queue", queue);
        return tag;
    }

    public void deserializeNBT(final CompoundTag tag) {
        cookingQueue.clear();

        ListTag queue = tag.getList("cooking_queue", Tag.TAG_COMPOUND);

        for (int i = 0; i < queue.size(); i++) {
            CompoundTag entryTag = queue.getCompound(i);
            Item result = null;

            if (entryTag.contains("result")) {
                ResourceLocation key = ResourceLocation.tryParse(entryTag.getString("result"));
                result = key != null ? ForgeRegistries.ITEMS.getValue(key) : null;

                if (result == Items.AIR) {
                    // Item was removed
                    result = null;
                }
            }

            cookingQueue.add(new CookingEntry(Quality.get(entryTag.getInt("quality")), entryTag.getDouble("bonus"), result));
        }
    }

    /** @param result The item that was cooked - entries without a result (from older versions) match any item */
    public record CookingEntry(Quality quality, double bonus, @Nullable Item result) {
        public boolean matches(final ItemStack stack) {
            return result == null || stack.is(result);
        }
    }
}
