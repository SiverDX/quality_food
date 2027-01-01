package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.cadentem.quality_food.core.context.InteractionContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/** Track the animal the player interacts with (e.g. to apply quality to milk) */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @WrapMethod(method = "interactOn")
    private InteractionResult quality_food$trackInteraction(final Entity entity, final InteractionHand hand, final Operation<InteractionResult> original) {
        return InteractionContext.withEntity((Player) (Object) this, entity, () -> original.call(entity, hand));
    }
}
