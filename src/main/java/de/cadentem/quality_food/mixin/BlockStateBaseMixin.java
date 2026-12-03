package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.cadentem.quality_food.core.context.GrowthContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;

/** Track growing plants (see {@link GrowthContext}) */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
    @WrapMethod(method = "randomTick")
    private void quality_food$trackRandomTick(final ServerLevel level, final BlockPos position, final RandomSource random, final Operation<Void> original) {
        GrowthContext.run(level, position, () -> original.call(level, position, random));
    }

    @WrapMethod(method = "tick")
    private void quality_food$trackTick(final ServerLevel level, final BlockPos position, final RandomSource random, final Operation<Void> original) {
        GrowthContext.run(level, position, () -> original.call(level, position, random));
    }
}
