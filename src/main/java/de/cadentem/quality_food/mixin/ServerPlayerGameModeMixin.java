package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.cadentem.quality_food.core.context.InteractionContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

/** Track the block the player interacts with (covers the interaction event, the block and the item) */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    @WrapMethod(method = "useItemOn")
    private InteractionResult quality_food$trackInteraction(final ServerPlayer player, final Level level, final ItemStack stack, final InteractionHand hand, final BlockHitResult hitResult, final Operation<InteractionResult> original) {
        return InteractionContext.withBlock(player, level, hitResult.getBlockPos(), () -> original.call(player, level, stack, hand, hitResult));
    }
}
