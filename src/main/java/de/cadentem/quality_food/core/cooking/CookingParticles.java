package de.cadentem.quality_food.core.cooking;

import de.cadentem.quality_food.capability.BlockData;
import de.cadentem.quality_food.capability.BlockDataProvider;
import de.cadentem.quality_food.network.NetworkHandler;
import de.cadentem.quality_food.network.SyncCookingParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.WeakHashMap;

/** Displays particles for blocks which have stored cooking quality (instead of hooking into the tick method of every block) */
@Mod.EventBusSubscriber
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
            if (!BlockDataProvider.isValid(blockEntity)) {
                continue;
            }

            double size = BlockDataProvider.getCapability(blockEntity).map(BlockData::getQueueSize).orElse(0d);

            if (size > 0) {
                track(blockEntity);
            }
        }
    }

    @SubscribeEvent
    public static void sendParticles(final TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || TRACKED.isEmpty()) {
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

            double size = BlockDataProvider.getCapability(blockEntity).map(BlockData::getQueueSize).orElse(0d);

            if (size == 0) {
                iterator.remove();
                continue;
            }

            BlockPos position = blockEntity.getBlockPos();
            NetworkHandler.CHANNEL.send(PacketDistributor.NEAR.with(PacketDistributor.TargetPoint.p(position.getX(), position.getY(), position.getZ(), 64, level.dimension())), new SyncCookingParticle(position, size));
        }
    }
}
