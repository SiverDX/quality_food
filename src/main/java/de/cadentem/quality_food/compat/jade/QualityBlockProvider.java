package de.cadentem.quality_food.compat.jade;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.OverlayUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public class QualityBlockProvider implements IBlockComponentProvider {
    /** Pairs of quality ordinal and count for blocks which display multiple items (e.g. 'Display Delight') */
    public static final String STORED_QUALITIES = QualityFood.concat("stored_qualities");

    /** The block the data was created for */
    public static final String BLOCK = QualityFood.concat("block");

    private static final ResourceLocation ID = new ResourceLocation(QualityFood.MODID, "quality_block");
    private static final Vec2 SIZE = new Vec2(10, 10);
    private static final Vec2 TRANSLATE = new Vec2(2, 0.5f);

    @Override
    public void appendTooltip(final ITooltip toolTip, final BlockAccessor accessor, final IPluginConfig config) {
        CompoundTag tag = accessor.getServerData();

        if (!isFor(tag, accessor)) {
            return;
        }

        if (tag.contains(STORED_QUALITIES, Tag.TAG_INT_ARRAY)) {
            appendStoredQualities(toolTip, tag.getIntArray(STORED_QUALITIES));
            return;
        }

        if (tag.contains(QualityFood.concat("ordinal"))) {
            Quality quality = Quality.get(tag.getInt(QualityFood.concat("ordinal")));

            if (quality.level() > 0) {
                appendQuality(toolTip, quality, Component.empty());
            }
        }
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

    /** One line per quality if the displayed items differ - otherwise the same line as for a regular block */
    private void appendStoredQualities(final ITooltip toolTip, final int[] qualities) {
        int groups = qualities.length / 2;

        if (groups == 1) {
            Quality quality = Quality.get(qualities[0]);

            if (quality.level() > 0) {
                appendQuality(toolTip, quality, Component.empty());
            }

            return;
        }

        for (int i = 0; i + 1 < qualities.length; i += 2) {
            appendQuality(toolTip, Quality.get(qualities[i]), Component.literal(qualities[i + 1] + "x "));
        }
    }

    private void appendQuality(final ITooltip toolTip, final Quality quality, final Component prefix) {
        toolTip.add(prefix.copy().append(Component.translatable("quality_food.quality")));
        toolTip.append(quality.getTranslation());

        if (quality.level() > 0) {
            toolTip.append(toolTip.getElementHelper().item(OverlayUtils.getOverlay(quality), 0.5f).size(SIZE).translate(TRANSLATE));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return ID;
    }
}
