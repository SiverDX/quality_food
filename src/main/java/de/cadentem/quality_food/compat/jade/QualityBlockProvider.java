package de.cadentem.quality_food.compat.jade;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.compat.Compat;
import de.cadentem.quality_food.compat.displaydelight.DisplayDelightCompat;
import de.cadentem.quality_food.core.attachments.AttachmentHandler;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.registry.QFComponents;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.impl.ui.ElementHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class QualityBlockProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    private static final ResourceLocation ID = QualityFood.location("quality_block");
    private static final Vec2 TRANSLATE = new Vec2(2, 0.5f);

    private static final String TYPE = QualityFood.concat("type");
    private static final String LEVEL = QualityFood.concat("level");
    private static final String COUNT = QualityFood.concat("count");

    /** Entries of quality type, level and count for blocks which display multiple items (e.g. 'Display Delight') */
    private static final String STORED_QUALITIES = QualityFood.concat("stored_qualities");

    /** The block the data was created for */
    private static final String BLOCK = QualityFood.concat("block");

    @Override
    public void appendTooltip(final ITooltip toolTip, final BlockAccessor accessor, final IPluginConfig config) {
        CompoundTag tag = accessor.getServerData();

        if (!isFor(tag, accessor)) {
            return;
        }

        if (tag.contains(STORED_QUALITIES, Tag.TAG_LIST)) {
            appendStoredQualities(toolTip, accessor, tag.getList(STORED_QUALITIES, Tag.TAG_COMPOUND));
            return;
        }

        if (tag.contains(TYPE)) {
            int level = tag.getInt(LEVEL);

            if (level <= 0) {
                return;
            }

            appendQuality(toolTip, accessor, ResourceLocation.parse(tag.getString(TYPE)), Component.empty());
        }
    }

    @Override
    public ResourceLocation getUid() {
        return ID;
    }

    @Override
    public void appendServerData(final CompoundTag tag, final BlockAccessor accessor) {
        BlockState state = accessor.getBlockState();
        tag.putString(BLOCK, BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());

        if (isDisplayBlock(state)) {
            tag.put(STORED_QUALITIES, createStoredQualities(accessor));
            return;
        }

        Quality quality = accessor.getLevel().getData(AttachmentHandler.LEVEL_DATA).get(accessor.getPosition());

        if (quality != Quality.NONE) {
            tag.putString(TYPE, quality.type().toString());
            tag.putInt(LEVEL, quality.level());
        }
    }

    @Override
    public boolean shouldRequestData(final BlockAccessor accessor) {
        BlockState state = accessor.getBlockState();
        return Utils.isValidBlock(accessor.getBlock()) || Utils.isBlockException(state) || isDisplayBlock(state);
    }

    /**
     * Jade keeps the last received data for the position (if the block has no block entity) <br>
     * Meaning it would still be shown after the block changed to one which does not request data (e.g. taking the last item from a plate)
     */
    private boolean isFor(final CompoundTag tag, final BlockAccessor accessor) {
        if (!tag.contains(BLOCK, Tag.TAG_STRING)) {
            return false;
        }

        return tag.getString(BLOCK).equals(BuiltInRegistries.BLOCK.getKey(accessor.getBlock()).toString());
    }

    /** Groups the displayed items by their quality type (higher levels first) */
    private ListTag createStoredQualities(final BlockAccessor accessor) {
        Map<ResourceLocation, Integer> counts = new LinkedHashMap<>();
        Map<ResourceLocation, Integer> levels = new LinkedHashMap<>();

        for (Quality quality : DisplayDelightCompat.getDisplayedQualities(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState())) {
            // Player placed counts as no quality
            Quality displayed = quality.level() > 0 ? quality : Quality.NONE;
            counts.merge(displayed.type(), 1, Integer::sum);
            levels.put(displayed.type(), displayed.level());
        }

        List<ResourceLocation> types = new ArrayList<>(counts.keySet());
        types.sort(Comparator.comparingInt((ResourceLocation type) -> levels.get(type)).reversed());

        ListTag list = new ListTag();

        for (ResourceLocation type : types) {
            CompoundTag entry = new CompoundTag();
            entry.putString(TYPE, type.toString());
            entry.putInt(LEVEL, levels.get(type));
            entry.putInt(COUNT, counts.get(type));
            list.add(entry);
        }

        return list;
    }

    /** One line per quality if the displayed items differ - otherwise the same line as for a regular block */
    private void appendStoredQualities(final ITooltip toolTip, final BlockAccessor accessor, final ListTag qualities) {
        if (qualities.size() == 1) {
            CompoundTag entry = qualities.getCompound(0);

            if (entry.getInt(LEVEL) > 0) {
                appendQuality(toolTip, accessor, ResourceLocation.parse(entry.getString(TYPE)), Component.empty());
            }

            return;
        }

        for (int i = 0; i < qualities.size(); i++) {
            CompoundTag entry = qualities.getCompound(i);
            Component prefix = Component.literal(entry.getInt(COUNT) + "x ");

            if (entry.getInt(LEVEL) > 0) {
                appendQuality(toolTip, accessor, ResourceLocation.parse(entry.getString(TYPE)), prefix);
            } else {
                toolTip.add(prefix.copy().append(Component.translatable("quality_food.jade", Component.literal("-"))));
            }
        }
    }

    private void appendQuality(final ITooltip toolTip, final BlockAccessor accessor, final ResourceLocation type, final Component prefix) {
        accessor.getLevel().holder(ResourceKey.create(QFComponents.QUALITY_TYPE_REGISTRY, type)).ifPresent(reference -> {
            toolTip.add(prefix.copy().append(Component.translatable("quality_food.jade", reference.value().name())));
            toolTip.append(ElementHelper.INSTANCE.sprite(reference.value().icon(), 10, 10).translate(TRANSLATE));
        });
    }

    private static boolean isDisplayBlock(final BlockState state) {
        return Compat.Mod.DISPLAY_DELIGHT.isLoaded() && DisplayDelightCompat.isDisplayBlock(state);
    }
}
