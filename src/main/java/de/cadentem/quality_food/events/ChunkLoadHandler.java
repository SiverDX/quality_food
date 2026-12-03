package de.cadentem.quality_food.events;

import de.cadentem.quality_food.capability.LevelData;
import de.cadentem.quality_food.capability.LevelDataProvider;
import de.cadentem.quality_food.core.cooking.CookingParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Handles loaded chunks at the end of the next level tick (once their block entities are registered) <br>
 * - Block entities with stored cooking quality are tracked for the particles (they are not tracked after a restart or chunk reload otherwise) <br>
 * - Outdated quality entries of the chunk are removed
 */
@Mod.EventBusSubscriber
public class ChunkLoadHandler {
    private static final Queue<LevelChunk> PENDING = new ConcurrentLinkedQueue<>();

    @SubscribeEvent
    public static void queueChunk(final ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel && event.getChunk() instanceof LevelChunk chunk) {
            PENDING.add(chunk);
        }
    }

    @SubscribeEvent
    public static void handleChunks(final TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || PENDING.isEmpty()) {
            return;
        }

        LevelData data = LevelDataProvider.getOrNull(level);
        Iterator<LevelChunk> iterator = PENDING.iterator();

        while (iterator.hasNext()) {
            LevelChunk chunk = iterator.next();

            if (chunk.getLevel() != level) {
                continue;
            }

            iterator.remove();
            ChunkPos position = chunk.getPos();

            if (!level.hasChunk(position.x, position.z)) {
                // Already unloaded again - the chunk will be handled on its next load
                continue;
            }

            if (data != null && data.hasUnverified()) {
                data.verify(level, position);
            }

            CookingParticles.trackBlockEntities(chunk);
        }
    }

    @SubscribeEvent
    public static void removeChunks(final LevelEvent.Unload event) {
        PENDING.removeIf(chunk -> chunk.getLevel() == event.getLevel());
    }

    @SubscribeEvent
    public static void clearChunks(final ServerStoppedEvent event) {
        PENDING.clear();
    }
}
