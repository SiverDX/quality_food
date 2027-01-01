package de.cadentem.quality_food.util;

import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.core.context.InteractionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public record DropData(Quality quality, BlockPos position, BlockState state, Player player, BlockState farmland) {
    public static final ThreadLocal<DropData> CURRENT = new ThreadLocal<>();
    public static final DropData SKIP = new DropData(Quality.NONE, BlockPos.ZERO, null, null, null);

    public static DropData create(final Quality quality, final BlockPos position, @Nullable final BlockState state, @Nullable final Entity entity, @Nullable final BlockState farmland) {
        return new DropData(quality, position, state, entity instanceof Player player ? player : null, farmland);
    }

    /**
     * Creates the drop data based on the position <br>
     * If a player is interacting with the block (e.g. right-click harvest) the player and the state before the interaction are used
     */
    public static DropData create(final Level level, final BlockPos position) {
        BlockState state = Objects.requireNonNullElseGet(InteractionContext.getState(position), () -> level.getBlockState(position));
        return new DropData(LevelData.get(level, position, true), position, state, InteractionContext.getPlayer(position), level.getBlockState(position.below()));
    }
}
