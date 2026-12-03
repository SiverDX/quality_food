package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.capability.LevelData;
import de.cadentem.quality_food.capability.LevelDataProvider;
import de.cadentem.quality_food.core.context.GrowthContext;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Retain quality when the block changes (e.g. crop age) */
@Mixin(Level.class)
public abstract class LevelMixin {
    @ModifyVariable(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getLightBlock(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I", shift = At.Shift.AFTER), argsOnly = true)
    private BlockState quality_food$retainQuality(final BlockState newState, @Local(argsOnly = true) final BlockPos position, @Local(ordinal = 1) final BlockState oldState) {
        Level level = (Level) (Object) this;

        if (level.isClientSide()) {
            return newState;
        }

        // TODO :: Check if old and new are valid for conversion (crop growth e.g.)
        //         If not, don't retain quality

        // The old block does not have to be a valid block - some blocks (e.g. fruit leaves) can store quality as well
        // State changes of the same block (e.g. filling the cheese mold) keep the quality
        if (oldState.getBlock() == newState.getBlock()) {
            return newState;
        }

        LevelData data = LevelDataProvider.getOrNull(level);

        if (data == null) {
            return newState;
        }

        if (!Utils.isValidBlock(newState.getBlock())) {
            data.remove(position);
        }

        // Items stored for a block (e.g. food placed on a plate) belong to that block
        data.removeStoredItems(position);

        return newState;
    }

    /** Pass on the quality to blocks created by a growing plant (e.g. melon from a stem) */
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("RETURN"))
    private void quality_food$inheritQuality(final BlockPos position, final BlockState state, int flags, int recursionLeft, final CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValue()) {
            GrowthContext.onBlockSet((Level) (Object) this, position, state);
        }
    }
}
