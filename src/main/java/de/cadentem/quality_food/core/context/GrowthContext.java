package de.cadentem.quality_food.core.context;

import de.cadentem.quality_food.config.ServerConfig;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/**
 * Tracks the block which is currently growing (random tick, scheduled tick or bone meal) <br>
 * If it places a new plant block at another position (e.g. a melon next to the stem, sugar cane above, a spreading wild crop) that block inherits the quality <br>
 * This replaces block specific hooks for crops which grow into additional blocks
 */
public class GrowthContext {
    private static final ThreadLocal<Source> CURRENT = new ThreadLocal<>();

    private record Source(Level level, BlockPos position, Quality quality) { }

    public static <T> T run(final LevelAccessor accessor, final BlockPos position, final Supplier<T> growth) {
        if (!(accessor instanceof Level level) || level.isClientSide()) {
            return growth.get();
        }

        LevelData data = LevelData.getOrNull(level);

        if (data == null) {
            return growth.get();
        }

        Quality quality = data.get(position);

        if (quality.level() <= 0) {
            // Natural and player placed plants (without quality) have nothing to pass on
            // Blocks they grow are naturally grown - meaning they are not marked as player placed
            return growth.get();
        }

        Source previous = CURRENT.get();
        CURRENT.set(new Source(level, position.immutable(), quality));

        try {
            return growth.get();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }

    /** Called after a block was successfully set */
    public static void onBlockSet(final Level level, final BlockPos position, final BlockState state) {
        Source source = CURRENT.get();

        if (source == null || source.level() != level || source.position().equals(position)) {
            return;
        }

        LevelData data = LevelData.getOrNull(level);

        if (data == null || data.get(position) != Quality.NONE || !Utils.isValidBlock(state.getBlock())) {
            return;
        }

        Quality quality = getInheritedQuality(source, position, level);

        if (/* Don't apply PLAYER_PLACED */ quality.level() > 0) {
            data.set(position.immutable(), quality);
        }
    }

    private static Quality getInheritedQuality(final Source source, final BlockPos position, final Level level) {
        boolean isAdjacent = source.position().distManhattan(position) == 1;
        double retainChance = isAdjacent ? ServerConfig.GROWTH_RETAIN_CHANCE.get() : ServerConfig.SPREAD_RETAIN_CHANCE.get();

        if (level.getRandom().nextDouble() < retainChance) {
            return source.quality();
        }

        return Quality.getRandom(ItemStack.EMPTY, source.quality().level() - 1);
    }
}
