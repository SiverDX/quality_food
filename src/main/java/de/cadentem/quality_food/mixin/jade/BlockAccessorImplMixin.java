package de.cadentem.quality_food.mixin.jade;

import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.capability.LevelData;
import de.cadentem.quality_food.compat.Compat;
import de.cadentem.quality_food.compat.displaydelight.DisplayDelightCompat;
import de.cadentem.quality_food.compat.jade.QualityBlockProvider;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.Utils;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import snownee.jade.api.BlockAccessor;
import snownee.jade.impl.BlockAccessorImpl;

import java.util.Map;
import java.util.function.Consumer;

/** Jade for 1.20 does not support Block server data */
@Mixin(value = BlockAccessorImpl.class, remap = false)
public abstract class BlockAccessorImplMixin {
    @ModifyVariable(method = "lambda$handleRequest$0", at = @At(value = "STORE"), name = "tile")
    private static BlockEntity test(final BlockEntity blockEntity, @Local(argsOnly = true) final BlockAccessor accessor, @Local(argsOnly = true) final Consumer<CompoundTag> responseSender) {
        BlockState state = accessor.getBlockState();
        boolean isDisplayBlock = Compat.Mod.DISPLAY_DELIGHT.isLoaded() && DisplayDelightCompat.isDisplayBlock(state);

        if (Utils.isValidBlock(state) || Utils.isBlockException(state) || isDisplayBlock) {
            CompoundTag tag = accessor.getServerData();
            tag.putInt(QualityFood.concat("ordinal"), LevelData.get(accessor.getLevel(), accessor.getPosition()).ordinal());
            tag.putString(QualityBlockProvider.BLOCK, BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());

            if (isDisplayBlock) {
                // Pairs of quality ordinal and count (see 'QualityBlockProvider')
                Map<Quality, Integer> counts = DisplayDelightCompat.countQualities(accessor.getLevel(), accessor.getPosition(), state);
                IntArrayList qualities = new IntArrayList();

                counts.forEach((quality, count) -> {
                    qualities.add(quality.ordinal());
                    qualities.add(count);
                });

                tag.putIntArray(QualityBlockProvider.STORED_QUALITIES, qualities.toIntArray());
            }

            // Without this the overlay breaks
            tag.putInt("x", accessor.getPosition().getX());
            tag.putInt("y", accessor.getPosition().getY());
            tag.putInt("z", accessor.getPosition().getZ());

            responseSender.accept(tag);
        }

        return blockEntity;
    }
}
