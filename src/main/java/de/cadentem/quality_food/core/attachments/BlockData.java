package de.cadentem.quality_food.core.attachments;

import de.cadentem.quality_food.core.Modification;
import de.cadentem.quality_food.core.codecs.QualityType;
import de.cadentem.quality_food.registry.QFComponents;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.Iterator;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

@ParametersAreNonnullByDefault
public class BlockData implements INBTSerializable<CompoundTag> {
    private final Deque<CookingEntry> cookingQueue = new ArrayDeque<>();

    /** @return 'true' if entries of the queue were used */
    public boolean useQuality(final ItemStack stack, @Nullable final Player player, final Level level) {
        if (cookingQueue.isEmpty()) {
            return false;
        }

        Set<Holder<QualityType>> qualities = new TreeSet<>(Comparator.comparingInt(quality -> quality.value().level()));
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
            qualities.add(entry.type());
            usedEntries++;
        }

        if (usedEntries == 0) {
            return false;
        }

        double finalBonus = qualityBonus / stack.getCount();
        Holder<QualityType> selected = qualities.stream().findFirst().orElse(null);

        // Apply the lowest ingredient quality as base
        // The cooking bonus can cause it to upgrade to a higher tier
        if (selected != null) {
            QualityUtils.applyQuality(stack, selected);
        }

        for (Holder<QualityType> type : level.registryAccess().registryOrThrow(QFComponents.QUALITY_TYPE_REGISTRY).holders().toList()) {
            if (selected != null && type.value().level() <= selected.value().level()) {
                continue;
            }

            double chance = level.getRandom().nextDouble();
            chance = Modification.luck(player).apply(chance);
            chance = Modification.additive((float) finalBonus / (type.value().level() * type.value().level())).apply(chance);

            if (chance > 1 - type.value().chance()) {
                selected = type;
            }
        }

        if (selected != null) {
            QualityUtils.applyQuality(stack, QualityType.createQuality(selected, stack), true);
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

    public void addQualityEntry(final Holder<QualityType> type, double bonus, @Nullable final Item result) {
        cookingQueue.add(new CookingEntry(type, bonus, result));
    }

    @Override
    public @NotNull CompoundTag serializeNBT(final HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        ListTag queue = new ListTag();

        for (CookingEntry entry : cookingQueue) {
            CompoundTag entryTag = new CompoundTag();
            entry.type().unwrapKey().ifPresent(key -> entryTag.putString("type", key.location().toString()));
            entryTag.putDouble("bonus", entry.bonus());

            if (entry.result() != null) {
                entryTag.putString("result", BuiltInRegistries.ITEM.getKey(entry.result()).toString());
            }

            queue.add(entryTag);
        }

        tag.put("cooking_queue", queue);
        return tag;
    }

    @Override
    public void deserializeNBT(final HolderLookup.Provider provider, final CompoundTag tag) {
        cookingQueue.clear();

        ListTag queue = tag.getList("cooking_queue", Tag.TAG_COMPOUND);

        for (int i = 0; i < queue.size(); i++) {
            CompoundTag entryTag = queue.getCompound(i);
            Item result = null;

            if (entryTag.contains("result")) {
                ResourceLocation key = ResourceLocation.tryParse(entryTag.getString("result"));
                result = key != null ? BuiltInRegistries.ITEM.get(key) : null;

                if (result == Items.AIR) {
                    // Item was removed
                    result = null;
                }
            }

            Item finalResult = result;
            Optional<Holder.Reference<QualityType>> optional = provider.lookupOrThrow(QFComponents.QUALITY_TYPE_REGISTRY).get(ResourceKey.create(QFComponents.QUALITY_TYPE_REGISTRY, ResourceLocation.parse(entryTag.getString("type"))));
            optional.ifPresent(type -> cookingQueue.add(new CookingEntry(type, entryTag.getDouble("bonus"), finalResult)));
        }
    }

    /** @param result The item that was cooked - entries without a result (from older versions) match any item */
    public record CookingEntry(Holder<QualityType> type, double bonus, @Nullable Item result) {
        public boolean matches(final ItemStack stack) {
            return result == null || stack.is(result);
        }
    }
}
