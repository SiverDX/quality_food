package de.cadentem.quality_food.core.cooking;

import de.cadentem.quality_food.core.attachments.BlockData;
import de.cadentem.quality_food.network.SyncCookingParticles;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.WeakHashMap;

/** Displays particles for blocks which have stored cooking quality (instead of hooking into the tick method of every block) */
@EventBusSubscriber
public class CookingParticles {
    /** Only accessed from the server thread */
    private static final Set<BlockEntity> TRACKED = Collections.newSetFromMap(new WeakHashMap<>());

    public static void track(final BlockEntity blockEntity) {
        if (blockEntity.getLevel() instanceof ServerLevel) {
            TRACKED.add(blockEntity);
        }
    }

    /** Tracks the block entities of the (loaded) chunk which have stored cooking quality (see {@link de.cadentem.quality_food.events.ChunkLoadHandler}) */
    public static void trackBlockEntities(final LevelChunk chunk) {
        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
            if (getQueueSize(blockEntity) > 0) {
                track(blockEntity);
            }
        }
    }

    @SubscribeEvent
    public static void sendParticles(final LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || TRACKED.isEmpty()) {
            return;
        }

        Iterator<BlockEntity> iterator = TRACKED.iterator();

        while (iterator.hasNext()) {
            BlockEntity blockEntity = iterator.next();

            if (blockEntity.isRemoved()) {
                iterator.remove();
                continue;
            }

            if (blockEntity.getLevel() != level) {
                continue;
            }

            int tickOffset = level.getRandom().nextInt(-3, 3);

            if (level.getGameTime() % (10 + tickOffset) != 0) {
                continue;
            }

            double size = getQueueSize(blockEntity);

            if (size == 0) {
                iterator.remove();
                continue;
            }

            BlockPos position = blockEntity.getBlockPos();
            PacketDistributor.sendToPlayersNear(level, null, position.getX(), position.getY(), position.getZ(), 64, new SyncCookingParticles(position, size));
        }
    }

    private static double getQueueSize(final BlockEntity blockEntity) {
        BlockData data = Utils.getBlockData(blockEntity);
        return data != null ? data.getQueueSize() : 0;
    }
}
